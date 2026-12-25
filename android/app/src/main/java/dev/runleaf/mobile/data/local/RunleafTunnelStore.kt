package dev.runleaf.mobile.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.runleaf.mobile.data.local.secure.AesGcmValueCipher
import dev.runleaf.mobile.data.local.secure.KeystoreSecretKeys
import dev.runleaf.mobile.data.remote.RunleafDefaults
import dev.runleaf.mobile.domain.connection.RunleafTunnelAddress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

private val Context.runleafTunnelPreferences by preferencesDataStore("runleaf_tunnel")

@Singleton
internal class RunleafTunnelStore @Inject constructor(@ApplicationContext context: Context) {
    private val preferences = context.runleafTunnelPreferences
    private val cipher = AesGcmValueCipher { KeystoreSecretKeys.getOrCreate("dev.runleaf.mobile.tunnel.v1") }

    class Saved(val address: String, val password: String?)

    suspend fun read(): Saved? = withContext(Dispatchers.IO) {
        val values = preferences.data.first()
        val address = values[ADDRESS]?.let(RunleafTunnelAddress::parse) ?: return@withContext null
        val sealed = values[PASSWORD]
        Saved(address, if (sealed == null) RunleafDefaults.PASSWORD else cipher.decrypt(sealed))
    }

    suspend fun save(address: String, password: String) {
        preferences.edit { values ->
            values[ADDRESS] = address
            if (password == RunleafDefaults.PASSWORD) {
                values.remove(PASSWORD)
            } else {
                values[PASSWORD] = cipher.encrypt(password)
            }
        }
    }

    suspend fun clear() {
        preferences.edit { values -> values.clear() }
    }

    private companion object {
        val ADDRESS = stringPreferencesKey("address")
        val PASSWORD = stringPreferencesKey("sealed_password")
    }
}
