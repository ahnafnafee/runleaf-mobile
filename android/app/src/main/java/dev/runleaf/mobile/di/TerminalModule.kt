package dev.runleaf.mobile.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.runleaf.mobile.domain.terminal.DefaultTerminalRepository
import dev.runleaf.mobile.domain.terminal.TerminalDomainAdapter
import dev.runleaf.mobile.domain.terminal.TerminalRepository
import dev.runleaf.mobile.domain.terminal.TerminalSocketClient
import dev.runleaf.mobile.network.OkHttpTerminalSocketClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class TerminalModule {
    @Binds
    @Singleton
    abstract fun bindTerminalRepository(impl: DefaultTerminalRepository): TerminalRepository

    @Binds
    abstract fun bindTerminalSocketClient(impl: OkHttpTerminalSocketClient): TerminalSocketClient

    companion object {
        @Provides
        @Singleton
        fun provideTerminalDomainAdapter(): TerminalDomainAdapter = TerminalDomainAdapter()
    }
}
