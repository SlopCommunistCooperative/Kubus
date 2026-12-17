import SwiftUI
import KubusShared

struct SearchView: View {
    @Environment(\.colorScheme) private var colorScheme
    @Environment(\.dismiss) private var dismiss

    let store: KubusAppStore

    @State private var query: String = ""
    @State private var includeArchived: Bool = false

    private var results: [MemoEntity] {
        store.facade.searchMemos(
            active: store.memos,
            archived: store.archivedMemos,
            query: query,
            includeArchived: includeArchived
        )
    }

    var body: some View {
        NavigationStack {
            List {
                Toggle("Include Archived Memos", isOn: $includeArchived)
                    .tint(KubusColors.primary(for: colorScheme))

                if results.isEmpty {
                    ContentUnavailableView.search(text: query)
                } else {
                    ForEach(results, id: \.identifier) { memo in
                        NavigationLink {
                            MemoDetailView(store: store, memo: memo)
                        } label: {
                            VStack(alignment: .leading, spacing: KubusSpacing.xs) {
                                HStack {
                                    Text(formatTimestamp(memo.date.toEpochMilliseconds()))
                                        .font(.system(.caption, design: .monospaced))
                                        .foregroundStyle(.secondary)
                                    if memo.archived {
                                        KubusStatusBadge(
                                            text: "ARCHIVED",
                                            background: KubusColors.cardSurfaceElevated(for: colorScheme),
                                            foreground: KubusColors.secondaryInk(for: colorScheme)
                                        )
                                    }
                                }
                                Text(store.facade.previewContent(markdown: memo.content).text)
                                    .font(.subheadline)
                                    .lineLimit(4)
                            }
                            .padding(.vertical, KubusSpacing.xs)
                        }
                    }
                }
            }
            .navigationTitle("Search")
            .navigationBarTitleDisplayMode(.inline)
            .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .always))
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Done") { dismiss() }
                }
            }
            .task {
                await store.loadArchivedMemos()
            }
        }
    }
}
