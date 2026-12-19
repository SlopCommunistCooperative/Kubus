import Foundation
import Observation
import KubusShared

enum SpaceFeedItem: Identifiable {
    case own(MemoEntity)
    case other(SpaceMemoEntity)

    var id: String {
        switch self {
        case .own(let memo):
            return "own:\(memo.identifier)"
        case .other(let entity):
            return "space:\(entity.remoteId)"
        }
    }

    var pinned: Bool {
        switch self {
        case .own(let memo):
            return memo.pinned
        case .other(let entity):
            return entity.pinned
        }
    }

    var epochMillis: Int64 {
        switch self {
        case .own(let memo):
            return memo.date.toEpochMilliseconds()
        case .other(let entity):
            return entity.date.toEpochMilliseconds()
        }
    }
}

@MainActor
@Observable
final class KubusAppStore {
    let facade: IosAppFacade

    var accounts: [Account] = []
    var currentAccount: Account? = nil
    var memos: [MemoEntity] = []
    var archivedMemos: [MemoEntity] = []
    var spaces: [MemoSpace] = []
    var selectedSpace: MemoSpace? = nil
    var spaceMemos: [SpaceMemoEntity] = []
    var allSpaceMemos: [SpaceMemoEntity] = []
    var tags: [String] = []
    var selectedTag: String? = nil
    var resources: [ResourceEntity] = []
    var syncStatus: SyncStatus = SyncStatus(
        syncing: false,
        unsyncedCount: 0,
        errorMessage: nil
    )
    var isLoadingSpaces: Bool = false
    private(set) var isRestoringFeed = true
    var errorBanner: String? = nil

    @ObservationIgnored nonisolated(unsafe) private var handles: [KubusFlowHandle] = []
    @ObservationIgnored private var selectionRevision = 0

    init(
        facade: IosAppFacade = IosAppFacade(
            graph: IosSharedGraphFactory.shared.create(strings: DefaultAppStrings.shared)
        )
    ) {
        self.facade = facade
        startObserving()
    }

    deinit {
        handles.forEach { $0.cancel() }
    }

    var isRemoteAccount: Bool {
        currentAccount != nil && !(currentAccount is Account.Local)
    }

    var currentAccountKey: String {
        currentAccount?.accountKey() ?? ""
    }

    var activeAccessToken: String? {
        if let token = facade.activeAccessToken(), !token.isEmpty {
            return token
        }
        if let info = currentAccount?.getAccountInfo(), !info.accessToken.isEmpty {
            return info.accessToken
        }
        return nil
    }

    var activeHost: String? {
        if let host = facade.activeHost(), !host.isEmpty {
            return host
        }
        if let info = currentAccount?.getAccountInfo(), !info.host.isEmpty {
            return info.host
        }
        return nil
    }

    var libraryItems: [SpaceFeedItem] {
        let ownIDs = Set(memos.compactMap { $0.remoteId })
        let others = allSpaceMemos.filter { !ownIDs.contains($0.remoteId) }
        return memos.map(SpaceFeedItem.own) + others.map(SpaceFeedItem.other)
    }

    var activeFeedTags: [String] {
        var collected = Set<String>()
        if let space = selectedSpace {
            let ownInSpace = memos.filter { $0.space == space.name }
            let ownRemoteIds = Set(ownInSpace.compactMap { $0.remoteId })
            let othersInSpace = spaceMemos.filter { $0.space == space.name && !ownRemoteIds.contains($0.remoteId) }
            for memo in ownInSpace {
                collected.formUnion(facade.extractTags(markdown: memo.content))
            }
            for entity in othersInSpace {
                collected.formUnion(facade.extractTags(markdown: entity.content))
            }
        } else {
            let personal = memos.filter { memo in
                guard let space = memo.space else { return true }
                return space.isEmpty
            }
            for memo in personal {
                collected.formUnion(facade.extractTags(markdown: memo.content))
            }
        }
        return collected.sorted { $0.localizedStandardCompare($1) == .orderedAscending }
    }

    var effectiveSelectedTag: String? {
        guard let tag = selectedTag, !tag.isEmpty else { return nil }
        return activeFeedTags.contains(tag) ? tag : nil
    }

    var filteredPersonalMemos: [MemoEntity] {
        let personal = memos.filter { memo in
            guard let space = memo.space else { return true }
            return space.isEmpty
        }
        let tagged: [MemoEntity]
        if let tag = effectiveSelectedTag {
            tagged = personal.filter { facade.memoHasTag(markdown: $0.content, tag: tag) }
        } else {
            tagged = personal
        }
        return tagged.sorted { lhs, rhs in
            if lhs.pinned != rhs.pinned { return lhs.pinned && !rhs.pinned }
            return lhs.date.toEpochMilliseconds() > rhs.date.toEpochMilliseconds()
        }
    }

    func filteredSpaceFeedItems(for space: MemoSpace) -> [SpaceFeedItem] {
        let ownInSpace = memos.filter { $0.space == space.name }
        let ownRemoteIds = Set(ownInSpace.compactMap { $0.remoteId })
        let othersInSpace = spaceMemos.filter { $0.space == space.name && !ownRemoteIds.contains($0.remoteId) }

        let combined: [SpaceFeedItem] =
            ownInSpace.map { .own($0) } + othersInSpace.map { .other($0) }

        let tagged: [SpaceFeedItem]
        if let tag = effectiveSelectedTag {
            tagged = combined.filter { item in
                switch item {
                case .own(let memo):
                    return facade.memoHasTag(markdown: memo.content, tag: tag)
                case .other(let entity):
                    return facade.memoHasTag(markdown: entity.content, tag: tag)
                }
            }
        } else {
            tagged = combined
        }

        return tagged.sorted { lhs, rhs in
            if lhs.pinned != rhs.pinned { return lhs.pinned && !rhs.pinned }
            return lhs.epochMillis > rhs.epochMillis
        }
    }

    private func startObserving() {
        handles.append(
            facade.watchAccounts { [weak self] list in
                self?.accounts = list
            }
        )
        handles.append(
            facade.watchCurrentAccount { [weak self] account in
                guard let self else { return }
                let changed = self.currentAccount?.accountKey() != account?.accountKey()
                self.currentAccount = account
                if changed {
                    self.selectionRevision += 1
                    self.isRestoringFeed = self.isRemoteAccount
                    self.selectedSpace = nil
                    self.selectedTag = nil
                    self.spaces = []
                    self.spaceMemos = []
                    self.allSpaceMemos = []
                    let revision = self.selectionRevision
                    Task {
                        guard revision == self.selectionRevision else { return }
                        await self.restoreSavedHomeFeed()
                        if revision == self.selectionRevision { self.isRestoringFeed = false }
                        if self.currentAccountKey == account?.accountKey() {
                            await self.refreshAccountData()
                        }
                    }
                }
            }
        )
        handles.append(
            facade.watchMemos { [weak self] list in
                self?.memos = list
            }
        )
        handles.append(
            facade.watchSyncStatus { [weak self] status in
                self?.syncStatus = status
            }
        )
    }

    func refreshAccountData() async {
        tags = (try? await facade.listTags()) ?? []
        if isRemoteAccount {
            await loadSpaces()
            if let space = selectedSpace {
                await loadSpaceMemos(space)
            } else {
                await refreshAllCachedSpaceMemos()
            }
        } else {
            allSpaceMemos = []
        }
        await loadResources()
    }

    func sync(force: Bool = true) async {
        do {
            let res = try await facade.sync(force: force)
            if !res.success, let msg = res.errorMessage {
                errorBanner = msg
            } else {
                errorBanner = nil
            }
            await refreshAccountData()
        } catch {
            errorBanner = error.localizedDescription
        }
    }

    func restoreSavedHomeFeed() async {
        guard isRemoteAccount, !currentAccountKey.isEmpty else { return }
        let revision = selectionRevision
        let cached = (try? await facade.cachedSpaces(accountKey: currentAccountKey)) ?? []
        guard revision == selectionRevision else { return }
        if !cached.isEmpty && spaces.isEmpty {
            spaces = cached
        }
        let restored = try? await facade.resolveSavedHomeFeedSpace(
            accountKey: currentAccountKey,
            availableSpaces: spaces,
            spacesConfirmedFromServer: false
        )
        guard revision == selectionRevision else { return }
        selectedSpace = restored
        if let restored {
            await refreshAllCachedSpaceMemos()
            guard revision == selectionRevision else { return }
            spaceMemos = allSpaceMemos.filter { $0.space == restored.name }
        }
    }

    func loadSpaces() async {
        let revision = selectionRevision
        let key = currentAccountKey
        isLoadingSpaces = true
        defer { isLoadingSpaces = false }
        if let res = try? await facade.listSpaces(), res.errorMessage == nil, key == currentAccountKey {
            spaces = res.spaces
            if !key.isEmpty && revision == selectionRevision {
                let confirmed = try? await facade.resolveSavedHomeFeedSpace(
                    accountKey: currentAccountKey,
                    availableSpaces: res.spaces,
                    spacesConfirmedFromServer: true
                )
                guard revision == selectionRevision else { return }
                if selectedSpace?.name != confirmed?.name || selectedSpace?.title != confirmed?.title {
                    selectedSpace = confirmed
                    spaceMemos = allSpaceMemos.filter { $0.space == confirmed?.name }
                }
            }
        }
    }

    func selectSpace(_ space: MemoSpace?) {
        selectionRevision += 1
        isRestoringFeed = false
        selectedSpace = space
        selectedTag = nil
        spaceMemos = allSpaceMemos.filter { $0.space == space?.name }
        let key = currentAccountKey
        guard isRemoteAccount, !key.isEmpty else { return }
        Task {
            try? await facade.saveHomeFeedSpace(accountKey: key, space: space)
            if let space, currentAccountKey == key, selectedSpace?.name == space.name {
                await loadSpaceMemos(space)
            }
        }
    }

    func loadSpaceMemos(_ space: MemoSpace) async {
        let key = currentAccountKey
        if let items = try? await facade.listSpaceMemos(space: space),
           key == currentAccountKey, selectedSpace?.name == space.name {
            spaceMemos = items
        }
        await refreshAllCachedSpaceMemos()
    }

    func refreshAllCachedSpaceMemos() async {
        guard isRemoteAccount, !spaces.isEmpty else {
            allSpaceMemos = []
            return
        }
        let key = currentAccountKey
        if let items = try? await facade.listAllCachedSpaceMemos(spaces: spaces), key == currentAccountKey {
            allSpaceMemos = items
        }
    }

    func loadArchivedMemos() async {
        if let items = try? await facade.listArchivedMemos() {
            archivedMemos = items
        }
    }

    func loadResources() async {
        if let res = try? await facade.listResources() {
            resources = res.resources
        }
    }

    func togglePin(_ memo: MemoEntity) async {
        _ = try? await facade.updateMemo(
            identifier: memo.identifier,
            content: nil,
            visibility: nil,
            pinned: KotlinBoolean(bool: !memo.pinned),
            spaceName: nil,
            locationChanged: false,
            location: nil
        )
    }

    func archiveMemo(_ memo: MemoEntity) async {
        _ = try? await facade.archiveMemo(identifier: memo.identifier)
    }

    func deleteMemo(_ memo: MemoEntity) async {
        _ = try? await facade.deleteMemo(identifier: memo.identifier)
    }
}
