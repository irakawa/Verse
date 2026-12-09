# Verse v0.2.0

Verse now changes with the season. This release gives the whole app a new look, rebuilds the
home-screen widget, and fixes a set of playback, lyrics and library problems.

## What changed

**Seasonal scenes.** Winter, Spring, Summer and Autumn each bring their own palette, drifting light
and a quiet particle atmosphere: snow, petals, fireflies and falling leaves. Winter is the default;
"Auto" follows the calendar, and Studio keeps the original look with its five accent colors. Every
scene has a dark and a light variant, and the effects can be switched off in Settings.

**A redesigned shell.** A floating dock carries the mini player and navigation, the library header
shows the scene and the date, and the player has a thin seek thread that grows under your finger.
Wide and landscape windows get a navigation rail and a two-pane player.

**A widget that belongs to the app.** The home-screen widget takes the colors and atmosphere of the
selected scene, has rounded corners on every Android version, and shows the correct play state.
Its buttons now work when the app is in the background or was closed.

**Lyrics you can trust.** LRC text stored in an unsynchronized lyrics tag is shown synchronized
instead of as raw time stamps. Embedded synchronized lyrics that do not fit the track length are
rejected. `.lrc` files saved as UTF-16 or Windows-1254 are read correctly, and searching inside
lyrics no longer depends on letter case for non-English letters.

**A sturdier library.**
- Rescanning no longer crashes on Android 11 and older with libraries above roughly 1,000 songs.
- Favorites, history and imported lyrics survive a removed SD card.
- Sorting and title search respect your language, so accented initials sort beside their base letter.
- The library is scanned once per session instead of on every rotation.
- Tagged DSD albums and artists are no longer merged into one entry.

**Playback.** The device's own decoders are used first and FFmpeg only where they are missing,
which lowers CPU use for common formats. Playback holds a wake lock while the screen is off.

**Safer file actions.** Editing tags no longer writes an "unknown" marker into your files, a failed
tag write restores the original file, and actions that cannot work on a file are hidden.

## Upgrading

Install over v0.1.0; playlists, favorites and history are kept. The library is reprocessed once on
the first launch.

## Install

1. Download `Verse-v0.2.0.apk` below.
2. When your phone asks, allow installing from this source.
3. Open the file and install. Verse needs Android 8.0 or newer.
4. Grant audio access so Verse can build your library. Extra file access is optional and used for
   DSD discovery and library editing.

For personal, lawful use only.
