package com.yunqian.bookmark.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.yunqian.bookmark.data.dao.BookmarkDao
import com.yunqian.bookmark.data.dao.FolderDao
import com.yunqian.bookmark.data.dao.HistoryDao
import com.yunqian.bookmark.data.dao.SearchEngineDao
import com.yunqian.bookmark.data.dao.HomeTabDao
import com.yunqian.bookmark.data.dao.OperationLogDao
import com.yunqian.bookmark.data.dao.SearchHistoryDao
import com.yunqian.bookmark.data.dao.UserScriptDao
import com.yunqian.bookmark.data.model.Bookmark
import com.yunqian.bookmark.data.model.Folder
import com.yunqian.bookmark.data.model.History
import com.yunqian.bookmark.data.model.SearchEngine
import com.yunqian.bookmark.data.model.HomeTab
import com.yunqian.bookmark.data.model.OperationLog
import com.yunqian.bookmark.data.model.SearchHistory
import com.yunqian.bookmark.data.model.StringListConverter
import com.yunqian.bookmark.data.model.UserScript

@Database(
    entities = [
        Bookmark::class,
        Folder::class,
        History::class,
        SearchEngine::class,
        HomeTab::class,
        OperationLog::class,
        UserScript::class,
        SearchHistory::class
    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(StringListConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun folderDao(): FolderDao
    abstract fun historyDao(): HistoryDao
    abstract fun searchEngineDao(): SearchEngineDao
    abstract fun homeTabDao(): HomeTabDao
    abstract fun operationLogDao(): OperationLogDao
    abstract fun userScriptDao(): UserScriptDao
    abstract fun searchHistoryDao(): SearchHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE bookmarks ADD COLUMN faviconPath TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS search_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        keyword TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bookmark_helper_database"
                )
                .addMigrations(MIGRATION_1_2, MIGRATION_3_4)
                .fallbackToDestructiveMigration()
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // 初始化默认搜索引擎
                        db.execSQL("INSERT INTO search_engines (name, url, icon, isDefault) VALUES ('百度', 'https://www.baidu.com/s?wd=', '', 1)")
                        db.execSQL("INSERT INTO search_engines (name, url, icon, isDefault) VALUES ('必应', 'https://cn.bing.com/search?q=', '', 0)")
                        db.execSQL("INSERT INTO search_engines (name, url, icon, isDefault) VALUES ('Google', 'https://www.google.com/search?q=', '', 0)")
                        db.execSQL("INSERT INTO search_engines (name, url, icon, isDefault) VALUES ('搜狗', 'https://www.sogou.com/web?query=', '', 0)")
                    }
                })
                .build()
                .also { INSTANCE = it }
            }
        }
    }
}
