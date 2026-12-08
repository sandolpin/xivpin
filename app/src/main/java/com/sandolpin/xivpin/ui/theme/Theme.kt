package com.sandolpin.xivpin.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * Materialの部品(ボタン、スナックバー、文字入力など)が内部で参照する色も、
 * Material標準の紫がかった色ではなく、[XivpinColors] から作った無彩色にそろえる。
 * ダイナミックカラー(端末の壁紙に合わせた色)は使わない。
 */
private fun XivpinColors.toColorScheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accent,
        onPrimaryContainer = onAccent,
        secondary = accent,
        onSecondary = onAccent,
        secondaryContainer = panel,
        onSecondaryContainer = onBackground,
        tertiary = accent,
        onTertiary = onAccent,
        background = background,
        onBackground = onBackground,
        surface = background,
        onSurface = onBackground,
        surfaceVariant = panel,
        onSurfaceVariant = subText,
        // 色の付いた「持ち上がり」を出さない
        surfaceTint = Color.Transparent,
        surfaceBright = background,
        surfaceDim = background,
        surfaceContainerLowest = background,
        surfaceContainerLow = background,
        surfaceContainer = card,
        surfaceContainerHigh = card,
        surfaceContainerHighest = panel,
        inverseSurface = onBackground,
        inverseOnSurface = background,
        inversePrimary = accent,
        outline = divider,
        outlineVariant = divider,
        error = error,
        onError = Color.White,
        scrim = Color.Black,
    )
}

/**
 * @param useWallpaperColor true なら、ボタンと選択中の色だけを端末の壁紙の色にする(Android 12以降)。
 *   背景・文字・灰色は白黒のまま。Android 11以前では何も起きない。
 */
@Composable
fun XivpinTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    useWallpaperColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val base = if (darkTheme) DarkXivpinColors else LightXivpinColors
    val context = LocalContext.current
    val colors = if (useWallpaperColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val wallpaper = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        base.copy(accent = wallpaper.primary, onAccent = wallpaper.onPrimary)
    } else {
        base
    }
    CompositionLocalProvider(LocalXivpinColors provides colors) {
        MaterialTheme(
            colorScheme = colors.toColorScheme(),
            typography = Typography,
        ) {
            // 画面全体の背景を白/黒にし、その上の文字の既定色も合わせる
            Surface(color = colors.background, contentColor = colors.onBackground, content = content)
        }
    }
}
