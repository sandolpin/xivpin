package com.sandolpin.xivpin.data.repository

import com.sandolpin.xivpin.core.network.PixivApiService
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

sealed interface FollowResult {
    data class Changed(val followed: Boolean) : FollowResult
    data object Ignored : FollowResult
    data class Failed(val error: Throwable) : FollowResult
}

/**
 * フォローの「いまの状態」を一元管理する。仕組みは [BookmarkRepository] と同じ
 * (押した結果を overrides に持ち、全画面のボタンがそれを優先して表示。通信前に表示を変え、失敗したら戻す)。
 */
@Singleton
class FollowRepository @Inject constructor(
    private val api: PixivApiService,
) {
    private val _overrides = MutableStateFlow<Map<Long, Boolean>>(emptyMap())

    /** ユーザーID → 最新のフォロー状態。載っていないユーザーは、取得した値のまま。 */
    val overrides: StateFlow<Map<Long, Boolean>> = _overrides.asStateFlow()

    private val inFlight = ConcurrentHashMap.newKeySet<Long>()

    fun isFollowed(userId: Long, serverValue: Boolean): Boolean = _overrides.value[userId] ?: serverValue

    /** @param serverValue 画面が持っている(取得した時点の)フォロー状態 */
    suspend fun toggle(userId: Long, serverValue: Boolean): FollowResult {
        if (!inFlight.add(userId)) return FollowResult.Ignored

        val previous = _overrides.value[userId]
        val target = !(previous ?: serverValue)
        _overrides.update { it + (userId to target) }
        return try {
            if (target) api.addFollow(userId) else api.deleteFollow(userId)
            FollowResult.Changed(target)
        } catch (e: CancellationException) {
            rollback(userId, previous)
            throw e
        } catch (e: Exception) {
            rollback(userId, previous)
            FollowResult.Failed(e)
        } finally {
            inFlight.remove(userId)
        }
    }

    fun reset() {
        _overrides.value = emptyMap()
    }

    private fun rollback(userId: Long, previous: Boolean?) {
        _overrides.update { if (previous == null) it - userId else it + (userId to previous) }
    }
}
