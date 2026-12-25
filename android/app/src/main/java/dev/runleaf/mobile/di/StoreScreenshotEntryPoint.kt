package dev.runleaf.mobile.di

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.runleaf.mobile.domain.connection.ConnectionProfileStore
import dev.runleaf.mobile.domain.connection.ConnectionSessionCoordinator
import dev.runleaf.mobile.domain.connection.SecureCredentialStore

@EntryPoint
@InstallIn(SingletonComponent::class)
interface StoreScreenshotEntryPoint {
    fun connectionProfileStore(): ConnectionProfileStore

    fun secureCredentialStore(): SecureCredentialStore

    fun connectionSessionCoordinator(): ConnectionSessionCoordinator
}
