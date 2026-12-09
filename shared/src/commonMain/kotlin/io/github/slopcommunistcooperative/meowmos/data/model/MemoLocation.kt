package io.github.slopcommunistcooperative.meowmos.data.model

import kotlin.math.abs
import kotlin.math.roundToLong
import kotlinx.serialization.Serializable

/** Matches the location metadata in the Memos API. */
@Serializable
data class MemoLocation(
    val placeholder: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
) {
    companion object {
        fun fromInput(placeholder: String, latitude: String, longitude: String): MemoLocation? {
            val location = MemoLocation(
                placeholder,
                latitude.trim().replace(',', '.').toDoubleOrNull() ?: return null,
                longitude.trim().replace(',', '.').toDoubleOrNull() ?: return null,
            )
            return location.takeIf { it.hasValidCoordinates }
        }
    }
}

val MemoLocation.hasValidCoordinates: Boolean
    get() = latitude.isFinite() && longitude.isFinite() &&
        latitude in -90.0..90.0 && longitude in -180.0..180.0

val MemoLocation.coordinatesText: String
    get() = "${formatFixed6(latitude)}°, ${formatFixed6(longitude)}°"

val MemoLocation.displayText: String
    get() = placeholder.trim().ifEmpty { coordinatesText }

private fun formatFixed6(value: Double): String {
    if (!value.isFinite()) return value.toString()
    val scaled = (value * 1_000_000.0).roundToLong()
    val sign = if (scaled < 0L) "-" else ""
    val absScaled = abs(scaled)
    val intPart = absScaled / 1_000_000L
    val fracPart = (absScaled % 1_000_000L).toString().padStart(6, '0')
    return "$sign$intPart.$fracPart"
}

/** A null change leaves metadata alone; a change containing null removes the location. */
data class MemoLocationChange(val value: MemoLocation?)
