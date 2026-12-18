# Journal

Lessons earned while building GlassWidgets (see the build-android-material3 skill).

## 2026-12-14

- **AGP 9 + Kotlin 2.4 on the VM**: an existing project's pinned versions (AGP 9.4.1,
  Kotlin 2.4.21, Compose BOM 2026.11.01, Gradle 9.8.2) were all in the Gradle cache, so the
  first build worked with zero version archaeology. Copy the wrapper + version catalog from
  a known-good project instead of inventing numbers.
- **`AppWidgetHost` lives in `android.appwidget`**, not `android.app`. The compiler's
  "unresolved reference" cascaded into confusing "cannot infer type for R" errors.
- **Lint's `ContextCastToActivity`** fires on `LocalContext.current as Activity`; use
  `LocalActivity.current` from activity-compose 1.13.
- **Backup-rules lint**: `<exclude>` inside `<full-backup-content>` is only valid if the
  excluded path is under an included path. Narrowing includes to `sharedpref` made the
  file exclude illegal. Default includes + a single exclude is the clean form.
- **Delegated Compose state can't be smart-cast**: `if (payload != null) ... payload.label`
  fails for `var payload by mutableStateOf(...)`. Copy to a local `val` first.
- **`remember*` calls can't happen inside a non-composable lambda** (e.g. a click handler
  passed to a child). Hoist `rememberCoroutineScope()` next to the call site.
- **Emulator flakiness**: the headless Bloo17 emulator repeatedly dropped off adb
  mid-script (screencap came back blank white while the app UI tree was fully rendered).
  Verify rendering with `uiautomator dump` + pixel statistics instead of a single
  screencap; prefer real connected devices for screenshot evidence.
- **RemoteViews is not Compose**: widget layouts are limited to the RemoteViews view set,
  and `setImageViewUri` from a widget can't read app-private media without the launcher
  holding the permission. Push small thumbnails with `setImageViewBitmap`.
- **The real glasses API exists**: `androidx.xr.projected` (`ProjectedContext`,
  `ProjectedDeviceController`, `BatteryState`) plus `androidx.xr.runtime` (`XrDevice`)
  is the public Android XR path for Intelligent Eyewear; battery and charging come from a
  battery-state listener, presence from `isProjectedDeviceConnected`, availability from
  the `XrDevice` lifecycle. Don't hand-roll a BLE battery reader when the platform hands
  you the real one.
- **A phone can sit on a real user's screen**: adb UI automation on a personal device can
  land in whatever app the owner has open. Stop when the foreground changes unexpectedly;
  screenshots aren't worth hijacking someone's session.

## 2026-12-15

- **Reconnaissance beats guessing**: pulling `com.google.android.glasses.companion`'s APK and
  grepping its string table (`aapt2 dump strings`) revealed the real feature set - photo
  *and video* imports, `DCIM/Glasses` as the import destination, battery/charging/case
  wording, auto-import. The on-device `/sdcard/DCIM/Glasses/IMG_20261211_201712616.jpg`
  confirmed the folder. Mirror verified facts, not imagined ones.
- **Projected-device media**: `MediaStore.Images` and `MediaStore.Video` must be merged for a
  newest-first strip; `RELATIVE_PATH LIKE 'DCIM/Glasses%'` is the API 29+ way to isolate
  glasses imports (`DATA` on older releases). `loadThumbnail` works for video URIs too.
- **RemoteViews video badge**: a `FrameLayout` wrapper with an overlay `TextView` and
  `setViewVisibility` is the supported way to mark video tiles in a widget.
- **A personal phone isn't a test rig**: keyevents land in whatever app the owner has open.
  When the foreground changes unexpectedly, stop - use the app's own UI dump or a headless
  emulator instead of fighting the user for their screen.

### Verification run on the headless emulator

- Media tab end-to-end: pushed 2 JPEGs + an ffmpeg MP4 into `/sdcard/DCIM/Glasses`, then
  the UI showed **From the glasses: 3** and **Recent imports: 3**; tapping the video tile
  opened the system player ("0:00 / 0:03"), tapping an image opened the in-app viewer
  (`glass_1.jpg` + Share).
- Home-screen widget end-to-end: pin flow -> launcher "Add to home screen" -> widget bound
  in `dumpsys appwidget` and rendered with `–`, `Not connected`, the **▶** badge,
  `3 from glasses`, `↻ Refresh`. Tapping refresh changed `Updated 7:50 AM` to `7:51 AM`.
- Adaptive nav by bounds: 411dp -> bottom bar (`[267,2074][393,2200]`), 720dp -> end rail
  (`[966,1088][1038,1160]`), 960dp -> end rail (`[994,1133][1048,1187]`).
- Seeding MediaStore in tests: the `MEDIA_SCANNER_SCAN_FILE` broadcast is ignored on modern
  Android, but `content call --uri content://media --method scan_file --arg <abs path>`
  indexes pushed files. `content query --projection` takes real column names
  (`_display_name`, not `display_name`).

### December 16 session - companion look, real renders, verification

- Shipped v1.1.9 to v1.1.16: companion-style home/settings/media, real glasses
  renders from Google's own companion APK, notification history, media delete,
  view zoom, Quick Settings tile, launcher shortcuts, widget picker preview.
- End-to-end verified on the emulator before it broke: shortcut intents
  (`-e shortcut_action media|gemini`), notification history recording a real
  posted notification, media delete sheet, all accessibility audits (420dpi,
  960dp font 1.3, light and dark).
- Headless emulator repair: the SDK had TWO emulator installs - `emulator`
  (37.2.13, Oct) and `emulator-2` (37.3.10, Dec). The old one aborts or
  segfaults at startup on every modern image (gfxstream/lavapipe init), while
  37.3.10 boots Bloo17 fine. Fixed by swapping them: the working install now
  lives at `~/Android/Sdk/emulator` (old one kept as
  `emulator-37.2.13.broken`). If emulator startup crashes again, check
  `emulator -version` first.
- Samsung companion (`com.samsung.wearable.armanager`) support is implemented
  and only statically verified; it needs a Galaxy device.

### Emulator repair: wiped AVD data
After a long session of hard kills the Bloo17 guest data went corrupt
(launcher ANR loops right after boot, apps vanishing, adb offline). A
`-wipe-data` boot fixed it: the launcher came up healthy and installs worked.
The 960dp widget thumbnail taps still do not launch the app on a clean AVD
(works at 420dpi), so that is the launcher widget host, not stale state.

## 2026-12-17 - CI releases + in-app updater, end to end

The release pipeline now builds every APK in GitHub Actions and the app
updates itself from those releases. Things that broke on the way and now
live in the build-android-material3 skill:

- `android-actions/setup-android@v3` fails on current runners: it runs
  `sdkmanager tools`, a package that no longer exists. The runner image
  already has a licensed SDK - drop the action.
- CI signing failed with `KeytoolException: ... Tag number over 30 is not
  supported` and `Failed to read key  from store` (empty alias): the
  repository secrets were empty/corrupt. Re-set keystore/password/alias
  secrets from the known-good keystore via the sealed-box API.
- The in-app check showed "Couldn't reach GitHub" while the same URL worked
  with a token: the repo was private and unauthenticated requests get 404.
  Made ServerReset/GlassWidgets public (Adi approved) - all his other repos
  are public too.
- Debug-signed builds cannot update over release-signed ones
  (INSTALL_FAILED_UPDATE_INCOMPATIBLE). Verified the loop with a
  release-signed 1.1.89: Settings showed "v1.1.90 available", Download &
  install handed the APK to the system installer, and after Update
  `dumpsys package` reported versionName=1.1.90 versionCode=92.
