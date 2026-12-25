package dev.runleaf.mobile.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.runleaf.mobile.data.local.SharedPreferencesRecentsRemovalStore
import dev.runleaf.mobile.data.local.SharedPreferencesSessionReadyPersistence
import dev.runleaf.mobile.domain.home.RecentsRemovalStore
import dev.runleaf.mobile.domain.live.DefaultPermissionLiveStore
import dev.runleaf.mobile.domain.live.DefaultProjectionCaches
import dev.runleaf.mobile.domain.live.DefaultQuestionLiveStore
import dev.runleaf.mobile.domain.live.DefaultSessionLiveStore
import dev.runleaf.mobile.domain.live.DefaultSessionReadyStore
import dev.runleaf.mobile.domain.live.DefaultSessionStatusLiveStore
import dev.runleaf.mobile.domain.live.DefaultSessionTodoLiveStore
import dev.runleaf.mobile.domain.live.DefaultSessionViewReporter
import dev.runleaf.mobile.domain.live.LiveStoreScope
import dev.runleaf.mobile.domain.live.PermissionLiveStore
import dev.runleaf.mobile.domain.live.ProjectionCaches
import dev.runleaf.mobile.domain.live.QuestionLiveStore
import dev.runleaf.mobile.domain.live.SessionLiveStore
import dev.runleaf.mobile.domain.live.SessionReadyClock
import dev.runleaf.mobile.domain.live.SessionReadyPersistence
import dev.runleaf.mobile.domain.live.SessionReadyStore
import dev.runleaf.mobile.domain.live.SessionStatusLiveStore
import dev.runleaf.mobile.domain.live.SessionTodoLiveStore
import dev.runleaf.mobile.domain.live.SessionViewReporter
import dev.runleaf.mobile.domain.live.defaultLiveStoreScope
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class LiveStoreModule {
    @Binds
    @Singleton
    abstract fun bindPermissionLiveStore(impl: DefaultPermissionLiveStore): PermissionLiveStore

    @Binds
    @Singleton
    abstract fun bindQuestionLiveStore(impl: DefaultQuestionLiveStore): QuestionLiveStore

    @Binds
    @Singleton
    abstract fun bindSessionStatusLiveStore(impl: DefaultSessionStatusLiveStore): SessionStatusLiveStore

    @Binds
    @Singleton
    abstract fun bindSessionLiveStore(impl: DefaultSessionLiveStore): SessionLiveStore

    @Binds
    @Singleton
    abstract fun bindSessionTodoLiveStore(impl: DefaultSessionTodoLiveStore): SessionTodoLiveStore

    @Binds
    @Singleton
    abstract fun bindSessionReadyStore(impl: DefaultSessionReadyStore): SessionReadyStore

    @Binds
    @Singleton
    abstract fun bindSessionViewReporter(impl: DefaultSessionViewReporter): SessionViewReporter

    @Binds
    @Singleton
    abstract fun bindSessionReadyPersistence(impl: SharedPreferencesSessionReadyPersistence): SessionReadyPersistence

    @Binds
    @Singleton
    abstract fun bindRecentsRemovalStore(impl: SharedPreferencesRecentsRemovalStore): RecentsRemovalStore

    @Binds
    @Singleton
    abstract fun bindProjectionCaches(impl: DefaultProjectionCaches): ProjectionCaches

    companion object {
        @Provides
        @Singleton
        fun provideLiveStoreScope(): LiveStoreScope = defaultLiveStoreScope()

        @Provides
        @Singleton
        fun provideSessionReadyClock(): SessionReadyClock = SessionReadyClock { System.currentTimeMillis() }
    }
}
