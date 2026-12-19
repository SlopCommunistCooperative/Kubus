import SwiftUI
import KubusShared

struct MemosFeedView: View {
    @Environment(\.colorScheme) private var colorScheme
    let store: KubusAppStore
    @Binding var path: NavigationPath
    let reselectNonce: Int
    let onCompose: () -> Void

    @State private var editingMemo: MemoEntity? = nil
    @State private var conflictEntity: SpaceMemoEntity? = nil
    @State private var scrollPosition = ScrollPosition(idType: String.self)
    @State private var isAtTop: Bool = true
    @State private var isTabRefreshing: Bool = false
    @State private var tabRefreshFeedbackNonce: Int = 0

    var body: some View {
        NavigationStack(path: $path) {
            ScrollView {
                LazyVStack(alignment: .leading, spacing: KubusSpacing.md) {
                    if isTabRefreshing {
                        HStack(spacing: KubusSpacing.xs) {
                            ProgressView()
                                .controlSize(.small)
                            Text("Syncing…")
                                .font(.system(.caption, design: .monospaced, weight: .medium))
                                .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))
                        }
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, KubusSpacing.xs)
                        .transition(.opacity.combined(with: .move(edge: .top)))
                    }

                    if store.isRemoteAccount && !store.spaces.isEmpty {
                        spaceSwitcher
                    }

                    if !store.activeFeedTags.isEmpty {
                        tagFilterRail
                    }

                    if let err = store.errorBanner {
                        errorCard(err)
                    }

                    if let space = store.selectedSpace {
                        spaceFeedContent(space)
                    } else {
                        personalFeedContent
                    }
                }
                .padding(.horizontal, KubusSpacing.lg)
                .padding(.top, KubusSpacing.sm)
                .padding(.bottom, KubusSpacing.xl)
            }
            .background(KubusColors.canvas(for: colorScheme))
            .scrollPosition($scrollPosition)
            .onScrollGeometryChange(for: Bool.self) { geometry in
                geometry.contentOffset.y + geometry.contentInsets.top <= 4
            } action: { _, newIsAtTop in
                isAtTop = newIsAtTop
            }
            .sensoryFeedback(.impact(weight: .light), trigger: tabRefreshFeedbackNonce)
            .refreshable {
                await store.sync(force: true)
            }
            .onChange(of: reselectNonce) { _, newValue in
                guard newValue > 0, path.isEmpty else { return }
                if !isAtTop {
                    withAnimation(KubusMotion.heroChrome) {
                        scrollPosition.scrollTo(edge: .top)
                    }
                } else {
                    guard !isTabRefreshing && !store.syncStatus.syncing else { return }
                    tabRefreshFeedbackNonce &+= 1
                    withAnimation(KubusMotion.supportControl) {
                        isTabRefreshing = true
                    }
                    Task {
                        await store.sync(force: true)
                        withAnimation(KubusMotion.supportControl) {
                            isTabRefreshing = false
                        }
                    }
                }
            }
            .navigationTitle(store.selectedSpace?.title ?? "Kubus")
            .navigationDestination(for: String.self) { memoId in
                if let memo = store.memos.first(where: { $0.identifier == memoId }) {
                    MemoDetailView(store: store, memo: memo)
                }
            }
            .toolbar {
                if store.syncStatus.unsyncedCount > 0 {
                    ToolbarItem(placement: .topBarLeading) {
                        KubusStatusBadge(
                            text: String(localized: "\(Int(store.syncStatus.unsyncedCount)) PENDING"),
                            background: KubusColors.neonLime,
                            foreground: KubusColors.onNeonLime
                        )
                    }
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button(action: onCompose) {
                        Image(systemName: "square.and.pencil")
                            .foregroundStyle(KubusColors.onNeonLime)
                    }
                    .buttonStyle(.glassProminent)
                    .tint(KubusColors.neonLime)
                    .accessibilityLabel("New Memo")
                }
            }
            .sheet(item: $editingMemo) { memo in
                MemoEditorSheet(store: store, editingMemo: memo)
            }
            .sheet(item: $conflictEntity) { entity in
                SpaceConflictResolverView(store: store, entity: entity)
            }
        }
    }

    private var spaceSwitcher: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            GlassEffectContainer(spacing: 8) {
                HStack(spacing: KubusSpacing.sm) {
                    spacePill(title: String(localized: "Personal"), isSelected: store.selectedSpace == nil) {
                        Task {
                            withAnimation(KubusMotion.heroChrome) {
                                store.selectedSpace = nil
                            }
                            await store.selectSpace(nil)
                        }
                    }
                    ForEach(store.spaces, id: \.name) { space in
                        spacePill(
                            title: space.title,
                            isSelected: store.selectedSpace?.name == space.name
                        ) {
                            Task {
                                withAnimation(KubusMotion.heroChrome) {
                                    store.selectedSpace = space
                                }
                                await store.selectSpace(space)
                            }
                        }
                    }
                }
                .padding(.vertical, 6)
                .padding(.horizontal, 2)
            }
        }
        .scrollClipDisabled()
    }

    private func spacePill(title: String, isSelected: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(.system(.subheadline, design: .monospaced, weight: isSelected ? .bold : .medium))
                .foregroundStyle(
                    isSelected
                        ? KubusColors.onGlassTintPrimary(for: colorScheme)
                        : KubusColors.ink(for: colorScheme)
                )
                .padding(.horizontal, 14)
                .padding(.vertical, 8)
        }
        .buttonStyle(.plain)
        .glassEffect(
            isSelected
                ? .regular.tint(KubusColors.glassTintPrimary(for: colorScheme)).interactive()
                : .regular.interactive(),
            in: .capsule
        )
    }

    private var tagFilterRail: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: KubusSpacing.sm) {
                ForEach(store.activeFeedTags, id: \.self) { tag in
                    let isSelected = store.effectiveSelectedTag == tag
                    Button {
                        withAnimation(KubusMotion.supportControl) {
                            store.selectedTag = isSelected ? nil : tag
                        }
                    } label: {
                        Text("#\(tag)")
                            .font(.system(.caption, design: .monospaced, weight: .semibold))
                            .foregroundStyle(
                                isSelected
                                    ? KubusColors.onNeonLime
                                    : KubusColors.ink(for: colorScheme)
                            )
                            .padding(.horizontal, 10)
                            .padding(.vertical, 6)
                            .background(
                                isSelected
                                    ? KubusColors.neonLime
                                    : KubusColors.cardSurface(for: colorScheme)
                            )
                            .clipShape(Capsule())
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(.vertical, 4)
        }
        .scrollClipDisabled()
    }

    @ViewBuilder
    private var personalFeedContent: some View {
        let items = store.filteredPersonalMemos
        if items.isEmpty {
            ContentUnavailableView(
                "No Notes Yet",
                systemImage: "note.text",
                description: Text("Tap New Memo to capture your first note.")
            )
            .padding(.top, 48)
        } else {
            ForEach(items, id: \.identifier) { memo in
                ownMemoRow(memo)
            }
        }
    }

    @ViewBuilder
    private func ownMemoRow(_ memo: MemoEntity) -> some View {
        NavigationLink(value: memo.identifier) {
            PersonalMemoCard(
                memo: memo,
                preview: store.facade.previewContent(markdown: memo.content),
                accessToken: store.activeAccessToken,
                activeHost: store.activeHost
            )
        }
        .buttonStyle(.plain)
        .contextMenu {
            Button {
                editingMemo = memo
            } label: {
                Label("Edit", systemImage: "pencil")
            }
            Button {
                Task { await store.togglePin(memo) }
            } label: {
                Label(memo.pinned ? "Unpin" : "Pin", systemImage: memo.pinned ? "pin.slash" : "pin")
            }
            Button {
                Task { await store.archiveMemo(memo) }
            } label: {
                Label("Archive", systemImage: "archivebox")
            }
            Button(role: .destructive) {
                Task { await store.deleteMemo(memo) }
            } label: {
                Label("Delete", systemImage: "trash")
            }
        }
    }

    @ViewBuilder
    private func spaceFeedContent(_ space: MemoSpace) -> some View {
        let items = store.filteredSpaceFeedItems(for: space)
        if items.isEmpty {
            ContentUnavailableView(
                "No Notes in \(space.title)",
                systemImage: "person.2",
                description: Text("Pull to refresh or post a shared note to this Space.")
            )
            .padding(.top, 48)
        } else {
            ForEach(items) { item in
                switch item {
                case .own(let memo):
                    ownMemoRow(memo)
                case .other(let entity):
                    SpaceMemoCard(
                        entity: entity,
                        preview: store.facade.previewContent(markdown: entity.content),
                        accessToken: store.activeAccessToken,
                        activeHost: store.activeHost,
                        onResolveConflict: { conflictEntity = entity }
                    )
                }
            }
        }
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

private struct PersonalMemoCard: View {
    @Environment(\.colorScheme) private var colorScheme
    let memo: MemoEntity
    let preview: IosMemoPreview
    let accessToken: String?
    let activeHost: String?

    var body: some View {
        VStack(alignment: .leading, spacing: KubusSpacing.sm) {
            HStack(spacing: KubusSpacing.sm) {
                Text(formatTimestamp(memo.date.toEpochMilliseconds()))
                    .font(.system(.caption, design: .monospaced))
                    .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))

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
        .background(KubusColors.cardSurface(for: colorScheme))
        .clipShape(RoundedRectangle(cornerRadius: KubusRadius.lg))
    }
}

private struct SpaceMemoCard: View {
    @Environment(\.colorScheme) private var colorScheme
    let entity: SpaceMemoEntity
    let preview: IosMemoPreview
    let accessToken: String?
    let activeHost: String?
    let onResolveConflict: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: KubusSpacing.sm) {
            HStack(spacing: KubusSpacing.sm) {
                if let author = entity.creatorName, !author.isEmpty {
                    Text(author)
                        .font(.system(.caption, design: .monospaced, weight: .bold))
                        .foregroundStyle(KubusColors.primary(for: colorScheme))
                }
                Text(formatTimestamp(entity.date.toEpochMilliseconds()))
                    .font(.system(.caption, design: .monospaced))
                    .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))
                Spacer()
                if entity.hasConflict {
                    Button("Resolve", action: onResolveConflict)
                        .font(.system(.caption2, design: .monospaced, weight: .bold))
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(KubusColors.error(for: colorScheme))
                        .foregroundStyle(KubusColors.onError(for: colorScheme))
                        .clipShape(Capsule())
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
        .background(KubusColors.cardSurface(for: colorScheme))
        .clipShape(RoundedRectangle(cornerRadius: KubusRadius.lg))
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
