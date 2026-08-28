# Verse Product Definition

## Purpose

Verse is a private, advertising-free Android music player for files owned by the user. It combines
a powerful local library with a focused now-playing experience and works without Internet access.

## Audience

Verse is designed for people who keep their music collection on their phone, care about lyrics and
lossless formats, and want direct control over sorting, playlists, metadata, and playback behavior.
It supports devices from Android 8.0 onward and must remain responsive on mid-range hardware.

## Product principles

1. Performance is the foundation. Scrolling, playback, and navigation must remain responsive.
2. Privacy is structural. The app has no account, analytics, advertising, or Internet permission.
3. Local ownership is explicit. The user's files, playlists, history, and settings stay on-device
   unless the user deliberately exports or shares them.
4. State has one source of truth: UI to ViewModel to use case to repository to data source.
5. Motion is restrained, interruptible, and respectful of system accessibility settings.
6. Missing capabilities and uncertain classifications are reported honestly instead of simulated.

## Out of scope

- Streaming catalogs, social features, cloud synchronization, and server-side recommendations.
- Automatic online lyric or artwork downloads.
- Play Store services, Firebase, and Google account integration.
