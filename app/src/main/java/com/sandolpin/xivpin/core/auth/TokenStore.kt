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
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

data class Tokens(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtMillis: Long,
    val userId: String,
    /** 保存済みアカウントの一覧に出す名前とアイコン(取れたときだけ) */
    val name: String = "",
    val avatarUrl: String? = null,
)

/** 切り替えのために保存してあるアカウント1件(トークンは含まない)。 */
data class SavedAccount(
    val userId: String,
    val name: String,
    val avatarUrl: String?,
)

@Serializable
private data class StoredAccount(
    val userId: String,
    val name: String = "",
    val avatarUrl: String? = null,
    /** 暗号化したリフレッシュトークン */
    val refreshToken: String,
)

private val Context.tokenDataStore: DataStore<Preferences> by preferencesDataStore(name = "tokens")
private val Context.accountsDataStore: DataStore<Preferences> by preferencesDataStore(name = "accounts")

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

    // ---- 保存済みアカウント(切り替え用) ----
    // 使用中のトークンは上の tokens に1つだけ持ち、切り替えられるよう、全アカウントのリフレッシュトークンを別に持つ。
    // リフレッシュトークンは更新のたびに新しくなるので、save() のたびに、使用中のアカウントの分を書き換える。

    private val accountsKey = stringPreferencesKey("accounts")
    private val json = Json { ignoreUnknownKeys = true }

    private fun readAccounts(prefs: Preferences): List<StoredAccount> {
        val raw = prefs[accountsKey] ?: return emptyList()
        return runCatching { json.decodeFromString(ListSerializer(StoredAccount.serializer()), raw) }.getOrDefault(emptyList())
    }

    val accounts: Flow<List<SavedAccount>> = context.accountsDataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs -> readAccounts(prefs).map { SavedAccount(it.userId, it.name, it.avatarUrl) } }

    /** 切り替え先のリフレッシュトークン。保存が無い・復号できないときは null */
    suspend fun refreshTokenOf(userId: String): String? {
        val stored = readAccounts(context.accountsDataStore.data.first()).firstOrNull { it.userId == userId } ?: return null
        return runCatching { cipher.decrypt(stored.refreshToken) }.getOrNull()
    }

    /** 使用中のアカウントを、切り替え用の一覧にも入れておく(この更新より前にログインしたアカウント用)。名前とアイコンが分かれば書き込む。 */
    suspend fun syncCurrentAccount(name: String?, avatarUrl: String?) {
        val current = getTokens() ?: return
        upsertAccount(current.copy(name = name ?: current.name, avatarUrl = avatarUrl ?: current.avatarUrl))
    }

    suspend fun removeAccount(userId: String) {
        context.accountsDataStore.edit { prefs ->
            val rest = readAccounts(prefs).filterNot { it.userId == userId }
            prefs[accountsKey] = json.encodeToString(ListSerializer(StoredAccount.serializer()), rest)
        }
    }

    private suspend fun upsertAccount(tokens: Tokens) {
        if (tokens.userId.isEmpty()) return
        context.accountsDataStore.edit { prefs ->
            val list = readAccounts(prefs)
            val old = list.firstOrNull { it.userId == tokens.userId }
            val updated = StoredAccount(
                userId = tokens.userId,
                name = tokens.name.ifEmpty { old?.name.orEmpty() },
                avatarUrl = tokens.avatarUrl ?: old?.avatarUrl,
                refreshToken = cipher.encrypt(tokens.refreshToken),
            )
            val next = if (old == null) list + updated else list.map { if (it.userId == tokens.userId) updated else it }
            prefs[accountsKey] = json.encodeToString(ListSerializer(StoredAccount.serializer()), next)
        }
    }

    suspend fun save(tokens: Tokens) {
        upsertAccount(tokens)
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
