package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.GlassDisableReason

private val QibrooLightColorScheme = lightColorScheme(
    primary = QibrooAccentLight,
    onPrimary = QibrooPureWhite,
    primaryContainer = QibrooLightGrey,
    onPrimaryContainer = LightInk,
    secondary = QibrooCharcoal,
    onSecondary = QibrooPureWhite,
    secondaryContainer = Color(0xFFE0E3EA),
    onSecondaryContainer = LightInk,
    tertiary = Color(0xFF474C56),
    onTertiary = QibrooPureWhite,
    tertiaryContainer = Color(0xFFEAEDF2),
    onTertiaryContainer = LightInk,
    background = LightBackground,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightInkMuted,
    outline = LightBorderSubtle,
    error = QibrooError,
    onError = QibrooPureWhite
)

private val QibrooDarkColorScheme = darkColorScheme(
    primary = QibrooAccentDark,
    onPrimary = QibrooPureBlack,
    primaryContainer = QibrooCharcoal,
    onPrimaryContainer = DarkInk,
    secondary = Color(0xFFD1D6E0),
    onSecondary = QibrooPureBlack,
    secondaryContainer = Color(0xFF252A33),
    onSecondaryContainer = DarkInk,
    tertiary = Color(0xFFA0A8B8),
    onTertiary = QibrooPureBlack,
    tertiaryContainer = Color(0xFF1E232B),
    onTertiaryContainer = DarkInk,
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkBorderSubtle,
    error = QibrooErrorDark,
    onError = QibrooPureBlack
)

private val QibrooShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Immutable
data class QibrooGlassTokens(
    val glassEnabled: Boolean,
    val disableReason: GlassDisableReason = GlassDisableReason.NONE,
    val isDark: Boolean,
    val blueTint: Color,
    val barFill: Color,
    val cardFill: Color,
    val softFill: Color,
    val borderTop: Color,
    val borderBottom: Color,
    val fresnelRim: Color,
    val innerBevelDark: Color,
    val shadowColor: Color,
    val pillAccent: Color,
    val onPillAccent: Color,
    val textPrimary: Color,
    val textMuted: Color
)

val LocalQibrooGlass = staticCompositionLocalOf {
    QibrooGlassTokens(
        glassEnabled = true,
        disableReason = GlassDisableReason.NONE,
        isDark = false,
        blueTint = GlassBlueTint.copy(alpha = GLASS_BLUE_TINT_ALPHA),
        barFill = LightGlassStrong,
        cardFill = LightGlassMedium,
        softFill = LightGlassSoft,
        borderTop = LightBorderHairline,
        borderBottom = Color(0x66FFFFFF),
        fresnelRim = Color(0xEBFFFFFF),
        innerBevelDark = Color(0x180B192C),
        shadowColor = Color(0x280D1B2A),
        pillAccent = QibrooAccentLight,
        onPillAccent = QibrooPureWhite,
        textPrimary = LightInk,
        textMuted = LightInkMuted
    )
}

@Composable
fun QibrooTheme(
    darkTheme: Boolean = false,
    glassEnabled: Boolean = true,
    glassDisableReason: GlassDisableReason = if (glassEnabled) GlassDisableReason.NONE else GlassDisableReason.USER_OFF,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) QibrooDarkColorScheme else QibrooLightColorScheme
    val glassTokens = if (darkTheme) {
        QibrooGlassTokens(
            glassEnabled = glassEnabled,
            disableReason = glassDisableReason,
            isDark = true,
            blueTint = if (glassEnabled) GlassBlueTint.copy(alpha = GLASS_BLUE_TINT_ALPHA) else Color.Transparent,
            barFill = if (glassEnabled) DarkGlassStrong else DarkSolidFallback,
            cardFill = if (glassEnabled) DarkGlassMedium else DarkSolidFallback,
            softFill = if (glassEnabled) DarkGlassSoft else DarkSurfaceVariant,
            borderTop = if (glassEnabled) DarkBorderHairline else Color(0x24FFFFFF),
            borderBottom = if (glassEnabled) Color(0x28FFFFFF) else Color(0x14FFFFFF),
            fresnelRim = if (glassEnabled) Color(0x66FFFFFF) else Color(0x24FFFFFF),
            innerBevelDark = Color(0x66000000),
            shadowColor = if (glassEnabled) Color(0x9E000000) else Color(0x40000000),
            pillAccent = QibrooAccentDark,
            onPillAccent = QibrooPureBlack,
            textPrimary = DarkInk,
            textMuted = DarkInkMuted
        )
    } else {
        QibrooGlassTokens(
            glassEnabled = glassEnabled,
            disableReason = glassDisableReason,
            isDark = false,
            blueTint = if (glassEnabled) GlassBlueTint.copy(alpha = GLASS_BLUE_TINT_ALPHA) else Color.Transparent,
            barFill = if (glassEnabled) LightGlassStrong else LightSolidFallback,
            cardFill = if (glassEnabled) LightGlassMedium else LightSolidFallback,
            softFill = if (glassEnabled) LightGlassSoft else LightSurfaceVariant,
            borderTop = if (glassEnabled) LightBorderHairline else Color(0x1F000000),
            borderBottom = if (glassEnabled) Color(0x73FFFFFF) else Color(0x14000000),
            fresnelRim = if (glassEnabled) Color(0xEBFFFFFF) else Color(0x1F000000),
            innerBevelDark = Color(0x180B192C),
            shadowColor = if (glassEnabled) Color(0x260D1B2A) else Color(0x14000000),
            pillAccent = QibrooAccentLight,
            onPillAccent = QibrooPureWhite,
            textPrimary = LightInk,
            textMuted = LightInkMuted
        )
    }

    CompositionLocalProvider(LocalQibrooGlass provides glassTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = QibrooShapes,
            content = content
        )
    }
}
