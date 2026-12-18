import SwiftUI
import KubusShared

struct MeView: View {
    @Environment(\.colorScheme) private var colorScheme
    let store: KubusAppStore

    @State private var showingAddAccount: Bool = false

    var body: some View {
        NavigationStack {
            Form {
                if let current = store.currentAccount {
                    Section("Active Account") {
                        HStack {
                            VStack(alignment: .leading, spacing: 4) {
                                Text(accountTitle(current))
                                    .font(.headline)
                                Text(accountSubtitle(current))
                                    .font(.system(.caption, design: .monospaced))
                                    .foregroundStyle(.secondary)
                            }
                            Spacer()
                            KubusStatusBadge(
                                text: current is Account.Local ? "LOCAL" : "REMOTE",
                                background: current is Account.Local
                                    ? KubusColors.cardSurfaceElevated(for: colorScheme)
                                    : KubusColors.primary(for: colorScheme),
                                foreground: current is Account.Local
                                    ? KubusColors.secondaryInk(for: colorScheme)
                                    : KubusColors.onPrimary(for: colorScheme)
                            )
                        }

                        if store.isRemoteAccount {
                            Button {
                                Task { await store.sync(force: true) }
                            } label: {
                                HStack {
                                    Label("Sync Now", systemImage: "arrow.clockwise")
                                    Spacer()
                                    if store.syncStatus.syncing {
                                        ProgressView().controlSize(.small)
                                    } else if store.syncStatus.unsyncedCount > 0 {
                                        Text("\(store.syncStatus.unsyncedCount) pending")
                                            .font(.caption)
                                            .foregroundStyle(.secondary)
                                    }
                                }
                            }
                        }
                    }
                }

                Section("Accounts") {
                    ForEach(store.accounts, id: \.self) { account in
                        let isCurrent = account.accountKey() == store.currentAccountKey
                        Button {
                            Task { try? await store.facade.switchAccount(accountKey: account.accountKey()) }
                        } label: {
                            HStack {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(accountTitle(account))
                                        .foregroundStyle(KubusColors.ink(for: colorScheme))
                                    Text(accountSubtitle(account))
                                        .font(.system(.caption2, design: .monospaced))
                                        .foregroundStyle(.secondary)
                                }
                                Spacer()
                                if isCurrent {
                                    Image(systemName: "checkmark")
                                        .foregroundStyle(KubusColors.primary(for: colorScheme))
                                }
                            }
                        }
                        .swipeActions(edge: .trailing) {
                            if store.accounts.count > 1 {
                                Button(role: .destructive) {
                                    Task { try? await store.facade.removeAccount(accountKey: account.accountKey()) }
                                } label: {
                                    Label("Remove", systemImage: "trash")
                                }
                            }
                        }
                    }

                    Button {
                        showingAddAccount = true
                    } label: {
                        Label("Add Account", systemImage: "plus.circle")
                    }
                }

                Section("About Kubus") {
                    LabeledContent(
                        "Version",
                        value: Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "2.5.0"
                    )
                    LabeledContent("Core", value: "KubusShared (KMP)")
                    LabeledContent("Design", value: "Kubus Color × Liquid Glass")
                }
            }
            .navigationTitle("Me")
            .sheet(isPresented: $showingAddAccount) {
                LoginView(store: store, isModal: true)
            }
        }
    }

    private func accountTitle(_ account: Account) -> String {
        switch account {
        case let v0 as Account.MemosV0:
            return v0.info.name.isEmpty ? v0.info.host : v0.info.name
        case let v1 as Account.MemosV1:
            return v1.info.name.isEmpty ? v1.info.host : v1.info.name
        default:
            return String(localized: "Local Account")
        }
    }

    private func accountSubtitle(_ account: Account) -> String {
        switch account {
        case let v0 as Account.MemosV0:
            return v0.info.host
        case let v1 as Account.MemosV1:
            return v1.info.host
        default:
            return String(localized: "On-device only")
        }
    }
}
