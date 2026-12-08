package com.sandolpin.xivpin.core.network

import javax.inject.Inject
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * 401を受けたらアクセストークンを更新し、リクエストをやり直す。
 * (Pixivのアプリ用APIは期限切れを400で返すことが多く、そちらは [AuthInterceptor] が拾う)
 */
class TokenAuthenticator @Inject constructor(
    private val refresher: TokenRefresher,
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        // 更新後のやり直しでも401なら、無限ループを避けて諦める
        if (response.priorResponse != null) return null

        val sentToken = response.request.header("Authorization")?.removePrefix("Bearer ")
        val tokens = refresher.refresh(sentToken) ?: return null

        return response.request.newBuilder()
            .header("Authorization", "Bearer ${tokens.accessToken}")
            .build()
    }
}
