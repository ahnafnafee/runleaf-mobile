package dev.runleaf.mobile.domain.connection

object RunleafTunnelAddress {
    private const val HOST = "[0-9a-f]{16}\\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.opentunnel\\.xyz"
    private val url = Regex("(?i)https://($HOST)/?")
    private val hostname = Regex("(?i)$HOST")

    fun parse(raw: String): String? =
        url.matchEntire(raw.trim())?.groupValues?.get(1)?.let { "https://${it.lowercase()}/" }

    fun parseQr(raw: String): String? {
        val address = raw.trim()
        return if (hostname.matches(address)) "https://${address.lowercase()}/" else parse(address)
    }
}
