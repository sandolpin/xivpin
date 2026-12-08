package com.sandolpin.xivpin.data.repository

import android.net.Uri
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** pixiv.net のリンクが指す行き先。 */
sealed interface DeepLink {
    data class Work(val id: Long, val isNovel: Boolean) : DeepLink
    data class User(val id: Long) : DeepLink
}

/**
 * 外から開かれたリンクの預かり所。
 * リンクが届いた時点では、まだログイン前でナビゲーションが無いことがあるので、いったんここで預かり、
 * ログイン後の画面が [consume] で受け取って開く。
 */
@Singleton
class DeepLinkRepository @Inject constructor() {
    private val _pending = MutableStateFlow<DeepLink?>(null)
    val pending: StateFlow<DeepLink?> = _pending.asStateFlow()

    fun post(uri: Uri) {
        parse(uri)?.let { _pending.value = it }
    }

    /** 開き終えたら呼ぶ。同じリンクを2回開かないため。 */
    fun consume() {
        _pending.value = null
    }

    private fun parse(uri: Uri): DeepLink? {
        val segments = uri.pathSegments
        // 言語つきのURL(/en/artworks/123)の先頭の言語部分を読み飛ばす
        val path = if (segments.firstOrNull()?.length == 2 && segments.size > 1) segments.drop(1) else segments
        return when (path.firstOrNull()) {
            "artworks" -> path.getOrNull(1)?.toLongOrNull()?.let { DeepLink.Work(it, isNovel = false) }
            "users" -> path.getOrNull(1)?.toLongOrNull()?.let { DeepLink.User(it) }
            "novel" ->
                if (path.getOrNull(1) == "show.php") {
                    uri.getQueryParameter("id")?.toLongOrNull()?.let { DeepLink.Work(it, isNovel = true) }
                } else {
                    null
                }
            else -> null
        }
    }
}
