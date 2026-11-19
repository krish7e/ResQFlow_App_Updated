package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.Severity

object ResQColors {
    val Background = Color(0xFFF4F7FB)
    val Card = Color(0xFFFFFFFF)
    val Foreground = Color(0xFF192236)
    val Muted = Color(0xFFEEF2F8)
    val MutedForeground = Color(0xFF616E85)
    val Border = Color(0xFFE1E8F2)

    val Primary = Color(0xFF2B60EA)
    val PrimaryDeep = Color(0xFF393BC0)
    val Secondary = Color(0xFFE9EEFC)
    val SecondaryForeground = Color(0xFF2B4CB8)

    val Emergency = Color(0xFFDC2626)
    val EmergencyWarm = Color(0xFFEA4C23)
    val EmergencyDeep = Color(0xFFB91C1C)

    val SevCritical = Color(0xFFDC2626)
    val SevHigh = Color(0xFFEA580C)
    val SevMedium = Color(0xFFCA8A04)
    val SevLow = Color(0xFF16A34A)
    val SevUnknown = Color(0xFF64748B)

    val Success = Color(0xFF16A34A)
    val Warning = Color(0xFFD97706)
    val SimBg = Color(0xFFF3E8FF)
    val SimFg = Color(0xFF6D28D9)
    val Teal = Color(0xFF0D9488)

    val FeatureGradient = Brush.linearGradient(listOf(Primary, PrimaryDeep))
    val EmergencyGradient = Brush.linearGradient(listOf(EmergencyWarm, EmergencyDeep))

    fun forSeverity(severity: Severity): Color = when (severity) {
        Severity.CRITICAL -> SevCritical
        Severity.HIGH -> SevHigh
        Severity.MEDIUM -> SevMedium
        Severity.LOW -> SevLow
        Severity.UNKNOWN -> SevUnknown
    }
}

private val LightColorScheme = lightColorScheme(
    primary = ResQColors.Primary,
    onPrimary = Color.White,
    primaryContainer = ResQColors.Secondary,
    onPrimaryContainer = ResQColors.SecondaryForeground,
    secondary = ResQColors.Secondary,
    onSecondary = ResQColors.SecondaryForeground,
    tertiary = ResQColors.Teal,
    onTertiary = Color.White,
    background = ResQColors.Background,
    onBackground = ResQColors.Foreground,
    surface = ResQColors.Card,
    onSurface = ResQColors.Foreground,
    surfaceVariant = ResQColors.Muted,
    onSurfaceVariant = ResQColors.MutedForeground,
    error = ResQColors.Emergency,
    onError = Color.White,
    outline = ResQColors.Border,
)

private val ResQTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

private val ResQShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun ResQTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = ResQTypography,
        shapes = ResQShapes,
        content = content,
    )
}
