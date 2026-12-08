package com.sandolpin.xivpin.core.network

import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import okhttp3.Interceptor
import okhttp3.Response

/** Pixivのアプリ向けAPIに必要な共通ヘッダーを付ける。認証APIとアプリAPIの両方で使う。 */
class PixivHeaderInterceptor @Inject constructor() : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'+00:00'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val clientTime = format.format(Date())
        val request = chain.request().newBuilder()
            .header("User-Agent", PixivConstants.USER_AGENT)
            .header("App-OS", PixivConstants.APP_OS)
            .header("App-OS-Version", PixivConstants.APP_OS_VERSION)
            .header("App-Version", PixivConstants.APP_VERSION)
            .header("Accept-Language", "ja")
            .header("X-Client-Time", clientTime)
            .header("X-Client-Hash", md5(clientTime + PixivConstants.HASH_SECRET))
            .build()
        return chain.proceed(request)
    }

    private fun md5(text: String): String =
        MessageDigest.getInstance("MD5")
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
