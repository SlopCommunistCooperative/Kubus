import SwiftUI
import UIKit
import KubusShared

extension SpaceFeedItem {
    var spaceName: String {
        switch self {
        case .own(let memo): memo.space ?? ""
        case .other(let memo): memo.space
        }
    }

    var content: String {
        switch self {
        case .own(let memo): memo.content
        case .other(let memo): memo.content
        }
    }

    var exportText: String {
        "\(formatTimestamp(epochMillis))\n\(content)"
    }
}

struct MemosFeedView: View {
    private enum Order { case pinned, newest, oldest }

    @Environment(\.colorScheme) private var colorScheme
    let store: KubusAppStore
    @State private var editingMemo: SpaceFeedItem?
    @State private var composing = false
    @State private var order: Order = .pinned
    @State private var selecting = false
    @State private var selection = Set<String>()
    @State private var pendingDeletion: MemoEntity?
    @State private var export: MemoExport?

    private var items: [SpaceFeedItem] {
        let feed = store.selectedSpace.map { store.filteredSpaceFeedItems(for: $0) }
            ?? store.filteredPersonalMemos.map(SpaceFeedItem.own)
        switch order {
        case .pinned: return feed
        case .newest: return feed.sorted { $0.epochMillis > $1.epochMillis }
        case .oldest: return feed.sorted { $0.epochMillis < $1.epochMillis }
        }
    }

    var body: some View {
        let feed = items
        ScrollView {
            LazyVStack(alignment: .leading, spacing: KubusSpacing.lg) {
                HStack {
                    Text("\(feed.count) Memos").foregroundStyle(.secondary)
                    if let tag = store.effectiveSelectedTag {
                        Button { store.selectedTag = nil } label: {
                            Label("#\(tag)", systemImage: "xmark.circle.fill")
                        }
                    }
                    Spacer()
                    if store.syncStatus.unsyncedCount > 0 {
                        KubusStatusBadge(
                            text: String(localized: "\(Int(store.syncStatus.unsyncedCount)) PENDING"),
                            background: KubusColors.neonLime,
                            foreground: KubusColors.onNeonLime
                        )
                    }
                }
                .font(.subheadline)
                if let message = store.errorBanner { errorCard(message) }
                if feed.isEmpty {
                    ContentUnavailableView("No Notes Yet", systemImage: "note.text",
                        description: Text("Tap New Memo to capture your first note."))
                }
                ForEach(feed) { item in
                    if selecting {
                        Button {
                            if !selection.insert(item.id).inserted { selection.remove(item.id) }
                        } label: {
                            HStack {
                                Image(systemName: selection.contains(item.id) ? "checkmark.circle.fill" : "circle")
                                    .foregroundStyle(KubusColors.adaptivePrimary)
                                card(item).allowsHitTesting(false)
                            }
                        }
                        .buttonStyle(.plain)
                        .accessibilityAddTraits(selection.contains(item.id) ? .isSelected : [])
                    } else {
                        row(item)
                    }
                }
            }
            .padding(.horizontal, KubusSpacing.lg)
            .padding(.bottom, 96)
        }
        .background(KubusColors.canvas(for: colorScheme))
        .refreshable { await store.sync() }
        .navigationTitle(store.selectedSpace?.title ?? String(localized: "Personal"))
        .navigationBarTitleDisplayMode(.large)
        .toolbar {
            ToolbarItemGroup(placement: .topBarTrailing) {
                if selecting {
                    Button("Done") {
                        selection.removeAll()
                        selecting = false
                    }
                } else {
                    NavigationLink {
                        SearchView(store: store)
                    } label: {
                        Label("Search", systemImage: "magnifyingglass")
                    }
                    feedMenu(feed)
                }
            }
            if selecting {
                ToolbarItemGroup(placement: .bottomBar) {
                    let chosen = feed.filter { selection.contains($0.id) }
                    Button("Select All") { selection = Set(feed.map(\.id)) }
                    Spacer()
                    exportActions(chosen)
                        .disabled(chosen.isEmpty)
                }
            }
        }
        .overlay {
            if !selecting {
                GeometryReader { bounds in
                    // Measure from the screen edge, including the home indicator inset only once.
                    let margin: CGFloat = 27
                    Button { composing = true } label: {
                        Image(systemName: "plus")
                            .font(.title2.weight(.medium))
                            .frame(width: 50, height: 50)
                            .foregroundStyle(KubusColors.onNeonLime)
                    }
                    .buttonStyle(.plain)
                    .glassEffect(.regular.tint(KubusColors.neonLime).interactive(), in: .circle)
                    .accessibilityLabel("New Memo")
                    .padding(.trailing, margin)
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomTrailing)
                    .offset(y: min(bounds.safeAreaInsets.bottom, 34) - margin)
                }
            }
        }
        .sheet(isPresented: $composing) { MemoEditorSheet(store: store, editingMemo: nil) }
        .sheet(item: $export) { MemoShareSheet(text: $0.text) }
        .sheet(item: $editingMemo) { MemoEditorSheet(store: store, editingMemo: $0) }
        .alert("Delete Memo?", isPresented: Binding(
            get: { pendingDeletion != nil },
            set: { if !$0 { pendingDeletion = nil } }
        ), presenting: pendingDeletion) { memo in
            Button("Delete", role: .destructive) { Task { await store.deleteMemo(memo) } }
            Button("Cancel", role: .cancel) {}
        }
    }

    private func feedMenu(_ feed: [SpaceFeedItem]) -> some View {
        Menu {
            Menu {
                Picker("Sort By", selection: $order) {
                    Text("Pinned First").tag(Order.pinned)
                    Text("Newest First").tag(Order.newest)
                    Text("Oldest First").tag(Order.oldest)
                }
            } label: { Label("Sort By", systemImage: "arrow.up.arrow.down") }
            Button("Select Memos", systemImage: "checkmark.circle") { selecting = true }
                .disabled(feed.isEmpty)
            let tags = store.activeFeedTags
            if !tags.isEmpty {
                Menu {
                    Picker("Tags", selection: Binding(get: { store.effectiveSelectedTag }, set: { store.selectedTag = $0 })) {
                        Text("All").tag(nil as String?)
                        ForEach(tags, id: \.self) { tag in Text("#\(tag)").tag(Optional(tag)) }
                    }
                } label: { Label("Tags", systemImage: "tag") }
            }
            Divider()
            exportActions(feed).disabled(feed.isEmpty)
        } label: {
            Label("More", systemImage: "ellipsis")
        }
    }

    @ViewBuilder
    private func exportActions(_ entries: [SpaceFeedItem]) -> some View {
        Button("Export Text", systemImage: "square.and.arrow.up") {
            export = MemoExport(entries)
        }
        Button("Print", systemImage: "printer") {
            let printer = UIPrintInteractionController.shared
            printer.printFormatter = UISimpleTextPrintFormatter(text: MemoExport(entries).text)
            printer.present(animated: true, completionHandler: nil)
        }
    }

    @ViewBuilder
    private func row(_ item: SpaceFeedItem) -> some View {
        Group {
            switch item {
            case .own(let memo):
                NavigationLink { MemoDetailView(store: store, memo: memo) } label: { card(item) }
                    .buttonStyle(.plain)
            case .other(let memo) where memo.hasConflict && store.canEdit(memo):
                card(item)
            case .other(let memo):
                NavigationLink { SpaceMemoDetailView(store: store, original: memo) } label: { card(item) }
                    .buttonStyle(.plain)
            }
        }
        .overlay(alignment: .bottomTrailing) {
            Menu { entryActions(item) } label: {
                Image(systemName: "ellipsis").frame(width: 48, height: 44)
            }
            .foregroundStyle(.secondary)
            .accessibilityLabel("More")
        }
        .contextMenu { entryActions(item) }
    }

    @ViewBuilder
    private func entryActions(_ item: SpaceFeedItem) -> some View {
        if case .other(let memo) = item, store.canEdit(memo) {
            Button(memo.hasConflict ? "Resolve Conflict" : "Edit", systemImage: "pencil") { editingMemo = item }
        }
        if case .own(let memo) = item {
            Button("Edit", systemImage: "pencil") { editingMemo = item }
            Button(memo.pinned ? "Unpin" : "Pin", systemImage: memo.pinned ? "pin.slash" : "pin") {
                Task { await store.togglePin(memo) }
            }
            Button("Archive", systemImage: "archivebox") { Task { await store.archiveMemo(memo) } }
        }
        exportActions([item])
        if case .own(let memo) = item {
            Divider()
            Button("Delete", systemImage: "trash", role: .destructive) { pendingDeletion = memo }
        }
    }

    private func card(_ item: SpaceFeedItem) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            switch item {
            case .own(let memo):
                PersonalMemoCard(memo: memo, preview: store.facade.previewContent(markdown: memo.content),
                    accessToken: store.activeAccessToken, activeHost: store.activeHost)
            case .other(let entity):
                SpaceMemoCard(entity: entity, preview: store.facade.previewContent(markdown: entity.content),
                    accessToken: store.activeAccessToken, activeHost: store.activeHost,
                    onResolveConflict: store.canEdit(entity) ? { editingMemo = item } : nil)
            }
            Divider()
            Text(formatTimestamp(item.epochMillis))
                .font(.caption)
                .foregroundStyle(.secondary)
                .padding(.leading, KubusSpacing.lg)
                .padding(.trailing, 48)
                .frame(minHeight: 44)
        }
        .background(KubusColors.cardSurface(for: colorScheme))
        .clipShape(RoundedRectangle(cornerRadius: KubusRadius.lg))
    }

    private func errorCard(_ message: String) -> some View {
        HStack(spacing: KubusSpacing.sm) {
            Image(systemName: "exclamationmark.triangle.fill")
                .foregroundStyle(KubusColors.error(for: colorScheme))
            Text(message)
                .font(.footnote)
                .foregroundStyle(KubusColors.ink(for: colorScheme))
            Spacer()
            Button {
                store.errorBanner = nil
            } label: {
                Image(systemName: "xmark")
                    .font(.caption)
            }
        }
        .padding(KubusSpacing.md)
        .background(KubusColors.cardSurface(for: colorScheme))
        .clipShape(RoundedRectangle(cornerRadius: KubusRadius.md))
    }
}

private struct MemoExport: Identifiable {
    let id = UUID()
    let text: String

    init(_ entries: [SpaceFeedItem]) {
        text = entries.map(\.exportText).joined(separator: "\n\n---\n\n")
    }
}

private struct MemoShareSheet: UIViewControllerRepresentable {
    let text: String

    func makeUIViewController(context: Context) -> UIActivityViewController {
        UIActivityViewController(activityItems: [text], applicationActivities: nil)
    }

    func updateUIViewController(_ controller: UIActivityViewController, context: Context) {}
}

private struct PersonalMemoCard: View {
    @Environment(\.colorScheme) private var colorScheme
    let memo: MemoEntity
    let preview: IosMemoPreview
    let accessToken: String?
    let activeHost: String?

    var body: some View {
        VStack(alignment: .leading, spacing: KubusSpacing.sm) {
            HStack(spacing: KubusSpacing.sm) {

                if memo.pinned {
                    KubusStatusBadge(
                        text: String(localized: "PINNED"),
                        background: KubusColors.primary(for: colorScheme),
                        foreground: KubusColors.onPrimary(for: colorScheme)
                    )
                }

                if memo.needsSync {
                    KubusStatusBadge(
                        text: String(localized: "LOCAL"),
                        background: KubusColors.neonLime,
                        foreground: KubusColors.onNeonLime
                    )
                }

                Spacer()

                Text(memo.visibility.name)
                    .font(.system(.caption2, design: .monospaced))
                    .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))
            }

            if !preview.text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                Text(markdownAttributed(preview.text))
                    .font(.body)
                    .foregroundStyle(KubusColors.ink(for: colorScheme))
                    .multilineTextAlignment(.leading)
            }

            let attachments = memo.resources.map(KubusAttachmentItem.init)
            if !attachments.isEmpty {
                MemoAttachmentsView(
                    items: attachments,
                    accessToken: accessToken,
                    activeHost: activeHost
                )
            }

            if let loc = memo.location {
                HStack(spacing: 4) {
                    Image(systemName: "mappin.and.ellipse")
                    Text(loc.placeholder.isEmpty ? "\(loc.latitude), \(loc.longitude)" : loc.placeholder)
                }
                .font(.system(.caption, design: .monospaced))
                .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))
            }
        }
        .padding(KubusSpacing.lg)
        .frame(maxWidth: .infinity, alignment: .leading)

    }
}

private struct SpaceMemoCard: View {
    @Environment(\.colorScheme) private var colorScheme
    let entity: SpaceMemoEntity
    let preview: IosMemoPreview
    let accessToken: String?
    let activeHost: String?
    let onResolveConflict: (() -> Void)?

    var body: some View {
        VStack(alignment: .leading, spacing: KubusSpacing.sm) {
            HStack(spacing: KubusSpacing.sm) {
                if let author = entity.creatorName, !author.isEmpty {
                    Text(author)
                        .font(.system(.caption, design: .monospaced, weight: .bold))
                        .foregroundStyle(KubusColors.primary(for: colorScheme))
                }
                Spacer()
                if entity.hasConflict, let onResolveConflict {
                    Button("Resolve", action: onResolveConflict)
                        .font(.system(.caption2, design: .monospaced, weight: .bold))
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(KubusColors.error(for: colorScheme))
                        .foregroundStyle(KubusColors.onError(for: colorScheme))
                        .clipShape(Capsule())
                } else if entity.needsSync {
                    KubusStatusBadge(text: String(localized: "PENDING"),
                        background: KubusColors.neonLime, foreground: KubusColors.onNeonLime)
                }
            }

            if !preview.text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                Text(markdownAttributed(preview.text))
                    .font(.body)
                    .foregroundStyle(KubusColors.ink(for: colorScheme))
                    .multilineTextAlignment(.leading)
            }

            let attachments = entity.parsedResources.map(KubusAttachmentItem.init)
            if !attachments.isEmpty {
                MemoAttachmentsView(
                    items: attachments,
                    accessToken: accessToken,
                    activeHost: activeHost
                )
            }
        }
        .padding(KubusSpacing.lg)
        .frame(maxWidth: .infinity, alignment: .leading)

    }
}

extension MemoEntity: @retroactive Identifiable {
    public var id: String { identifier }
}

extension SpaceMemoEntity: @retroactive Identifiable {
    public var id: String { remoteId }
}

func markdownAttributed(_ source: String) -> AttributedString {
    (try? AttributedString(
        markdown: source,
        options: AttributedString.MarkdownParsingOptions(interpretedSyntax: .inlineOnlyPreservingWhitespace)
    )) ?? AttributedString(source)
}

func formatTimestamp(_ epochMillis: Int64) -> String {
    let date = Date(timeIntervalSince1970: TimeInterval(epochMillis) / 1000.0)
    return date.formatted(date: .abbreviated, time: .shortened)
}
