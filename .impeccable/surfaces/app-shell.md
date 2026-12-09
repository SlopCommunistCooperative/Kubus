# Surface Brief: Kubus App Shell & Core Screens

<!-- impeccable:surface-brief 1 -->

## Mode

operate

## Direction contract

- **FORM:** `seed: none (pinned)` · “Kubus — Bauhaus Industrial M3 Expressive.” The [390-unit Figma frames](https://www.figma.com/design/w7rj33Am2OsWtsvLAVttEm/Memos) and [DESIGN.md](../../DESIGN.md) specify the compact layout and tokens.
- **THESIS:** Three destinations: Memos, Gallery, and Me. Use a navigation rail at widths of 600 dp or more.
- **OWN-WORLD:** Neutral tonal surfaces, Cobalt for navigation and active spaces, Chartreuse for compose and unread comments. Locale-matched Sarasa Mono carries UI text, prose, code, and metadata. Interactive controls have rounded squircle corners; static labels and read-only blocks stay square. Pure informational components follow a 3-level visual hierarchy: Lv1 coloured fill frontmost (pinned, conflict), Lv2 neutral fill with medium contrast after (published space), and Lv3 no-background lower-contrast metadata at the bottom of content (tags, memo date).
- **STORY:** Pick a Space to read its shared timeline or return to Personal, filter by tag, compose with one tap, and continue the conversation below the memo. Gallery organizes actual attachments; Me groups the account, backend, and family controls.
- **FIRST VIEWPORT:** The Kubus mark and circular search frame the feed header. The Cobalt space switcher sits above the Lime filter rail and white 20 dp cards. Memo cards place Lv1 pinned/conflict badges and Lv2 space badges at the top, and Lv3 tags and timestamps at the bottom of content. The compose action floats above the compact bar. Detail views present a unified comment thread card with context-menu editing. The editor and comment sheets use inset white Write/Preview selection; their action dock stays above the keyboard.
- **RISKS & GUARDRAILS:** Preserve native insets, adaptive navigation, and real actions. Dark mode keeps the same hierarchy. Mockup people, sizes, roles, and server metadata are not production data.
