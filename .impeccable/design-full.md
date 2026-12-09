---
name: "Kubus — Bauhaus Industrial M3 Expressive"
description: "Kubus’s Android design system: geometric, neon-accented Material 3 Expressive for shared Markdown memos."
colors:
  electric-cobalt: "#0047FF"
  on-electric-cobalt: "#FFFFFF"
  neon-lime: "#B8FD4B"
  on-neon-lime: "#141414"
  light-primary: "#0047FF"
  light-on-primary: "#FFFFFF"
  light-primary-container: "#D6E0FF"
  light-on-primary-container: "#001A66"
  light-secondary: "#141414"
  light-on-secondary: "#FFFFFF"
  light-secondary-container: "#E2E2E2"
  light-on-secondary-container: "#141414"
  light-tertiary: "#B8FD4B"
  light-on-tertiary: "#141414"
  light-tertiary-container: "#B8FD4B"
  light-on-tertiary-container: "#141414"
  light-error: "#BA1A1A"
  light-on-error: "#FFFFFF"
  light-error-container: "#FFDAD6"
  light-on-error-container: "#410002"
  light-background: "#EAEAEA"
  light-on-background: "#141414"
  light-surface: "#EAEAEA"
  light-surface-dim: "#D6D6D6"
  light-surface-bright: "#FFFFFF"
  light-surface-container-lowest: "#FFFFFF"
  light-surface-container-low: "#F2F2F2"
  light-surface-container: "#E2E2E2"
  light-surface-container-high: "#D6D6D6"
  light-surface-container-highest: "#C8C8C8"
  light-on-surface: "#141414"
  light-surface-variant: "#E2E2E2"
  light-on-surface-variant: "#525252"
  light-outline: "#737373"
  light-outline-variant: "#D4D4D4"
  light-inverse-surface: "#141414"
  light-inverse-on-surface: "#F2F2F2"
  light-inverse-primary: "#95A6FD"
  light-shadow: "#000000"
  light-scrim: "#000000"
  dark-primary: "#95A6FD"
  dark-on-primary: "#001A66"
  dark-primary-container: "#0035BD"
  dark-on-primary-container: "#FFFFFF"
  dark-secondary: "#E2E2E2"
  dark-on-secondary: "#141414"
  dark-secondary-container: "#2A2A2A"
  dark-on-secondary-container: "#F2F2F2"
  dark-tertiary: "#B8FD4B"
  dark-on-tertiary: "#141414"
  dark-tertiary-container: "#B8FD4B"
  dark-on-tertiary-container: "#141414"
  dark-error: "#FFB4AB"
  dark-on-error: "#690005"
  dark-error-container: "#93000A"
  dark-on-error-container: "#FFDAD6"
  dark-background: "#121212"
  dark-on-background: "#F2F2F2"
  dark-surface: "#121212"
  dark-surface-dim: "#121212"
  dark-surface-bright: "#2C2C2C"
  dark-surface-container-lowest: "#0A0A0A"
  dark-surface-container-low: "#1A1A1A"
  dark-surface-container: "#222222"
  dark-surface-container-high: "#2C2C2C"
  dark-surface-container-highest: "#363636"
  dark-on-surface: "#F2F2F2"
  dark-surface-variant: "#2C2C2C"
  dark-on-surface-variant: "#A3A3A3"
  dark-outline: "#737373"
  dark-outline-variant: "#3A3A3A"
  dark-inverse-surface: "#F2F2F2"
  dark-inverse-on-surface: "#141414"
  dark-inverse-primary: "#0047FF"
  dark-shadow: "#000000"
  dark-scrim: "#000000"
typography:
  display-lg:
    fontFamily: "Sarasa Mono"
    fontSize: "40px"
    fontWeight: 800
    lineHeight: "44px"
    letterSpacing: "-1px"
  display-lg-mobile:
    fontFamily: "Sarasa Mono"
    fontSize: "30px"
    fontWeight: 800
    lineHeight: "34px"
    letterSpacing: "-0.75px"
  headline-lg:
    fontFamily: "Sarasa Mono"
    fontSize: "34px"
    fontWeight: 700
    lineHeight: "40px"
    letterSpacing: "-0.5px"
  headline-lg-mobile:
    fontFamily: "Sarasa Mono"
    fontSize: "24px"
    fontWeight: 700
    lineHeight: "30px"
    letterSpacing: "-0.25px"
  headline-md:
    fontFamily: "Sarasa Mono"
    fontSize: "20px"
    fontWeight: 700
    lineHeight: "26px"
    letterSpacing: "-0.2px"
  title-md:
    fontFamily: "Sarasa Mono"
    fontSize: "16px"
    fontWeight: 700
    lineHeight: "22px"
    letterSpacing: "0px"
  body-lg:
    fontFamily: "Sarasa Mono"
    fontSize: "16px"
    fontWeight: 400
    lineHeight: "24px"
    letterSpacing: "0px"
  body-md:
    fontFamily: "Sarasa Mono"
    fontSize: "14px"
    fontWeight: 400
    lineHeight: "20px"
    letterSpacing: "0px"
  label-lg:
    fontFamily: "Sarasa Mono"
    fontSize: "14px"
    fontWeight: 700
    lineHeight: "18px"
    letterSpacing: "0.25px"
  label-sm:
    fontFamily: "Sarasa Mono"
    fontSize: "12px"
    fontWeight: 600
    lineHeight: "16px"
    letterSpacing: "0.5px"
  mono-md:
    fontFamily: "Sarasa Mono"
    fontSize: "13px"
    fontWeight: 500
    lineHeight: "18px"
    letterSpacing: "0px"
rounded:
  none: "0px"
  sm: "4px"
  DEFAULT: "8px"
  md: "12px"
  lg: "20px"
  xl: "28px"
  full: "9999px"
spacing:
  gutter-xs: "4px"
  gutter-sm: "8px"
  gutter-md: "12px"
  gutter-lg: "16px"
  gutter-xl: "24px"
  section: "32px"
  page-margin: "16px"
components:
  compose-fab:
    backgroundColor: "{colors.neon-lime}"
    textColor: "{colors.on-neon-lime}"
    typography: "{typography.label-lg}"
    rounded: "{rounded.lg}"
    padding: "12px 24px"
  space-tab-selected:
    backgroundColor: "{colors.light-primary}"
    textColor: "{colors.light-on-primary}"
    typography: "{typography.label-lg}"
    rounded: "{rounded.md}"
    padding: "8px 16px"
  filter-chip-selected:
    backgroundColor: "{colors.neon-lime}"
    textColor: "{colors.on-neon-lime}"
    typography: "{typography.label-sm}"
    rounded: "{rounded.full}"
  memo-card-interactive:
    backgroundColor: "{colors.light-surface-container-lowest}"
    textColor: "{colors.light-on-surface}"
    typography: "{typography.body-md}"
    rounded: "{rounded.lg}"
    padding: "{spacing.gutter-lg}"
  pinned-badge:
    backgroundColor: "{colors.light-primary}"
    textColor: "{colors.light-on-primary}"
    typography: "{typography.label-sm}"
    rounded: "{rounded.none}"
    padding: "{spacing.gutter-xs}"
  unread-comment-action:
    backgroundColor: "{colors.neon-lime}"
    textColor: "{colors.on-neon-lime}"
    typography: "{typography.label-sm}"
    rounded: "{rounded.full}"
    padding: "4px 12px"
  info-level-1:
    backgroundColor: "{colors.light-primary}"
    textColor: "{colors.light-on-primary}"
    typography: "{typography.label-sm}"
    rounded: "{rounded.none}"
    padding: "4px 6px"
  info-level-2:
    backgroundColor: "{colors.light-surface-container}"
    textColor: "{colors.light-on-surface-variant}"
    typography: "{typography.label-sm}"
    rounded: "{rounded.none}"
    padding: "4px 6px"
  info-level-3:
    backgroundColor: "transparent"
    textColor: "{colors.light-outline}"
    typography: "{typography.label-sm}"
    rounded: "{rounded.none}"
    padding: "0px"
---

# Kubus Design System

## Overview

**Creative North Star: "Bauhaus Industrial"**

Kubus pairs the geometric rigor of Bauhaus poster grids with industrial neutrals and high-voltage accents. Memo cards, space filters and comment states should read at a glance without visual clutter.

Imported from the Google Stitch export `kubus_design_system.md`. This is the design target, not a description of the current Android implementation. Where an exported screen differs from the system document, the system document takes precedence.

**Key Characteristics:**
- Untinted neutral surfaces, Cobalt for structure and Chartreuse for action.
- Sarasa Mono for interface and memo text, including metadata and code.
- Rounded interactive controls and square informational elements.

## Colors

- **Electric Cobalt** anchors primary navigation, the active space, pinned markers and structural focus. Use the active scheme's `primary` and `on-primary` together.
- **Neon Chartreuse** highlights the New Memo action, active board filters and unread comments. It is `neon-lime` in the export and maps to `tertiary` in both schemes, with dark ink on top.
- **Untinted neutrals** separate the canvas, memo cards and Markdown blocks. Match each scheme's surface roles with the corresponding ink roles; do not invert light colors to make dark mode.

The `light-` and `dark-` prefixes distinguish the two imported Material role sets. Stitch does not specify how these static schemes interact with Kubus's Material You preference.

## Typography

Use **Sarasa Mono** throughout the app. Use SC by default, TC for Traditional Chinese, and J for Japanese, following the app's effective locale. Android supplies missing glyphs, including emoji. Use the mobile variants for compact display and large headlines. Interpret type measurements as scalable `sp` in Android, not fixed pixels.

Font source: [Sarasa Gothic 1.0.44](https://github.com/be5invis/Sarasa-Gothic/releases/tag/v1.0.44), unhinted TTCs. The bundled Regular and Bold collections retain the SC, TC, and J faces (upstream indices 13, 14, and 16, repacked as 0, 1, and 2) and share their unchanged OpenType tables.

## Layout

The mobile reference is 390 px wide, with a 4/8 px grid, 16 px page margins and 12–16 px card gutters. Align headers, filter rails and cards to the same grid. Translate spatial values to `dp`; the mock width is a reference, not a breakpoint. See the [app-shell brief](.impeccable/surfaces/app-shell.md) for adaptive Android behavior.

## Elevation & Depth

Use `surface` for the canvas. Raised memo cards sit one tonal step below floating context menus — interpolated between `surface-container-lowest` and `surface-container-low` (`#F6F6F6`) in light mode, and `surface-container` (`#222222`) in dark mode — so they remain clearly lighter than the canvas and embedded Markdown blocks (`surface-container-low`) while staying slightly softer than floating context menus. Floating context menus sit above cards as the topmost layer, using `#FFFFFF` in light mode and `surface-container-highest` (`#363636`) in dark mode, with zero drop shadows. Navigation, sheets, and neutral controls use `surface-container-lowest` in light mode and `surface-container-high` in dark mode. Use high-contrast color blocks and tonal separation for emphasis rather than decorative outlines or drop shadows.

## Shapes

Interactive controls, including buttons, tabs, filter chips, tappable cards and the compose FAB, use G2 squircle smoothing. Nest radii concentrically: inner radius = outer radius − padding, such as a 12 px track with 4 px padding around 8 px tabs. Informational badges, member initial tiles, Markdown blocks and read-only cards use square corners.

## Informational Hierarchy

Separate pure informational components into 3 levels according to importance, and enforce their visual order from top to bottom:

1. **Level 1 — Important (Frontmost):** Coloured background fill to emphasise (`primary` / `on-primary` for `PINNED`; `error-container` / `on-error-container` for sync conflict; `tertiary` / `on-tertiary` for unread comment count). Square corners. Placed frontmost at the top of the card or header.
2. **Level 2 — Medium (After Level 1):** Informational indicator with a neutral background fill (`surface-container`) and medium contrast (`on-surface-variant`), e.g. memo published Space. Square corners. Placed directly after Level 1 markers.
3. **Level 3 — Low (Near End / Bottom of Content):** Optional informational metadata with **no background fill** and **lower contrast** (`on-surface-variant` at ~72% alpha / `outline`, readable in both light and dark modes), e.g. tags, memo date, comment timestamp, and secondary visibility/author cues. Placed at the bottom of content.

## Motion & Micro-interaction

Button presses and tab switches use `state-change`: 120 ms, `ease-out`. FAB expansions and sheet entries use `surface-enter`: 240 ms, `cubic-bezier(0.2, 0, 0, 1)`. Surface exits use `surface-exit`: 160 ms, `cubic-bezier(0.3, 0, 1, 1)`. All three have zero delay. No decorative looping or pulsing. Respect Android's reduced-motion setting.

The New Memo action, tag controls, action buttons, and feed memo cards tighten their corners on press and restore them on release or cancellation, using Material 3 Expressive spring motion. Their size and position stay fixed.

## Voice & Content Strategy

- Write direct, practical, warm copy. Use sentence case for memo titles, board names and notifications; reserve uppercase monospace for compact labels such as `MD`, `PINNED` and `3 NEW`.
- Name actions with verbs, such as “Reply” or “Pin to board.” Use tabular numerals for timestamps and counts.

## Components

- **Buttons:** Rounded interactive silhouettes. The extended New Memo FAB uses Chartreuse with dark ink and an edit icon; avoid making secondary actions compete with it.
- **Tabs and navigation:** Cobalt marks the active destination or space. Use a neutral track for the space switcher and nest its selected tab with concentric corners.
- **Chips:** Use Chartreuse for selected board filters and neutral fill for inactive ones. A filter chip selects a filter; a static metadata tag is square and does not behave like a control.
- **Memo cards:** Tappable cards have rounded corners, a neutral fill and square status badges or Markdown blocks. Use square cards for read-only displays.
- **Badges and comment actions:** Use square labels for informational pin, privacy and unread states. The feed mockup shows a distinct rounded Chartreuse control when an unread count also opens the comments.

Component treatments above use the Stitch system and its exported feed examples. The separate `components/` sticker sheets mentioned in the source were not included in the export. Impeccable previews are design references only.

## Do's and Don'ts

- **Do** distinguish actions from status with shape, and convey state with more than color alone.
- **Do** maintain at least 48 × 48 dp touch targets and verify text contrast in both themes.
- **Don't** use decorative borders, shadows or motion where tone, shape or color already communicates hierarchy.
- **Don't** treat mockup navigation, sample data or prototype interactions as changes to Kubus product behavior.
