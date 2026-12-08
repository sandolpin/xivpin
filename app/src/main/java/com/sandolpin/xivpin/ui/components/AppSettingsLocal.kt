package com.sandolpin.xivpin.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import com.sandolpin.xivpin.core.datastore.AppSettings

/**
 * いまの設定を、全画面から読むための窓口。MainActivity で提供する。
 * 設定が変わると、読んでいる画面だけが作り直される。
 */
val LocalAppSettings = staticCompositionLocalOf { AppSettings() }
