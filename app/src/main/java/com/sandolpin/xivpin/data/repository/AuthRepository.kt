package com.sandolpin.xivpin.data.repository

import android.webkit.CookieManager
import com.sandolpin.xivpin.core.auth.PkceGenerator
import com.sandolpin.xivpin.core.auth.SavedAccount
import com.sandolpin.xivpin.core.auth.TokenStore
import com.sandolpin.xivpin.core.auth.Tokens
import com.sandolpin.xivpin.core.network.PixivAuthApi
import com.sandolpin.xivpin.core.network.PixivConstants
import com.sandolpin.xivpin.data.remote.dto.AuthTokenResponse
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import retrofit2.HttpException

sealed interface AuthState {
    data object Loading : AuthState
    data object LoggedOut : AuthState
    data class LoggedIn(val userId: String) : AuthState
}

/** ログイン画面を開くときに作る。verifier はコード受け取り後のトークン交換で使う。 */
data class LoginRequest(val url: String, val verifier: String)

@Singleton
class AuthRepository @Inject constructor(
    private val authApi: PixivAuthApi,
    private val tokenStore: TokenStore,
) {
    /** トークンの有無から、ログイン状態を流す。更新に失敗してトークンが消えると LoggedOut になる。 */
    val authState: Flow<AuthState> = tokenStore.tokens.map { tokens ->
        if (tokens == null) AuthState.LoggedOut else AuthState.LoggedIn(tokens.userId)
    }

    fun createLoginRequest(): LoginRequest {
        val pkce = PkceGenerator.generate()
        val url = PixivConstants.LOGIN_URL.toHttpUrl().newBuilder()
            .addQueryParameter("code_challenge", pkce.challenge)
            .addQueryParameter("code_challenge_method", "S256")
            .addQueryParameter("client", "pixiv-android")
            .build()
            .toString()
        return LoginRequest(url = url, verifier = pkce.verifier)
    }

    /** WebViewで受け取ったcodeをトークンに交換して保存する。 */
    suspend fun completeLogin(code: String, verifier: String): Result<Unit> = runCatching {
        val response = authApi.authorizationCode(
            clientId = PixivConstants.CLIENT_ID,
            clientSecret = PixivConstants.CLIENT_SECRET,
            grantType = "authorization_code",
            code = code,
            codeVerifier = verifier,
            redirectUri = PixivConstants.REDIRECT_URI,
            includePolicy = true,
        )
        tokenStore.save(response.toTokens())
    }

    /**
     * リフレッシュトークンでアクセストークンを更新する。
     * - 成功: 新しいトークンを保存して返す
     * - サーバーが拒否(400/401): トークンを消して null を返す(→ ログイン画面へ戻る)
     * - 通信エラー: トークンは残したまま null を返す(次の機会に再試行できる)
     */
    suspend fun refreshTokens(): Tokens? {
        val current = tokenStore.getTokens() ?: return null
        return try {
            val response = authApi.refresh(
                clientId = PixivConstants.CLIENT_ID,
                clientSecret = PixivConstants.CLIENT_SECRET,
                grantType = "refresh_token",
                refreshToken = current.refreshToken,
                includePolicy = true,
            )
            response.toTokens().also { tokenStore.save(it) }
        } catch (e: HttpException) {
            if (e.code() == 400 || e.code() == 401) {
                tokenStore.removeAccount(current.userId)
                tokenStore.clear()
            }
            null
        } catch (e: IOException) {
            null
        }
    }

    /** 使用中のアカウントの名前とアイコンを、切り替え用の一覧に反映する。 */
    suspend fun syncCurrentAccount(name: String?, avatarUrl: String?) = tokenStore.syncCurrentAccount(name, avatarUrl)

    /** 保存してあるアカウント(切り替え先の候補)。 */
    val accounts: Flow<List<SavedAccount>> = tokenStore.accounts

    /**
     * 保存してあるアカウントに切り替える。そのアカウントのリフレッシュトークンで新しいトークンをもらい、使用中にする。
     * pixiv 側でトークンが失効していた(400/401)ときは、そのアカウントを一覧から外して失敗を返す。
     */
    suspend fun switchTo(userId: String): Result<Unit> {
        val refresh = tokenStore.refreshTokenOf(userId)
            ?: return Result.failure(IllegalStateException("このアカウントの情報が見つかりません"))
        return try {
            val response = authApi.refresh(
                clientId = PixivConstants.CLIENT_ID,
                clientSecret = PixivConstants.CLIENT_SECRET,
                grantType = "refresh_token",
                refreshToken = refresh,
                includePolicy = true,
            )
            tokenStore.save(response.toTokens())
            Result.success(Unit)
        } catch (e: HttpException) {
            if (e.code() == 400 || e.code() == 401) {
                tokenStore.removeAccount(userId)
                Result.failure(IllegalStateException("ログインの有効期限が切れています。もう一度ログインしてください"))
            } else {
                Result.failure(e)
            }
        } catch (e: IOException) {
            Result.failure(IllegalStateException("通信に失敗しました"))
        }
    }

    /**
     * 別のアカウントを追加するため、ログイン画面に戻す。いまのアカウントは保存したまま残り、
     * あとで切り替えられる(WebViewの Cookie は消して、別のアカウントでログインできるようにする)。
     */
    suspend fun beginAddAccount() {
        // 念のため、いまのアカウントが一覧に入っていることを確かめてから、ログイン画面に戻す
        tokenStore.syncCurrentAccount(null, null)
        tokenStore.clear()
        withContext(Dispatchers.Main) { CookieManager.getInstance().removeAllCookies(null) }
    }

    /** ログアウト。いまのアカウントは、切り替え先の一覧からも外す。 */
    suspend fun logout() {
        tokenStore.getTokens()?.userId?.takeIf { it.isNotEmpty() }?.let { tokenStore.removeAccount(it) }
        tokenStore.clear()
        // WebViewにPixivのログイン情報が残らないよう、Cookieも消す
        withContext(Dispatchers.Main) {
            CookieManager.getInstance().removeAllCookies(null)
        }
    }

    private fun AuthTokenResponse.toTokens() = Tokens(
        accessToken = accessToken,
        refreshToken = refreshToken,
        expiresAtMillis = System.currentTimeMillis() + expiresIn * 1000,
        userId = user?.id.orEmpty(),
        name = user?.name.orEmpty(),
        avatarUrl = user?.profileImageUrls?.get("px_170x170") ?: user?.profileImageUrls?.values?.lastOrNull(),
    )
}
