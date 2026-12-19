# Surface Brief: Kubus iOS App Shell & Core Screens

<!-- impeccable:surface-brief 1 -->

## Mode

operate

## Direction contract

- **FORM:** `seed: none (pinned)` · “Kubus Color System × iOS 26/27 Liquid Glass.” Retains Kubus's high-contrast brand palette from [DESIGN.md](../../DESIGN.md) (`electric-cobalt #0047FF`, `neon-lime #B8FD4B`, neutral tonal surfaces `#EAEAEA` / `#121212`) while delegating navigation chrome, toolbars, sheets, and interactive controls to native SwiftUI Liquid Glass (`TabView`, `NavigationStack`, `.glassEffect`, `GlassEffectContainer`, `.buttonStyle(.glass)` / `.buttonStyle(.glassProminent)`).
- **THESIS:** Three primary tabs — **Memos**, **Gallery**, and **Me** — plus the native detached trailing **Search** tab (`Tab(value: .search, role: .search)`) using iOS 26/27 floating Liquid Glass `TabView` (`.tabBarMinimizeBehavior(.onScrollDown)`) on iPhone and adaptive sidebar on iPad.
- **OWN-WORLD:** Clear separation between **Liquid Glass Chrome** and **Opaque Content Canvas**:
  - **Floating Chrome (Liquid Glass):** Tab bar (with detached native Search button), the single `.glassProminent` Neon Lime `#B8FD4B` / `#141414` `New Memo` button in `.topBarTrailing` (no toolbar Sync button or top-left syncing spinner; refresh via pull-to-refresh or re-tapping the Memos tab at top), Space switcher pill, and editor accessory dock use native Liquid Glass refraction.
  - **Content Layer (Opaque Tonal Surfaces):** Scrollable memo cards (`#FFFFFF` Light / `#1A1A1A` Dark over `#EAEAEA` / `#121212` canvas), detail prose, and comment threads stay opaque — never apply glass over scrolling prose.
  - **Shape & Color Grammar:** Cobalt (`#0047FF` Light / `#95A6FD` Dark) marks active Space & navigation accents; Neon Lime (`#B8FD4B`) marks Compose, active filter chips, and unread comment pills; pinned/status badges stay crisp square (`0–4pt`) while interactive controls use native Capsule/squircle glass.
  - **Typography:** Uses system SF / SF Mono (with optional bundled Sarasa Mono for prose/code) respecting iOS Dynamic Type and legible contrast in both Light and Dark modes.
- **STORY:** Pick a Space from the floating glass switcher to read its shared timeline or return to Personal, filter by feed-scoped AST-extracted tags, compose with one tap on the top-right Lime glass action, search across Personal memos, Space memos, archived memos, and attachments from the detached bottom Search tab, and continue discussions inline or in native `.sheet` comment drawers. Gallery organizes attachments with native QuickLook; Me groups accounts, sync health, and preferences in native inset grouped `Form`.
- **FIRST VIEWPORT:** Native `NavigationStack` header with Kubus title, a single Neon Lime `New Memo` glass action in `.topBarTrailing`, and floating Liquid Glass Space switcher above feed-scoped tags and a clean tonal feed of memo cards. The detached Search circle sits cleanly beside the floating Liquid Glass tab bar without obscuring content.
- **RISKS & GUARDRAILS:**
  - Never hardcode opaque backgrounds over standard navigation bars, tab bars, or sheets (breaks Liquid Glass lensing and scroll-edge effects).
  - Never apply `.glassEffect` directly to scrolling list rows or long Markdown bodies.
  - Enforce the `verify-memo-destination` invariant via `:shared`'s `MemoDestinationStateMachine` so the iOS editor never saves before a remembered Space is resolved.
  - Maintain ≥ 44 × 44 pt touch targets and WCAG AA contrast for `#141414` on `#B8FD4B` and `#FFFFFF` on `#0047FF`.
