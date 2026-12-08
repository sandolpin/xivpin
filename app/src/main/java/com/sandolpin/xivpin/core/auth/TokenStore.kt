package com.sandolpin.xivpin.core.auth

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class Tokens(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtMillis: Long,
    val userId: String,
)

private val Context.tokenDataStore: DataStore<Preferences> by preferencesDataStore(name = "tokens")

/**
 * トークンの保存先。値は TokenCipher で暗号化してから DataStore に書く。
 * 復号に失敗した場合(端末の鍵が消えた等)は、未ログインとして扱う。
 */
@Singleton
class TokenStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cipher: TokenCipher,
) {
    private object Keys {
        val ACCESS = stringPreferencesKey("access_token")
        val REFRESH = stringPreferencesKey("refresh_token")
        val EXPIRES_AT = longPreferencesKey("expires_at")
        val USER_ID = stringPreferencesKey("user_id")
    }

    val tokens: Flow<Tokens?> = context.tokenDataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs -> decode(prefs) }

    suspend fun getTokens(): Tokens? = tokens.first()

    suspend fun save(tokens: Tokens) {
        context.tokenDataStore.edit { prefs ->
            prefs[Keys.ACCESS] = cipher.encrypt(tokens.accessToken)
            prefs[Keys.REFRESH] = cipher.encrypt(tokens.refreshToken)
            prefs[Keys.EXPIRES_AT] = tokens.expiresAtMillis
            prefs[Keys.USER_ID] = tokens.userId
        }
    }

    suspend fun clear() {
        context.tokenDataStore.edit { it.clear() }
    }

    private fun decode(prefs: Preferences): Tokens? {
        val access = prefs[Keys.ACCESS] ?: return null
        val refresh = prefs[Keys.REFRESH] ?: return null
        return runCatching {
            Tokens(
                accessToken = cipher.decrypt(access),
                refreshToken = cipher.decrypt(refresh),
                expiresAtMillis = prefs[Keys.EXPIRES_AT] ?: 0L,
                userId = prefs[Keys.USER_ID].orEmpty(),
            )
        }.getOrNull()
    }
}
