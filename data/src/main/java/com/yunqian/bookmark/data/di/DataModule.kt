package com.yunqian.bookmark.data.di

import android.content.Context
import com.yunqian.bookmark.data.database.AppDatabase
import com.yunqian.bookmark.data.repository.*

object DataModule {
    fun provideAppDatabase(context: Context): AppDatabase {
        return AppDatabase.getInstance(context)
    }

    fun provideBookmarkRepository(context: Context): BookmarkRepository {
        val db = provideAppDatabase(context)
        return BookmarkRepositoryImpl(db.bookmarkDao(), db.folderDao())
    }

    fun provideHistoryRepository(context: Context): HistoryRepository {
        val db = provideAppDatabase(context)
        return HistoryRepositoryImpl(db.historyDao())
    }

    fun provideSearchEngineRepository(context: Context): SearchEngineRepository {
        val db = provideAppDatabase(context)
        return SearchEngineRepositoryImpl(db.searchEngineDao())
    }

    fun provideHomeTabRepository(context: Context): HomeTabRepository {
        val db = provideAppDatabase(context)
        return HomeTabRepositoryImpl(db.homeTabDao())
    }

    fun provideOperationLogRepository(context: Context): OperationLogRepository {
        val db = provideAppDatabase(context)
        return OperationLogRepositoryImpl(db.operationLogDao())
    }

    fun provideUserScriptRepository(context: Context): UserScriptRepository {
        val db = provideAppDatabase(context)
        return UserScriptRepositoryImpl(db.userScriptDao())
    }

    fun provideSearchHistoryRepository(context: Context): SearchHistoryRepository {
        val db = provideAppDatabase(context)
        return SearchHistoryRepositoryImpl(db.searchHistoryDao())
    }

    fun provideOperationLogger(context: Context): OperationLogger {
        return OperationLogger(
            provideOperationLogRepository(context),
            provideBookmarkRepository(context)
        )
    }
}
