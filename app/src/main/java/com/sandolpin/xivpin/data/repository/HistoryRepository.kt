package com.sandolpin.xivpin.data.repository

import com.sandolpin.xivpin.data.local.HistoryDao
import com.sandolpin.xivpin.data.local.toHistory
import com.sandolpin.xivpin.data.local.toWorkItem
import com.sandolpin.xivpin.data.model.WorkItem
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** 履歴1件(作品と、最後に見た時刻)。 */
data class HistoryEntry(val item: WorkItem, val viewedAt: Long)

/** 閲覧履歴。作品の閲覧画面を開いたときに記録する。 */
@Singleton
class HistoryRepository @Inject constructor(
    private val dao: HistoryDao,
) {
    fun observe(isNovel: Boolean): Flow<List<HistoryEntry>> =
        dao.observe(isNovel).map { list -> list.map { HistoryEntry(it.toWorkItem(), it.viewedAt) } }

    suspend fun record(item: WorkItem) {
        dao.upsert(item.toHistory(System.currentTimeMillis()))
        dao.trim()
    }

    suspend fun delete(keys: Collection<String>) {
        if (keys.isNotEmpty()) dao.delete(keys.toList())
    }
}
