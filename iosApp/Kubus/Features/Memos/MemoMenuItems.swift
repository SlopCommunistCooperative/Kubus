import SwiftUI
import KubusShared

struct MemoMenuState {
    var editing: SpaceFeedItem?
    var pendingDeletion: SpaceFeedItem?
    var export: MemoExport?
}

struct MemoMenuItems: View {
    let store: KubusAppStore
    let item: SpaceFeedItem
    @Binding var state: MemoMenuState
    var showsEdit = true
    var onRemoval: () -> Void = {}

    var body: some View {
        let permissions = store.capabilities(for: item)
        if showsEdit && permissions?.canEdit == true {
            Button(item.hasConflict ? "Resolve Conflict" : "Edit", systemImage: "pencil") {
                state.editing = item
            }
        }
        if permissions?.canPin == true {
            Button(item.pinned ? "Unpin" : "Pin", systemImage: item.pinned ? "pin.slash" : "pin") {
                Task { _ = await store.perform(item.pinned ? .unpin : .pin, on: item) }
            }
        }
        if permissions?.canArchive == true {
            Button("Archive", systemImage: "archivebox") {
                Task { if await store.perform(.archive, on: item) { onRemoval() } }
            }
        }
        MemoExportButtons(entries: [item], export: $state.export)
        if permissions?.canDelete == true {
            Divider()
            Button("Delete", systemImage: "trash", role: .destructive) {
                state.pendingDeletion = item
            }
        }
    }
}

extension View {
    func memoPresentations(store: KubusAppStore, state: Binding<MemoMenuState>, onRemoval: @escaping () -> Void = {}) -> some View {
        self
            .sheet(item: state.export) { MemoShareSheet(text: $0.text) }
            .sheet(item: state.editing) { MemoEditorSheet(store: store, editingMemo: $0) }
            .alert("Delete Memo?", isPresented: Binding(
                get: { state.wrappedValue.pendingDeletion != nil },
                set: { if !$0 { state.wrappedValue.pendingDeletion = nil } }
            ), presenting: state.wrappedValue.pendingDeletion) { item in
                Button("Delete", role: .destructive) {
                    Task { if await store.perform(.deleteMemo, on: item) { onRemoval() } }
                }
                Button("Cancel", role: .cancel) {}
            }
    }
}

struct MemoPinnedBadge: View {
    @Environment(\.colorScheme) private var scheme

    var body: some View {
        KubusStatusBadge(text: String(localized: "PINNED"),
            background: KubusColors.primary(for: scheme), foreground: KubusColors.onPrimary(for: scheme))
            .fixedSize()
    }
}

struct MemoExportButtons: View {
    let entries: [SpaceFeedItem]
    @Binding var export: MemoExport?

    var body: some View {
        Button("Export Text", systemImage: "square.and.arrow.up") {
            export = MemoExport(entries)
        }
        Button("Print", systemImage: "printer") {
            let printer = UIPrintInteractionController.shared
            printer.printFormatter = UISimpleTextPrintFormatter(text: MemoExport(entries).text)
            printer.present(animated: true, completionHandler: nil)
        }
    }
}

struct MemoExport: Identifiable {
    let id = UUID()
    let text: String

    init(_ entries: [SpaceFeedItem]) {
        text = entries.map(\.exportText).joined(separator: "\n\n---\n\n")
    }
}

private struct MemoShareSheet: UIViewControllerRepresentable {
    let text: String

    func makeUIViewController(context: Context) -> UIActivityViewController {
        UIActivityViewController(activityItems: [text], applicationActivities: nil)
    }

    func updateUIViewController(_ controller: UIActivityViewController, context: Context) {}
}
