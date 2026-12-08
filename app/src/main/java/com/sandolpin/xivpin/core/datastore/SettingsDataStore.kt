package com.sandolpin.xivpin.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * アプリ内の設定の保存先。
 * 読むときは [settings] で全項目を1つの [AppSettings] として受け取り、
 * 書くときは [update] で「いまの設定から新しい設定を作る」関数を渡す(読み書きが1回の操作になるので、
 * 続けて何項目か変えても取りこぼさない)。
 */
@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val DARK_MODE = stringPreferencesKey("dark_mode")
        val WALLPAPER_COLOR = booleanPreferencesKey("wallpaper_color")
        val LIQUID_GLASS_NAV = booleanPreferencesKey("liquid_glass_nav")
        val GLASS_OPACITY = intPreferencesKey("glass_opacity")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val SEARCH_GRID_COLUMNS = intPreferencesKey("search_grid_columns")
        val PREVIEW_QUALITY = stringPreferencesKey("preview_quality")
        val VIEWER_MODE = stringPreferencesKey("viewer_mode")
        val DYNAMIC_BG = booleanPreferencesKey("dynamic_bg")
        val DYNAMIC_STRENGTH = intPreferencesKey("dynamic_strength")
        val DYNAMIC_SHADOW = booleanPreferencesKey("dynamic_shadow")
        val DYNAMIC_AUTO_TEXT = booleanPreferencesKey("dynamic_auto_text")
        val SEARCH_TARGET = stringPreferencesKey("search_target")
        val SEARCH_SORT = stringPreferencesKey("search_sort")
        val SEARCH_PAGING = stringPreferencesKey("search_paging")
        val SEARCH_SHOW_R18 = booleanPreferencesKey("search_show_r18")
        val SHOW_AI = booleanPreferencesKey("show_ai")
        val SHOW_R18 = booleanPreferencesKey("show_r18")
        val PRIVATE_BOOKMARK = booleanPreferencesKey("private_bookmark")
        val DOWNLOAD_NAME = stringPreferencesKey("download_name")
    }

    private val data: Flow<Preferences> = context.settingsDataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }

    val settings: Flow<AppSettings> = data.map(::read).distinctUntilChanged()

    val showR18: Flow<Boolean> = settings.map { it.showR18 }.distinctUntilChanged()
    val showAi: Flow<Boolean> = settings.map { it.showAi }.distinctUntilChanged()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.settingsDataStore.edit { prefs -> write(prefs, transform(read(prefs))) }
    }

    private fun read(p: Preferences): AppSettings {
        val d = AppSettings()
        return AppSettings(
            darkMode = p.enumOf(Keys.DARK_MODE, d.darkMode),
            useWallpaperColor = p[Keys.WALLPAPER_COLOR] ?: d.useWallpaperColor,
            liquidGlassNav = p[Keys.LIQUID_GLASS_NAV] ?: d.liquidGlassNav,
            glassOpacity = (p[Keys.GLASS_OPACITY] ?: d.glassOpacity).coerceIn(0, 60),
            gridColumns = p[Keys.GRID_COLUMNS] ?: d.gridColumns,
            searchGridColumns = p[Keys.SEARCH_GRID_COLUMNS] ?: d.searchGridColumns,
            previewQuality = p.enumOf(Keys.PREVIEW_QUALITY, d.previewQuality),
            viewerMode = p.enumOf(Keys.VIEWER_MODE, d.viewerMode),
            dynamicBackground = p[Keys.DYNAMIC_BG] ?: d.dynamicBackground,
            dynamicStrength = (p[Keys.DYNAMIC_STRENGTH] ?: d.dynamicStrength).coerceIn(5, 100),
            dynamicTextShadow = p[Keys.DYNAMIC_SHADOW] ?: d.dynamicTextShadow,
            dynamicAutoTextColor = p[Keys.DYNAMIC_AUTO_TEXT] ?: d.dynamicAutoTextColor,
            searchTarget = p.enumOf(Keys.SEARCH_TARGET, d.searchTarget),
            searchSort = p.enumOf(Keys.SEARCH_SORT, d.searchSort),
            searchPaging = p.enumOf(Keys.SEARCH_PAGING, d.searchPaging),
            searchShowR18 = p[Keys.SEARCH_SHOW_R18] ?: d.searchShowR18,
            showAi = p[Keys.SHOW_AI] ?: d.showAi,
            showR18 = p[Keys.SHOW_R18] ?: d.showR18,
            privateBookmark = p[Keys.PRIVATE_BOOKMARK] ?: d.privateBookmark,
            downloadName = p[Keys.DOWNLOAD_NAME]?.let(::parseNameParts) ?: d.downloadName,
        )
    }

    private fun write(p: MutablePreferences, s: AppSettings) {
        p[Keys.DARK_MODE] = s.darkMode.name
        p[Keys.WALLPAPER_COLOR] = s.useWallpaperColor
        p[Keys.LIQUID_GLASS_NAV] = s.liquidGlassNav
        p[Keys.GLASS_OPACITY] = s.glassOpacity
        p[Keys.GRID_COLUMNS] = s.gridColumns
        p[Keys.SEARCH_GRID_COLUMNS] = s.searchGridColumns
        p[Keys.PREVIEW_QUALITY] = s.previewQuality.name
        p[Keys.VIEWER_MODE] = s.viewerMode.name
        p[Keys.DYNAMIC_BG] = s.dynamicBackground
        p[Keys.DYNAMIC_STRENGTH] = s.dynamicStrength
        p[Keys.DYNAMIC_SHADOW] = s.dynamicTextShadow
        p[Keys.DYNAMIC_AUTO_TEXT] = s.dynamicAutoTextColor
        p[Keys.SEARCH_TARGET] = s.searchTarget.name
        p[Keys.SEARCH_SORT] = s.searchSort.name
        p[Keys.SEARCH_PAGING] = s.searchPaging.name
        p[Keys.SEARCH_SHOW_R18] = s.searchShowR18
        p[Keys.SHOW_AI] = s.showAi
        p[Keys.SHOW_R18] = s.showR18
        p[Keys.PRIVATE_BOOKMARK] = s.privateBookmark
        p[Keys.DOWNLOAD_NAME] = s.downloadName.joinToString(",") { it.name }
    }

    /** 保存された文字列が壊れていても、読めるものだけ拾い、1つも無ければ初期値にする。 */
    private fun parseNameParts(raw: String): List<DownloadNamePart> =
        raw.split(',')
            .mapNotNull { name -> DownloadNamePart.entries.firstOrNull { it.name == name } }
            .distinct()
            .ifEmpty { AppSettings().downloadName }

    private inline fun <reified E : Enum<E>> Preferences.enumOf(key: Preferences.Key<String>, default: E): E {
        val name = this[key] ?: return default
        return enumValues<E>().firstOrNull { it.name == name } ?: default
    }
}
