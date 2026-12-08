package com.sandolpin.xivpin.core.network

import com.sandolpin.xivpin.core.auth.TokenStore
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

/**
 * アプリAPI用のクライアントで、保存済みのアクセストークンをAuthorizationヘッダーに付ける。
 *
 * さらに、トークン切れの救済も行う。Pixivのアプリ用APIは、アクセストークンが切れると
 * 401ではなく「HTTP 400 + OAuth process … invalid_grant」で返すことがある。
 * OkHttpのAuthenticatorは401にしか反応しないので、この400はここで拾い、
 * トークンを更新して1回だけやり直す。
 */
class AuthInterceptor @Inject constructor(
    private val tokenStore: TokenStore,
    private val refresher: TokenRefresher,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val sentToken = runBlocking { tokenStore.getTokens() }?.accessToken
        val response = chain.proceed(chain.request().withToken(sentToken))

        if (sentToken == null || response.code != 400 || !response.isTokenError()) return response

        val tokens = refresher.refresh(sentToken) ?: return response
        response.close()
        return chain.proceed(chain.request().withToken(tokens.accessToken))
    }

    private fun Request.withToken(token: String?): Request =
        if (token == null) this else newBuilder().header("Authorization", "Bearer $token").build()

    /** 本文を消費せずに先頭だけ覗いて、トークン関連のエラーか判定する。 */
    private fun Response.isTokenError(): Boolean {
        val body = runCatching { peekBody(PEEK_BYTES).string() }.getOrDefault("")
        return body.contains("OAuth process")
    }

    private companion object {
        const val PEEK_BYTES = 2048L
    }
}
