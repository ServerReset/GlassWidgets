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
