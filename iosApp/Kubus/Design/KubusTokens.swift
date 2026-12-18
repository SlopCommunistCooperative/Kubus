import SwiftUI
import UIKit

/// Kubus Color System × iOS 26/27 Liquid Glass design tokens.
/// Source of truth: DESIGN.md + .impeccable/surfaces/ios-app-shell.md
enum KubusColors {
    // Brand accents (retained verbatim from Kubus Bauhaus Industrial palette)
    static let electricCobalt = Color(hex: 0x0047FF)
    static let cobaltDark = Color(hex: 0x95A6FD)
    static let cobaltGlassDark = Color(hex: 0x2962FF)
    static let neonLime = Color(hex: 0xB8FD4B)
    static let onNeonLime = Color(hex: 0x141414)
    static let onElectricCobalt = Color.white

    /// Dynamic app-wide tint that adapts to Light (#0047FF) and Dark (#95A6FD) modes
    /// across TabView, navigation chrome, buttons, and sheets.
    static let adaptivePrimary = Color(
        uiColor: UIColor { traits in
            traits.userInterfaceStyle == .dark
                ? UIColor(red: 0x95 / 255.0, green: 0xA6 / 255.0, blue: 0xFD / 255.0, alpha: 1.0)
                : UIColor(red: 0x00 / 255.0, green: 0x47 / 255.0, blue: 0xFF / 255.0, alpha: 1.0)
        }
    )

    static func primary(for scheme: ColorScheme) -> Color {
        scheme == .dark ? cobaltDark : electricCobalt
    }

    static func onPrimary(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color(hex: 0x001A66) : .white
    }

    /// Liquid Glass tinted chrome stays translucent over dark canvases, so use a rich Cobalt
    /// tint with crisp white foreground in both modes for WCAG AA+ readability.
    static func glassTintPrimary(for scheme: ColorScheme) -> Color {
        scheme == .dark ? cobaltGlassDark : electricCobalt
    }

    static func onGlassTintPrimary(for scheme: ColorScheme) -> Color {
        .white
    }

    // Opaque tonal surfaces for scrollable reading canvas (never apply glass to prose)
    static func canvas(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color(hex: 0x121212) : Color(hex: 0xEAEAEA)
    }

    static func cardSurface(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color(hex: 0x1C1C1C) : Color.white
    }

    static func cardSurfaceElevated(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color(hex: 0x262626) : Color(hex: 0xF2F2F2)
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

    static func onError(for scheme: ColorScheme) -> Color {
        scheme == .dark ? Color(hex: 0x690005) : .white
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
