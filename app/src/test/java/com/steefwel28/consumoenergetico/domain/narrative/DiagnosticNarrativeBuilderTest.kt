package com.steefwel28.consumoenergetico.domain.narrative

import com.steefwel28.consumoenergetico.domain.recommender.AcRecommendation
import com.steefwel28.consumoenergetico.domain.recommender.AcSpaceRecommender
import com.steefwel28.consumoenergetico.domain.recommender.BtuFactorKind
import com.steefwel28.consumoenergetico.domain.recommender.SpaceDetails
import com.steefwel28.consumoenergetico.domain.recommender.SunExposure
import com.steefwel28.consumoenergetico.domain.units.UnitPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticNarrativeBuilderTest {

    private val metric = UnitPreferences()

    private fun recommend(area: Double, details: SpaceDetails = SpaceDetails()): AcRecommendation =
        AcSpaceRecommender.recommend(metric, area, details)

    @Test
    fun `explica la base de taller y cada factor activado`() {
        val recommendation = recommend(20.0, SpaceDetails(sunExposure = SunExposure.DIRECT_AFTERNOON_SUN))
        val diagnostic = DiagnosticNarrativeBuilder.build(recommendation)

        assertEquals(20.0, diagnostic.areaSquareMeters, 1e-9)
        assertEquals(18_000.0, diagnostic.baseBtu, 1e-9)
        assertTrue(
            diagnostic.factors.any {
                it.kind == BtuFactorKind.SUN_EXPOSURE && it.sunExposure == SunExposure.DIRECT_AFTERNOON_SUN
            },
        )
        assertEquals(3_960.0, diagnostic.factorsAddedBtu, 1e-9)
        assertEquals(21_960.0, diagnostic.exactBtu, 1e-9)
        assertEquals(24_000.0, diagnostic.commercialBtu, 1e-9)
        assertNull(diagnostic.undersizedSelectedBtu)
    }

    @Test
    fun `alerta la trampa del aire pequeno bajo el noventa por ciento`() {
        val recommendation = recommend(20.0)
        val diagnostic = DiagnosticNarrativeBuilder.build(recommendation, selectedBtu = 12_000)

        assertEquals(12_000, diagnostic.undersizedSelectedBtu)
        assertEquals(18_000.0, diagnostic.exactBtu, 1e-9)
    }

    @Test
    fun `no alerta cuando el equipo elegido cubre el calculo`() {
        val recommendation = recommend(20.0)
        assertNull(DiagnosticNarrativeBuilder.build(recommendation, selectedBtu = 18_000).undersizedSelectedBtu)
    }

    @Test
    fun `incluye capsulas de temperatura y modo dry`() {
        val diagnostic = DiagnosticNarrativeBuilder.build(recommend(20.0))
        assertEquals(2, diagnostic.capsules.size)
        assertTrue(diagnostic.capsules.any { it.contains("24 °C") && it.contains("6 %") })
        assertTrue(diagnostic.capsules.any { it.contains("Modo Dry") })
    }

    @Test
    fun `sugiere dividir el espacio cuando supera cincuenta metros`() {
        val diagnostic = DiagnosticNarrativeBuilder.build(recommend(area = 60.0))
        assertEquals(NarrativeOverflow.ABOVE_WELL_INSULATED, diagnostic.overflow)
        assertEquals(36_000, recommend(area = 60.0).commercialBtu)
    }

    @Test
    fun `entre cuarenta y cinco y cincuenta metros avisa del aislamiento`() {
        val diagnostic = DiagnosticNarrativeBuilder.build(recommend(area = 47.0))
        assertEquals(NarrativeOverflow.ABOVE_RESIDENTIAL, diagnostic.overflow)
    }
}
