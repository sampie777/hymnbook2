# Hymnbook

A hymn book for Christian believers who want to carry their hymns with them. Pick the song
bundles your church sings; the app keeps them on the device, readable offline.

This branch (`kmp-rewrite`) is a rewrite of the React Native app in Kotlin Multiplatform +
Compose Multiplatform, on the architecture blueprint from the Kyllene client: a Compose-free
`core`, a domain-free `designsystem`, a `ui` module of screens and view models, and one thin
Android host. The look and feel (graphite surfaces, Geist type, one blue accent, pill buttons,
hairline cards) follows Kyllene's design system.

The React Native sources remain on `develop` (and upstream `sampie777/hymnbook2`).

## Modules

| Module | What it owns | May depend on |
|---|---|---|
| `androidApp` | Application, `MainActivity`, manifest, resources, seed bundles | `shared:ui` |
| `shared:ui` | `App()`, routes (a stack, no navigation library), screens, view models, `Words` | `shared:core`, `shared:designsystem` |
| `shared:designsystem` | tokens, theme, Geist fonts, Kyllene-style components (Button, Chip, Surface, Dialog, TextField, …) | Compose only |
| `shared:core` | models, `HymnTransport` + Ktor `HymnApi`, `CatalogueSession` (state + reducer), search, song list, history, settings, storage, Koin graph | Ktor, serialization, coroutines, Koin — never Compose |

The rules that carry the shape:

- **`core` has no Compose dependency** (tested headless with `:shared:core:jvmTest`).
- **`designsystem` has no domain types.**
- **State changes are pure reducers** over events: `CatalogueState.reduce`, `SongListState.reduce`,
  `HistoryState.reduce`; the sessions own the `StateFlow`, the scope and the persistence.
- **The network is behind `HymnTransport`**, so every session test runs with `FakeTransport` and an
  in-memory cache.
- **Settings are written by re-reading the stored value under a mutex** (`SettingsStore.update`), so
  two screens changing different fields cannot erase each other's change.
- **Platform seams are `expect`/`actual` or Koin bindings**: `platformModule` (HTTP engine, files,
  seed bundles), `KeepScreenOn`, `PlatformBackHandler`. There is no desktop, wear or Pebble host.

## Data

Bundles come from the public Hymnbook database at `jschedule.sajansen.nl`, the same backend the
original app uses (`GET /api/v1/songs/bundles`, `GET /api/v1/songs/bundles/{uuid}`). Songs and
bundles need no authentication. Three bundles ship in the APK (`assets/seed`) so a fresh install
works offline: Die Halleluja (AF), Psalms — Book of Praise 2010 (EN) and Skrifberyming (AF). The
bundle manager downloads, updates (by hash) and removes the rest.

On first run the seeds are copied into `filesDir/bundles`; settings, the song list and history live
in `filesDir/settings.json`. Nothing is sent to any server except the bundle requests.

## Build

```bash
export JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64
export ANDROID_HOME=$HOME/android-sdk
./gradlew :shared:core:jvmTest         # pure logic, no UI
./gradlew :androidApp:assembleDebug    # APK in androidApp/build/outputs/apk/debug/
```

`sdk.dir` goes in `local.properties` (untracked).

Tests:

- `:shared:core:jvmTest` — search scoring, verse labels, reducers, settings/song-list/history
  stores, and `CatalogueSession` with a fake transport (seeding, offline sync, install, update,
  failed download).
- `:shared:ui:testAndroidHostTest` — Robolectric renders the real app (real fonts, real Compose),
  drives Number search → hymn → add to list, and saves PNGs to `shared/ui/build/screenshots`.

## Not ported (yet)

- **Documents** — the server's document endpoints require a server-approved JWT (device access
  request flow); songs and bundles do not. The tab is omitted until that auth flow is ported.
- **ABC melody rendering and audio playback** — the melody editor/renderer (abcjs + Skia in the
  original) and the track-player audio files are not reimplemented; melodies are kept on the model
  for a later pass.
- **Donations, onboarding/tutorial, survey, Rollbar, deep links and auto-update** — store/analytics
  integrations that belonged to the original release pipeline.
