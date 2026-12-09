package io.github.slopcommunistcooperative.meowmos.data.module

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.slopcommunistcooperative.meowmos.data.local.FileStorage
import io.github.slopcommunistcooperative.meowmos.data.local.KubusDatabase
import io.github.slopcommunistcooperative.meowmos.data.local.createKubusDatabase
import io.github.slopcommunistcooperative.meowmos.data.local.dao.MemoDao
import io.github.slopcommunistcooperative.meowmos.data.platform.AppStrings
import io.github.slopcommunistcooperative.meowmos.data.platform.PlatformFileStorage
import io.github.slopcommunistcooperative.meowmos.data.repository.LocalDatabaseRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    
    @Singleton
    @Provides
    fun provideDatabase(@ApplicationContext context: Context): KubusDatabase {
        return createKubusDatabase(context)
    }

    @Singleton
    @Provides
    fun providePlatformFileStorage(fileStorage: FileStorage): PlatformFileStorage = fileStorage
    
    @Singleton
    @Provides
    fun provideMemoDao(database: KubusDatabase) = database.memoDao()

    @Singleton
    @Provides
    fun provideSpaceMemoDao(database: KubusDatabase) = database.spaceMemoDao()

    @Singleton
    @Provides
    fun provideLocalDatabaseRepository(
        memoDao: MemoDao,
        fileStorage: FileStorage,
        strings: AppStrings,
    ) = LocalDatabaseRepository(memoDao, fileStorage, strings = strings)
} 
