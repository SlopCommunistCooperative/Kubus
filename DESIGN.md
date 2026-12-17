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

<!-- impeccable:design-map -->
Name: Kubus — Bauhaus Industrial M3 Expressive
Colors: primary: electric-cobalt #0047FF; tertiary: neon-lime #B8FD4B; neutral: light-surface #EAEAEA; neutral: dark-surface #121212
Fonts: Sarasa Mono (display-lg, display-lg-mobile, headline-lg, headline-lg-mobile, headline-md, title-md, body-lg, body-md, label-lg, label-sm, mono-md)
Spacing: gutter-xs 4px, gutter-sm 8px, gutter-md 12px, gutter-lg 16px, gutter-xl 24px, section 32px, page-margin 16px
Radius: none 0px, sm 4px, DEFAULT 8px, md 12px, lg 20px, xl 28px, full 9999px
Info Hierarchy: Lv1 important (coloured fill, frontmost — e.g. pinned, conflict); Lv2 medium (neutral fill, medium contrast, after Lv1 — e.g. published space); Lv3 low (no background, lower contrast, bottom of content — e.g. tags, memo date).
North Star: "Bauhaus Industrial"
Don't:
- Don't use decorative borders, shadows or motion where tone, shape or color already communicates hierarchy.
- Don't treat mockup navigation, sample data or prototype interactions as changes to Kubus product behavior.
Do:
- Do distinguish actions from status with shape, and convey state with more than color alone.
- Do order pure informational components by importance (Lv1 frontmost, Lv2 after, Lv3 at the bottom of content).
- Do maintain at least 48 × 48 dp touch targets and verify text contrast in both themes.
Map: .impeccable/surfaces/app-shell.md (Android M3 Expressive); .impeccable/surfaces/ios-app-shell.md (iOS Liquid Glass)
Full: .impeccable/design-full.md (read a section when you need its detail)
