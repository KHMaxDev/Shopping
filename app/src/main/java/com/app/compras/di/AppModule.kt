package com.app.compras.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.app.compras.data.local.ComprasDatabase
import com.app.compras.data.local.ProfileDao
import com.app.compras.data.local.ShoppingDao
import com.app.compras.data.repository.*
import com.app.compras.domain.repository.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): ComprasDatabase =
        Room.databaseBuilder(context, ComprasDatabase::class.java, "compras.db").build()

    @Provides fun profileDao(database: ComprasDatabase): ProfileDao = database.profileDao()

    @Provides fun shoppingDao(database: ComprasDatabase): ShoppingDao = database.shoppingDao()

    @Provides @Singleton
    fun shoppingRepository(repository: LocalShoppingRepository): ShoppingRepository = repository

    @Provides @Singleton
    fun dataStore(@ApplicationContext context: Context): DataStore<Preferences> = context.settingsDataStore

    @Provides @Singleton
    fun settingsRepository(repository: LocalSettingsRepository): SettingsRepository = repository

    @Provides @Singleton
    fun profileRepository(repository: LocalProfileRepository): ProfileRepository = repository
}
