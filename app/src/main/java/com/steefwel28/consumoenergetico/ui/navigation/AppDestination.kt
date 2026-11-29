package com.steefwel28.consumoenergetico.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.ui.graphics.vector.ImageVector
import com.steefwel28.consumoenergetico.R

/**
 * Destinos de la app. La barra inferior muestra exactamente tres pestañas
 * ([tabs]); Ajustes vive en el menú superior `☰`.
 */
enum class AppDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    CALCULATE("calcular", R.string.nav_calculate, Icons.Rounded.Calculate),
    RECOMMEND("recomendar", R.string.nav_recommend, Icons.Rounded.TipsAndUpdates),
    HOME("mi-casa", R.string.nav_home, Icons.Rounded.Home),
    DUEL("duelo-ac", R.string.menu_duel, Icons.AutoMirrored.Rounded.CompareArrows),
    CONVERTER("convertidor", R.string.menu_converter, Icons.Rounded.SwapVert),
    RTCA("etiqueta-rtca", R.string.menu_rtca, Icons.Rounded.Verified),
    SETTINGS("ajustes", R.string.nav_settings, Icons.Rounded.Settings),
    ;

    companion object {
        val tabs: List<AppDestination> = listOf(CALCULATE, RECOMMEND, HOME)

        /** Destinos del menú `☰` que ocultan la barra de pestañas. */
        val overlayRoutes: List<String> = listOf(DUEL.route, CONVERTER.route, RTCA.route, SETTINGS.route)
    }
}