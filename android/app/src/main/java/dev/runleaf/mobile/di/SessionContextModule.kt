package dev.runleaf.mobile.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.runleaf.mobile.domain.sessioncontext.DefaultSessionContextRepository
import dev.runleaf.mobile.domain.sessioncontext.SessionContextCalculator
import dev.runleaf.mobile.domain.sessioncontext.SessionContextRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SessionContextModule {
    @Binds
    @Singleton
    abstract fun bindSessionContextRepository(impl: DefaultSessionContextRepository): SessionContextRepository

    companion object {
        @Provides
        @Singleton
        fun provideSessionContextCalculator(): SessionContextCalculator = SessionContextCalculator()
    }
}
