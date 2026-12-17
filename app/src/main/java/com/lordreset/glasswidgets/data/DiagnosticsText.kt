package com.lordreset.glasswidgets.data

/**
 * The Diagnostics dialog's copyable report as plain lines. Pure so it can be
 * unit tested; [updatedLabel] is the already formatted last-update time.
 */
fun diagnosticsLines(
    status: GlassesStatus?,
    projectedServiceAvailable: Boolean,
    updatedLabel: String,
): List<String> = listOf(
    "Device: ${status?.deviceName ?: "None reported"}",
    "Availability: ${availabilityLabel(status?.availability ?: GlassesAvailability.DISCONNECTED)}",
    "Battery: ${batteryLabel(status?.batteryLevel, status?.charging)}",
    "Audio: ${status?.audioDeviceNames?.joinToString(", ")?.ifBlank { null } ?: "None reported"}",
    "Capabilities: ${capabilityLabel(status?.capabilityNames.orEmpty()).ifBlank { "None reported" }}",
    "Imports: ${status?.glassesMedia?.size ?: 0} from glasses, ${status?.recentMedia?.size ?: 0} recent",
    "Projected service: ${if (projectedServiceAvailable) "Available" else "Not on this phone"}",
    "Updated: $updatedLabel",
)
