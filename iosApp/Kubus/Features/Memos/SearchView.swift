import SwiftUI
import KubusShared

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

        let combined = ownHits.map { SearchMemoResult.own($0) }
            + spaceHits.map { entity in
                SearchMemoResult.space(entity, spaceTitle: spaceTitleByName[entity.spaceName] ?? String(localized: "Space"))
            }
        return combined.sorted { $0.epochMillis > $1.epochMillis }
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
        let allItems = Array(byId.values)
        guard !trimmedQuery.isEmpty else {
            return allItems.sorted { $0.filename.localizedStandardCompare($1.filename) == .orderedAscending }
        }
        return allItems.filter { item in
            item.filename.localizedCaseInsensitiveContains(trimmedQuery)
                || (item.mimeType?.localizedCaseInsensitiveContains(trimmedQuery) ?? false)
        }.sorted { $0.filename.localizedStandardCompare($1.filename) == .orderedAscending }
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                LazyVStack(alignment: .leading, spacing: KubusSpacing.md) {
                    controlsBar

                    if scope != .attachments {
                        memoResultsSection
                    }

                    if scope != .memos {
                        attachmentResultsSection
                    }

                    if isEmptyState {
                        ContentUnavailableView(
                            "No Results",
                            systemImage: "magnifyingglass",
                            description: Text("Try a different keyword or include archived notes.")
                        )
                        .padding(.top, 48)
                    }
                }
                .padding(.horizontal, KubusSpacing.lg)
                .padding(.top, KubusSpacing.sm)
                .padding(.bottom, KubusSpacing.xl)
            }
            .background(KubusColors.canvas(for: colorScheme))
            .navigationTitle("Search")
            .searchable(text: $query, prompt: Text("Search notes and attachments"))
            .fullScreenCover(item: $selectedAttachment) { item in
                AttachmentLightboxView(
                    item: item,
                    accessToken: store.activeAccessToken,
                    activeHost: store.activeHost
                )
            }
            .task {
                await store.loadArchivedMemos()
                await store.loadResources()
                await store.refreshAllCachedSpaceMemos()
            }
        }
    }

    private var isEmptyState: Bool {
        switch scope {
        case .all:
            return memoResults.isEmpty && attachmentResults.isEmpty
        case .memos:
            return memoResults.isEmpty
        case .attachments:
            return attachmentResults.isEmpty
        }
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
    private var memoResultsSection: some View {
        if !memoResults.isEmpty {
            if scope == .all {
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
    private var attachmentResultsSection: some View {
        if !attachmentResults.isEmpty {
            if scope == .all {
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
