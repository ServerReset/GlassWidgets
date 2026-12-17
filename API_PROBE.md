# Projected SDK API probe

Source: `androidx.xr.projected:projected:1.0.0-alpha15` (AAR in the Gradle cache),
inspected with `javap` and Kotlin metadata. The glasses run Android XR's
"projected" mode: the phone hosts the app, the eyewear is the projected device.

## Usable from a third-party app (public)

| Class | What it offers | Used by GlassWidgets |
|---|---|---|
| `ProjectedContext` | create projected/host contexts, `isProjectedDeviceContext`, `getProjectedDeviceName`, `createProjectedActivityOptions`, `isProjectedDeviceConnected(...): Flow<Boolean>` | yes - camera context, connection flow (v1.1.80) |
| `ProjectedDeviceController` | `capabilities`, `audioDevices`, `addBatteryStateChangedListener`, `close` | yes - battery, audio devices, capabilities |
| `BatteryState` | `batteryLevel`, `isCharging` | yes (one-shot reads) |
| `ProjectedActivityCompat` | projected permissions, `projectedInputEvents` | no - input needs the glasses |
| `ProjectedDeviceLifecycle` | device lifecycle observer | indirectly via `XrDevice` |
| `ProjectedDeviceCapabilityProvider` | capability discovery | indirectly |

## Internal to the library (not usable by third-party apps)

These appear in the bytecode but are marked `internal` in Kotlin metadata, so an
app cannot reference them (compile error: "Cannot access ... it is internal in file"):

- `EngagementModeClient` (audio/visuals engagement flags)
- `ProjectedDisplayController` (+ `PresentationMode`, layout flags)
- `ProjectedInputEvent` (+ `ProjectedInputAction`)
- `TrampolineRequestPermissionsOnHostActivity`

## Not yet exercisable without the eyewear

- Live battery updates (`addBatteryStateChangedListener`)
- Projected input events
- Display presentation modes

The connection `Flow` was the one remaining capability that could be built
blind, and it shipped in v1.1.80 (the app refreshes when the glasses connect).
Everything else on this list needs the glasses connected or a device that
reports them.
