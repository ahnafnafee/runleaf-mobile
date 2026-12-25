package dev.runleaf.mobile.di

import android.content.Context
import androidx.room.Room
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.runleaf.mobile.data.local.serverhealth.OPEN_CODE_MOBILE_MIGRATIONS
import dev.runleaf.mobile.data.local.serverhealth.ServerHealthDao
import dev.runleaf.mobile.data.local.sessioncache.RunleafMobileDatabase
import dev.runleaf.mobile.data.local.sessioncache.RoomSessionCacheStore
import dev.runleaf.mobile.data.local.sessioncache.SessionCacheDao
import dev.runleaf.mobile.domain.live.LiveStoreScope
import dev.runleaf.mobile.domain.message.ToolImageThumbnails
import dev.runleaf.mobile.domain.sessioncache.CacheUrlNormalizer
import dev.runleaf.mobile.domain.sessioncache.DefaultSessionCache
import dev.runleaf.mobile.domain.sessioncache.SessionCache
import dev.runleaf.mobile.domain.sessioncache.SessionCacheStore
import dev.runleaf.mobile.network.ActiveConnectionManager
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SessionCacheModule {
    @Binds
    @Singleton
    abstract fun bindSessionCacheStore(impl: RoomSessionCacheStore): SessionCacheStore

    companion object {
        @Provides
        @Singleton
        fun provideRunleafMobileDatabase(
            @ApplicationContext context: Context,
        ): RunleafMobileDatabase =
            Room
                .databaseBuilder(
                    context,
                    RunleafMobileDatabase::class.java,
                    "opencode_mobile.db",
                ).addMigrations(*OPEN_CODE_MOBILE_MIGRATIONS)
                .build()

        @Provides
        fun provideSessionCacheDao(database: RunleafMobileDatabase): SessionCacheDao = database.sessionCacheDao()

        @Provides
        fun provideServerHealthDao(database: RunleafMobileDatabase): ServerHealthDao = database.serverHealthDao()

        @Provides
        @Singleton
        fun provideToolImageThumbnails(
            @ApplicationContext context: Context,
        ): ToolImageThumbnails = ToolImageThumbnails(root = File(context.cacheDir, ToolImageThumbnails.DIRECTORY_NAME))

        @Provides
        @Singleton
        fun provideSessionCache(
            store: SessionCacheStore,
            liveStoreScope: LiveStoreScope,
            json: Json,
            activeConnectionManager: ActiveConnectionManager,
            thumbnails: ToolImageThumbnails,
        ): SessionCache =
            DefaultSessionCache(
                store = store,
                connectionIdProvider = {
                    val profileId = activeConnectionManager.currentProfile()?.id?.takeIf { it.isNotBlank() }
                    if (profileId != null) {
                        profileId
                    } else {
                        val connection = activeConnectionManager.current() ?: return@DefaultSessionCache null
                        CacheUrlNormalizer.connectionId(connection.baseUrl, connection.username)
                    }
                },
                scope = liveStoreScope.coroutineScope,
                json = json,
                thumbnails = thumbnails,
            ).also { cache ->
                // The cache is built once, early in the app's life: the launch-time sweep and
                // eviction of tool thumbnails run from here, off the main thread.
                cache.startThumbnailMaintenance()
            }
    }
}
