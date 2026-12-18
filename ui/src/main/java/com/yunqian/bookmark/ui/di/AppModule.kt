package com.yunqian.bookmark.ui.di

import com.yunqian.bookmark.data.database.AppDatabase
import com.yunqian.bookmark.data.di.DataModule
import com.yunqian.bookmark.data.importer.BookmarkExporter
import com.yunqian.bookmark.data.importer.BookmarkImporter
import com.yunqian.bookmark.data.repository.*
import com.yunqian.bookmark.ui.viewmodel.*
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    // 数据库
    single<AppDatabase> { DataModule.provideAppDatabase(androidContext()) }

    // Repository
    single<BookmarkRepository> { DataModule.provideBookmarkRepository(androidContext()) }
    single<HistoryRepository> { DataModule.provideHistoryRepository(androidContext()) }
    single<SearchEngineRepository> { DataModule.provideSearchEngineRepository(androidContext()) }
    single<HomeTabRepository> { DataModule.provideHomeTabRepository(androidContext()) }
    single<OperationLogRepository> { DataModule.provideOperationLogRepository(androidContext()) }
    single<UserScriptRepository> { DataModule.provideUserScriptRepository(androidContext()) }
    single<SearchHistoryRepository> { DataModule.provideSearchHistoryRepository(androidContext()) }

    // OperationLogger — 直接注入 Koin 单例，避免创建独立 Repository 实例
    single { OperationLogger(get(), get()) }

    // 导入导出
    single { BookmarkImporter(androidContext(), get()) }
    single { BookmarkExporter(get()) }

    // ViewModel
    viewModel { BookmarkManagementViewModel(get(), get()) }
    viewModel { BookmarkHomeViewModel(get()) }
    viewModel { NavigationViewModel(get(), get(), get()) }
    viewModel { SettingsViewModel(get(), get(), get(), get(), get(), get()) }
    viewModel { OperationLogViewModel(get(), get()) }
    viewModel { UserScriptViewModel(get(), get()) }
}
