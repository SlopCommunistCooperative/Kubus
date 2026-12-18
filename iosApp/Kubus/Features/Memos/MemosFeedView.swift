import SwiftUI
import KubusShared

private struct FeedScrollMetrics: Equatable {
    let offsetY: CGFloat
    let maxOffsetY: CGFloat
}

struct MemosFeedView: View {
    @Environment(\.colorScheme) private var colorScheme
    let store: KubusAppStore
    let onCompose: () -> Void

    @State private var showingSearch: Bool = false
    @State private var editingMemo: MemoEntity? = nil
    @State private var conflictEntity: SpaceMemoEntity? = nil
    @State private var selectedAttachment: KubusAttachmentItem? = nil
    @State private var isTabBarMinimized: Bool = false
    @State private var scrollAnchorY: CGFloat = 0

    var body: some View {
        NavigationStack {
            ScrollView {
                LazyVStack(alignment: .leading, spacing: KubusSpacing.md) {
                    if store.isRemoteAccount && !store.spaces.isEmpty {
                        spaceSwitcher
                    }

                    if store.selectedSpace == nil && !store.tags.isEmpty {
                        tagFilterRail
                    }

                    if let err = store.errorBanner {
                        errorCard(err)
                    }

                    if let space = store.selectedSpace {
                        spaceFeedContent(space)
                    } else {
                        personalFeedContent
                    }
                }
                .padding(.horizontal, KubusSpacing.lg)
                .padding(.top, KubusSpacing.sm)
                .padding(.bottom, 84)
            }
            .onScrollGeometryChange(for: FeedScrollMetrics.self) { geo in
                let offsetY = geo.contentOffset.y + geo.contentInsets.top
                let maxOffsetY = max(0, geo.contentSize.height - geo.containerSize.height + geo.contentInsets.top + geo.contentInsets.bottom)
                return FeedScrollMetrics(offsetY: offsetY, maxOffsetY: maxOffsetY)
            } action: { _, metrics in
                // Ignore elastic rubber-band overscroll at top/bottom to prevent bounce jitter.
                if metrics.offsetY <= 4 {
                    if isTabBarMinimized {
                        withAnimation(.spring(duration: 0.30, bounce: 0.0)) {
                            isTabBarMinimized = false
                        }
                    }
                    scrollAnchorY = 0
                    return
                }
                if metrics.maxOffsetY > 0 && metrics.offsetY >= metrics.maxOffsetY - 4 {
                    return
                }
                let delta = metrics.offsetY - scrollAnchorY
                if delta > 28 {
                    if !isTabBarMinimized {
                        withAnimation(.spring(duration: 0.30, bounce: 0.0)) {
                            isTabBarMinimized = true
                        }
                    }
                    scrollAnchorY = metrics.offsetY
                } else if delta < -28 {
                    if isTabBarMinimized {
                        withAnimation(.spring(duration: 0.30, bounce: 0.0)) {
                            isTabBarMinimized = false
                        }
                    }
                    scrollAnchorY = metrics.offsetY
                }
            }
            .background(KubusColors.canvas(for: colorScheme))
            .refreshable {
                await store.sync(force: true)
            }
            .overlay(alignment: .bottomTrailing) {
                // Compact Neon Lime Compose pill — lives only on root feed (never on MemoDetailView)
                // and glides down smoothly into the vacated bottom-right space when TabBar minimizes.
                Button(action: onCompose) {
                    Label("New Memo", systemImage: "square.and.pencil")
                        .font(.system(.subheadline, design: .monospaced, weight: .bold))
                        .foregroundStyle(KubusColors.onNeonLime)
                        .padding(.horizontal, 16)
                        .padding(.vertical, 12)
                }
                .buttonStyle(.glassProminent)
                .tint(KubusColors.neonLime)
                .padding(.trailing, KubusSpacing.lg)
                .padding(.bottom, KubusSpacing.md)
                .offset(y: isTabBarMinimized ? 36 : 0)
            }
            .navigationTitle(store.selectedSpace?.title ?? "Kubus")
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    if store.syncStatus.syncing {
                        ProgressView()
                            .controlSize(.small)
                    } else if store.syncStatus.unsyncedCount > 0 {
                        KubusStatusBadge(
                            text: String(localized: "\(Int(store.syncStatus.unsyncedCount)) PENDING"),
                            background: KubusColors.neonLime,
                            foreground: KubusColors.onNeonLime
                        )
                    }
                }
                ToolbarItemGroup(placement: .topBarTrailing) {
                    Button {
                        showingSearch = true
                    } label: {
                        Image(systemName: "magnifyingglass")
                    }
                    .accessibilityLabel("Search Memos")

                    Button {
                        Task { await store.sync(force: true) }
                    } label: {
                        Image(systemName: "arrow.clockwise")
                    }
                    .accessibilityLabel("Sync")
                }
            }
            .sheet(isPresented: $showingSearch) {
                SearchView(store: store)
            }
            .sheet(item: $editingMemo) { memo in
                MemoEditorSheet(store: store, editingMemo: memo)
            }
            .sheet(item: $conflictEntity) { entity in
                SpaceConflictResolverView(store: store, entity: entity)
            }
            .fullScreenCover(item: $selectedAttachment) { item in
                AttachmentLightboxView(
                    item: item,
                    accessToken: store.activeAccessToken,
                    activeHost: store.activeHost
                )
            }
        }
    }

    private var spaceSwitcher: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            GlassEffectContainer(spacing: 8) {
                HStack(spacing: KubusSpacing.sm) {
                    spacePill(title: String(localized: "Personal"), isSelected: store.selectedSpace == nil) {
                        Task {
                            withAnimation(KubusMotion.heroChrome) {
                                store.selectedSpace = nil
                            }
                            await store.selectSpace(nil)
                        }
                    }
                    ForEach(store.spaces, id: \.name) { space in
                        spacePill(
                            title: space.title,
                            isSelected: store.selectedSpace?.name == space.name
                        ) {
                            Task {
                                withAnimation(KubusMotion.heroChrome) {
                                    store.selectedSpace = space
                                }
                                await store.selectSpace(space)
                            }
                        }
                    }
                }
                .padding(.vertical, 6)
                .padding(.horizontal, 2)
            }
        }
        .scrollClipDisabled()
    }

    private func spacePill(title: String, isSelected: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(.system(.subheadline, design: .monospaced, weight: isSelected ? .bold : .medium))
                .foregroundStyle(
                    isSelected
                        ? KubusColors.onGlassTintPrimary(for: colorScheme)
                        : KubusColors.ink(for: colorScheme)
                )
                .padding(.horizontal, 14)
                .padding(.vertical, 8)
        }
        .buttonStyle(.plain)
        .glassEffect(
            isSelected
                ? .regular.tint(KubusColors.glassTintPrimary(for: colorScheme)).interactive()
                : .regular.interactive(),
            in: .capsule
        )
    }

    private var tagFilterRail: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: KubusSpacing.sm) {
                ForEach(store.tags, id: \.self) { tag in
                    let isSelected = store.selectedTag == tag
                    Button {
                        withAnimation(KubusMotion.supportControl) {
                            store.selectedTag = isSelected ? nil : tag
                        }
                    } label: {
                        Text("#\(tag)")
                            .font(.system(.caption, design: .monospaced, weight: .semibold))
                            .foregroundStyle(
                                isSelected
                                    ? KubusColors.onNeonLime
                                    : KubusColors.ink(for: colorScheme)
                            )
                            .padding(.horizontal, 10)
                            .padding(.vertical, 6)
                            .background(
                                isSelected
                                    ? KubusColors.neonLime
                                    : KubusColors.cardSurface(for: colorScheme)
                            )
                            .clipShape(Capsule())
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(.vertical, 4)
        }
        .scrollClipDisabled()
    }

    @ViewBuilder
    private var personalFeedContent: some View {
        let items = store.filteredPersonalMemos
        if items.isEmpty {
            ContentUnavailableView(
                "No Notes Yet",
                systemImage: "note.text",
                description: Text("Tap New Memo to capture your first note.")
            )
            .padding(.top, 48)
        } else {
            ForEach(items, id: \.identifier) { memo in
                ownMemoRow(memo)
            }
        }
    }

    @ViewBuilder
    private func ownMemoRow(_ memo: MemoEntity) -> some View {
        NavigationLink {
            MemoDetailView(store: store, memo: memo)
        } label: {
            PersonalMemoCard(
                memo: memo,
                preview: store.facade.previewContent(markdown: memo.content),
                accessToken: store.activeAccessToken,
                activeHost: store.activeHost,
                onSelectAttachment: { selectedAttachment = $0 }
            )
        }
        .buttonStyle(.plain)
        .contextMenu {
            Button {
                editingMemo = memo
            } label: {
                Label("Edit", systemImage: "pencil")
            }
            Button {
                Task { await store.togglePin(memo) }
            } label: {
                Label(memo.pinned ? "Unpin" : "Pin", systemImage: memo.pinned ? "pin.slash" : "pin")
            }
            Button {
                Task { await store.archiveMemo(memo) }
            } label: {
                Label("Archive", systemImage: "archivebox")
            }
            Button(role: .destructive) {
                Task { await store.deleteMemo(memo) }
            } label: {
                Label("Delete", systemImage: "trash")
            }
        }
    }

    @ViewBuilder
    private func spaceFeedContent(_ space: MemoSpace) -> some View {
        let items = store.filteredSpaceFeedItems(for: space)
        if items.isEmpty {
            ContentUnavailableView(
                "No Notes in \(space.title)",
                systemImage: "person.2",
                description: Text("Pull to refresh or post a shared note to this Space.")
            )
            .padding(.top, 48)
        } else {
            ForEach(items) { item in
                switch item {
                case .own(let memo):
                    ownMemoRow(memo)
                case .other(let entity):
                    SpaceMemoCard(
                        entity: entity,
                        preview: store.facade.previewContent(markdown: entity.content),
                        accessToken: store.activeAccessToken,
                        activeHost: store.activeHost,
                        onSelectAttachment: { selectedAttachment = $0 },
                        onResolveConflict: { conflictEntity = entity }
                    )
                }
            }
        }
    }

    private func errorCard(_ message: String) -> some View {
        HStack(spacing: KubusSpacing.sm) {
            Image(systemName: "exclamationmark.triangle.fill")
                .foregroundStyle(KubusColors.error(for: colorScheme))
            Text(message)
                .font(.footnote)
                .foregroundStyle(KubusColors.ink(for: colorScheme))
            Spacer()
            Button {
                store.errorBanner = nil
            } label: {
                Image(systemName: "xmark")
                    .font(.caption)
            }
        }
        .padding(KubusSpacing.md)
        .background(KubusColors.cardSurface(for: colorScheme))
        .clipShape(RoundedRectangle(cornerRadius: KubusRadius.md))
    }
}

private struct PersonalMemoCard: View {
    @Environment(\.colorScheme) private var colorScheme
    let memo: MemoEntity
    let preview: IosMemoPreview
    let accessToken: String?
    let activeHost: String?
    let onSelectAttachment: (KubusAttachmentItem) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: KubusSpacing.sm) {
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

                if memo.needsSync {
                    KubusStatusBadge(
                        text: String(localized: "LOCAL"),
                        background: KubusColors.neonLime,
                        foreground: KubusColors.onNeonLime
                    )
                }

                Spacer()

                Text(memo.visibility.name)
                    .font(.system(.caption2, design: .monospaced))
                    .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))
            }

            if !preview.text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                Text(markdownAttributed(preview.text))
                    .font(.body)
                    .foregroundStyle(KubusColors.ink(for: colorScheme))
                    .multilineTextAlignment(.leading)
            }

            let attachments = memo.resources.map(KubusAttachmentItem.init)
            if !attachments.isEmpty {
                MemoAttachmentsView(
                    items: attachments,
                    accessToken: accessToken,
                    activeHost: activeHost,
                    onSelect: onSelectAttachment
                )
            }

            if let loc = memo.location {
                HStack(spacing: 4) {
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
    }
}

private struct SpaceMemoCard: View {
    @Environment(\.colorScheme) private var colorScheme
    let entity: SpaceMemoEntity
    let preview: IosMemoPreview
    let accessToken: String?
    let activeHost: String?
    let onSelectAttachment: (KubusAttachmentItem) -> Void
    let onResolveConflict: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: KubusSpacing.sm) {
            HStack(spacing: KubusSpacing.sm) {
                if let author = entity.creatorName, !author.isEmpty {
                    Text(author)
                        .font(.system(.caption, design: .monospaced, weight: .bold))
                        .foregroundStyle(KubusColors.primary(for: colorScheme))
                }
                Text(formatTimestamp(entity.date.toEpochMilliseconds()))
                    .font(.system(.caption, design: .monospaced))
                    .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))
                Spacer()
                if entity.hasConflict {
                    Button("Resolve", action: onResolveConflict)
                        .font(.system(.caption2, design: .monospaced, weight: .bold))
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(KubusColors.error(for: colorScheme))
                        .foregroundStyle(KubusColors.onError(for: colorScheme))
                        .clipShape(Capsule())
                }
            }

            if !preview.text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                Text(markdownAttributed(preview.text))
                    .font(.body)
                    .foregroundStyle(KubusColors.ink(for: colorScheme))
                    .multilineTextAlignment(.leading)
            }

            let attachments = entity.parsedResources.map(KubusAttachmentItem.init)
            if !attachments.isEmpty {
                MemoAttachmentsView(
                    items: attachments,
                    accessToken: accessToken,
                    activeHost: activeHost,
                    onSelect: onSelectAttachment
                )
            }
        }
        .padding(KubusSpacing.lg)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(KubusColors.cardSurface(for: colorScheme))
        .clipShape(RoundedRectangle(cornerRadius: KubusRadius.lg))
    }
}

extension MemoEntity: @retroactive Identifiable {
    public var id: String { identifier }
}

extension SpaceMemoEntity: @retroactive Identifiable {
    public var id: String { remoteId }
}

func markdownAttributed(_ source: String) -> AttributedString {
    (try? AttributedString(
        markdown: source,
        options: AttributedString.MarkdownParsingOptions(interpretedSyntax: .inlineOnlyPreservingWhitespace)
    )) ?? AttributedString(source)
}

func formatTimestamp(_ epochMillis: Int64) -> String {
    let date = Date(timeIntervalSince1970: TimeInterval(epochMillis) / 1000.0)
    return date.formatted(date: .abbreviated, time: .shortened)
}
