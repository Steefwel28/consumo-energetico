package com.steefwel28.consumoenergetico.domain.energylabel

import org.junit.Assert.assertEquals
import org.junit.Test

class SeerEfficiencyLabelTest {

    @Test
    fun `seer mayor o igual a 20 es eficiencia muy alta`() {
        assertEquals(SeerLabelLevel.VERY_HIGH, SeerEfficiencyLabel.levelFor(20.0))
        assertEquals(SeerLabelLevel.VERY_HIGH, SeerEfficiencyLabel.levelFor(21.5))
    }

    @Test
    fun `seer entre 16 y 19 es eficiencia alta`() {
        assertEquals(SeerLabelLevel.HIGH, SeerEfficiencyLabel.levelFor(16.0))
        assertEquals(SeerLabelLevel.HIGH, SeerEfficiencyLabel.levelFor(19.9))
    }

    @Test
    fun `seer entre 13 y 15 es eficiencia media`() {
        assertEquals(SeerLabelLevel.MEDIUM, SeerEfficiencyLabel.levelFor(13.0))
        assertEquals(SeerLabelLevel.MEDIUM, SeerEfficiencyLabel.levelFor(15.9))
    }

    @Test
    fun `seer menor a 13 es alto consumo`() {
        assertEquals(SeerLabelLevel.LOW, SeerEfficiencyLabel.levelFor(12.9))
        assertEquals(SeerLabelLevel.LOW, SeerEfficiencyLabel.levelFor(9.0))
    }

    @Test
    fun `limites exactos respetan el tramo inferior cerrado`() {
        assertEquals(SeerLabelLevel.HIGH, SeerEfficiencyLabel.levelFor(20.0 - 0.01))
        assertEquals(SeerLabelLevel.MEDIUM, SeerEfficiencyLabel.levelFor(16.0 - 0.01))
        assertEquals(SeerLabelLevel.LOW, SeerEfficiencyLabel.levelFor(13.0 - 0.01))
    }
}
