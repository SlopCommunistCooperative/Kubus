import SwiftUI
import Textual

struct MemoMarkdown: View {
    @Environment(\.colorScheme) private var colorScheme
    let content: String
    let host: String?

    var body: some View {
        let baseURL = host.flatMap { URL(string: $0)?.appendingPathComponent("") }
        StructuredText(markdown: content, baseURL: baseURL, syntaxExtensions: [.math])
            .textual.textSelection(.enabled)
            .foregroundStyle(KubusColors.ink(for: colorScheme))
            .frame(maxWidth: .infinity, alignment: .leading)
    }
}
