package com.steefwel28.consumoenergetico.ui.screens.converter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.steefwel28.consumoenergetico.R
import com.steefwel28.consumoenergetico.domain.calculator.AcPlateConverter
import com.steefwel28.consumoenergetico.domain.units.LocaleNumber
import com.steefwel28.consumoenergetico.ui.components.AppFormat
import com.steefwel28.consumoenergetico.ui.components.NameplateGuideDialog
import com.steefwel28.consumoenergetico.ui.components.SectionCard
import com.steefwel28.consumoenergetico.ui.components.rememberPixelHaptics
import com.steefwel28.consumoenergetico.ui.screens.calculate.NumberField
import kotlin.math.roundToInt

/**
 * Convertidor Ton y kW a BTU/h (1 Ton = 12,000 BTU/h · 1 kW térmico de la
 * placa). El resultado puede aplicarse directo al formulario de Calcular.
 */
@Composable
fun BtuConverterRoute(
    onBack: () -> Unit,
    onApply: (Int) -> Unit,
) {
    val haptics = rememberPixelHaptics()
    var showGuide by remember { mutableStateOf(false) }
    var tonInput by rememberSaveable { mutableStateOf("") }
    var kwInput by rememberSaveable { mutableStateOf("") }
    val ton = tonInput.toDecimal(CONVERTER_INPUT_RANGE)
    val kw = kwInput.toDecimal(CONVERTER_INPUT_RANGE)
    // La Ton manda si ambos campos traen valor; el kW aplica solo en su ausencia.
    val btu = when {
        ton != null -> AcPlateConverter.tonsToBtuPerHour(ton)
        kw != null -> AcPlateConverter.thermalKilowattsToBtuPerHour(kw)
        else -> null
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
                imageVector = Icons.Rounded.SwapVert,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.menu_converter),
                style = MaterialTheme.typography.headlineMedium,
            )
        }
        SectionCard(title = null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = {
                        haptics.tap()
                        showGuide = true
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = stringResource(R.string.calc_guide_cd),
                    )
                }
            }
            if (showGuide) {
                NameplateGuideDialog(onDismiss = { showGuide = false })
            }
            NumberField(
                label = stringResource(R.string.conv_ton_label),
                value = tonInput,
                onValueChange = { value -> tonInput = value },
                imeAction = ImeAction.Next,
                modifier = Modifier.fillMaxWidth(),
            )
            NumberField(
                label = stringResource(R.string.conv_kw_label),
                value = kwInput,
                onValueChange = { value -> kwInput = value },
                imeAction = ImeAction.Done,
                modifier = Modifier.fillMaxWidth(),
            )
            btu?.let { value ->
                Text(
                    text = stringResource(R.string.calc_converter_result, AppFormat.btu(value)),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            FilledTonalButton(
                onClick = {
                    haptics.confirm()
                    btu?.let { value -> onApply(value.roundToInt()) }
                },
                enabled = btu != null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.conv_apply))
            }
        }
    }
}

/** Rango aceptado por el convertidor: de 0.0001 a 1,000 Ton o kW térmicos. */
private val CONVERTER_INPUT_RANGE = 0.0001..1_000.0

private fun String.toDecimal(range: ClosedFloatingPointRange<Double>): Double? =
    LocaleNumber.parse(this)?.takeIf { it in range }
