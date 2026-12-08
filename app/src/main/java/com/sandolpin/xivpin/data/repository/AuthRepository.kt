package com.sandolpin.xivpin.data.repository

import android.webkit.CookieManager
import com.sandolpin.xivpin.core.auth.PkceGenerator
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
            if (e.code() == 400 || e.code() == 401) tokenStore.clear()
            null
        } catch (e: IOException) {
            null
        }
    }

    suspend fun logout() {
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
    )
}
