---
description: Kubus Android tonal surface and expressive motion guardrails
---

# Kubus UI & Motion Guardrails

- **No decorative drop shadows**: Keep `shadowElevation = 0.dp` on cards, floating bars, FABs, and context menus; communicate depth through the tonal surface ladder (`menuSurface` > `cardSurface` > `surfaceContainerLow` > `surface`).
- **Concentric press morphing**: When a button inside a pill container tightens its corners on press, animate the container's adjacent corners in lockstep so `outerRadius = innerRadius + padding`.
- **Shared-element transitions (`SharedBackground`)**: Keep transitions scalable via `SharedBackgroundSpec` (asymmetric curved arcs, fast color/content crossfade, continuous additive return bounce, and snapped bounds once settled).
