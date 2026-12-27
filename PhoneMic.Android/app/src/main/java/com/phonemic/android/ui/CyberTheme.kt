package com.phonemic.android.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.phonemic.android.core.AppThemeMode

/**
 * Dual-theme Cyberpunk: Edgerunners color palette backed by Phase 1 verified
 * W3C DTCG tokens (design-system/tokens.json & MASTER.md).
 * All contrast ratios verified against WCAG 2.2 AA (>= 4.5:1 text, >= 3.0:1 borders).
 */
@Immutable
data class CyberPalette(
    val isDark: Boolean,
    val bg: Color,
    val sidebar: Color,
    val panel: Color,
    val panelElev: Color,
    val panelHover: Color,
    val yellowSurfaceDark: Color,
    val text: Color,
    val textStrong: Color,
    val muted: Color,
    val sidebarText: Color,
    val sidebarMuted: Color,
    val line: Color,
    val lineStrong: Color,
    val sidebarStrong: Color,
    val yellow: Color,
    val yellowInk: Color,
    val yellowSoft: Color,
    val cyan: Color,
    val cyanInk: Color,
    val cyanSoft: Color,
    val lime: Color,
    val limeInk: Color,
    val limeSoft: Color,
    val crimson: Color,
    val crimsonInk: Color,
    val crimsonSoft: Color,
    val crimsonOnSoftElev: Color,
    val focusOuter: Color,
    val focusInner: Color,
    val gridLine: Color,
    val scanlineAlpha: Float,
    val hazardYellow: Color,
    val hazardDark: Color,
    val vuNormal: Color,
    val vuHigh: Color,
    val vuPeak: Color,
    val vuInactive: Color
)

val NightCityPalette = CyberPalette(
    isDark = true,
    bg = Color(0xFF07080D),
    sidebar = Color(0xFF0A0C12),
    panel = Color(0xFF0E121A),
    panelElev = Color(0xFF141A25),
    panelHover = Color(0xFF1B2331),
    yellowSurfaceDark = Color(0xFF07080D),
    text = Color(0xFFF3F6FB),
    textStrong = Color(0xFFFFFFFF),
    muted = Color(0xFF98A6BB),
    sidebarText = Color(0xFFF3F6FB),
    sidebarMuted = Color(0xFF98A6BB),
    line = Color(0xFF232C3D),
    lineStrong = Color(0xFF5B6C8A),
    sidebarStrong = Color(0xFF5B6C8A),
    yellow = Color(0xFFFCEE0A),
    yellowInk = Color(0xFF07080D),
    yellowSoft = Color(0x1FFCEE0A),
    cyan = Color(0xFF00F0FF),
    cyanInk = Color(0xFF041014),
    cyanSoft = Color(0x1F00F0FF),
    lime = Color(0xFF00FF9F),
    limeInk = Color(0xFF04100B),
    limeSoft = Color(0x1F00FF9F),
    crimson = Color(0xFFFF2A5F),
    crimsonInk = Color(0xFF07080D),
    crimsonSoft = Color(0x24FF2A5F),
    crimsonOnSoftElev = Color(0xFFF3F6FB),
    focusOuter = Color(0xFF00F0FF),
    focusInner = Color(0xFF07080D),
    gridLine = Color(0x0C00F0FF),
    scanlineAlpha = 0.045f,
    hazardYellow = Color(0xFFFCEE0A),
    hazardDark = Color(0xFF0A0C12),
    vuNormal = Color(0xFF00F0FF),
    vuHigh = Color(0xFFFCEE0A),
    vuPeak = Color(0xFFFF2A5F),
    vuInactive = Color(0xFF232C3D)
)

val CorpLightPalette = CyberPalette(
    isDark = false,
    bg = Color(0xFFECEEE6),
    sidebar = Color(0xFF11141B),
    panel = Color(0xFFF9FAF6),
    panelElev = Color(0xFFFFFFFF),
    panelHover = Color(0xFFF0F2EC),
    yellowSurfaceDark = Color(0xFF11141B),
    text = Color(0xFF12161F),
    textStrong = Color(0xFF06080C),
    muted = Color(0xFF4B5568),
    sidebarText = Color(0xFFF3F6FB),
    sidebarMuted = Color(0xFF98A6BB),
    line = Color(0xFFC7CDD8),
    lineStrong = Color(0xFF5C6678),
    sidebarStrong = Color(0xFF5B6C8A),
    yellow = Color(0xFFFCEE0A),
    yellowInk = Color(0xFF07080D),
    yellowSoft = Color(0xFF11141B),
    cyan = Color(0xFF00687A),
    cyanInk = Color(0xFFFFFFFF),
    cyanSoft = Color(0x1C00687A),
    lime = Color(0xFF006D46),
    limeInk = Color(0xFFFFFFFF),
    limeSoft = Color(0x1C006D46),
    crimson = Color(0xFFB8103A),
    crimsonInk = Color(0xFFFFFFFF),
    crimsonSoft = Color(0x1CB8103A),
    crimsonOnSoftElev = Color(0xFFB8103A),
    focusOuter = Color(0xFF12161F),
    focusInner = Color(0xFFFCEE0A),
    gridLine = Color(0x0E0A0E16),
    scanlineAlpha = 0.018f,
    hazardYellow = Color(0xFFFCEE0A),
    hazardDark = Color(0xFF0A0C12),
    vuNormal = Color(0xFF00687A),
    vuHigh = Color(0xFFFCEE0A),
    vuPeak = Color(0xFFB8103A),
    vuInactive = Color(0xFFC7CDD8)
)

object CyberTypography {
    val DisplayFont = FontFamily.SansSerif
    val MonoFont = FontFamily.Monospace

    val HeaderTitle = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 23.sp,
        letterSpacing = 1.6.sp
    )

    val Eyebrow = TextStyle(
        fontFamily = MonoFont,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 1.3.sp,
        fontFeatureSettings = "tnum"
    )

    val SectionTitle = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        letterSpacing = 1.1.sp
    )

    val MonoCode = TextStyle(
        fontFamily = MonoFont,
        fontWeight = FontWeight.Bold,
        fontSize = 10.5.sp,
        letterSpacing = 0.9.sp,
        fontFeatureSettings = "tnum"
    )

    val MonoReadout = TextStyle(
        fontFamily = MonoFont,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        letterSpacing = 0.5.sp,
        fontFeatureSettings = "tnum"
    )

    val MonoInput = TextStyle(
        fontFamily = MonoFont,
        fontWeight = FontWeight.Medium,
        fontSize = 13.5.sp,
        letterSpacing = 0.4.sp,
        fontFeatureSettings = "tnum"
    )

    val Body = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    )
}

val LocalCyberPalette = staticCompositionLocalOf { NightCityPalette }

object CyberTheme {
    val colors: CyberPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalCyberPalette.current
}

@Composable
fun PhoneMicCyberTheme(
    themeMode: AppThemeMode,
    content: @Composable () -> Unit
) {
    val palette = if (themeMode == AppThemeMode.DARK) NightCityPalette else CorpLightPalette

    val materialScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.yellow,
            onPrimary = palette.yellowInk,
            secondary = palette.cyan,
            onSecondary = palette.cyanInk,
            tertiary = palette.lime,
            onTertiary = palette.limeInk,
            error = palette.crimson,
            onError = palette.crimsonInk,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.panel,
            onSurface = palette.text,
            surfaceVariant = palette.panelElev,
            onSurfaceVariant = palette.muted,
            outline = palette.lineStrong,
            outlineVariant = palette.line
        )
    } else {
        lightColorScheme(
            primary = palette.yellow,
            onPrimary = palette.yellowInk,
            secondary = palette.cyan,
            onSecondary = palette.cyanInk,
            tertiary = palette.lime,
            onTertiary = palette.limeInk,
            error = palette.crimson,
            onError = palette.crimsonInk,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.panel,
            onSurface = palette.text,
            surfaceVariant = palette.panelElev,
            onSurfaceVariant = palette.muted,
            outline = palette.lineStrong,
            outlineVariant = palette.line
        )
    }

    CompositionLocalProvider(LocalCyberPalette provides palette) {
        MaterialTheme(
            colorScheme = materialScheme,
            content = content
        )
    }
}
