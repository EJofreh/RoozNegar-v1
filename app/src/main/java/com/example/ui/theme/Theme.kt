package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppSettings

val VazirmatnFontFamily = FontFamily(
    Font(R.font.vazirmatn, FontWeight.Normal),
    Font(R.font.vazirmatn, FontWeight.Medium),
    Font(R.font.vazirmatn, FontWeight.SemiBold),
    Font(R.font.vazirmatn, FontWeight.Bold)
)

data class RuznegarPalette(
    val primary: Color,
    val primarySoft: Color,
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val text: Color,
    val muted: Color,
    val border: Color,
    val isDark: Boolean
)

val LocalRuznegarPalette = staticCompositionLocalOf {
    RuznegarPalette(
        primary = Color(0xFF2563EB),
        primarySoft = Color(0x1F2563EB),
        bg = Color(0xFFF1F5F9),
        surface = Color(0xFFFFFFFF),
        surface2 = Color(0xFFF8FAFC),
        text = Color(0xFF0F172A),
        muted = Color(0xFF64748B),
        border = Color(0xFFE2E8F0),
        isDark = false
    )
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFF2563EB)): Color {
    return runCatching {
        val clean = hex.trim().removePrefix("#")
        val argb = when (clean.length) {
            6 -> 0xFF000000L or clean.toLong(16)
            8 -> clean.toLong(16)
            else -> return fallback
        }
        Color(argb)
    }.getOrDefault(fallback)
}

fun paletteForSettings(settings: AppSettings): RuznegarPalette {
    val primary = parseHexColor(settings.primaryColor, Color(0xFF2563EB))
    val primarySoft = primary.copy(alpha = 0.12f)
    return when (settings.theme) {
        "dark" -> RuznegarPalette(
            primary = primary,
            primarySoft = primarySoft,
            bg = Color(0xFF0B1120),
            surface = Color(0xFF1E293B),
            surface2 = Color(0xFF0F172A),
            text = Color(0xFFF8FAFC),
            muted = Color(0xFF94A3B8),
            border = Color(0xFF334155),
            isDark = true
        )
        "ocean" -> RuznegarPalette(
            primary = primary,
            primarySoft = primarySoft,
            bg = Color(0xFFECFEFF),
            surface = Color(0xFFFFFFFF),
            surface2 = Color(0xFFF0FDFA),
            text = Color(0xFF0F172A),
            muted = Color(0xFF475569),
            border = Color(0xFFBAE6FD),
            isDark = false
        )
        "emerald" -> RuznegarPalette(
            primary = primary,
            primarySoft = primarySoft,
            bg = Color(0xFFECFDF5),
            surface = Color(0xFFFFFFFF),
            surface2 = Color(0xFFF0FDF4),
            text = Color(0xFF064E3B),
            muted = Color(0xFF4B5563),
            border = Color(0xFFBBF7D0),
            isDark = false
        )
        "midnight" -> RuznegarPalette(
            primary = primary,
            primarySoft = primarySoft,
            bg = Color(0xFF140F24),
            surface = Color(0xFF1F1738),
            surface2 = Color(0xFF17112B),
            text = Color(0xFFF5F3FF),
            muted = Color(0xFFA78BFA),
            border = Color(0xFF3B2D66),
            isDark = true
        )
        else -> RuznegarPalette(
            primary = primary,
            primarySoft = primarySoft,
            bg = Color(0xFFF1F5F9),
            surface = Color(0xFFFFFFFF),
            surface2 = Color(0xFFF8FAFC),
            text = Color(0xFF0F172A),
            muted = Color(0xFF64748B),
            border = Color(0xFFE2E8F0),
            isDark = false
        )
    }
}

@Composable
fun RuznegarTheme(
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val palette = paletteForSettings(settings)
    val fontFamily = when (settings.font) {
        "Vazirmatn" -> VazirmatnFontFamily
        "Tahoma" -> FontFamily.SansSerif
        else -> FontFamily.Default
    }
    val scale = (settings.fontSize.coerceIn(12, 18)) / 14f

    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            primaryContainer = palette.primarySoft,
            onPrimaryContainer = palette.text,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surface2,
            onSurfaceVariant = palette.muted,
            outline = palette.border
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            primaryContainer = palette.primarySoft,
            onPrimaryContainer = palette.primary,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surface2,
            onSurfaceVariant = palette.muted,
            outline = palette.border
        )
    }

    val typography = Typography(
        headlineSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (20 * scale).sp),
        titleMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (16 * scale).sp),
        titleSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (14 * scale).sp),
        bodyLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = (15 * scale).sp),
        bodyMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = (13.5 * scale).sp),
        bodySmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = (12 * scale).sp),
        labelMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = (11.5 * scale).sp),
        labelSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = (10.5 * scale).sp)
    )

    val shapes = Shapes(
        small = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
        medium = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
        large = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
        extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(22.dp)
    )

    val layoutDir = if (settings.language == "en") LayoutDirection.Ltr else LayoutDirection.Rtl

    CompositionLocalProvider(
        LocalRuznegarPalette provides palette,
        LocalLayoutDirection provides layoutDir
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
