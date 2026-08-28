# Verse Development Guide

## Architecture

Verse is a single-activity Android application written in Kotlin and Jetpack Compose. Presentation
code depends on ViewModels and use cases; use cases depend on repository interfaces; data and
playback implementations own Android framework integration. `PlayerConnection` is the single
application-level playback controller, and Room is the source of truth for library state.

## Core behavior

- `MediaScanner` combines MediaStore results, explicitly selected Storage Access Framework folders,
  and bounded file-system discovery for DSD files.
- `TagReader` collects metadata, embedded lyrics, synchronized lyrics, artwork information, and
  ReplayGain in one file read where possible.
- `LyricsRepositoryImpl` resolves imported, sidecar, and embedded lyrics without mutating the
  library during playback.
- `PlaybackService` owns the Media3 session. DSD containers are converted to PCM by the local
  extractor before entering the normal playback pipeline.
- Room migrations preserve playlists, favorites, custom ordering, statistics, and lyric offsets.
  Never replace a migration with destructive fallback for a released schema.

## Performance invariants

- Keep file and tag I/O off the main thread.
- Keep scanner traversal, parser input, retries, and temporary storage bounded.
- Avoid per-frame allocations in visualizers, lists, and playback progress.
- Use stable keys and content types in lazy lists.
- Do not introduce a second writer for playback volume; fades and ReplayGain share one owner.
- Preserve the baseline profile and R8 rules when moving entry points or reflection-loaded types.

## Privacy and permissions

Verse does not request `android.permission.INTERNET`. `RECORD_AUDIO` exists only because Android's
Visualizer API requires it to inspect the playback mix; Verse does not record microphone input.
Broad file access is optional and used for DSD discovery. File edits, trash operations, and ringtone
changes follow Android's user-confirmed permission flows.

## Verification

Run the release gate before publishing:

```bash
./gradlew testDebugUnitTest lintDebug testReleaseUnitTest lintRelease assembleRelease
```

Verify the final APK signature independently with Android SDK `apksigner`. Keep `local.properties`,
signing properties, keystores, APKs, app bundles, and machine-specific files outside version control.
