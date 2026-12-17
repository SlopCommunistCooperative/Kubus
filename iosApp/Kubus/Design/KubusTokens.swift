import SwiftUI

/// Kubus Color System × iOS 26/27 Liquid Glass design tokens.
/// Source of truth: DESIGN.md + .impeccable/surfaces/ios-app-shell.md
enum KubusColors {
    // Brand accents (retained verbatim from Kubus Bauhaus Industrial palette)
    static let electricCobalt = Color(hex: 0x0047FF)
    static let cobaltDark = Color(hex: 0x95A6FD)
    static let neonLime = Color(hex: 0xB8FD4B)
    static let onNeonLime = Color(hex: 0x141414)
    static let onElectricCobalt = Color.white

    static func primary(for scheme: ColorScheme) -> Color {
        scheme == .dark ? cobaltDark : electricCobalt
    }

    static func onPrimary(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color(hex: 0x001A66) : .white
    }

    // Opaque tonal surfaces for scrollable reading canvas (never apply glass to prose)
    static func canvas(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color(hex: 0x121212) : Color(hex: 0xEAEAEA)
    }

    static func cardSurface(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color(hex: 0x1A1A1A) : Color.white
    }

    static func cardSurfaceElevated(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color(hex: 0x222222) : Color(hex: 0xF2F2F2)
    }

    static func ink(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color(hex: 0xF2F2F2) : Color(hex: 0x141414)
    }

    static func secondaryInk(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color(hex: 0xA3A3A3) : Color(hex: 0x525252)
    }

    static func outline(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color(hex: 0x3A3A3A) : Color(hex: 0xD4D4D4)
    }

    static func error(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color(hex: 0xFFB4AB) : Color(hex: 0xBA1A1A)
    }
}

enum KubusSpacing {
    static let xs: CGFloat = 4
    static let sm: CGFloat = 8
    static let md: CGFloat = 12
    static let lg: CGFloat = 16
    static let xl: CGFloat = 24
    static let section: CGFloat = 32
}

enum KubusRadius {
    static let none: CGFloat = 0
    static let sm: CGFloat = 4
    static let standard: CGFloat = 8
    static let md: CGFloat = 12
    static let lg: CGFloat = 20
}

/// Calm-Sharp motion language (animation-principles + motion-art-direction):
/// Zero toy-like overshoot on reading content; crisp spring settle on Liquid Glass chrome.
enum KubusMotion {
    static let heroChrome: Animation = .spring(duration: 0.32, bounce: 0.08)
    static let supportControl: Animation = .snappy(duration: 0.22, extraBounce: 0.0)
}

/// Square Bauhaus status badge (pinned / visibility / sync state) — distinct from rounded interactive controls.
struct KubusStatusBadge: View {
    let text: String
    let background: Color
    let foreground: Color

    var body: some View {
        Text(text.uppercased())
            .font(.system(.caption2, design: .monospaced, weight: .bold))
            .tracking(0.5)
            .padding(.horizontal, 6)
            .padding(.vertical, 3)
            .background(background)
            .foregroundStyle(foreground)
            .clipShape(RoundedRectangle(cornerRadius: KubusRadius.none))
    }
}

extension Color {
    init(hex: UInt32, alpha: Double = 1.0) {
        let r = Double((hex >> 16) & 0xFF) / 255.0
        let g = Double((hex >> 8) & 0xFF) / 255.0
        let b = Double(hex & 0xFF) / 255.0
        self.init(.sRGB, red: r, green: g, blue: b, opacity: alpha)
    }
}
