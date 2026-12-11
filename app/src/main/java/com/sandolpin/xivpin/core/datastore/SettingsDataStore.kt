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
        val DYNAMIC_SPEED = intPreferencesKey("dynamic_speed")
        val DYNAMIC_PATTERN = stringPreferencesKey("dynamic_pattern")
        val STAGGER_ENABLED = booleanPreferencesKey("stagger_enabled")
        val STAGGER_TYPE = stringPreferencesKey("stagger_type")
        val STAGGER_FROM = stringPreferencesKey("stagger_from")
        val DYNAMIC_SHADOW = booleanPreferencesKey("dynamic_shadow")
        val DYNAMIC_AUTO_TEXT = booleanPreferencesKey("dynamic_auto_text")
        val SEARCH_TARGET = stringPreferencesKey("search_target")
        val SEARCH_SORT = stringPreferencesKey("search_sort")
        val SEARCH_PAGING = stringPreferencesKey("search_paging")
        val SEARCH_SHOW_R18 = booleanPreferencesKey("search_show_r18")
        val SHOW_AI = booleanPreferencesKey("show_ai")
        val SHOW_R18 = booleanPreferencesKey("show_r18")
        val SHOW_R18G = booleanPreferencesKey("show_r18g")
        val HIDDEN_WORK_DISPLAY = stringPreferencesKey("hidden_work_display")
        val PRIVATE_BOOKMARK = booleanPreferencesKey("private_bookmark")
        val DOWNLOAD_NAME = stringPreferencesKey("download_name")
        val CLOSE_ANIMATION = stringPreferencesKey("close_animation")
        val MULTI_PAGE_LAYOUT = stringPreferencesKey("multi_page_layout")
        val TITLE_SIZE = stringPreferencesKey("title_size")
        val NAV_TABS = stringPreferencesKey("nav_tabs")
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
            gridColumns = GridColumnOptions.normalize(p[Keys.GRID_COLUMNS] ?: d.gridColumns),
            searchGridColumns = GridColumnOptions.normalize(p[Keys.SEARCH_GRID_COLUMNS] ?: d.searchGridColumns),
            previewQuality = p.enumOf(Keys.PREVIEW_QUALITY, d.previewQuality),
            viewerMode = p.enumOf(Keys.VIEWER_MODE, d.viewerMode),
            dynamicBackground = p[Keys.DYNAMIC_BG] ?: d.dynamicBackground,
            dynamicStrength = (p[Keys.DYNAMIC_STRENGTH] ?: d.dynamicStrength).coerceIn(5, 100),
            dynamicSpeed = (p[Keys.DYNAMIC_SPEED] ?: d.dynamicSpeed).coerceIn(20, 300),
            dynamicPattern = p.enumOf(Keys.DYNAMIC_PATTERN, d.dynamicPattern),
            staggerEnabled = p[Keys.STAGGER_ENABLED] ?: d.staggerEnabled,
            staggerType = p.enumOf(Keys.STAGGER_TYPE, d.staggerType),
            staggerFrom = p.enumOf(Keys.STAGGER_FROM, d.staggerFrom),
            dynamicTextShadow = p[Keys.DYNAMIC_SHADOW] ?: d.dynamicTextShadow,
            dynamicAutoTextColor = p[Keys.DYNAMIC_AUTO_TEXT] ?: d.dynamicAutoTextColor,
            searchTarget = p.enumOf(Keys.SEARCH_TARGET, d.searchTarget),
            searchSort = p.enumOf(Keys.SEARCH_SORT, d.searchSort),
            searchPaging = p.enumOf(Keys.SEARCH_PAGING, d.searchPaging),
            searchShowR18 = p[Keys.SEARCH_SHOW_R18] ?: d.searchShowR18,
            showAi = p[Keys.SHOW_AI] ?: d.showAi,
            showR18 = p[Keys.SHOW_R18] ?: d.showR18,
            showR18G = p[Keys.SHOW_R18G] ?: d.showR18G,
            hiddenWorkDisplay = p.enumOf(Keys.HIDDEN_WORK_DISPLAY, d.hiddenWorkDisplay),
            privateBookmark = p[Keys.PRIVATE_BOOKMARK] ?: d.privateBookmark,
            downloadName = p[Keys.DOWNLOAD_NAME]?.let(::parseNameParts) ?: d.downloadName,
            closeAnimation = p.enumOf(Keys.CLOSE_ANIMATION, d.closeAnimation),
            multiPageLayout = p.enumOf(Keys.MULTI_PAGE_LAYOUT, d.multiPageLayout),
            titleSize = p.enumOf(Keys.TITLE_SIZE, d.titleSize),
            // 空の文字列は「すべて非表示」。キー自体が無いときだけ初期値
            navTabs = p[Keys.NAV_TABS]?.let(::parseNavTabs) ?: d.navTabs,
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
        p[Keys.DYNAMIC_SPEED] = s.dynamicSpeed
        p[Keys.DYNAMIC_PATTERN] = s.dynamicPattern.name
        p[Keys.STAGGER_ENABLED] = s.staggerEnabled
        p[Keys.STAGGER_TYPE] = s.staggerType.name
        p[Keys.STAGGER_FROM] = s.staggerFrom.name
        p[Keys.DYNAMIC_SHADOW] = s.dynamicTextShadow
        p[Keys.DYNAMIC_AUTO_TEXT] = s.dynamicAutoTextColor
        p[Keys.SEARCH_TARGET] = s.searchTarget.name
        p[Keys.SEARCH_SORT] = s.searchSort.name
        p[Keys.SEARCH_PAGING] = s.searchPaging.name
        p[Keys.SEARCH_SHOW_R18] = s.searchShowR18
        p[Keys.SHOW_AI] = s.showAi
        p[Keys.SHOW_R18] = s.showR18
        p[Keys.SHOW_R18G] = s.showR18G
        p[Keys.HIDDEN_WORK_DISPLAY] = s.hiddenWorkDisplay.name
        p[Keys.PRIVATE_BOOKMARK] = s.privateBookmark
        p[Keys.DOWNLOAD_NAME] = s.downloadName.joinToString(",") { it.name }
        p[Keys.CLOSE_ANIMATION] = s.closeAnimation.name
        p[Keys.MULTI_PAGE_LAYOUT] = s.multiPageLayout.name
        p[Keys.TITLE_SIZE] = s.titleSize.name
        p[Keys.NAV_TABS] = s.navTabs.joinToString(",") { it.name }
    }

    /** 保存された文字列が壊れていても、読めるものだけ拾い、1つも無ければ初期値にする。 */
    private fun parseNameParts(raw: String): List<DownloadNamePart> =
        raw.split(',')
            .mapNotNull { name -> DownloadNamePart.entries.firstOrNull { it.name == name } }
            .distinct()
            .ifEmpty { AppSettings().downloadName }

    private fun parseNavTabs(raw: String): List<NavTab> =
        raw.split(',')
            .mapNotNull { name -> NavTab.entries.firstOrNull { it.name == name } }
            .distinct()

    private inline fun <reified E : Enum<E>> Preferences.enumOf(key: Preferences.Key<String>, default: E): E {
        val name = this[key] ?: return default
        return enumValues<E>().firstOrNull { it.name == name } ?: default
    }
}
