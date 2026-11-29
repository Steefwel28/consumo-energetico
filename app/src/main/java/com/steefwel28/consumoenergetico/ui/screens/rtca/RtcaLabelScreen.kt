package com.steefwel28.consumoenergetico.ui.screens.rtca

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.steefwel28.consumoenergetico.R
import com.steefwel28.consumoenergetico.domain.rtca.RtcaEquipmentType
import com.steefwel28.consumoenergetico.domain.rtca.RtcaLabelVerifier
import com.steefwel28.consumoenergetico.domain.units.LocaleNumber
import com.steefwel28.consumoenergetico.ui.components.AppFormat
import com.steefwel28.consumoenergetico.ui.components.SectionCard
import com.steefwel28.consumoenergetico.ui.components.rememberPixelHaptics
import com.steefwel28.consumoenergetico.ui.screens.calculate.NumberField
import java.util.Locale

/**
 * Etiqueta Amarilla (RTCA): verificador de mínimos legales de eficiencia
 * para aires acondicionados en Panamá (RTCA 23.01.78:20 y COPANIT 507:2017).
 */
@Composable
fun RtcaLabelRoute(onBack: () -> Unit) {
    val haptics = rememberPixelHaptics()
    var type by rememberSaveable { mutableStateOf(RtcaEquipmentType.INVERTER_MINISPLIT) }
    var btuInput by rememberSaveable { mutableStateOf("") }
    var efficiencyInput by rememberSaveable { mutableStateOf("") }
    val btu = btuInput.toDecimal(RTCA_BTU_RANGE)
    val efficiency = efficiencyInput.toDecimal(RTCA_EFFICIENCY_RANGE)
    val compliance = if (btu != null && efficiency != null) {
        runCatching { RtcaLabelVerifier.verify(type, btu, efficiency) }.getOrNull()
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.settings_back_cd),
                )
            }
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.menu_rtca),
                style = MaterialTheme.typography.headlineMedium,
            )
        }
        SectionCard(title = null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    RtcaEquipmentType.INVERTER_MINISPLIT to R.string.rtca_type_inverter,
                    RtcaEquipmentType.WINDOW_ROOM to R.string.rtca_type_window,
                ).forEach { (option, label) ->
                    FilterChip(
                        selected = type == option,
                        onClick = {
                            haptics.tap()
                            type = option
                        },
                        label = { Text(stringResource(label)) },
                    )
                }
            }
            NumberField(
                label = stringResource(R.string.rtca_capacity),
                value = btuInput,
                onValueChange = { value -> btuInput = value },
                imeAction = ImeAction.Next,
                modifier = Modifier.fillMaxWidth(),
            )
            NumberField(
                label = stringResource(R.string.rtca_efficiency),
                value = efficiencyInput,
                onValueChange = { value -> efficiencyInput = value },
                info = stringResource(R.string.calc_seer_info),
                imeAction = ImeAction.Done,
                modifier = Modifier.fillMaxWidth(),
            )
            if (compliance == null) {
                Text(
                    text = stringResource(R.string.rtca_missing),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val unit = if (compliance.type == RtcaEquipmentType.WINDOW_ROOM) "EER" else "SEER"
                val verdictColor = if (compliance.passes) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                }
                Text(
                    text = stringResource(R.string.rtca_min_label),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "$unit ${AppFormat.decimal(compliance.minEfficiency)} · Wt/We " +
                        String.format(Locale.US, "%.2f", compliance.minWtPerWe),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.rtca_savings_label),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "${AppFormat.decimal(compliance.savingsOverNormPercent)} %",
                    style = MaterialTheme.typography.bodyLarge,
                    color = verdictColor,
                )
                Text(
                    text = stringResource(
                        if (compliance.passes) R.string.rtca_pass else R.string.rtca_fail,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = verdictColor,
                )
            }
        }
        SectionCard(title = stringResource(R.string.rtca_guide_title)) {
            Text(
                text = stringResource(R.string.rtca_guide_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Rango aceptado: hasta 60,000 BTU/h y eficiencia de 1.0 a 40.0. */
private val RTCA_BTU_RANGE = 1.0..60_000.0
private val RTCA_EFFICIENCY_RANGE = 1.0..40.0

private fun String.toDecimal(range: ClosedFloatingPointRange<Double>): Double? =
    LocaleNumber.parse(this)?.takeIf { it in range }
