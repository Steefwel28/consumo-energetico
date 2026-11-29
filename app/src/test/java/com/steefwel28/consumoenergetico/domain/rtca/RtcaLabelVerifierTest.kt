package com.steefwel28.consumoenergetico.domain.rtca

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RtcaLabelVerifierTest {

    @Test
    fun `minisplit chico exige seer 16`() {
        val result = RtcaLabelVerifier.verify(RtcaEquipmentType.INVERTER_MINISPLIT, 12_000.0, 21.8)
        assertTrue(result.passes)
        assertEquals(16.0, result.minEfficiency, 1e-9)
        assertEquals(4.68, result.minWtPerWe, 1e-9)
        assertEquals(36.25, result.savingsOverNormPercent, 1e-9)
    }

    @Test
    fun `minisplit grande exige seer 15`() {
        val result = RtcaLabelVerifier.verify(RtcaEquipmentType.INVERTER_MINISPLIT, 21_300.0, 15.0)
        assertTrue(result.passes)
        assertEquals(15.0, result.minEfficiency, 1e-9)
        assertEquals(4.39, result.minWtPerWe, 1e-9)
    }

    @Test
    fun `ventana exige eer diez punto nueve`() {
        val result = RtcaLabelVerifier.verify(RtcaEquipmentType.WINDOW_ROOM, 9_000.0, 10.9)
        assertTrue(result.passes)
        assertEquals(10.9, result.minEfficiency, 1e-9)
        assertEquals(3.19, result.minWtPerWe, 1e-9)
    }

    @Test
    fun `por debajo del minimo no cumple`() {
        val result = RtcaLabelVerifier.verify(RtcaEquipmentType.INVERTER_MINISPLIT, 18_000.0, 15.9)
        assertFalse(result.passes)
        assertEquals((15.9 - 16.0) / 16.0 * 100.0, result.savingsOverNormPercent, 1e-9)
    }
}
