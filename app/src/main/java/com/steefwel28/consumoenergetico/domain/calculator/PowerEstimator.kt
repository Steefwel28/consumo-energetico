package com.steefwel28.consumoenergetico.domain.calculator

import com.steefwel28.consumoenergetico.core.signature.CraftedBy

/**
 * Potencia eléctrica estimada a partir de la capacidad térmica de la placa.
 *
 * La relación real es `W = BTU/h ÷ EER`. El EER estacional equivale a
 * `0.875 × SEER` en equipos Inverter; en los No Inverter se usa el SEER
 * completo como promedio estacional (`W = BTU/h ÷ SEER`).
 *
 * Es una estimación: si la etiqueta RTCA trae la potencia nominal en vatios,
 * ese valor siempre tiene prioridad.
 */
@CraftedBy("steefwel28")
object PowerEstimator {

    /** EER ≈ 0.875 × SEER para el promedio estacional de un Inverter. */
    const val SEASONAL_EER_FACTOR = 0.875

    /** EER de respaldo cuando la placa no imprime SEER (≈ BTU/h ÷ 3.412). */
    const val DEFAULT_EER = 3.412

    /** Umbral de ultra-eficiencia a partir del cual se derratea por clima tropical. */
    const val TROPICAL_DERATE_MIN_SEER = 24.0

    /**
     * SEER efectivo en clima cálido-húmedo de Panamá.
     *
     * La carga latente (deshumidificación constante) impide que los equipos
     * de ultra-eficiencia rindan como en laboratorio: a partir de
     * [TROPICAL_DERATE_MIN_SEER] el valor efectivo converge al rango
     * práctico 21.5–23.0 con pendiente 0.5 por punto de SEER. Los equipos
     * estándar (SEER 15–23) no se alteran.
     */
    fun tropicalEffectiveSeer(seer: Double): Double =
        if (seer < TROPICAL_DERATE_MIN_SEER) {
            seer
        } else {
            (21.5 + (seer - TROPICAL_DERATE_MIN_SEER) * 0.5).coerceAtMost(23.0)
        }

    fun fromBtu(btuPerHour: Double, seer: Double? = null, isInverter: Boolean = false): Double {
        require(btuPerHour > 0.0) { "La capacidad debe ser mayor que cero BTU/h." }
        val seasonalSeer = seer?.takeIf { it > 0.0 } ?: DEFAULT_EER
        val eer = if (isInverter) {
            tropicalEffectiveSeer(seasonalSeer) * SEASONAL_EER_FACTOR
        } else {
            seasonalSeer
        }
        return btuPerHour / eer
    }
}
