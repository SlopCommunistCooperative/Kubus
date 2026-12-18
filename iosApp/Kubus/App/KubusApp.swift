import SwiftUI
import KubusShared

@main
struct KubusApp: App {
    @State private var store = KubusAppStore()

    var body: some Scene {
        WindowGroup {
            Group {
                if store.accounts.isEmpty {
                    LoginView(store: store, isModal: false)
                } else {
                    MainShellView(store: store)
                }
            }
            .tint(KubusColors.adaptivePrimary)
        }
    }
}
