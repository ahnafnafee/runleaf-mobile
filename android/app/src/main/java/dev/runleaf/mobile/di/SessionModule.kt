package dev.runleaf.mobile.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.runleaf.mobile.domain.session.DefaultSessionRepository
import dev.runleaf.mobile.domain.session.SessionDomainAdapter
import dev.runleaf.mobile.domain.session.SessionRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SessionModule {
    @Binds
    @Singleton
    abstract fun bindSessionRepository(impl: DefaultSessionRepository): SessionRepository

    companion object {
        @Provides
        @Singleton
        fun provideSessionDomainAdapter(): SessionDomainAdapter = SessionDomainAdapter()
    }
}
