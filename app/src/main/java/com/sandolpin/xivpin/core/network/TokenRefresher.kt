package com.sandolpin.xivpin.core.network

import com.sandolpin.xivpin.core.auth.TokenStore
import com.sandolpin.xivpin.core.auth.Tokens
import com.sandolpin.xivpin.data.repository.AuthRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.runBlocking

/**
 * アクセストークンの更新を、アプリ全体で1回ずつ直列に行う窓口。
 *
 * 複数のリクエストが同時にトークン切れを受けても、更新は1回だけにする。
 * 更新するとリフレッシュトークンも新しくなり、古いものは使えなくなるため、
 * 同時に2回更新すると片方が失敗し、ログアウト扱いになってしまう。
 */
@Singleton
class TokenRefresher @Inject constructor(
    private val authRepository: AuthRepository,
    private val tokenStore: TokenStore,
) {
    private val lock = Any()

    /**
     * @param sentToken 失敗したリクエストが使ったアクセストークン
     * @return 使えるトークン。更新に失敗した場合は null
     */
    fun refresh(sentToken: String?): Tokens? = synchronized(lock) {
        val current = runBlocking { tokenStore.getTokens() } ?: return null
        if (current.accessToken != sentToken) {
            // 待っている間に別のリクエストが更新済み。その新しいトークンを使う
            current
        } else {
            runBlocking { authRepository.refreshTokens() }
        }
    }
}
