package com.sandolpin.xivpin.core.network

import javax.inject.Inject
import okhttp3.Interceptor
import okhttp3.Response

/** i.pximg.net の画像は Referer がないと403になるため、画像用クライアントで付ける。 */
class ImageRefererInterceptor @Inject constructor() : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val newRequest = if (request.url.host.endsWith(PixivConstants.IMAGE_HOST_SUFFIX)) {
            request.newBuilder()
                .header("Referer", PixivConstants.IMAGE_REFERER)
                .header("User-Agent", PixivConstants.USER_AGENT)
                .build()
        } else {
            request
        }
        return chain.proceed(newRequest)
    }
}
