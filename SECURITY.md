# Security Policy

## Reporting a vulnerability

Please use GitHub's private vulnerability reporting feature for this repository.
Do not include credentials, private media, device paths or personal data in a
public issue.

## Secrets

Release keystores, signing passwords, `keystore.properties`, `local.properties`
and generated APK/AAB files must not be committed. If signing material is exposed,
revoke or rotate it before publishing another release.

## Data handling

Verse is designed to operate without network access. File paths, playlists,
favorites, lyrics and playback history remain on the device unless the user
explicitly exports a backup or shares generated content.
