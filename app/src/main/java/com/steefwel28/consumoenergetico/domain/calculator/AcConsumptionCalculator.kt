package com.steefwel28.consumoenergetico.domain.calculator

import com.steefwel28.consumoenergetico.core.signature.CraftedBy

/**
 * Datos de la etiqueta amarilla RTCA 23.01.78:20.
 *
 * [seer] es el REEE/SEER impreso (`BTU/hW`); si la etiqueta no lo trae se
 * deduce de `BTU/h ÷ W`, que es exactamente el índice de eficiencia.
 */
/** Techo comercial real que acepta la app: equipos de hasta 5 toneladas. */
const val MAX_BTU_PER_HOUR = 60_000.0

@CraftedBy("steefwel28")
data class AcUnitSpec(
    val btuPerHour: Double,
    val nominalWatts: Double,
    val seer: Double? = null,
    val inverter: Boolean = false,
) {
    init {
        require(btuPerHour in 1.0..MAX_BTU_PER_HOUR) {
            "La capacidad debe estar entre 1 y $MAX_BTU_PER_HOUR BTU/h."
        }
        require(nominalWatts > 0.0) { "La potencia nominal debe ser mayor que cero W." }
        require(seer == null || seer > 0.0) { "El SEER debe ser mayor que cero." }
    }

    val seerBtuPerWatt: Double get() = seer ?: (btuPerHour / nominalWatts)
}

/**
 * Conversor de placa cuando el técnico solo tiene `Ton` o `kW` térmicos.
 * Ambas salidas están en BTU/h, la unidad de la etiqueta RTCA.
 */
@CraftedBy("steefwel28")
object AcPlateConverter {

    const val BTUS_PER_TON = 12_000.0
    const val BTUS_PER_THERMAL_KW = 3_412.142

    fun tonsToBtuPerHour(tons: Double): Double {
        require(tons > 0.0) { "Las toneladas deben ser mayores que cero." }
        return tons * BTUS_PER_TON
    }

    fun thermalKilowattsToBtuPerHour(kilowatts: Double): Double {
        require(kilowatts > 0.0) { "Los kW térmicos deben ser mayores que cero." }
        return kilowatts * BTUS_PER_THERMAL_KW
    }
}

/** Franja de uso; el sol y la madrugada cambian la carga térmica real. */
enum class AcSchedule(val label: String, val multiplier: Double) {
    NIGHT("Noche/Madrugada", 0.92),
    SUNNY_DAY("Día con sol", 1.10),
    MIXED("Mixto 24/7", 1.00),
}

/**
 * Hábitos de uso del equipo: horas, termostato, franja y filtros.
 */
@CraftedBy("steefwel28")
data class AcUsage(
    val hoursPerDay: Double,
    val setpointCelsius: Int = AcConsumptionCalculator.NEUTRAL_SETPOINT_CELSIUS,
    val schedule: AcSchedule = AcSchedule.NIGHT,
    val dirtyFilters: Boolean = false,
) {
    init {
        require(hoursPerDay in 0.0..24.0) { "Las horas por día deben estar entre 0 y 24." }
        require(setpointCelsius in MIN_SETPOINT_CELSIUS..MAX_SETPOINT_CELSIUS) {
            "El termostato debe estar entre $MIN_SETPOINT_CELSIUS °C y $MAX_SETPOINT_CELSIUS °C."
        }
    }

    companion object {
        const val MIN_SETPOINT_CELSIUS = 16
        const val MAX_SETPOINT_CELSIUS = 30

        /** Rango del slider de temperatura: 16–30 °C. */
        const val COMFORT_MIN_CELSIUS = 16
        const val COMFORT_MAX_CELSIUS = 30
    }
}

/** Comparador Cara a Cara: equipo actual contra equipo nuevo. */
@CraftedBy("steefwel28")
data class AcComparison(
    val currentMonthlyKwh: Double,
    val newMonthlyKwh: Double,
    val monthlySavingsBalboas: Double,
    val annualSavingsBalboas: Double,
    /** `null` cuando el equipo nuevo no ahorra nada. */
    val paybackMonths: Double?,
)

/**
 * Consumo mensual de un aire acondicionado y comparador de equipos.
 *
 * Inverter: modula la entrega de frío y se valoriza con el SEER de la
 * etiqueta. No Inverter: cicla On/Off sobre la potencia nominal `W`.
 */
@CraftedBy("steefwel28")
object AcConsumptionCalculator {

    const val NEUTRAL_SETPOINT_CELSIUS = 24
    const val PENALTY_PER_DEGREE_BELOW_NEUTRAL = 0.06
    const val DIRTY_FILTER_PENALTY = 0.12

    // El recibo panameño es mensual; 30 días sigue siendo el respaldo neutro.
    const val DAYS_PER_MONTH = 30.0
    const val DEFAULT_HOURS_PER_DAY = 8.0

    private const val NON_INVERTER_DUTY_CYCLE = 0.75

    // Curva Inverter de 3 tramos por sesión diaria en clima cálido-húmedo:
    // tramo 1 (0–25 min) al 100 % de potencia nominal bajando calor y humedad
    // del aire; tramo 2 (25 min–3 h) climatiza la inercia térmica de paredes
    // y muebles a ~65–70 % del nominal; tramo 3 (>3 h) crucero estable mínimo
    // según el SEER efectivo del equipo.
    const val INVERTER_PHASE1_HOURS = 0.42
    const val INVERTER_PHASE2_END_HOURS = 3.0

    /** Tramo 2: 70 % del nominal en SEER 15 bajando a 65 % en SEER 28. */
    fun inverterWallPowerFraction(effectiveSeer: Double): Double =
        0.70 - 0.05 * ((effectiveSeer - 15.0).coerceIn(0.0, 13.0) / 13.0)

    /** Tramo 3: crucero de 40 % en SEER 15 bajando a 30 % en SEER 23. */
    fun inverterCruisePowerFraction(effectiveSeer: Double): Double =
        (0.40 - 0.0125 * (effectiveSeer - 15.0)).coerceIn(0.25, 0.40)

    /** Energía de un día completo con los hábitos indicados. */
    fun dailyKwh(unit: AcUnitSpec, usage: AcUsage): Double {
        val load = loadFactor(usage)
        val filter = if (usage.dirtyFilters) 1.0 + DIRTY_FILTER_PENALTY else 1.0

        val daily = if (unit.inverter) {
            // Clima tropical húmedo: la carga latente derratea los SEER de
            // ultra-eficiencia (>= 24) hacia el rango práctico 21.5–23.0.
            val effectiveSeer = PowerEstimator.tropicalEffectiveSeer(unit.seerBtuPerWatt)
            val phase1 = usage.hoursPerDay.coerceAtMost(INVERTER_PHASE1_HOURS)
            val phase2 = (usage.hoursPerDay.coerceAtMost(INVERTER_PHASE2_END_HOURS) -
                INVERTER_PHASE1_HOURS).coerceAtLeast(0.0)
            val phase3 = (usage.hoursPerDay - INVERTER_PHASE2_END_HOURS).coerceAtLeast(0.0)
            val deliveredBtu = unit.btuPerHour * load * (
                phase1 +
                    phase2 * inverterWallPowerFraction(effectiveSeer) +
                    phase3 * inverterCruisePowerFraction(effectiveSeer)
                )
            deliveredBtu / effectiveSeer / 1000.0
        } else {
            val duty = (NON_INVERTER_DUTY_CYCLE * load).coerceIn(0.0, 1.0)
            unit.nominalWatts / 1000.0 * usage.hoursPerDay * duty
        }

        return daily * filter
    }

    /** Energía mensual en kWh para el equipo y los hábitos indicados. */
    fun monthlyKwh(
        unit: AcUnitSpec,
        usage: AcUsage,
        daysInMonth: Double = DAYS_PER_MONTH,
    ): Double {
        require(daysInMonth > 0.0) { "El mes debe tener al menos un día." }
        return dailyKwh(unit, usage) * daysInMonth
    }

    /**
     * Compara el equipo actual con el nuevo y devuelve ahorro mensual, anual
     * y meses de retorno de la inversión.
     *
     * [balboasPerKwh] es el costo marginal del kWh (pliego o Costo Manual).
     */
    fun compare(
        current: AcUnitSpec,
        currentUsage: AcUsage,
        new: AcUnitSpec,
        newUsage: AcUsage = currentUsage,
        investmentBalboas: Double,
        balboasPerKwh: Double,
    ): AcComparison {
        require(investmentBalboas >= 0.0) { "La inversión no puede ser negativa." }
        require(balboasPerKwh >= 0.0) { "El costo del kWh no puede ser negativo." }

        val currentMonthlyKwh = monthlyKwh(current, currentUsage)
        val newMonthlyKwh = monthlyKwh(new, newUsage)
        val monthlySavings = (currentMonthlyKwh - newMonthlyKwh) * balboasPerKwh

        return AcComparison(
            currentMonthlyKwh = currentMonthlyKwh,
            newMonthlyKwh = newMonthlyKwh,
            monthlySavingsBalboas = monthlySavings,
            annualSavingsBalboas = monthlySavings * 12.0,
            paybackMonths = if (monthlySavings > 0.0) investmentBalboas / monthlySavings else null,
        )
    }

    /** 6 % más de carga por cada grado bajo 24 °C en el clima húmedo de Panamá. */
    private fun loadFactor(usage: AcUsage): Double {
        val degrees = NEUTRAL_SETPOINT_CELSIUS - usage.setpointCelsius
        val temperature = 1.0 + PENALTY_PER_DEGREE_BELOW_NEUTRAL * degrees
        return temperature * usage.schedule.multiplier
    }
}
