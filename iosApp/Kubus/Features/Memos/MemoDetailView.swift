import SwiftUI
import KubusShared

struct SpaceMemoDetailView: View {
    let store: KubusAppStore
    let original: SpaceMemoEntity
    @State private var editing: SpaceMemoEntity?
    @State private var attachment: KubusAttachmentItem?

    var body: some View {
        Group {
            if let memo = store.allSpaceMemos.first(where: {
                $0.accountKey == original.accountKey && $0.remoteId == original.remoteId
            }) {
                ScrollView {
                    VStack(alignment: .leading, spacing: KubusSpacing.md) {
                        Text(memo.creatorName ?? String(localized: "Member")).font(.headline)
                        Text(formatTimestamp(memo.date.toEpochMilliseconds()))
                            .font(.caption).foregroundStyle(.secondary)
                        MemoMarkdown(content: memo.content, host: store.activeHost)
                        MemoAttachmentsView(items: memo.parsedResources.map(KubusAttachmentItem.init),
                            accessToken: store.activeAccessToken, activeHost: store.activeHost,
                            onSelect: { attachment = $0 })
                    }
                    .padding(KubusSpacing.lg)
                }
                .toolbar {
                    if store.canEdit(memo) {
                        ToolbarItem(placement: .topBarTrailing) {
                            Button(memo.hasConflict ? "Resolve Conflict" : "Edit", systemImage: "pencil") {
                                editing = memo
                            }
                        }
                    }
                }
            } else {
                ContentUnavailableView("Memo Unavailable", systemImage: "note.text")
            }
        }
        .navigationTitle("Memo")
        .navigationBarTitleDisplayMode(.inline)
        .sheet(item: $editing) { MemoEditorSheet(store: store, editingMemo: .other($0)) }
        .fullScreenCover(item: $attachment) {
            AttachmentLightboxView(item: $0, accessToken: store.activeAccessToken, activeHost: store.activeHost)
        }
    }
}

struct MemoDetailView: View {
    @Environment(\.colorScheme) private var colorScheme
    @Environment(\.dismiss) private var dismiss

    let store: KubusAppStore
    let memo: MemoEntity

    @State private var comments: [Memo] = []
    @State private var isLoadingComments: Bool = false
    @State private var showingEditor: Bool = false
    @State private var showingCommentSheet: Bool = false
    @State private var selectedAttachment: KubusAttachmentItem? = nil

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: KubusSpacing.lg) {
                VStack(alignment: .leading, spacing: KubusSpacing.md) {
                    HStack(spacing: KubusSpacing.sm) {
                        Text(formatTimestamp(memo.date.toEpochMilliseconds()))
                            .font(.system(.caption, design: .monospaced))
                            .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))

                        if memo.pinned {
                            KubusStatusBadge(
                                text: String(localized: "PINNED"),
                                background: KubusColors.primary(for: colorScheme),
                                foreground: KubusColors.onPrimary(for: colorScheme)
                            )
                        }

                        Spacer()

                        KubusStatusBadge(
                            text: memo.visibility.name,
                            background: KubusColors.cardSurfaceElevated(for: colorScheme),
                            foreground: KubusColors.secondaryInk(for: colorScheme)
                        )
                    }

                    if !memo.content.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                        MemoMarkdown(content: memo.content, host: store.activeHost)
                    }

                    let attachments = memo.resources.map(KubusAttachmentItem.init)
                    if !attachments.isEmpty {
                        MemoAttachmentsView(
                            items: attachments,
                            accessToken: store.activeAccessToken,
                            activeHost: store.activeHost,
                            onSelect: { selectedAttachment = $0 }
                        )
                    }

                    if let loc = memo.location {
                        HStack(spacing: 6) {
                            Image(systemName: "mappin.and.ellipse")
                            Text(loc.placeholder.isEmpty ? "\(loc.latitude), \(loc.longitude)" : loc.placeholder)
                        }
                        .font(.system(.caption, design: .monospaced))
                        .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))
                    }
                }
                .padding(KubusSpacing.lg)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(KubusColors.cardSurface(for: colorScheme))
                .clipShape(RoundedRectangle(cornerRadius: KubusRadius.lg))

                if store.isRemoteAccount, let remoteId = memo.remoteId, !memo.archived {
                    VStack(alignment: .leading, spacing: KubusSpacing.md) {
                        HStack {
                            Text("COMMENTS")
                                .font(.system(.caption, design: .monospaced, weight: .bold))
                                .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))
                            Spacer()
                            Button {
                                showingCommentSheet = true
                            } label: {
                                Label("Reply", systemImage: "bubble.left.and.bubble.right")
                                    .font(.system(.caption, design: .monospaced, weight: .bold))
                                    .foregroundStyle(KubusColors.onNeonLime)
                            }
                            .buttonStyle(.glassProminent)
                            .tint(KubusColors.neonLime)
                        }

                        if isLoadingComments {
                            ProgressView()
                                .frame(maxWidth: .infinity)
                        } else if comments.isEmpty {
                            Text("No comments yet.")
                                .font(.footnote)
                                .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))
                        } else {
                            ForEach(comments, id: \.remoteId) { comment in
                                VStack(alignment: .leading, spacing: KubusSpacing.xs) {
                                    HStack {
                                        Text(comment.creator?.name ?? String(localized: "Member"))
                                            .font(.system(.caption, design: .monospaced, weight: .bold))
                                            .foregroundStyle(KubusColors.primary(for: colorScheme))
                                        Spacer()
                                        Text(formatTimestamp(comment.date.toEpochMilliseconds()))
                                            .font(.system(.caption2, design: .monospaced))
                                            .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))
                                    }
                                    MemoMarkdown(content: comment.content, host: store.activeHost)
                                        .font(.subheadline)
                                }
                                .padding(KubusSpacing.md)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .background(KubusColors.cardSurface(for: colorScheme))
                                .clipShape(RoundedRectangle(cornerRadius: KubusRadius.md))
                            }
                        }
                    }
                    .task(id: remoteId) {
                        await loadComments(remoteId: remoteId)
                    }
                }
            }
            .padding(KubusSpacing.lg)
        }
        .background(KubusColors.canvas(for: colorScheme))
        .navigationTitle("Memo")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar(.hidden, for: .tabBar)
        .toolbar {
            ToolbarItemGroup(placement: .topBarTrailing) {
                Button {
                    showingEditor = true
                } label: {
                    Image(systemName: "pencil")
                }

                Menu {
                    Button {
                        Task { await store.togglePin(memo) }
                    } label: {
                        Label(memo.pinned ? "Unpin" : "Pin", systemImage: memo.pinned ? "pin.slash" : "pin")
                    }
                    Button {
                        Task {
                            await store.archiveMemo(memo)
                            dismiss()
                        }
                    } label: {
                        Label("Archive", systemImage: "archivebox")
                    }
                    Button(role: .destructive) {
                        Task {
                            await store.deleteMemo(memo)
                            dismiss()
                        }
                    } label: {
                        Label("Delete", systemImage: "trash")
                    }
                } label: {
                    Image(systemName: "ellipsis.circle")
                }
            }
        }
        .sheet(isPresented: $showingEditor) {
            MemoEditorSheet(store: store, editingMemo: .own(memo))
        }
        .sheet(isPresented: $showingCommentSheet) {
            if let remoteId = memo.remoteId {
                CommentSheetView(
                    store: store,
                    parentRemoteId: remoteId,
                    parentVisibility: memo.visibility,
                    spaceName: memo.space
                ) {
                    Task { await loadComments(remoteId: remoteId) }
                }
            }
        }
        .fullScreenCover(item: $selectedAttachment) { item in
            AttachmentLightboxView(
                item: item,
                accessToken: store.activeAccessToken,
                activeHost: store.activeHost
            )
        }
    }

    private func loadComments(remoteId: String) async {
        isLoadingComments = true
        defer { isLoadingComments = false }
        if let res = try? await store.facade.listComments(parentRemoteId: remoteId, pageSize: 50, pageToken: nil) {
            comments = res.comments
        }
    }
}
