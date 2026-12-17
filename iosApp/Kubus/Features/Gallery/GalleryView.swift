import SwiftUI
import KubusShared

struct GalleryView: View {
    @Environment(\.colorScheme) private var colorScheme
    let store: KubusAppStore

    private let columns = [
        GridItem(.adaptive(minimum: 110), spacing: KubusSpacing.sm)
    ]

    var body: some View {
        NavigationStack {
            Group {
                if store.resources.isEmpty {
                    ContentUnavailableView(
                        "No Attachments",
                        systemImage: "photo.on.rectangle.angled",
                        description: Text("Images and files attached to your memos will appear here.")
                    )
                } else {
                    ScrollView {
                        LazyVGrid(columns: columns, spacing: KubusSpacing.sm) {
                            ForEach(store.resources, id: \.identifier) { resource in
                                GalleryTile(
                                    resource: resource,
                                    accessToken: store.facade.activeAccessToken(),
                                    activeHost: store.facade.activeHost()
                                )
                            }
                        }
                        .padding(KubusSpacing.lg)
                    }
                }
            }
            .background(KubusColors.canvas(for: colorScheme))
            .navigationTitle("Gallery")
            .refreshable {
                await store.loadResources()
            }
        }
    }
}

private struct GalleryTile: View {
    @Environment(\.colorScheme) private var colorScheme
    let resource: ResourceEntity
    let accessToken: String?
    let activeHost: String?

    @State private var loadedImage: UIImage? = nil

    var body: some View {
        ZStack(alignment: .bottomLeading) {
            if let loadedImage {
                Image(uiImage: loadedImage)
                    .resizable()
                    .scaledToFill()
                    .frame(height: 120)
                    .clipped()
            } else {
                VStack(spacing: KubusSpacing.xs) {
                    Image(systemName: resource.mimeType?.hasPrefix("image/") == true ? "photo" : "doc")
                        .font(.title2)
                        .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))
                    Text(resource.filename)
                        .font(.system(.caption2, design: .monospaced))
                        .lineLimit(2)
                        .multilineTextAlignment(.center)
                        .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))
                        .padding(.horizontal, 6)
                }
                .frame(maxWidth: .infinity, minHeight: 120, maxHeight: 120)
                .background(KubusColors.cardSurface(for: colorScheme))
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: KubusRadius.md))
        .task(id: resource.identifier) {
            await loadPreview()
        }
    }

    private func loadPreview() async {
        guard resource.mimeType?.hasPrefix("image/") == true else { return }
        let raw = resource.localUri ?? resource.uri
        guard let url = URL(string: raw) else { return }
        if url.isFileURL {
            if let data = try? Data(contentsOf: url), let img = UIImage(data: data) {
                loadedImage = img
            }
            return
        }
        var request = URLRequest(url: url)
        if let token = accessToken, !token.isEmpty,
           let host = activeHost, let hostUrl = URL(string: host),
           url.host == hostUrl.host && url.port == hostUrl.port {
            request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        }
        if let (data, _) = try? await URLSession.shared.data(for: request),
           let img = UIImage(data: data) {
            loadedImage = img
        }
    }
}
