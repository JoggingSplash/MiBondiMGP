package com.mibondimgp.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object MgpColors { // estos valores me los dio la IA
                   // no pienso gastarme tiempo en buscarlos yo jaja
    val DeepOcean = Color(0xFF071324)
    val OceanSurface = Color(0xFF0E213A)
    val OceanCard = Color(0xFF142C4C)
    val OceanElevated = Color(0xFF1B3A63)
    val AtlanticCyan = Color(0xFF00B4D8)
    val BrightSky = Color(0xFF48CAE4)
    val TransitGold = Color(0xFFFFB703)
    val SeafoamGreen = Color(0xFF06D6A0)
    val CoralAlert = Color(0xFFEF476F)
    val TextPrimary = Color(0xFFF1F7FE)
    val TextSecondary = Color(0xFF9BB6D3)
    val BorderSubtle = Color(0xFF264975)
}

private val MgpDarkColorScheme = darkColorScheme(
    primary = MgpColors.AtlanticCyan,
    onPrimary = MgpColors.DeepOcean,
    secondary = MgpColors.TransitGold,
    onSecondary = MgpColors.DeepOcean,
    tertiary = MgpColors.SeafoamGreen,
    background = MgpColors.DeepOcean,
    onBackground = MgpColors.TextPrimary,
    surface = MgpColors.OceanSurface,
    onSurface = MgpColors.TextPrimary,
    surfaceVariant = MgpColors.OceanCard,
    onSurfaceVariant = MgpColors.TextSecondary,
    error = MgpColors.CoralAlert,
    outline = MgpColors.BorderSubtle
)

private val MgpTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.5).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun MiBondiMGPTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MgpDarkColorScheme,
        typography = MgpTypography,
        content = content
    )
}
