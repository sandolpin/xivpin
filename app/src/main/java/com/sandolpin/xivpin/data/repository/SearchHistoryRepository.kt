package com.sandolpin.xivpin.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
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

private val Context.historyDataStore: DataStore<Preferences> by preferencesDataStore(name = "search_history")

/**
 * 検索履歴(新しい順)。端末の中だけに保存する。
 * 検索語に改行は入らないので、改行区切りの1つの文字列にして持つ。
 */
@Singleton
class SearchHistoryRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val key = stringPreferencesKey("words")

    val words: Flow<List<String>> = context.historyDataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs -> prefs[key].orEmpty().split('\n').filter { it.isNotBlank() } }
        .distinctUntilChanged()

    /** 同じ語は先頭に移す。多すぎる分は古いものから捨てる。 */
    suspend fun add(word: String) {
        val trimmed = word.trim().replace('\n', ' ')
        if (trimmed.isEmpty()) return
        context.historyDataStore.edit { prefs ->
            val current = prefs[key].orEmpty().split('\n').filter { it.isNotBlank() && it != trimmed }
            prefs[key] = (listOf(trimmed) + current).take(MAX_ITEMS).joinToString("\n")
        }
    }

    suspend fun clear() {
        context.historyDataStore.edit { it.remove(key) }
    }

    private companion object {
        const val MAX_ITEMS = 30
    }
}
