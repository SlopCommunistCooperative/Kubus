import SwiftUI
import KubusShared

enum KubusTab: Hashable {
    case memos
    case gallery
    case me
    case compose
}

struct MainShellView: View {
    let store: KubusAppStore
    @State private var selectedTab: KubusTab = .memos
    @State private var previousTab: KubusTab = .memos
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

            // Native iOS 26/27 detached circular Liquid Glass action button on the trailing edge.
            // Keeps TabBar width identical across all tabs, collapses/expands with 100% native
            // Liquid Glass physics, and never collides when the user manually expands the TabBar.
            Tab("New Memo", systemImage: "square.and.pencil", value: .compose, role: .search) {
                Color.clear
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
