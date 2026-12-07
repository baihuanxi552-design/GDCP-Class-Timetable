package cn.gdcp.timetable

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle

data class AppThemeState(
    val mode: ColorSchemeMode = ColorSchemeMode.MonetSystem,
    val keyColorIndex: Int = 0,
    val colorSpec: ThemeColorSpec = ThemeColorSpec.Spec2025,
    val paletteStyle: ThemePaletteStyle = ThemePaletteStyle.TonalSpot,
) {
    val isMonet: Boolean
        get() = mode == ColorSchemeMode.MonetSystem ||
            mode == ColorSchemeMode.MonetLight ||
            mode == ColorSchemeMode.MonetDark

    val keyColor: Color?
        get() = ThemeSettings.KEY_COLORS.getOrNull(keyColorIndex)?.second

    fun isDark(systemDark: Boolean): Boolean = when (mode) {
        ColorSchemeMode.Light, ColorSchemeMode.MonetLight -> false
        ColorSchemeMode.Dark, ColorSchemeMode.MonetDark -> true
        ColorSchemeMode.System, ColorSchemeMode.MonetSystem -> systemDark
    }

    fun toController(): ThemeController = ThemeController(
        colorSchemeMode = mode,
        keyColor = if (isMonet) keyColor else null,
        colorSpec = colorSpec,
        paletteStyle = paletteStyle,
    )
}

object ThemeSettings {
    private const val PREF_FILE = "school"
    private const val KEY_MODE = "themeColorMode"
    private const val KEY_COLOR_INDEX = "themeKeyColorIndex"
    private const val KEY_COLOR_SPEC = "themeColorSpec"
    private const val KEY_PALETTE_STYLE = "themePaletteStyle"

    val COLOR_MODES: List<Pair<ColorSchemeMode, String>> = listOf(
        ColorSchemeMode.System to "跟随系统",
        ColorSchemeMode.Light to "浅色模式",
        ColorSchemeMode.Dark to "深色模式",
        ColorSchemeMode.MonetSystem to "莫奈 · 跟随系统",
        ColorSchemeMode.MonetLight to "莫奈 · 浅色",
        ColorSchemeMode.MonetDark to "莫奈 · 深色",
    )

    val KEY_COLORS: List<Pair<String, Color?>> = listOf(
        "跟随系统壁纸" to null,
        "澎湃蓝" to Color(0xFF3482FF),
        "翡翠绿" to Color(0xFF2E9E6B),
        "丁香紫" to Color(0xFF7B5CFF),
        "落日橙" to Color(0xFFFF7A2F),
        "樱花粉" to Color(0xFFE85D8A),
        "青碧色" to Color(0xFF0096A6),
        "曜石红" to Color(0xFFE53935),
    )

    val COLOR_SPECS: List<Pair<ThemeColorSpec, String>> = listOf(
        ThemeColorSpec.Spec2021 to "2021 规范",
        ThemeColorSpec.Spec2025 to "2025 规范",
    )

    val PALETTE_STYLES: List<Pair<ThemePaletteStyle, String>> = listOf(
        ThemePaletteStyle.TonalSpot to "标准 (TonalSpot)",
        ThemePaletteStyle.Neutral to "中性 (Neutral)",
        ThemePaletteStyle.Vibrant to "鲜艳 (Vibrant)",
        ThemePaletteStyle.Expressive to "表现力 (Expressive)",
        ThemePaletteStyle.Rainbow to "彩虹 (Rainbow)",
        ThemePaletteStyle.FruitSalad to "果味 (FruitSalad)",
        ThemePaletteStyle.Monochrome to "单色 (Monochrome)",
        ThemePaletteStyle.Fidelity to "忠实 (Fidelity)",
        ThemePaletteStyle.Content to "内容 (Content)",
        ThemePaletteStyle.Cmf to "CMF",
    )

    fun load(context: Context): AppThemeState {
        val prefs = context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
        val modeIndex = prefs.getInt(KEY_MODE, COLOR_MODES.indexOfFirst { it.first == ColorSchemeMode.MonetSystem })
        val keyColorIndex = prefs.getInt(KEY_COLOR_INDEX, 0).coerceIn(0, KEY_COLORS.lastIndex)
        val specIndex = prefs.getInt(KEY_COLOR_SPEC, COLOR_SPECS.indexOfFirst { it.first == ThemeColorSpec.Spec2025 })
        val styleIndex = prefs.getInt(KEY_PALETTE_STYLE, 0)
        return AppThemeState(
            mode = COLOR_MODES.getOrNull(modeIndex)?.first ?: ColorSchemeMode.MonetSystem,
            keyColorIndex = keyColorIndex,
            colorSpec = COLOR_SPECS.getOrNull(specIndex)?.first ?: ThemeColorSpec.Spec2025,
            paletteStyle = PALETTE_STYLES.getOrNull(styleIndex)?.first ?: ThemePaletteStyle.TonalSpot,
        )
    }

    fun save(context: Context, state: AppThemeState) {
        val modeIndex = COLOR_MODES.indexOfFirst { it.first == state.mode }.coerceAtLeast(0)
        val specIndex = COLOR_SPECS.indexOfFirst { it.first == state.colorSpec }.coerceAtLeast(0)
        val styleIndex = PALETTE_STYLES.indexOfFirst { it.first == state.paletteStyle }.coerceAtLeast(0)
        context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE).edit()
            .putInt(KEY_MODE, modeIndex)
            .putInt(KEY_COLOR_INDEX, state.keyColorIndex.coerceIn(0, KEY_COLORS.lastIndex))
            .putInt(KEY_COLOR_SPEC, specIndex)
            .putInt(KEY_PALETTE_STYLE, styleIndex)
            .apply()
    }
}

/** 全应用统一卡片容器颜色：始终基于当前活跃主题的 background / surfaceContainer 派生，避免写死色值导致主题色不一致。 */
@Composable
fun appGlassCardColors(): CardColors {
    val colors = MiuixTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f
    val container = colors.surfaceContainer
    val cardColor = if (container != colors.background && container.alpha >= 0.99f) {
        container
    } else {
        lerp(colors.background, colors.onBackground, if (isDark) 0.09f else 0.045f)
    }
    return GlassCardDefaults.colors(color = cardColor)
}
