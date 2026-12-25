package dev.runleaf.mobile.domain.connection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RunleafTunnelAddressTest {
    private val host = "0123456789abcdef.workstation-01.opentunnel.xyz"
    private val origin = "https://$host/"

    @Test
    fun normalizesPastedUrlsAndAddressOnlyQrCodes() {
        assertEquals(origin, RunleafTunnelAddress.parse("  HTTPS://${host.uppercase()}\n"))
        assertEquals(origin, RunleafTunnelAddress.parse(origin))
        assertEquals(origin, RunleafTunnelAddress.parseQr(host))
        assertEquals(origin, RunleafTunnelAddress.parseQr("https://$host"))
        assertNull(RunleafTunnelAddress.parse(host))
    }

    @Test
    fun rejectsUrlsOutsideTheTunnelOriginFormat() {
        listOf(
            "http://$host",
            "https://$host:",
            "https://$host:443",
            "https://$host/health",
            "https://$host/?token=value",
            "https://$host/#route",
            "https://runleaf@$host",
            "https://$host@elsewhere.example",
            "https://$host.elsewhere.example",
            "https://$host.",
            "https://0123456789abcde.workstation.opentunnel.xyz",
            "https://0123456789abcdeg.workstation.opentunnel.xyz",
            "https://0123456789abcdef.opentunnel.xyz",
            "https://0123456789abcdef.-workstation.opentunnel.xyz",
            "https://0123456789abcdef.worKstation.opentunnel.xyz",
        ).forEach { input ->
            assertNull(input, RunleafTunnelAddress.parse(input))
            assertNull(input, RunleafTunnelAddress.parseQr(input))
        }
    }
}
