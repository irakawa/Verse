# Verse Design System

## Direction

Verse uses a calm, cinematic studio aesthetic: deep neutral surfaces, restrained glass, clear
hierarchy, and one deliberate focal effect per screen. It must never look like a stock Material
template, a neon interface, or a collection of unrelated visual effects.

## Color

The core palette stays neutral while the selected accent marks actions and active state.

| Token | Value | Purpose |
| --- | --- | --- |
| Void | `#08080C` | Root background |
| Obsidian | `#101016` | Primary surface |
| Raised | `#181820` | Elevated surface |
| Border | `#2A2A3A` | Low-contrast edge |
| Text secondary | `#8A8AAA` | Supporting text and icons |
| Text primary | `#E8E8F0` | Body text |
| Text emphasis | `#F5F5FF` | Headings and focused content |

Accent families are persistent enum values: Brass `#C9A84C`, Ocean `#4C7FC9`, Orchid `#8B5CF6`,
Ember `#E85D75`, and Sage `#10B981`. Brass is the default. Accent color is reserved for primary
actions, active state, progress, and small emphasis details.

## Typography

Use the Android system font throughout. Establish hierarchy with weight, size, line height, and
spacing. Do not introduce decorative serif or display fonts.

## Shape and spacing

Use 6, 8, 12, and 16 dp corner radii. Larger radii are reserved for intentionally circular or pill
controls. Use the shared `VerseSpacing` tokens instead of isolated spacing values.

## Motion

- Motion must be interruptible and respect the system animation setting.
- Animate transforms and opacity whenever possible.
- Use soft springs without repeated oscillation.
- Entrance reveals run once for the initially visible content and do not replay during scrolling.
- Visual behavior stays consistent across device tiers; performance tiers may change invisible
  memory budgets, not the visual identity.

## Signature elements

- Library: staged but quiet content reveal.
- Player: gently breathing artwork with a restrained accent glow while playing.
- Lyrics: a clear active line with subtle emphasis.
