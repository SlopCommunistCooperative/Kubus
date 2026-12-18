import Foundation
import Observation
import KubusShared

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

    var filteredPersonalMemos: [MemoEntity] {
        guard let tag = selectedTag, !tag.isEmpty else { return memos }
        return memos.filter { $0.content.localizedCaseInsensitiveContains("#\(tag)") }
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
                    Task { await self.refreshAccountData() }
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

    func loadSpaces() async {
        isLoadingSpaces = true
        defer { isLoadingSpaces = false }
        if let res = try? await facade.listSpaces() {
            spaces = res.spaces
        }
    }

    func selectSpace(_ space: MemoSpace?) async {
        selectedSpace = space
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
