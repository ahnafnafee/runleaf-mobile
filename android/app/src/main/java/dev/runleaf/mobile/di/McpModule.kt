package dev.runleaf.mobile.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.runleaf.mobile.domain.mcp.DefaultMcpRepository
import dev.runleaf.mobile.domain.mcp.McpDomainAdapter
import dev.runleaf.mobile.domain.mcp.McpRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class McpModule {
    @Binds
    @Singleton
    abstract fun bindMcpRepository(impl: DefaultMcpRepository): McpRepository

    companion object {
        @Provides
        @Singleton
        fun provideMcpDomainAdapter(): McpDomainAdapter = McpDomainAdapter()
    }
}
