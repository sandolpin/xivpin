package com.sandolpin.xivpin.core.network

/**
 * Pixiv非公式APIの定数。
 * クライアントID・シークレット・ハッシュ用文字列は、非公式ライブラリで広く知られている値。
 * Pixiv側の変更で動かなくなる可能性があるため、ここ1か所に集約している。
 */
object PixivConstants {
    const val APP_API_BASE = "https://app-api.pixiv.net/"
    const val OAUTH_BASE = "https://oauth.secure.pixiv.net/"

    const val LOGIN_URL = "https://app-api.pixiv.net/web/v1/login"
    const val REDIRECT_URI = "https://app-api.pixiv.net/web/v1/users/auth/pixiv/callback"
    const val CALLBACK_SCHEME = "pixiv"

    const val IMAGE_HOST_SUFFIX = "pximg.net"
    const val IMAGE_REFERER = "https://app-api.pixiv.net/"

    const val CLIENT_ID = "MOBrBDS8blbauoSck0ZfDbtuzpyT"
    const val CLIENT_SECRET = "lsACyCD94FhDUtGTXi3QzcFE2uU1hqtDaKeqrdwj"
    const val HASH_SECRET = "28c1fdd170a5204386cb1313c7077b34f83e4aaf4aa829ce78c231e05b0bae2c"

    const val APP_VERSION = "5.0.234"
    const val APP_OS = "Android"
    const val APP_OS_VERSION = "Android 11.0"
    const val USER_AGENT = "PixivAndroidApp/5.0.234 (Android 11.0; Pixel 5)"
}
