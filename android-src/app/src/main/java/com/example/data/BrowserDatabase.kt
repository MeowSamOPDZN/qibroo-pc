package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE url = :url LIMIT 1")
    suspend fun findByUrl(url: String): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM bookmarks WHERE url = :url")
    suspend fun deleteByUrl(url: String)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY visitedAt DESC LIMIT 250")
    fun observeAll(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: HistoryEntity): Long

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM history")
    suspend fun clearAll()
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DownloadEntity): Long

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM downloads")
    suspend fun clearAll()
}

@Dao
interface SavedTabDao {
    @Query("SELECT * FROM saved_tabs ORDER BY position ASC")
    suspend fun getAll(): List<SavedTabEntity>

    @Query("DELETE FROM saved_tabs")
    suspend fun clearAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tabs: List<SavedTabEntity>)
}

@Database(
    entities = [
        BookmarkEntity::class,
        HistoryEntity::class,
        DownloadEntity::class,
        SavedTabEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class QibrooDatabase : RoomDatabase() {
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun historyDao(): HistoryDao
    abstract fun downloadDao(): DownloadDao
    abstract fun savedTabDao(): SavedTabDao

    companion object {
        @Volatile
        private var INSTANCE: QibrooDatabase? = null

        fun getInstance(context: Context): QibrooDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QibrooDatabase::class.java,
                    "qibroo_browser.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

class BrowserRepository(private val db: QibrooDatabase) {
    val bookmarks: Flow<List<BookmarkEntity>> = db.bookmarkDao().observeAll()
    val history: Flow<List<HistoryEntity>> = db.historyDao().observeAll()
    val downloads: Flow<List<DownloadEntity>> = db.downloadDao().observeAll()

    suspend fun toggleBookmark(title: String, url: String): Boolean {
        if (url.isBlank() || url == NEW_TAB_URL) return false
        val existing = db.bookmarkDao().findByUrl(url)
        return if (existing != null) {
            db.bookmarkDao().deleteByUrl(url)
            false
        } else {
            db.bookmarkDao().insert(
                BookmarkEntity(
                    title = title.ifBlank { UrlUtils.extractDomain(url) },
                    url = url,
                    faviconUrl = UrlUtils.faviconUrlFor(url)
                )
            )
            true
        }
    }

    suspend fun deleteBookmark(id: Long) = db.bookmarkDao().deleteById(id)

    suspend fun recordVisit(title: String, url: String) {
        if (url.isBlank() || url == NEW_TAB_URL) return
        db.historyDao().insert(
            HistoryEntity(
                title = title.ifBlank { UrlUtils.extractDomain(url) },
                url = url,
                faviconUrl = UrlUtils.faviconUrlFor(url),
                visitedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteHistoryItem(id: Long) = db.historyDao().deleteById(id)

    suspend fun clearHistory() = db.historyDao().clearAll()

    suspend fun recordDownload(
        fileName: String,
        url: String,
        mimeType: String,
        contentLength: Long,
        status: String = "Queued"
    ) {
        db.downloadDao().insert(
            DownloadEntity(
                fileName = fileName,
                url = url,
                mimeType = mimeType,
                contentLength = contentLength,
                status = status
            )
        )
    }

    suspend fun deleteDownload(id: Long) = db.downloadDao().deleteById(id)

    suspend fun clearDownloads() = db.downloadDao().clearAll()

    suspend fun loadSavedTabs(): List<SavedTabEntity> = db.savedTabDao().getAll()

    suspend fun saveTabs(tabs: List<BrowserTab>) {
        db.savedTabDao().clearAll()
        if (tabs.isNotEmpty()) {
            db.savedTabDao().insertAll(
                tabs.mapIndexed { index, tab ->
                    SavedTabEntity(
                        id = tab.id,
                        title = tab.title,
                        url = tab.url,
                        isDesktopSite = tab.isDesktopSite,
                        position = index
                    )
                }
            )
        }
    }
}
