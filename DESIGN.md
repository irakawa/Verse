# Verse Design System

## Direction

Verse is a window onto the season outside. Every screen sits on one shared atmosphere: a tinted
sky, two slow pools of light, fine grain, and a sparse field of seasonal particles. Other local
players derive their identity from album-art color; Verse derives it from time of year. It must
never look like a stock Material template, a neon interface, or a collection of unrelated effects.

## Scenes

A scene is a palette plus its atmosphere. `ThemeScene` values are persisted and append-only.

| Scene | Night accent | Day accent | Particles |
| --- | --- | --- | --- |
| Studio | selected accent family | selected accent family | faint rising motes |
| Winter | Ice `#9AD0F5` | `#17588A` | snow in three depths |
| Spring | Leaf `#A8DC8C` | `#256126` | tumbling petals, rising pollen |
| Summer | Coral `#FF9A6C` | `#9E3212` | pulsing fireflies |
| Autumn | Burnt orange `#F09A5C` | `#863C0D` | turning leaves |
| Rain | Teal `#7FD6CF` | `#12605C` | thin slanted streaks |
| Aurora | Mint `#7CE8A8` | `#0C6147` | two slow light curtains, faint stars |
| Cosmos | Magenta `#F291CF` | `#962670` | twinkling stars, a rare meteor |

- **Winter** is the default scene on a fresh install.
- Winter has two tints, Ice and Violet (`#C4B0FF` night, `#5B3FA8` day); the choice is persisted as
  `WinterTint` and shown in Settings only while Winter is active.
- Rain, Aurora and Cosmos are moods, not seasons: Auto never selects them.
- **Auto** follows the calendar with meteorological seasons: December to February is Winter,
  March to May Spring, June to August Summer, September to November Autumn.
- Every scene has a night and a day palette; the Dark / Light / System mode picks between them.
- The five accent families (Brass, Ocean, Orchid, Ember, Sage) apply to Studio only. Seasonal
  scenes own their accent.
- All text and accent pairs meet WCAG AA (4.5:1) against their scene's primary surface.
- Surfaces are tinted toward the scene hue; no scene uses a neutral gray or pure black.

## Atmosphere

- One `Atmosphere` layer lives behind the navigation graph; screens draw on a transparent
  background. Sheets, dialogs and the dock stay opaque or glass so text never competes with it.
- Particles are stateless functions of time drawn in a single canvas. They allocate nothing per
  frame, never trigger recomposition, and stop when the activity is not resumed.
- Counts stay low (12 to 54) and alpha stays below 0.7 so the field reads as weather, not confetti.
- "Atmosphere effects" in Settings removes particles and freezes the light. The system
  "remove animations" setting freezes them as a still frame.
- Scene changes cross-fade colors over 600 ms and particles over 700 ms.

## Typography

Use the Android system font throughout. Establish hierarchy with weight, size, line height, and
spacing. Do not introduce decorative serif or display fonts.

## Shape and spacing

Use 6, 8, 12, and 16 dp corner radii. The floating dock uses 24 dp; fully round shapes are
reserved for the play control, dock tabs and the seek thumb. Use the shared `VerseSpacing` tokens
instead of isolated spacing values.

## Motion

- Motion must be interruptible and respect the system animation setting.
- Animate transforms and opacity whenever possible.
- Use soft springs without repeated oscillation.
- Entrance reveals run once for the initially visible content and do not replay during scrolling.
- Visual behavior stays consistent across device tiers; performance tiers may change invisible
  memory budgets, not the visual identity.

## Signature elements

- Library: an almanac line above the title names the scene and today's date.
- Shell: one floating dock carries the mini player and the two destinations.
- Player: a thin seek thread whose thumb grows under the finger, breathing artwork, and the
  scene's particles drifting over the blurred cover.
- Lyrics: a clear active line with subtle emphasis.

## Layout

- Compact width: dock at the bottom. Wider windows: navigation rail, dock reduced to the mini
  player and capped at 560 dp.
- When the player is wider than tall it splits into artwork or lyrics on one side and controls on
  the other.
- Album grids are adaptive (156 dp minimum cell), not a fixed column count.
