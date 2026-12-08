package com.sandolpin.xivpin.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    /** 新しく見た順。多くなりすぎないよう、表示は最大500件。 */
    @Query("SELECT * FROM history WHERE isNovel = :isNovel ORDER BY viewedAt DESC LIMIT 500")
    fun observe(isNovel: Boolean): Flow<List<HistoryEntity>>

    @Upsert
    suspend fun upsert(entity: HistoryEntity)

    @Query("DELETE FROM history WHERE workKey IN (:keys)")
    suspend fun delete(keys: List<String>)

    /** 保存は新しい1000件まで。それより古いものは消す。 */
    @Query("DELETE FROM history WHERE workKey NOT IN (SELECT workKey FROM history ORDER BY viewedAt DESC LIMIT 1000)")
    suspend fun trim()
}
