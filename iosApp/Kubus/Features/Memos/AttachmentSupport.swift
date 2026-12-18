import SwiftUI
import UIKit
import KubusShared

struct KubusAttachmentItem: Identifiable, Hashable {
    let id: String
    let filename: String
    let mimeType: String?
    let uri: String
    let localUri: String?

    var isImage: Bool {
        if let mime = mimeType?.lowercased(), mime.hasPrefix("image/") {
            return true
        }
        let lower = filename.lowercased()
        return lower.hasSuffix(".png")
            || lower.hasSuffix(".jpg")
            || lower.hasSuffix(".jpeg")
            || lower.hasSuffix(".webp")
            || lower.hasSuffix(".heic")
            || lower.hasSuffix(".gif")
    }

    init(resource: ResourceEntity) {
        self.id = resource.identifier
        self.filename = resource.filename
        self.mimeType = resource.mimeType
        self.uri = resource.uri
        self.localUri = resource.localUri
    }

    init(resource: Resource) {
        self.id = resource.remoteId
        self.filename = resource.filename
        self.mimeType = resource.mimeType
        self.uri = resource.uri
        self.localUri = resource.localUri
    }
}

@MainActor
final class KubusAttachmentLoader {
    static let shared = KubusAttachmentLoader()

    private let imageCache = NSCache<NSString, UIImage>()

    private init() {
        imageCache.countLimit = 120
    }

    func resolveURL(for item: KubusAttachmentItem, activeHost: String?) -> URL? {
        if let local = item.localUri, !local.isEmpty {
            if let fileUrl = URL(string: local), fileUrl.isFileURL,
               FileManager.default.fileExists(atPath: fileUrl.path) {
                return fileUrl
            }
            if FileManager.default.fileExists(atPath: local) {
                return URL(fileURLWithPath: local)
            }
        }
        let raw = item.uri.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !raw.isEmpty else { return nil }
        if let direct = makeEncodedURL(raw), direct.scheme != nil {
            return direct
        }
        if let host = activeHost, let hostUrl = URL(string: host) {
            if let relative = URL(string: raw, relativeTo: hostUrl)?.absoluteURL {
                return relative
            }
            if let encoded = raw.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed),
               let relative = URL(string: encoded, relativeTo: hostUrl)?.absoluteURL {
                return relative
            }
        }
        return makeEncodedURL(raw)
    }

    private func makeEncodedURL(_ raw: String) -> URL? {
        if let direct = URL(string: raw) {
            return direct
        }
        if let encoded = raw.addingPercentEncoding(withAllowedCharacters: .urlFragmentAllowed) {
            return URL(string: encoded)
        }
        return nil
    }

    private func effectivePort(for url: URL) -> Int? {
        if let port = url.port { return port }
        switch url.scheme?.lowercased() {
        case "https": return 443
        case "http": return 80
        default: return nil
        }
    }

    func loadData(
        for item: KubusAttachmentItem,
        accessToken: String?,
        activeHost: String?
    ) async -> Data? {
        guard let url = resolveURL(for: item, activeHost: activeHost) else {
            NSLog("[KubusAttachment] invalid URL for id=%@ uri=%@ localUri=%@", item.id, item.uri, item.localUri ?? "nil")
            return nil
        }
        if url.isFileURL {
            return try? Data(contentsOf: url)
        }
        var request = URLRequest(url: url)
        if let token = accessToken, !token.isEmpty,
           let host = activeHost, let hostUrl = URL(string: host),
           url.host?.lowercased() == hostUrl.host?.lowercased(),
           effectivePort(for: url) == effectivePort(for: hostUrl) {
            request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        }
        do {
            let (data, response) = try await URLSession.shared.data(for: request)
            if let http = response as? HTTPURLResponse, !(200..<300).contains(http.statusCode) {
                NSLog("[KubusAttachment] HTTP %ld for url=%@", http.statusCode, url.absoluteString)
                return nil
            }
            return data
        } catch {
            NSLog("[KubusAttachment] error=%@ url=%@", error.localizedDescription, url.absoluteString)
            return nil
        }
    }

    func loadImage(
        for item: KubusAttachmentItem,
        accessToken: String?,
        activeHost: String?
    ) async -> UIImage? {
        let cacheKey = "\(item.id):\(item.localUri ?? item.uri)" as NSString
        if let cached = imageCache.object(forKey: cacheKey) {
            return cached
        }
        guard let data = await loadData(for: item, accessToken: accessToken, activeHost: activeHost),
              let image = UIImage(data: data) else {
            return nil
        }
        imageCache.setObject(image, forKey: cacheKey)
        return image
    }

    func writeTempFile(
        for item: KubusAttachmentItem,
        accessToken: String?,
        activeHost: String?
    ) async -> URL? {
        if let local = item.localUri, !local.isEmpty {
            if let fileUrl = URL(string: local), fileUrl.isFileURL,
               FileManager.default.fileExists(atPath: fileUrl.path) {
                return fileUrl
            }
            if FileManager.default.fileExists(atPath: local) {
                return URL(fileURLWithPath: local)
            }
        }
        guard let data = await loadData(for: item, accessToken: accessToken, activeHost: activeHost) else {
            return nil
        }
        let safeName = item.filename.isEmpty ? "\(item.id).bin" : item.filename
        let target = FileManager.default.temporaryDirectory
            .appendingPathComponent("\(item.id)_\(safeName)")
        do {
            try data.write(to: target, options: .atomic)
            return target
        } catch {
            return nil
        }
    }
}

struct MemoAttachmentsView: View {
    @Environment(\.colorScheme) private var colorScheme
    let items: [KubusAttachmentItem]
    let accessToken: String?
    let activeHost: String?
    var onSelect: ((KubusAttachmentItem) -> Void)? = nil

    private var imageItems: [KubusAttachmentItem] {
        items.filter { $0.isImage }
    }

    private var fileItems: [KubusAttachmentItem] {
        items.filter { !$0.isImage }
    }

    var body: some View {
        if !items.isEmpty {
            VStack(alignment: .leading, spacing: KubusSpacing.sm) {
                if imageItems.count == 1, let single = imageItems.first {
                    interactiveWrapper(for: single) {
                        AttachmentThumbnail(
                            item: single,
                            accessToken: accessToken,
                            activeHost: activeHost,
                            height: 210
                        )
                    }
                } else if imageItems.count > 1 {
                    LazyVGrid(
                        columns: [
                            GridItem(.flexible(), spacing: KubusSpacing.sm),
                            GridItem(.flexible(), spacing: KubusSpacing.sm),
                        ],
                        spacing: KubusSpacing.sm
                    ) {
                        ForEach(imageItems) { item in
                            interactiveWrapper(for: item) {
                                AttachmentThumbnail(
                                    item: item,
                                    accessToken: accessToken,
                                    activeHost: activeHost,
                                    height: 132
                                )
                            }
                        }
                    }
                }

                if !fileItems.isEmpty {
                    VStack(alignment: .leading, spacing: KubusSpacing.xs) {
                        ForEach(fileItems) { item in
                            interactiveWrapper(for: item) {
                                HStack(spacing: KubusSpacing.sm) {
                                    Image(systemName: "doc.fill")
                                        .font(.caption)
                                        .foregroundStyle(KubusColors.primary(for: colorScheme))
                                    Text(item.filename)
                                        .font(.system(.caption, design: .monospaced, weight: .medium))
                                        .foregroundStyle(KubusColors.ink(for: colorScheme))
                                        .lineLimit(1)
                                    Spacer(minLength: 4)
                                    if onSelect != nil {
                                        Image(systemName: "arrow.up.right")
                                            .font(.caption2)
                                            .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))
                                    }
                                }
                                .padding(.horizontal, KubusSpacing.md)
                                .padding(.vertical, KubusSpacing.sm)
                                .background(KubusColors.cardSurfaceElevated(for: colorScheme))
                                .clipShape(RoundedRectangle(cornerRadius: KubusRadius.standard))
                            }
                        }
                    }
                }
            }
        }
    }

    @ViewBuilder
    private func interactiveWrapper<Content: View>(
        for item: KubusAttachmentItem,
        @ViewBuilder content: () -> Content
    ) -> some View {
        if let onSelect {
            Button {
                onSelect(item)
            } label: {
                content()
            }
            .buttonStyle(.plain)
        } else {
            content()
        }
    }
}

struct AttachmentThumbnail: View {
    @Environment(\.colorScheme) private var colorScheme
    let item: KubusAttachmentItem
    let accessToken: String?
    let activeHost: String?
    let height: CGFloat

    @State private var loadedImage: UIImage? = nil
    @State private var isLoading: Bool = true

    var body: some View {
        ZStack {
            if let loadedImage {
                Image(uiImage: loadedImage)
                    .resizable()
                    .scaledToFill()
                    .frame(maxWidth: .infinity, minHeight: height, maxHeight: height)
                    .clipped()
            } else {
                VStack(spacing: KubusSpacing.xs) {
                    if isLoading && item.isImage {
                        ProgressView()
                            .controlSize(.small)
                    } else {
                        Image(systemName: item.isImage ? "photo" : "doc")
                            .font(.title2)
                            .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))
                    }
                    Text(item.filename)
                        .font(.system(.caption2, design: .monospaced))
                        .lineLimit(2)
                        .multilineTextAlignment(.center)
                        .foregroundStyle(KubusColors.secondaryInk(for: colorScheme))
                        .padding(.horizontal, 6)
                }
                .frame(maxWidth: .infinity, minHeight: height, maxHeight: height)
                .background(KubusColors.cardSurfaceElevated(for: colorScheme))
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: KubusRadius.md))
        .task(id: item.id) {
            guard item.isImage else {
                isLoading = false
                return
            }
            isLoading = true
            loadedImage = await KubusAttachmentLoader.shared.loadImage(
                for: item,
                accessToken: accessToken,
                activeHost: activeHost
            )
            isLoading = false
        }
    }
}

struct AttachmentLightboxView: View {
    @Environment(\.dismiss) private var dismiss

    let item: KubusAttachmentItem
    let accessToken: String?
    let activeHost: String?

    @State private var loadedImage: UIImage? = nil
    @State private var shareFileURL: URL? = nil
    @State private var isLoading: Bool = true
    @State private var scale: CGFloat = 1.0
    @State private var lastScale: CGFloat = 1.0
    @State private var offset: CGSize = .zero
    @State private var lastOffset: CGSize = .zero

    var body: some View {
        ZStack {
            Color.black.ignoresSafeArea()

            if item.isImage {
                if let loadedImage {
                    Image(uiImage: loadedImage)
                        .resizable()
                        .scaledToFit()
                        .scaleEffect(scale)
                        .offset(offset)
                        .gesture(
                            MagnifyGesture()
                                .onChanged { value in
                                    let proposed = lastScale * value.magnification
                                    scale = min(max(proposed, 1.0), 4.0)
                                }
                                .onEnded { _ in
                                    lastScale = scale
                                    if scale <= 1.02 {
                                        withAnimation(KubusMotion.supportControl) {
                                            scale = 1.0
                                            lastScale = 1.0
                                            offset = .zero
                                            lastOffset = .zero
                                        }
                                    }
                                }
                        )
                        .simultaneousGesture(
                            DragGesture()
                                .onChanged { value in
                                    if scale > 1.02 {
                                        offset = CGSize(
                                            width: lastOffset.width + value.translation.width,
                                            height: lastOffset.height + value.translation.height
                                        )
                                    }
                                }
                                .onEnded { value in
                                    if scale > 1.02 {
                                        lastOffset = offset
                                    } else if value.translation.height > 110 {
                                        dismiss()
                                    }
                                }
                        )
                        .onTapGesture(count: 2) {
                            withAnimation(KubusMotion.heroChrome) {
                                if scale > 1.2 {
                                    scale = 1.0
                                    lastScale = 1.0
                                    offset = .zero
                                    lastOffset = .zero
                                } else {
                                    scale = 2.5
                                    lastScale = 2.5
                                }
                            }
                        }
                } else if isLoading {
                    ProgressView()
                        .tint(.white)
                } else {
                    ContentUnavailableView(
                        String(localized: "Unable to Load Image"),
                        systemImage: "photo.badge.exclamationmark",
                        description: Text(item.filename)
                    )
                    .foregroundStyle(.white)
                }
            } else {
                VStack(spacing: KubusSpacing.md) {
                    Image(systemName: "doc.fill")
                        .font(.system(size: 48))
                        .foregroundStyle(KubusColors.neonLime)
                    Text(item.filename)
                        .font(.system(.headline, design: .monospaced))
                        .foregroundStyle(.white)
                        .multilineTextAlignment(.center)
                    if let mime = item.mimeType, !mime.isEmpty {
                        Text(mime)
                            .font(.system(.caption, design: .monospaced))
                            .foregroundStyle(.white.opacity(0.7))
                    }
                    if let shareFileURL {
                        ShareLink(item: shareFileURL) {
                            Label("Open or Share File", systemImage: "square.and.arrow.up")
                                .font(.system(.subheadline, design: .monospaced, weight: .bold))
                                .foregroundStyle(KubusColors.onNeonLime)
                                .padding(.horizontal, 18)
                                .padding(.vertical, 12)
                        }
                        .buttonStyle(.glassProminent)
                        .tint(KubusColors.neonLime)
                        .padding(.top, KubusSpacing.sm)
                    } else if isLoading {
                        ProgressView()
                            .tint(.white)
                    }
                }
                .padding(KubusSpacing.xl)
            }
        }
        .overlay(alignment: .top) {
            HStack(spacing: KubusSpacing.md) {
                Text(item.filename)
                    .font(.system(.caption, design: .monospaced, weight: .semibold))
                    .foregroundStyle(.white)
                    .lineLimit(1)

                Spacer()

                if let shareFileURL {
                    ShareLink(item: shareFileURL) {
                        Image(systemName: "square.and.arrow.up")
                            .font(.system(size: 16, weight: .semibold))
                            .foregroundStyle(.white)
                            .frame(width: 40, height: 40)
                    }
                    .glassEffect(.regular.interactive(), in: .circle)
                }

                Button {
                    dismiss()
                } label: {
                    Image(systemName: "xmark")
                        .font(.system(size: 16, weight: .bold))
                        .foregroundStyle(.white)
                        .frame(width: 40, height: 40)
                }
                .glassEffect(.regular.interactive(), in: .circle)
                .accessibilityLabel("Close")
            }
            .padding(.horizontal, KubusSpacing.lg)
            .padding(.top, KubusSpacing.sm)
        }
        .task(id: item.id) {
            isLoading = true
            if item.isImage {
                loadedImage = await KubusAttachmentLoader.shared.loadImage(
                    for: item,
                    accessToken: accessToken,
                    activeHost: activeHost
                )
            }
            shareFileURL = await KubusAttachmentLoader.shared.writeTempFile(
                for: item,
                accessToken: accessToken,
                activeHost: activeHost
            )
            isLoading = false
        }
    }
}
