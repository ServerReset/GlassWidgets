# The status widget

## Layout

`res/layout/widget_glasses_status.xml` is a plain `LinearLayout` of RemoteViews-supported
views only (TextView, ImageView, ProgressBar). RemoteViews cannot host Compose or custom
views, so:

- the battery bar is a `ProgressBar` with static tints,
- the refresh action is a `TextView` with a click `PendingIntent` to `WidgetRefreshReceiver`,
- photo slots are `ImageView`s filled with small thumbnails (`setImageViewBitmap`).

## Why thumbnails, not URIs

`setImageViewUri` would make the launcher load the photo, but the launcher process does not
hold the app's media permission, so the image would fail to decode. The widget therefore
loads 160 px thumbnails itself and pushes bitmaps. The RemoteViews transaction is capped by
the binder limit, so 3 × 160 px is deliberate.

## Update path

1. `AppWidgetProvider.onUpdate` → `goAsync()` → IO coroutine (the receiver has ~10 s).
2. `ProjectedGlassesRepository.load()` reads the real glasses state: presence and name from
   `ProjectedContext`, lifecycle from `XrDevice`, battery and audio devices from
   `ProjectedDeviceController`, imports from MediaStore.
3. `GlassesWidgetUpdater.buildViews()` renders and pushes to every widget id.

The refresh chip broadcasts to `WidgetRefreshReceiver`, which triggers the same path.

## Testing the widget

- Place it from the launcher's widget picker, or tap **Add status widget** in the app
  (uses `requestPinAppWidget`; the launcher may show a confirmation).
- `adb shell dumpsys appwidget | grep glasswidgets` shows the bound widget ids.
- With the glasses disconnected the widget must show `–`, `Not connected` and placeholder
  photo tiles; that is the honest state, not an error.
