package com.example.data.model

import java.util.Locale
import kotlin.math.roundToInt

enum class VolumeUnit(val shortLabel: String, val fullLabel: String) {
    ML("ml", "Milliliters (ml)"),
    FL_OZ("fl oz", "Fluid Ounces (fl oz)");

    companion object {
        private const val ML_PER_FL_OZ = 29.5735f

        fun fromStorage(name: String?): VolumeUnit {
            return entries.firstOrNull { it.name == name } ?: ML
        }

        fun mlToFlOz(ml: Int): Float = ml / ML_PER_FL_OZ

        fun flOzToMl(flOz: Float): Int = (flOz * ML_PER_FL_OZ).roundToInt().coerceAtLeast(0)

        fun formatValue(ml: Int, unit: VolumeUnit): String {
            return when (unit) {
                ML -> String.format(Locale.getDefault(), "%,d", ml)
                FL_OZ -> {
                    val oz = mlToFlOz(ml)
                    val rounded = (oz * 10f).roundToInt() / 10f
                    if (rounded % 1f == 0f) {
                        String.format(Locale.getDefault(), "%.0f", rounded)
                    } else {
                        String.format(Locale.getDefault(), "%.1f", rounded)
                    }
                }
            }
        }

        fun formatWithUnit(ml: Int, unit: VolumeUnit): String {
            return "${formatValue(ml, unit)} ${unit.shortLabel}"
        }
    }
}

enum class DrinkType(val displayName: String) {
    WATER("Water"),
    SPARKLING("Sparkling"),
    HERBAL_TEA("Herbal Tea"),
    ELECTROLYTE("Electrolyte");

    companion object {
        fun fromStorage(name: String?): DrinkType {
            return entries.firstOrNull { it.name == name } ?: WATER
        }
    }
}

data class DrinkPreset(
    val id: String,
    val label: String,
    val amountMl: Int,
    val drinkType: DrinkType
)

object DefaultPresets {
    val items = listOf(
        DrinkPreset("glass", "Small Glass", 200, DrinkType.WATER),
        DrinkPreset("cup", "Cup", 250, DrinkType.WATER),
        DrinkPreset("bottle", "Bottle", 500, DrinkType.WATER),
        DrinkPreset("flask", "Large Flask", 750, DrinkType.WATER)
    )
}
