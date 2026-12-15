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

## Added after the port

Five additions, each in its own commit on top of the rewrite:

1. **Smart search** — accents fold (`gebede` finds `gebéd`), every word in the query must match at a
   word start (`heer lof`), and when nothing matches exactly a spelling-tolerant pass finds words one
   or two edits away (`hallelujah` finds `halleluja`, marked ≈). `SmartSearch` is pure and tested.
2. **Hymn of the Day** — a card on the Songs tab with one hymn picked for the day from everything
   installed. The pick is a pure function of the UTC day and the sorted song list, so it is the same
   hymn on every device for that day. Can be turned off in Settings › Reading.
3. **Sing-along** — the hymn one large verse at a time; tap the verse or Next, chips to jump,
   Previous to go back, text-size controls, screen kept awake. Opened from the hymn screen.
4. **Share and copy** — the hymn text (title, verses, bundle credit) to the system share sheet or the
   clipboard, through the `TextSharer` platform seam.
5. **Pitch pipe** — a starting note on the hymn screen: pick any of the twelve notes and hear it
   (equal-tempered sine tone through `TonePlayer`, Android `AudioTrack`); the choice is remembered.

## Planning services

The **Services** tab keeps named, once-off services planned ahead of time (the **My list** tab stays
for a quick ad-hoc list):

- Each service has a name, a date, an optional time and an optional note, plus its own ordered list
  of hymns (add through the number keypad or text search, reorder with the chevrons, remove with ×).
- Several services can share one day — e.g. "Sunday morning service" at 09:00 and "Sunday evening
  service" at 18:30. Services are ordered by date, then time (untimed last), then name; the list is
  split into **Upcoming** (today counts as upcoming) and **Past**.
- The list can be shared as text (name, date, time, note, numbered hymns) via the share icon.
- Editing a service changes its name, day, time or note without touching its hymns; deleting asks
  first. Removing a hymn bundle prunes its hymns from every service, and uninstalled hymns show as
  "Hymn no longer installed" until the bundle returns.

Everything is local, stored under the `serviceEvents` key in the same settings file; calendar and
time-format logic is pure Kotlin in `core/events` (day arithmetic, month grids, 24-hour time
normalisation) and covered by `EventsTest`.

## Sharing a service by QR code

A service (name, date, time, note and ordered hymn list) fits one QR code as compact text, so one
phone can show it and another can scan or share-import it:

- **Show the QR code** from a service's detail screen, then **Save image** (system document picker,
  PNG) or **Share image** (Android share sheet — WhatsApp, mail, nearby, …).
- **Scan a service QR code** with the camera from the Services tab header (or the empty-services
  button), or **share an image into Hymnbook** from another app; the app decodes the image with
  ZXing and offers the import dialog. The same service is never imported twice. If the code names a
  bundle you do not have installed, the dialog offers to download it.
- The payload is `HBK1:` followed by **base45** (the QR alphanumeric alphabet, 2 characters per
  11 bits) of a binary record with a 16-bit FNV-1a checksum: format byte, service fields, a table of
  bundle UUIDs (each 16 raw bytes, once, with its short name), then each hymn as its one-byte bundle
  index plus its 16-byte song UUID. Varints hold lengths, counts, and the time as minutes since
  midnight. Fifteen hymns across two bundles come to ~560 characters — a **QR version 15** code
  (77×77 modules) at error correction M; forty hymns still fit a version 23 (109×109) code.
- Encoding/decoding is pure Kotlin in `core/events/ServiceQr.kt` (`ServiceQrTest`); the image
  round-trip through the real renderer and decoder is checked in `QrRoundTripTest`.

## Not ported (yet)

- **Documents** — the server's document endpoints require a server-approved JWT (device access
  request flow); songs and bundles do not. The tab is omitted until that auth flow is ported.
- **ABC melody rendering and audio playback** — the melody editor/renderer (abcjs + Skia in the
  original) and the track-player audio files are not reimplemented; melodies are kept on the model
  for a later pass.
- **Donations, onboarding/tutorial, survey, Rollbar, deep links and auto-update** — store/analytics
  integrations that belonged to the original release pipeline.
