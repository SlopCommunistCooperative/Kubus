import SwiftUI
import UIKit
import KubusShared

enum KubusTab: Hashable {
    case memos
    case gallery
    case me
    case compose
}

struct MainShellView: View {
    @Environment(\.colorScheme) private var colorScheme
    let store: KubusAppStore
    @State private var selectedTab: KubusTab = .memos
    @State private var previousTab: KubusTab = .memos
    @State private var memosPath = NavigationPath()
    @State private var showingComposer: Bool = false

    /// Dynamic UIImageAsset so iOS live-updates the detached Liquid Glass Compose glyph
    /// when toggling Light ↔ Dark mode without stale UITabBarItem caching:
    /// - Dark Mode: Kubus Neon Lime (#B8FD4B, >13:1 on dark glass)
    /// - Light Mode: Deep Kubus Chartreuse (#4A7800, same 84° hue, >5.2:1 WCAG AA on light glass)
    private static let composeIconAsset: UIImageAsset = {
        let asset = UIImageAsset()
        let lightIcon = makeComposeSymbol(
            color: UIColor(red: 0x4A / 255.0, green: 0x78 / 255.0, blue: 0x00 / 255.0, alpha: 1.0)
        )
        let darkIcon = makeComposeSymbol(
            color: UIColor(red: 0xB8 / 255.0, green: 0xFD / 255.0, blue: 0x4B / 255.0, alpha: 1.0)
        )
        asset.register(lightIcon, with: UITraitCollection(userInterfaceStyle: .light))
        asset.register(darkIcon, with: UITraitCollection(userInterfaceStyle: .dark))
        return asset
    }()

    private static func makeComposeSymbol(color: UIColor) -> UIImage {
        let config = UIImage.SymbolConfiguration(pointSize: 20, weight: .semibold)
        return (UIImage(systemName: "square.and.pencil", withConfiguration: config) ?? UIImage())
            .withTintColor(color, renderingMode: .alwaysOriginal)
    }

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

            // Native iOS 26/27 detached circular Liquid Glass button with Kubus Chartreuse/Lime glyph.
            Tab(value: .compose, role: .search) {
                Color.clear
            } label: {
                Label {
                    Text("New Memo")
                } icon: {
                    Image(
                        uiImage: Self.composeIconAsset
                            .image(with: UITraitCollection(userInterfaceStyle: colorScheme == .dark ? .dark : .light))
                            .withRenderingMode(.alwaysOriginal)
                    )
                }
            }
        }
        .tabBarMinimizeBehavior(.onScrollDown)
        .onChange(of: selectedTab) { _, newValue in
            if newValue == .compose {
                showingComposer = true
                selectedTab = previousTab
            } else {
                previousTab = newValue
            }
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
