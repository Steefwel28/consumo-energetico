package com.steefwel28.consumoenergetico.domain.rtca

import com.steefwel28.consumoenergetico.core.signature.CraftedBy

/** Tipo de equipo verificado contra la normativa panameña. */
enum class RtcaEquipmentType { INVERTER_MINISPLIT, WINDOW_ROOM }

/** Resultado del verificador de la etiqueta amarilla. */
data class RtcaCompliance(
    val type: RtcaEquipmentType,
    val btuPerHour: Double,
    val efficiency: Double,
    val minEfficiency: Double,
    val minWtPerWe: Double,
    /** ((equipo - mínimo) / mínimo) × 100; negativo cuando no cumple. */
    val savingsOverNormPercent: Double,
    val passes: Boolean,
)

/**
 * Verificador de mínimos legales de la etiqueta amarilla en Panamá.
 *
 * - RTCA 23.01.78:20 (minisplit Inverter): SEER 16 por debajo de
 *   21,300 BTU/h y SEER 15 desde 21,300 BTU/h en adelante.
 * - COPANIT 507:2017 (ventana / cuarto frío): EER 10.9.
 *
 * Los equivalentes `Wt/We` son los valores oficiales impresos en la
 * tarjeta amarilla (4.68, 4.39 y 3.19).
 */
@CraftedBy("steefwel28")
object RtcaLabelVerifier {

    /** Umbral de capacidad del minisplit Inverter en BTU/h. */
    const val INVERTER_SPLIT_THRESHOLD_BTU = 21_300.0

    /** RTCA 23.01.78:20 — SEER mínimo para minisplit Inverter < 21,300 BTU/h. */
    const val MIN_SEER_SMALL_INVERTER = 16.0
    const val MIN_SEER_SMALL_WT_PER_WE = 4.68

    /** RTCA 23.01.78:20 — SEER mínimo para minisplit Inverter >= 21,300 BTU/h. */
    const val MIN_SEER_LARGE_INVERTER = 15.0
    const val MIN_SEER_LARGE_WT_PER_WE = 4.39

    /** COPANIT 507:2017 — EER mínimo para ventana o cuarto frío. */
    const val MIN_EER_WINDOW = 10.9
    const val MIN_EER_WINDOW_WT_PER_WE = 3.19

    fun verify(type: RtcaEquipmentType, btuPerHour: Double, efficiency: Double): RtcaCompliance {
        require(btuPerHour > 0.0) { "La capacidad debe ser mayor que cero BTU/h." }
        require(efficiency > 0.0) { "La eficiencia debe ser mayor que cero." }
        val minEfficiency: Double
        val minWtPerWe: Double
        when (type) {
            RtcaEquipmentType.WINDOW_ROOM -> {
                minEfficiency = MIN_EER_WINDOW
                minWtPerWe = MIN_EER_WINDOW_WT_PER_WE
            }
            RtcaEquipmentType.INVERTER_MINISPLIT ->
                if (btuPerHour < INVERTER_SPLIT_THRESHOLD_BTU) {
                    minEfficiency = MIN_SEER_SMALL_INVERTER
                    minWtPerWe = MIN_SEER_SMALL_WT_PER_WE
                } else {
                    minEfficiency = MIN_SEER_LARGE_INVERTER
                    minWtPerWe = MIN_SEER_LARGE_WT_PER_WE
                }
        }
        return RtcaCompliance(
            type = type,
            btuPerHour = btuPerHour,
            efficiency = efficiency,
            minEfficiency = minEfficiency,
            minWtPerWe = minWtPerWe,
            savingsOverNormPercent = (efficiency - minEfficiency) / minEfficiency * 100.0,
            passes = efficiency >= minEfficiency,
        )
    }
}
