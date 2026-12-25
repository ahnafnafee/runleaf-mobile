package dev.runleaf.mobile.domain.connection

import dev.runleaf.mobile.domain.icon.ItemIcon

data class ConnectionProfile(
    val baseUrl: String,
    val username: String,
    val password: String = "",
    val serverProtocol: ServerProtocol? = null,
    val id: String = "",
    val name: String = "",
    val serverUrls: List<String> = emptyList(),
    /** Device-local badge; changed only through [ConnectionProfileStore.setServerIcon]. */
    val icon: ItemIcon? = null,
) {
    val displayName: String
        get() = name.trim().ifBlank { ConnectionProfileIdentity.hostLabel(baseUrl) }

    fun hasSameIdentity(other: ConnectionProfile): Boolean = ConnectionProfileIdentity.hasSameIdentity(this, other)
}
