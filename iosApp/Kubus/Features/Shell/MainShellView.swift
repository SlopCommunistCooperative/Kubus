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
    let store: KubusAppStore
    @State private var selectedTab: KubusTab = .memos
    @State private var previousTab: KubusTab = .memos
    @State private var memosPath = NavigationPath()
    @State private var showingComposer: Bool = false

    private static let composeTabIcon: UIImage = {
        let size = CGSize(width: 34, height: 34)
        let renderer = UIGraphicsImageRenderer(size: size)
        let image = renderer.image { _ in
            UIColor(red: 0xB8 / 255.0, green: 0xFD / 255.0, blue: 0x4B / 255.0, alpha: 1.0).setFill()
            UIBezierPath(ovalIn: CGRect(origin: .zero, size: size)).fill()

            let config = UIImage.SymbolConfiguration(pointSize: 15, weight: .bold)
            if let symbol = UIImage(systemName: "square.and.pencil", withConfiguration: config)?
                .withTintColor(
                    UIColor(red: 0x14 / 255.0, green: 0x14 / 255.0, blue: 0x14 / 255.0, alpha: 1.0),
                    renderingMode: .alwaysOriginal
                ) {
                let symbolSize = symbol.size
                let origin = CGPoint(
                    x: (size.width - symbolSize.width) / 2,
                    y: (size.height - symbolSize.height) / 2 - 0.5
                )
                symbol.draw(at: origin)
            }
        }
        return image.withRenderingMode(.alwaysOriginal)
    }()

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

            // Native iOS 26/27 detached circular Liquid Glass action button accented with
            // Kubus Neon Lime (#B8FD4B) + #141414 ink rendered with .alwaysOriginal.
            Tab(value: .compose, role: .search) {
                Color.clear
            } label: {
                Label {
                    Text("New Memo")
                } icon: {
                    Image(uiImage: Self.composeTabIcon)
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
