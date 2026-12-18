import SwiftUI
import KubusShared

enum KubusTab: Hashable {
    case memos
    case gallery
    case me
}

struct MainShellView: View {
    let store: KubusAppStore
    @State private var selectedTab: KubusTab = .memos
    @State private var memosPath = NavigationPath()
    @State private var showingComposer: Bool = false

    var body: some View {
        TabView(selection: $selectedTab) {
            Tab("Memos", systemImage: "note.text", value: .memos) {
                MemosFeedView(store: store, path: $memosPath)
            }

            Tab("Gallery", systemImage: "photo.on.rectangle.angled", value: .gallery) {
                GalleryView(store: store)
            }

            Tab("Me", systemImage: "person.crop.circle", value: .me) {
                MeView(store: store)
            }
        }
        .tabBarMinimizeBehavior(.onScrollDown)
        .tabViewBottomAccessory(isEnabled: selectedTab == .memos && memosPath.isEmpty) {
            ComposeBottomAccessory(
                destinationTitle: store.selectedSpace?.title ?? String(localized: "Personal"),
                action: { showingComposer = true }
            )
        }
        .sheet(isPresented: $showingComposer) {
            MemoEditorSheet(store: store, editingMemo: nil)
        }
        .task {
            await store.restoreSavedHomeFeed()
            await store.refreshAccountData()
        }
    }
}

/// Native iOS 26/27 Liquid Glass TabView bottom accessory.
/// Delegates all collapse/expand/manual-avoidance physics to the system Liquid Glass
/// container without competing custom scroll-offset animations, while preserving
/// Kubus's compact Neon Lime (#B8FD4B) Compose accent inside the translucent glass bar.
private struct ComposeBottomAccessory: View {
    @Environment(\.tabViewBottomAccessoryPlacement) private var placement
    @Environment(\.colorScheme) private var colorScheme
    let destinationTitle: String
    let action: () -> Void

    var body: some View {
        switch placement {
        case .inline:
            Button(action: action) {
                HStack(spacing: 6) {
                    Image(systemName: "square.and.pencil")
                        .font(.system(.subheadline, weight: .bold))
                        .foregroundStyle(colorScheme == .dark ? KubusColors.neonLime : KubusColors.electricCobalt)
                    Text("New Memo")
                        .font(.system(.subheadline, design: .monospaced, weight: .bold))
                        .foregroundStyle(KubusColors.ink(for: colorScheme))
                        .lineLimit(1)
                }
                .padding(.horizontal, 12)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
            .buttonStyle(.plain)
            .accessibilityLabel(String(localized: "New Memo"))

        default:
            HStack(spacing: KubusSpacing.sm) {
                Label(destinationTitle, systemImage: "tray")
                    .font(.system(.caption, design: .monospaced, weight: .semibold))
                    .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))
                    .lineLimit(1)

                Spacer(minLength: KubusSpacing.sm)

                Button(action: action) {
                    Label("New Memo", systemImage: "square.and.pencil")
                        .font(.system(.caption, design: .monospaced, weight: .bold))
                        .foregroundStyle(KubusColors.onNeonLime)
                        .padding(.horizontal, 14)
                        .padding(.vertical, 7)
                        .background(KubusColors.neonLime, in: Capsule())
                }
                .buttonStyle(.plain)
            }
            .padding(.horizontal, 14)
            .accessibilityElement(children: .combine)
        }
    }
}
