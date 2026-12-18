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
    @State private var showingComposer: Bool = false

    var body: some View {
        TabView(selection: $selectedTab) {
            Tab("Memos", systemImage: "note.text", value: .memos) {
                MemosFeedView(store: store)
            }

            Tab("Gallery", systemImage: "photo.on.rectangle.angled", value: .gallery) {
                GalleryView(store: store)
            }

            Tab("Me", systemImage: "person.crop.circle", value: .me) {
                MeView(store: store)
            }
        }
        .tabBarMinimizeBehavior(.onScrollDown)
        .tabViewBottomAccessory(isEnabled: selectedTab == .memos) {
            ComposeBottomAccessory(
                destinationTitle: store.selectedSpace?.title,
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

/// Native iOS 26/27 TabView bottom accessory for Kubus's Neon Lime Compose action.
/// - `.expanded`: floats cleanly above the TabBar with destination cue.
/// - `.inline`: glides down into the vacated bottom-bar slot beside the collapsed tab pill
///   when scrolling down, keeping Calm-Sharp motion hierarchy (Hero chrome morph, Support label settle).
private struct ComposeBottomAccessory: View {
    @Environment(\.tabViewBottomAccessoryPlacement) private var placement
    let destinationTitle: String?
    let action: () -> Void

    private var isInline: Bool {
        placement == .inline
    }

    var body: some View {
        Button(action: action) {
            HStack(spacing: KubusSpacing.sm) {
                Image(systemName: "square.and.pencil")
                    .font(.system(.subheadline, weight: .bold))
                Text("New Memo")
                    .font(.system(.subheadline, design: .monospaced, weight: .bold))
                    .lineLimit(1)

                if !isInline, let destination = destinationTitle, !destination.isEmpty {
                    Spacer(minLength: KubusSpacing.sm)
                    Text(destination.uppercased())
                        .font(.system(.caption2, design: .monospaced, weight: .bold))
                        .tracking(0.5)
                        .foregroundStyle(KubusColors.onNeonLime.opacity(0.72))
                        .lineLimit(1)
                        .transition(.opacity.combined(with: .scale(scale: 0.94, anchor: .trailing)))
                }
            }
            .foregroundStyle(KubusColors.onNeonLime)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .padding(.horizontal, isInline ? 14 : 18)
            .background(KubusColors.neonLime, in: Capsule())
        }
        .buttonStyle(.plain)
        .animation(KubusMotion.supportControl, value: isInline)
        .accessibilityLabel(destinationTitle.map { "New Memo in \($0)" } ?? "New Memo")
    }
}
