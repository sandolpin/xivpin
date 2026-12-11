package com.sandolpin.xivpin.ui.components

import androidx.compose.ui.unit.sp
import androidx.compose.runtime.staticCompositionLocalOf
import com.sandolpin.xivpin.core.datastore.AppSettings

/**
 * いまの設定を、全画面から読むための窓口。MainActivity で提供する。
 * 設定が変わると、読んでいる画面だけが作り直される。
 */
val LocalAppSettings = staticCompositionLocalOf { AppSettings() }

/** 作品画面のタイトルの文字スタイル。設定の「タイトルの文字サイズ」に合わせる。 */
@androidx.compose.runtime.Composable
fun workTitleStyle(standard: androidx.compose.ui.text.TextStyle): androidx.compose.ui.text.TextStyle =
    if (LocalAppSettings.current.titleSize == com.sandolpin.xivpin.core.datastore.TitleSize.SMALL) {
        standard.copy(fontSize = 17.sp, lineHeight = 24.sp)
    } else {
        standard
    }
