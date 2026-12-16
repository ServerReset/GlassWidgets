# GlassWidgets

A real companion for the **Google Intelligent Eyewear** (Android XR glasses). The glasses
have no screen, so GlassWidgets puts their live state on your phone: a home-screen widget
and a small dashboard.

Everything comes from real sources on the phone:

- **Battery** (`BatteryState`): level and charging state from Android XR's projected
  service via `ProjectedDeviceController`. When the glasses are not connected the widget
  shows `–`, never a made-up number.
- **Connection / availability**: `ProjectedContext.isProjectedDeviceConnected` and the
  `XrDevice` lifecycle (`Connected`, `In use`, `Not connected`), plus the projected
  device's own name.
- **Photo and video imports**: the newest photos and videos in the phone's media store,
  with a dedicated **From the glasses** section for everything in `DCIM/Glasses` (where
  Google's glasses companion imports them - verified on a Pixel 9).
- **Audio devices**: the glasses' own audio endpoints as reported by the SDK.
- **Camera and speech**: Capture takes a photo with the glasses camera through a
  projected CameraX provider; Listen transcribes speech from the glasses mic and can
  hand the transcript to Gemini.
- **Intelligence**: Ask Gemini hands the request to the Gemini app
  (`com.google.android.apps.bard`) - the eyewear itself has no assistant API.
- **Video**: imported videos play in-app.
- **Core settings**: eyewear settings are owned by the companion app, so the app
  links straight into it instead of pretending to toggle hardware. It finds whichever
  companion is installed: Google's `com.google.android.glasses.companion` on Pixel or
  Samsung's "Glasses" app (`com.samsung.wearable.armanager`) on Galaxy.

## Design

The home screen mirrors Google's own Glasses companion app: a real product render of the
eyewear (the same art Google ships in `com.google.android.glasses.companion`), the device
name, battery and availability, an imported-media carousel with **View all**, and grouped
settings rows (Camera, AI assistants, Notifications, Advanced features, Accessibility,
Find my glasses, Tips, Store, Diagnostics, Reset, Software update, About glasses).
Rows we cannot own deep-link into Google's companion app instead of faking toggles.

Material 3 Expressive throughout: `MaterialExpressiveTheme` with `MotionScheme.expressive()`,
a wavy battery indicator (`LinearWavyProgressIndicator`), the expressive `LoadingIndicator`
while refreshing, a slowly rotating shape motif from `MaterialShapes` behind the eyewear
hero, cookie-shaped battery badge and media tiles, and a `SplitButtonLayout` for widget
actions. All icons are Google Material icons.

## Screens

| Status | Media | Widget |
|---|---|---|
| Glasses picture, battery, availability, latest imports | From the glasses + recent imports, photo viewer, video handoff | 4×3 home-screen widget: battery, availability, imports with video badges, refresh |

Screenshots live in `screenshots/`.

## Real-device behaviour

The glasses must be connected to the host phone for live data. On a phone without the
glasses nearby, the app shows the real disconnected state. `com.google.android.feature.XR_PROJECTED`
is the phone feature the projected service needs.

## Build

Needs JDK 17 and an Android SDK (compileSdk 37):

```sh
ANDROID_HOME=$HOME/Android/Sdk ./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleRelease
```

Release signing uses environment variables; the keystore never lives in the tree:

```sh
export GLASSWIDGETS_STORE_FILE=/path/to/release.jks
export GLASSWIDGETS_STORE_PASSWORD=...
export GLASSWIDGETS_KEY_ALIAS=glasswidgets
export GLASSWIDGETS_KEY_PASSWORD=...
```

## Dependencies

- `androidx.xr.runtime:runtime:1.1.0-alpha03`
- `androidx.xr.projected:projected:1.0.0-alpha15`
- `androidx.camera:camera-core / camera-camera2 / camera-lifecycle:1.7.0`

## Architecture

```
app/src/main/java/com/lordreset/glasswidgets/
  MainActivity.kt / GlassWidgetsApp.kt   Compose shell, adaptive nav, keyboard shortcuts
  GlassWidgetsViewModel.kt              Live status + settings + widget pinning
  data/
    GlassesModels.kt                    GlassesStatus, availability, media model
    ProjectedGlassesRepository.kt       Android XR projected service: presence, name,
                                        lifecycle, battery, audio devices
    MediaRepository.kt                  Photos + videos from MediaStore, DCIM/Glasses filter
    StatusFormatting.kt                 Pure labels + slot padding + staleness (unit-tested)
    SettingsStore.kt                    Theme/font/dynamic colour
  widget/
    GlassesStatusWidget.kt              AppWidgetProvider (30 min periodic + on demand)
    GlassesWidgetUpdater.kt             RemoteViews builder
    WidgetRefreshReceiver.kt            Refresh chip
  ui/                                   Material 3 Expressive theme, adaptive layout, screens
```

## Permissions

- `READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` (13+) or `READ_EXTERNAL_STORAGE` (≤ 12): the
  imports strip and the From-the-glasses gallery.
- `CAMERA`: glasses camera capture through the projected context.
- `RECORD_AUDIO`: speech recognition from the glasses microphone.

## Known limits

- There is no public API for a third-party app to change eyewear settings; the app opens
  the real companion app instead.
- Widget refresh is bounded by Android's 30-minute `updatePeriodMillis`; the refresh chip
  and opening the app update immediately.
