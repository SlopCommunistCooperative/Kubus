import SwiftUI
import UIKit
import KubusShared

// SwiftUI onAppear runs before the navigation push has finished.
private struct SearchAppearance: UIViewControllerRepresentable {
    let onPresented: () -> Void

    final class Observer: UIViewController {
        var onPresented: (() -> Void)?

        override func viewDidAppear(_ animated: Bool) {
            super.viewDidAppear(animated)
            onPresented?()
            onPresented = nil
        }
    }

    func makeUIViewController(context: Context) -> Observer {
        let observer = Observer()
        observer.view.isUserInteractionEnabled = false
        observer.view.backgroundColor = .clear
        observer.onPresented = onPresented
        return observer
    }

    func updateUIViewController(_ observer: Observer, context: Context) {}
}

private enum SearchScope: String, CaseIterable, Identifiable {
    case all
    case memos
    case attachments

    var id: String { rawValue }

    var label: String {
        switch self {
        case .all:
            return String(localized: "All")
        case .memos:
            return String(localized: "Memos")
        case .attachments:
            return String(localized: "Attachments")
        }
    }
}

private enum SearchSuggestion: CaseIterable {
    case attachments, text, photos, videos, places, archived

    var title: LocalizedStringKey {
        switch self {
        case .attachments: "Attachments Only"
        case .text: "Text Only"
        case .photos: "Photos"
        case .videos: "Videos"
        case .places: "Places"
        case .archived: "Archived"
        }
    }

    var icon: String {
        switch self {
        case .attachments: "paperclip"
        case .text: "text.alignleft"
        case .photos: "photo"
        case .videos: "video"
        case .places: "mappin.and.ellipse"
        case .archived: "archivebox"
        }
    }

    var scope: SearchScope {
        switch self {
        case .attachments, .photos, .videos: .attachments
        case .text, .places, .archived: .memos
        }
    }
}

private enum SearchMemoResult: Identifiable {
    case own(MemoEntity)
    case space(SpaceMemoEntity, spaceTitle: String)

    var id: String {
        switch self {
        case .own(let memo):
            return "own:\(memo.identifier)"
        case .space(let entity, _):
            return "space:\(entity.remoteId)"
        }
    }

    var epochMillis: Int64 {
        switch self {
        case .own(let memo):
            return memo.date.toEpochMilliseconds()
        case .space(let entity, _):
            return entity.date.toEpochMilliseconds()
        }
    }
}

struct SearchView: View {
    @Environment(\.colorScheme) private var colorScheme
    let store: KubusAppStore

    @Environment(\.dismiss) private var dismiss
    @FocusState private var focused: Bool
    @State private var isClosing = false
    @State private var suggestion: SearchSuggestion?
    @State private var query: String = ""
    @State private var scope: SearchScope = .all
    @State private var includeArchived: Bool = false
    @State private var selectedAttachment: KubusAttachmentItem? = nil

    private var trimmedQuery: String {
        query.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    private var spaceTitleByName: [String: String] {
        Dictionary(uniqueKeysWithValues: store.spaces.map { ($0.name, $0.title) })
    }

    private var memoResults: [SearchMemoResult] {
        if suggestion == .archived {
            let archived = store.archivedMemos.filter {
                trimmedQuery.isEmpty || $0.content.localizedCaseInsensitiveContains(trimmedQuery)
            }
            return archived.map(SearchMemoResult.own).sorted { $0.epochMillis > $1.epochMillis }
        }
        let ownHits = store.facade.searchMemos(
            active: store.memos,
            archived: store.archivedMemos,
            query: trimmedQuery,
            includeArchived: includeArchived
        )
        let ownRemoteIds = Set(store.memos.compactMap { $0.remoteId })
        let otherSpaceCandidates = store.allSpaceMemos.filter { !ownRemoteIds.contains($0.remoteId) }
        let spaceHits: [SpaceMemoEntity]
        if trimmedQuery.isEmpty {
            spaceHits = otherSpaceCandidates
        } else {
            spaceHits = otherSpaceCandidates.filter { entity in
                entity.content.localizedCaseInsensitiveContains(trimmedQuery)
                    || (entity.creatorName?.localizedCaseInsensitiveContains(trimmedQuery) ?? false)
            }
        }

        let titles = spaceTitleByName
        let combined = ownHits.map { SearchMemoResult.own($0) }
            + spaceHits.map { entity in
                SearchMemoResult.space(entity, spaceTitle: titles[entity.space] ?? String(localized: "Space"))
            }
        return combined.filter { result in
            switch (suggestion, result) {
            case (.text, .own(let memo)): memo.resources.isEmpty && !memo.content.isEmpty
            case (.text, .space(let memo, _)): memo.parsedResources.isEmpty && !memo.content.isEmpty
            case (.places, .own(let memo)): memo.location != nil
            case (.places, .space(let memo, _)): memo.location != nil
            default: true
            }
        }.sorted { $0.epochMillis > $1.epochMillis }
    }

    private var attachmentResults: [KubusAttachmentItem] {
        var byId: [String: KubusAttachmentItem] = [:]
        for resource in store.resources {
            let item = KubusAttachmentItem(resource: resource)
            byId[item.id] = item
        }
        for entity in store.allSpaceMemos {
            for resource in entity.parsedResources {
                let item = KubusAttachmentItem(resource: resource)
                if byId[item.id] == nil {
                    byId[item.id] = item
                }
            }
        }
        let allItems = byId.values.filter { item in
            switch suggestion {
            case .photos: item.isImage
            case .videos:
                item.mimeType?.lowercased().hasPrefix("video/") == true ||
                    ["mov", "mp4", "m4v", "webm", "mkv", "avi"].contains((item.filename as NSString).pathExtension.lowercased())
            default: true
            }
        }
        guard !trimmedQuery.isEmpty else {
            return allItems.sorted { $0.filename.localizedStandardCompare($1.filename) == .orderedAscending }
        }
        return allItems.filter { item in
            item.filename.localizedCaseInsensitiveContains(trimmedQuery)
                || (item.mimeType?.localizedCaseInsensitiveContains(trimmedQuery) ?? false)
        }.sorted { $0.filename.localizedStandardCompare($1.filename) == .orderedAscending }
    }

    var body: some View {
        ScrollView {
            if trimmedQuery.isEmpty && suggestion == nil {
                suggestions
            } else {
                results
            }
        }
        .scrollDismissesKeyboard(.interactively)
        .toolbar(.hidden, for: .navigationBar)
        .safeAreaInset(edge: .bottom, spacing: 0) {
            searchBar
        }
        .background {
            KubusColors.canvas(for: colorScheme).ignoresSafeArea()
            SearchAppearance {
                if !isClosing { focused = true }
            }
            .frame(width: 0, height: 0)
        }
        .onDisappear { focused = false }
        .task {
            await store.loadArchivedMemos()
            await store.loadResources()
            await store.refreshAllCachedSpaceMemos()
        }
        .fullScreenCover(item: $selectedAttachment) { item in
            AttachmentLightboxView(
                item: item,
                accessToken: store.activeAccessToken,
                activeHost: store.activeHost
            )
        }
    }

    private var suggestions: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text("Suggested")
                .font(.title3.bold())
                .accessibilityAddTraits(.isHeader)
                .padding(.leading, 4)
                .padding(.bottom, 6)
            ForEach(SearchSuggestion.allCases, id: \.self) { item in
                if item != .attachments { Divider() }
                Button {
                    suggestion = item
                    focused = true
                } label: {
                    HStack(spacing: 8) {
                        Image(systemName: item.icon)
                            .frame(width: 20)
                            .foregroundStyle(.secondary)
                        Text(item.title)
                    }
                    .padding(.horizontal, 18)
                    .padding(.vertical, 10)
                    .frame(maxWidth: .infinity, minHeight: 54, alignment: .leading)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }
        }
        .padding(.horizontal, 20)
        .padding(.top, 10)
    }

    private var searchBar: some View {
        GlassEffectContainer(spacing: 0) {
            HStack(spacing: 10) {
                HStack(spacing: 4) {
                    Button { focused = true } label: {
                        Image(systemName: "magnifyingglass")
                            .font(.body.weight(.medium))
                            .frame(width: 44, height: 48)
                    }
                    .keyboardShortcut("f", modifiers: .command)
                    .accessibilityLabel("Search")
                    TextField("Search", text: $query)
                        .textFieldStyle(.plain)
                        .focused($focused)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                        .submitLabel(.search)
                        .onSubmit { focused = false }
                        .accessibilityHint("Search notes and attachments")
                        .frame(minHeight: 48)
                    if !query.isEmpty {
                        Button {
                            query = ""
                            focused = true
                        } label: {
                            Image(systemName: "xmark.circle.fill")
                                .foregroundStyle(.secondary)
                                .frame(width: 44, height: 48)
                        }
                        .accessibilityLabel("Clear Search")
                    }
                }
                .padding(.trailing, query.isEmpty ? 16 : 0)
                .glassEffect(.regular, in: .capsule)

                Button {
                    isClosing = true
                    focused = false
                    UIApplication.shared.sendAction(
                        #selector(UIResponder.resignFirstResponder), to: nil, from: nil, for: nil
                    )
                    dismiss()
                } label: {
                    Image(systemName: "xmark")
                        .font(.title3.weight(.medium))
                        .frame(width: 48, height: 48)
                        .contentShape(Circle())
                }
                .keyboardShortcut(.cancelAction)
                .accessibilityLabel("Close")
                .glassEffect(.regular.interactive(), in: .circle)
            }
            .buttonStyle(.plain)
        }
        .padding(8)
    }

    private var results: some View {
        let currentScope = suggestion?.scope ?? scope
        let memos = currentScope == .attachments ? [] : memoResults
        let attachments = currentScope == .memos ? [] : attachmentResults
        return LazyVStack(alignment: .leading, spacing: KubusSpacing.md) {
            if let suggestion {
                Button {
                    self.suggestion = nil
                    focused = true
                } label: {
                    HStack {
                        Label(suggestion.title, systemImage: suggestion.icon)
                        Image(systemName: "xmark.circle.fill")
                    }
                    .frame(minHeight: 44)
                }
                .accessibilityHint("Remove Filter")
            } else {
                controlsBar
            }
            memoResultsSection(memos, showHeading: currentScope == .all)
            attachmentResultsSection(attachments, showHeading: currentScope == .all)
            if memos.isEmpty && attachments.isEmpty {
                ContentUnavailableView("No Results", systemImage: "magnifyingglass")
                    .padding(.top, 48)
            }
        }
        .padding(.horizontal, KubusSpacing.lg)
        .padding(.vertical, KubusSpacing.md)
    }

    private var controlsBar: some View {
        VStack(alignment: .leading, spacing: KubusSpacing.sm) {
            Picker("Scope", selection: $scope) {
                ForEach(SearchScope.allCases) { item in
                    Text(item.label).tag(item)
                }
            }
            .pickerStyle(.segmented)

            if scope != .attachments {
                Button {
                    withAnimation(KubusMotion.supportControl) {
                        includeArchived.toggle()
                    }
                } label: {
                    HStack(spacing: 6) {
                        Image(systemName: includeArchived ? "checkmark.circle.fill" : "archivebox")
                            .font(.caption)
                        Text("Include Archived")
                            .font(.system(.caption, design: .monospaced, weight: .semibold))
                    }
                    .foregroundStyle(
                        includeArchived
                            ? KubusColors.onNeonLime
                            : KubusColors.ink(for: colorScheme)
                    )
                    .padding(.horizontal, 12)
                    .padding(.vertical, 7)
                    .background(
                        includeArchived
                            ? KubusColors.neonLime
                            : KubusColors.cardSurface(for: colorScheme)
                    )
                    .clipShape(Capsule())
                }
                .buttonStyle(.plain)
            }
        }
    }

    @ViewBuilder
    private func memoResultsSection(_ memoResults: [SearchMemoResult], showHeading: Bool) -> some View {
        if !memoResults.isEmpty {
            if showHeading {
                Text("Memos")
                    .font(.system(.caption, design: .monospaced, weight: .bold))
                    .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))
                    .padding(.top, KubusSpacing.xs)
            }

            ForEach(memoResults) { result in
                switch result {
                case .own(let memo):
                    NavigationLink {
                        MemoDetailView(store: store, memo: memo)
                            .toolbar(.visible, for: .navigationBar)
                    } label: {
                        ownSearchCard(memo)
                    }
                    .buttonStyle(.plain)
                case .space(let entity, let spaceTitle):
                    spaceSearchCard(entity, spaceTitle: spaceTitle)
                }
            }
        }
    }

    private func ownSearchCard(_ memo: MemoEntity) -> some View {
        VStack(alignment: .leading, spacing: KubusSpacing.xs) {
            HStack(spacing: KubusSpacing.sm) {
                Text(formatTimestamp(memo.date.toEpochMilliseconds()))
                    .font(.system(.caption, design: .monospaced))
                    .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))

                if let space = memo.space, !space.isEmpty, let title = spaceTitleByName[space] {
                    KubusStatusBadge(
                        text: title,
                        background: KubusColors.primary(for: colorScheme),
                        foreground: KubusColors.onPrimary(for: colorScheme)
                    )
                }

                if memo.archived {
                    KubusStatusBadge(
                        text: String(localized: "ARCHIVED"),
                        background: KubusColors.cardSurfaceElevated(for: colorScheme),
                        foreground: KubusColors.secondaryInk(for: colorScheme)
                    )
                }

                Spacer()
            }

            Text(markdownAttributed(store.facade.previewContent(markdown: memo.content).text))
                .font(.subheadline)
                .foregroundStyle(KubusColors.ink(for: colorScheme))
                .lineLimit(4)
                .multilineTextAlignment(.leading)
        }
        .padding(KubusSpacing.md)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(KubusColors.cardSurface(for: colorScheme))
        .clipShape(RoundedRectangle(cornerRadius: KubusRadius.lg))
    }

    private func spaceSearchCard(_ entity: SpaceMemoEntity, spaceTitle: String) -> some View {
        VStack(alignment: .leading, spacing: KubusSpacing.xs) {
            HStack(spacing: KubusSpacing.sm) {
                if let author = entity.creatorName, !author.isEmpty {
                    Text(author)
                        .font(.system(.caption, design: .monospaced, weight: .bold))
                        .foregroundStyle(KubusColors.primary(for: colorScheme))
                }
                Text(formatTimestamp(entity.date.toEpochMilliseconds()))
                    .font(.system(.caption, design: .monospaced))
                    .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))
                KubusStatusBadge(
                    text: spaceTitle,
                    background: KubusColors.cardSurfaceElevated(for: colorScheme),
                    foreground: KubusColors.secondaryInk(for: colorScheme)
                )
                Spacer()
            }

            Text(markdownAttributed(store.facade.previewContent(markdown: entity.content).text))
                .font(.subheadline)
                .foregroundStyle(KubusColors.ink(for: colorScheme))
                .lineLimit(4)
                .multilineTextAlignment(.leading)
        }
        .padding(KubusSpacing.md)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(KubusColors.cardSurface(for: colorScheme))
        .clipShape(RoundedRectangle(cornerRadius: KubusRadius.lg))
    }

    @ViewBuilder
    private func attachmentResultsSection(_ attachmentResults: [KubusAttachmentItem], showHeading: Bool) -> some View {
        if !attachmentResults.isEmpty {
            if showHeading {
                Text("Attachments")
                    .font(.system(.caption, design: .monospaced, weight: .bold))
                    .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))
                    .padding(.top, KubusSpacing.xs)
            }

            LazyVGrid(
                columns: [GridItem(.adaptive(minimum: 112), spacing: KubusSpacing.sm)],
                spacing: KubusSpacing.sm
            ) {
                ForEach(attachmentResults) { item in
                    Button {
                        selectedAttachment = item
                    } label: {
                        VStack(alignment: .leading, spacing: 6) {
                            AttachmentThumbnail(
                                item: item,
                                accessToken: store.activeAccessToken,
                                activeHost: store.activeHost,
                                height: 108
                            )
                            Text(item.filename)
                                .font(.system(.caption2, design: .monospaced))
                                .foregroundStyle(KubusColors.ink(for: colorScheme))
                                .lineLimit(1)
                        }
                        .padding(6)
                        .background(KubusColors.cardSurface(for: colorScheme))
                        .clipShape(RoundedRectangle(cornerRadius: KubusRadius.md))
                    }
                    .buttonStyle(.plain)
                }
            }
        }
    }
}
