# Verse

A private, offline music player for the music already on your Android device. It scans your local
library, plays lossless and DSD audio, follows synchronized lyrics and keeps every bit of listening
data on the phone. No ads, no account and no Internet permission.

Android app, Kotlin + Jetpack Compose.

## What it does

Verse turns the audio files on your phone into a full music library. It reads their tags and artwork,
organizes them by song, album, artist, genre and folder, and plays them through a persistent Media3
session. Embedded or sidecar lyrics follow the song in real time, and library edits stay local.

## Features

- Plays common Android audio formats through Media3, with ReplayGain support and an FFmpeg decoder.
- Reads DSD (`.dsf` and `.dff`) files, including DST-compressed DFF audio.
- Displays synchronized LRC and ID3 SYLT lyrics, unsynchronized lyrics, and imported `.lrc` files.
- Organizes songs by album, artist, genre and folder, with favorites, playlists, a reorderable queue,
  global search and configurable sorting.
- Includes an equalizer, visualizer, sleep timer, playback speed, home-screen widget and launcher
  shortcuts.
- Changes with the season: winter, spring, summer and autumn scenes follow the calendar or can be
  picked by hand, alongside Rain, Aurora and Cosmos. Each has a night and a day palette and a quiet
  particle atmosphere.
- Tracks listening statistics and builds smart lists such as recently played, most played and never
  played.
- Edits tags and artwork, shares lyric cards, creates and restores local backups, and moves supported
  deletions to Android's trash.
- Classifies local audio with bounded on-device heuristics and shows the confidence level instead of
  presenting an uncertain result as fact.
- Works without an account, advertising, analytics or network access. The app does not request the
  Android Internet permission.

## Build

Needs JDK 17 and the Android SDK (compileSdk 36).

```bash
./gradlew testDebugUnitTest   # tests
./gradlew lintDebug           # Android lint
./gradlew assembleDebug       # debug APK, no signing key required
```

### Signing a release

Signing credentials are not committed. Copy the template and fill it in:

```bash
cp keystore.properties.example keystore.properties
./gradlew testReleaseUnitTest lintRelease assembleRelease
```

Without that file the release build still runs, but the APK is unsigned. `keystore.properties`,
`*.keystore`, `*.jks`, `local.properties`, APKs and app bundles are git-ignored. Keep your signing
key backed up somewhere private; losing it prevents future updates from being installed over the
same app.

## Disclaimer

Verse is for personal, lawful use of audio you are allowed to access. It hosts, downloads and
streams no media of its own.

Some actions require broad Android permissions because of platform restrictions:

- **Audio and file access.** Verse needs access to audio files to build the library. DSD files are
  not classified as media by Android, so finding them outside folders you explicitly select can
  require “All files access.” The rest of the player remains usable without it.
- **Microphone permission.** Android's system visualizer API requires `RECORD_AUDIO` to inspect the
  current playback mix. Verse does not record microphone input and has no Internet permission.
- **File and system changes.** Editing tags, changing artwork, moving songs to trash and setting a
  ringtone may open an Android confirmation screen or require a dedicated system permission.

Library paths, playlists, favorites, lyrics and listening history remain on the device unless you
explicitly export a backup or share generated content.

## License

MIT, see [LICENSE](LICENSE). Third-party components are listed in
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
