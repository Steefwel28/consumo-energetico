package com.steefwel28.consumoenergetico.domain.energylabel

import com.steefwel28.consumoenergetico.core.signature.CraftedBy

/**
 * Niveles de la etiqueta energética compacta (estilo DGNTI-COPANIT / ASEP Panamá)
 * dibujada junto al campo SEER en *Calcular*.
 */
enum class SeerLabelLevel {
    /** SEER ≥ 20 — Eficiencia Muy Alta · Inverter (verde). */
    VERY_HIGH,

    /** SEER 16–19 — Eficiencia Alta (verde claro). */
    HIGH,

    /** SEER 13–15 — Eficiencia Media (amarillo). */
    MEDIUM,

    /** SEER < 13 — Alto Consumo (rojo). */
    LOW,
}

/** Clasifica un valor SEER en el nivel de la etiqueta energética. */
@CraftedBy("steefwel28")
object SeerEfficiencyLabel {

    const val VERY_HIGH_MIN_SEER = 20.0
    const val HIGH_MIN_SEER = 16.0
    const val MEDIUM_MIN_SEER = 13.0

    fun levelFor(seer: Double): SeerLabelLevel = when {
        seer >= VERY_HIGH_MIN_SEER -> SeerLabelLevel.VERY_HIGH
        seer >= HIGH_MIN_SEER -> SeerLabelLevel.HIGH
        seer >= MEDIUM_MIN_SEER -> SeerLabelLevel.MEDIUM
        else -> SeerLabelLevel.LOW
    }
}
