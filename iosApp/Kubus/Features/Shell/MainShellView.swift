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
                MemosFeedView(store: store, onCompose: { showingComposer = true })
            }

            Tab("Gallery", systemImage: "photo.on.rectangle.angled", value: .gallery) {
                GalleryView(store: store)
            }

            Tab("Me", systemImage: "person.crop.circle", value: .me) {
                MeView(store: store)
            }
        }
        .tabBarMinimizeBehavior(.onScrollDown)
        .sheet(isPresented: $showingComposer) {
            MemoEditorSheet(store: store, editingMemo: nil)
        }
        .task {
            await store.restoreSavedHomeFeed()
            await store.refreshAccountData()
        }
    }
}
