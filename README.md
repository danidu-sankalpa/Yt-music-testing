# Yt-music-testing

A small Android test app (Kotlin + Jetpack Compose) that searches YT Music and plays songs in a native player. No WebView, all UI is native.

## Screens

1. **Search**: search box, results list, mini player at the bottom.
2. **Now Playing**: artwork, title, seek bar, previous / play-pause / next.

## How it works

- `YtMusicSource` uses [NewPipe Extractor](https://github.com/TeamNewPipe/NewPipeExtractor) to search YT Music songs and to get the audio stream URL of a song.
- `PlaybackService` runs a Media3 ExoPlayer in a media session, so playback continues in the background with a notification. Stream URLs are resolved just before each song loads.
- `PlayerViewModel` talks to the service through a `MediaController`.

## Build

Every push to `main` builds a debug APK in GitHub Actions. Download it from the latest [Release](../../releases/latest) or from the workflow run's artifacts.

Local build: open in Android Studio, or run `gradle :app:assembleDebug` (JDK 17).

## Notes

- NewPipe Extractor is unofficial and scrapes YouTube. It can break when YouTube changes, and it is against YouTube's Terms of Service. This project is for personal testing only.
- NewPipe Extractor is GPL-3.0, so if this app is ever distributed, it has to be GPL-3.0 too.
