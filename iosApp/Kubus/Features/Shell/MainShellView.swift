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

    private static let composeIconDark: UIImage = makeComposeSymbol(
        color: UIColor(red: 0xB8 / 255.0, green: 0xFD / 255.0, blue: 0x4B / 255.0, alpha: 1.0)
    )

    private static let composeIconLight: UIImage = makeComposeSymbol(
        color: UIColor(red: 0x00 / 255.0, green: 0x47 / 255.0, blue: 0xFF / 255.0, alpha: 1.0)
    )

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

            // Native iOS 26/27 detached circular Liquid Glass button with pure Kubus accent glyph
            // (Neon Lime #B8FD4B in Dark Mode, Electric Cobalt #0047FF in Light Mode) — no inner circle.
            Tab(value: .compose, role: .search) {
                Color.clear
            } label: {
                Label {
                    Text("New Memo")
                } icon: {
                    Image(uiImage: colorScheme == .dark ? Self.composeIconDark : Self.composeIconLight)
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
