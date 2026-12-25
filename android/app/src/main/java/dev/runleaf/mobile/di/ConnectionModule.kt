package dev.runleaf.mobile.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.runleaf.mobile.data.local.DataStoreConnectionProfileStore
import dev.runleaf.mobile.data.local.EncryptedSecureCredentialStore
import dev.runleaf.mobile.domain.connection.ConnectionProbeService
import dev.runleaf.mobile.domain.connection.ConnectionProbing
import dev.runleaf.mobile.domain.connection.ConnectionProfileStore
import dev.runleaf.mobile.domain.connection.PairingCodeRedeemService
import dev.runleaf.mobile.domain.connection.PairingCodeRedeeming
import dev.runleaf.mobile.domain.connection.SecureCredentialStore
import dev.runleaf.mobile.domain.project.ProjectDomainAdapter
import dev.runleaf.mobile.network.ActiveConnectionManager
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ConnectionModule {
    @Binds
    @Singleton
    abstract fun bindConnectionProfileStore(impl: DataStoreConnectionProfileStore): ConnectionProfileStore

    @Binds
    @Singleton
    abstract fun bindSecureCredentialStore(impl: EncryptedSecureCredentialStore): SecureCredentialStore

    companion object {
        @Provides
        @Singleton
        fun provideConnectionProbing(
            json: kotlinx.serialization.json.Json,
            adapter: ProjectDomainAdapter,
        ): ConnectionProbing = ConnectionProbeService(json, adapter)

        @Provides
        @Singleton
        fun providePairingCodeRedeeming(json: kotlinx.serialization.json.Json): PairingCodeRedeeming = PairingCodeRedeemService(json)

        @Provides
        @Singleton
        fun provideActiveConnectionManager(
            connectionProfileStore: ConnectionProfileStore,
            connectionProbing: ConnectionProbing,
        ): ActiveConnectionManager =
            ActiveConnectionManager(
                connectionProfileStore = connectionProfileStore,
                connectionProbing = connectionProbing,
            )
    }
}
