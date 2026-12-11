package com.sandolpin.xivpin.data.local

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "xivpin.db")
            .addMigrations(MIGRATION_1_2)
            .build()

    /** 1→2: 読書リストの表を足す。履歴はそのまま残す。 */
    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `read_later` (" +
                    "`workKey` TEXT NOT NULL, `workId` INTEGER NOT NULL, `type` TEXT NOT NULL, " +
                    "`isNovel` INTEGER NOT NULL, `title` TEXT NOT NULL, `thumbnailUrl` TEXT, " +
                    "`aspectRatio` REAL NOT NULL, `pageCount` INTEGER NOT NULL, `isR18` INTEGER NOT NULL, " +
                    "`isAi` INTEGER NOT NULL, `authorId` INTEGER NOT NULL, `authorName` TEXT NOT NULL, " +
                    "`authorAvatarUrl` TEXT, `textLength` INTEGER NOT NULL, `seriesTitle` TEXT, " +
                    "`postedDate` TEXT NOT NULL, `addedAt` INTEGER NOT NULL, PRIMARY KEY(`workKey`))",
            )
        }
    }

    @Provides
    fun provideReadLaterDao(db: AppDatabase): ReadLaterDao = db.readLaterDao()

    @Provides
    fun provideHistoryDao(db: AppDatabase): HistoryDao = db.historyDao()
}
