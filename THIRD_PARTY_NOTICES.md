# Third-party notices

Verse is built with open-source software. The dependency versions used by a particular build are
defined in [`gradle/libs.versions.toml`](gradle/libs.versions.toml) and resolved by Gradle.

- Android Gradle Plugin, AndroidX, Jetpack Compose, Media3, Room, Hilt, Glance and related Google
  libraries — Apache License 2.0.
- Kotlin, Kotlin coroutines and KSP — Apache License 2.0.
- Coil — Apache License 2.0.
- Haze — Apache License 2.0.
- Compose Reorderable — Apache License 2.0.
- JAudioTagger — GNU Lesser General Public License.
- Jellyfin Media3 FFmpeg Decoder — GNU General Public License v3.0. Its bundled FFmpeg components
  remain subject to the licenses selected by that upstream build. A distributed APK containing
  this decoder must comply with those terms even though Verse's own source is MIT-licensed.
- JUnit — Eclipse Public License 1.0.

These components remain subject to their own copyright notices and license terms. This summary is
provided for convenience and does not replace the license text distributed by each dependency.
