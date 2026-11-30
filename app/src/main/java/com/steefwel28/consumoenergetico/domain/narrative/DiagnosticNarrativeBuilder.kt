package com.steefwel28.consumoenergetico.domain.narrative

import com.steefwel28.consumoenergetico.core.signature.CraftedBy
import com.steefwel28.consumoenergetico.domain.recommender.AcRecommendation
import com.steefwel28.consumoenergetico.domain.recommender.AcSpaceRecommender
import com.steefwel28.consumoenergetico.domain.recommender.BtuFactor

/** Avisos consultivos de coherencia física; nunca modifican el cálculo. */
enum class CoherenceWarning {
    LOW_POWER_FOR_BTU,
    LOW_SEER_RTCA,
    HIGH_POWER_VS_SEER,
}

/** Nota final del párrafo cuando el espacio excede los rangos residenciales. */
enum class NarrativeOverflow { NONE, ABOVE_MAX_BTU, ABOVE_WELL_INSULATED, ABOVE_RESIDENTIAL }

/** Resultado estructurado: la UI compone el párrafo localizado. */
@CraftedBy("steefwel28")
data class AcDiagnostic(
    val areaSquareMeters: Double,
    val baseBtu: Double,
    val factors: List<BtuFactor>,
    val factorsAddedBtu: Double,
    val exactBtu: Double,
    val commercialBtu: Double,
    val overflow: NarrativeOverflow,
    /** BTU/h elegidos por el usuario cuando caen en la Trampa del Aire Pequeño. */
    val undersizedSelectedBtu: Int?,
    val capsules: List<String>,
)

/**
 * Explicación conversacional del cálculo de BTU.
 *
 * También detecta la "Trampa del Aire Pequeño": si el equipo elegido entrega
 * menos del 90 % de los BTU exactos, el compresor deja de modular y trabaja al
 * límite, gastando más y durando menos.
 */
@CraftedBy("steefwel28")
object DiagnosticNarrativeBuilder {

    const val UNDERSIZED_RATIO = 0.9
    const val MAX_BTU_PER_WATT = 13.2
    const val MIN_BTU_PER_WATT = 8.5
    const val MIN_RTCA_SEER = 17.0
    const val HIGH_SEER = 20.0

    /**
     * Cruza BTU/h, potencia y SEER para avisar datos de placa incoherentes.
     * Solo informa: kWh y balboas siguen saliendo del cálculo base.
     */
    fun coherenceWarnings(
        btuPerHour: Double,
        nominalWatts: Double,
        seer: Double?,
    ): List<CoherenceWarning> {
        if (btuPerHour <= 0.0 || nominalWatts <= 0.0) return emptyList()
        val ratio = btuPerHour / nominalWatts
        return buildList {
            if (ratio > MAX_BTU_PER_WATT) add(CoherenceWarning.LOW_POWER_FOR_BTU)
            if (seer != null && seer < MIN_RTCA_SEER) add(CoherenceWarning.LOW_SEER_RTCA)
            if (seer != null && seer >= HIGH_SEER && ratio < MIN_BTU_PER_WATT) {
                add(CoherenceWarning.HIGH_POWER_VS_SEER)
            }
        }
    }

    fun build(recommendation: AcRecommendation, selectedBtu: Int? = null): AcDiagnostic {
        require(selectedBtu == null || selectedBtu > 0) {
            "La capacidad elegida debe ser mayor que cero BTU/h."
        }

        val factors = recommendation.factors
        val undersizedSelectedBtu = selectedBtu
            ?.takeIf { it < recommendation.exactBtu * UNDERSIZED_RATIO }
        val overflow = when {
            recommendation.exactBtu > recommendation.commercialBtu -> NarrativeOverflow.ABOVE_MAX_BTU
            recommendation.areaSquareMeters > AcSpaceRecommender.MAX_WELL_INSULATED_SQUARE_METERS ->
                NarrativeOverflow.ABOVE_WELL_INSULATED

            recommendation.areaSquareMeters > AcSpaceRecommender.MAX_SQUARE_METERS ->
                NarrativeOverflow.ABOVE_RESIDENTIAL

            else -> NarrativeOverflow.NONE
        }

        return AcDiagnostic(
            areaSquareMeters = recommendation.areaSquareMeters,
            baseBtu = recommendation.baseBtu,
            factors = factors,
            factorsAddedBtu = factors.sumOf { it.addedBtu },
            exactBtu = recommendation.exactBtu,
            commercialBtu = recommendation.commercialBtu.toDouble(),
            overflow = overflow,
            undersizedSelectedBtu = undersizedSelectedBtu,
            capsules = capsules,
        )
    }

    private val capsules = listOf(
        "Cada grado bajo 24 °C cuesta cerca de 6 % más. Pasar de 24 °C a 18 °C sube el consumo " +
            "alrededor de 36 %; con el ventilador de techo se siente igual y la factura no sube.",
        "En días lluviosos usa Modo Dry: baja la humedad sin forzar el compresor como el modo frío. " +
            "Cierra ventanas y mantén los filtros limpios para que el equipo respire.",
    )
}
