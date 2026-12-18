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
    var tags: [String] = []
    var selectedTag: String? = nil
    var resources: [ResourceEntity] = []
    var syncStatus: SyncStatus = SyncStatus(
        syncing: false,
        unsyncedCount: 0,
        errorMessage: nil
    )
    var isLoadingSpaces: Bool = false
    var errorBanner: String? = nil

    @ObservationIgnored nonisolated(unsafe) private var handles: [KubusFlowHandle] = []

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

    var filteredPersonalMemos: [MemoEntity] {
        let personal = memos.filter { memo in
            guard let space = memo.space else { return true }
            return space.isEmpty
        }
        let tagged: [MemoEntity]
        if let tag = selectedTag, !tag.isEmpty {
            tagged = personal.filter { $0.content.localizedCaseInsensitiveContains("#\(tag)") }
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
        let othersInSpace = spaceMemos.filter { !ownRemoteIds.contains($0.remoteId) }

        let combined: [SpaceFeedItem] =
            ownInSpace.map { .own($0) } + othersInSpace.map { .other($0) }

        let tagged: [SpaceFeedItem]
        if let tag = selectedTag, !tag.isEmpty {
            tagged = combined.filter { item in
                switch item {
                case .own(let memo):
                    return memo.content.localizedCaseInsensitiveContains("#\(tag)")
                case .other(let entity):
                    return entity.content.localizedCaseInsensitiveContains("#\(tag)")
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
                    self.selectedSpace = nil
                    self.selectedTag = nil
                    self.spaces = []
                    self.spaceMemos = []
                    Task {
                        await self.restoreSavedHomeFeed()
                        await self.refreshAccountData()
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
            }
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
            if let space = selectedSpace {
                await loadSpaceMemos(space)
            }
        } catch {
            errorBanner = error.localizedDescription
        }
    }

    func restoreSavedHomeFeed() async {
        guard isRemoteAccount, !currentAccountKey.isEmpty else { return }
        let cached = (try? await facade.cachedSpaces(accountKey: currentAccountKey)) ?? []
        if !cached.isEmpty && spaces.isEmpty {
            spaces = cached
        }
        let restored = try? await facade.resolveSavedHomeFeedSpace(
            accountKey: currentAccountKey,
            availableSpaces: spaces,
            spacesConfirmedFromServer: false
        )
        selectedSpace = restored
        if let restored {
            await loadSpaceMemos(restored)
        }
    }

    func loadSpaces() async {
        isLoadingSpaces = true
        defer { isLoadingSpaces = false }
        if let res = try? await facade.listSpaces(), res.errorMessage == nil {
            spaces = res.spaces
            if !currentAccountKey.isEmpty {
                let confirmed = try? await facade.resolveSavedHomeFeedSpace(
                    accountKey: currentAccountKey,
                    availableSpaces: res.spaces,
                    spacesConfirmedFromServer: true
                )
                if selectedSpace?.name != confirmed?.name || selectedSpace?.title != confirmed?.title {
                    selectedSpace = confirmed
                }
                if let confirmed {
                    await loadSpaceMemos(confirmed)
                } else {
                    spaceMemos = []
                }
            }
        }
    }

    func selectSpace(_ space: MemoSpace?) async {
        selectedSpace = space
        if isRemoteAccount && !currentAccountKey.isEmpty {
            try? await facade.saveHomeFeedSpace(accountKey: currentAccountKey, space: space)
        }
        if let space {
            await loadSpaceMemos(space)
        } else {
            spaceMemos = []
        }
    }

    func loadSpaceMemos(_ space: MemoSpace) async {
        if let items = try? await facade.listSpaceMemos(space: space) {
            spaceMemos = items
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
