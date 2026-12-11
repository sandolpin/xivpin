package com.sandolpin.xivpin.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** UI画像の青。ボタンと、選ばれているタブ・バー項目だけに使う。 */
val XivpinBlue = Color(0xFF0A7BFF)
val XivpinBlueLight = Color(0xFF4DA0FF)

/**
 * アプリで使う色の一覧。Materialの色(端末の壁紙から作られるデバイスカラーや、
 * Material標準のうっすら紫がかった灰色)は使わず、白・黒・無彩色の灰色と青だけで決める。
 *
 * - 背景は白と黒だけ(background / onBackground)
 * - 灰色は、カードの下地・仕切り・補助文字など、背景以外の用途に限る
 * - 色を足したいときは、ここに名前をつけて足す(画面側で色を直接書かない)
 */
@Immutable
data class XivpinColors(
    val isDark: Boolean,
    /** 画面の背景。白 or 黒 */
    val background: Color,
    /** 背景の上の文字・アイコン。黒 or 白 */
    val onBackground: Color,
    /** 作品カードなど、浮かせた面の色 */
    val card: Color,
    /** ユーザーカードなど、背景より一段目立たせる灰色の面 */
    val panel: Color,
    /** 画像の読み込み前の下地、スケルトン */
    val placeholder: Color,
    /** 仕切り線、枠線 */
    val divider: Color,
    /** 補助的な文字・アイコン(ユーザー名、非選択のタブなど) */
    val subText: Color,
    /** ボタン、選択中のタブ・バー項目の色 */
    val accent: Color,
    val onAccent: Color,
    /** ブックマーク済みのハート */
    val heart: Color,
    val error: Color,
)

val LightXivpinColors = XivpinColors(
    isDark = false,
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF000000),
    card = Color(0xFFFFFFFF),
    panel = Color(0xFFEEEEEE),
    placeholder = Color(0xFFE4E4E4),
    divider = Color(0xFFD6D6D6),
    subText = Color(0xFF666666),
    accent = XivpinBlue,
    onAccent = Color(0xFFFFFFFF),
    heart = Color(0xFFFF4D6D),
    error = Color(0xFFD32F2F),
)

val DarkXivpinColors = XivpinColors(
    isDark = true,
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    card = Color(0xFF2C2C2C),
    panel = Color(0xFF353535),
    placeholder = Color(0xFF3A3A3A),
    divider = Color(0xFF3D3D3D),
    subText = Color(0xFFA6A6A6),
    accent = XivpinBlueLight,
    onAccent = Color(0xFF000000),
    heart = Color(0xFFFF6B88),
    error = Color(0xFFEF5350),
)

val LocalXivpinColors = staticCompositionLocalOf { LightXivpinColors }

/** 画面側からは `Xivpin.colors.subText` のように読む。 */
object Xivpin {
    val colors: XivpinColors
        @Composable get() = LocalXivpinColors.current
}
