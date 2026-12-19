import SwiftUI
import KubusShared

enum KubusTab: Hashable {
    case memos
    case gallery
    case me
    case search
}

struct MainShellView: View {
    let store: KubusAppStore
    @State private var selectedTab: KubusTab = .memos
    @State private var memosPath = NavigationPath()
    @State private var showingComposer: Bool = false
    @State private var memosReselectNonce: Int = 0
    @State private var lastDetailPopDate: Date = .distantPast

    private var tabSelection: Binding<KubusTab> {
        Binding(
            get: { selectedTab },
            set: { newValue in
                if newValue == selectedTab && newValue == .memos {
                    if !memosPath.isEmpty {
                        memosPath = NavigationPath()
                        lastDetailPopDate = Date()
                    } else if Date().timeIntervalSince(lastDetailPopDate) >= 0.4 {
                        memosReselectNonce &+= 1
                    }
                }
                selectedTab = newValue
            }
        )
    }

    var body: some View {
        TabView(selection: tabSelection) {
            Tab("Memos", systemImage: "note.text", value: .memos) {
                MemosFeedView(
                    store: store,
                    path: $memosPath,
                    reselectNonce: memosReselectNonce,
                    onCompose: { showingComposer = true }
                )
            }

            Tab("Gallery", systemImage: "photo.on.rectangle.angled", value: .gallery) {
                GalleryView(store: store)
            }

            Tab("Me", systemImage: "person.crop.circle", value: .me) {
                MeView(store: store)
            }

            Tab(value: .search, role: .search) {
                SearchView(store: store)
            }
        }
        .tabBarMinimizeBehavior(.onScrollDown)
        .onChange(of: memosPath.count) { oldValue, newValue in
            if oldValue > 0 && newValue == 0 {
                lastDetailPopDate = Date()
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
