package com.hiep018.mucnuoc.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class AppColors(
    val bg: Color,
    val surface: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val water: Color,
    val waterSoft: Color,
    val ok: Color,
    val warn: Color,
    val warnSoft: Color,
    val alarm: Color,
    val alarmSoft: Color
)

val LightColors = AppColors(
    bg = WaterBgLight,
    surface = WaterSurfaceLight,
    ink = WaterInkLight,
    muted = WaterMutedLight,
    line = WaterLineLight,
    water = WaterColorLight,
    waterSoft = WaterSoftLight,
    ok = WaterOkLight,
    warn = WaterWarnLight,
    warnSoft = WaterWarnSoftLight,
    alarm = WaterAlarmLight,
    alarmSoft = WaterAlarmSoftLight
)

val DarkColors = AppColors(
    bg = WaterBgDark,
    surface = WaterSurfaceDark,
    ink = WaterInkDark,
    muted = WaterMutedDark,
    line = WaterLineDark,
    water = WaterColorDark,
    waterSoft = WaterSoftDark,
    ok = WaterOkDark,
    warn = WaterWarnDark,
    warnSoft = WaterWarnSoftDark,
    alarm = WaterAlarmDark,
    alarmSoft = WaterAlarmSoftDark
)

val LocalAppColors = staticCompositionLocalOf { LightColors }

object WaterTheme {
    val colors: AppColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current
}

@Composable
fun MucNuocTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors

    CompositionLocalProvider(LocalAppColors provides colors) {
        content()
    }
}
