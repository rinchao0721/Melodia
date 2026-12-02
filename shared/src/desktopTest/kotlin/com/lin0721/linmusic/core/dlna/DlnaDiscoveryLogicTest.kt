package com.lin0721.linmusic.core.dlna

import java.net.InetAddress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DlnaDiscoveryLogicTest {

    @Test
    fun parseSsdpSearchResponseAndNotifyPackets() {
        val searchResp = """
            HTTP/1.1 200 OK
            CACHE-CONTROL: max-age=1800
            location: http://192.168.1.50:49152/description.xml
            ST: urn:schemas-upnp-org:device:MediaRenderer:1
            usn: uuid:abc-123::urn:schemas-upnp-org:device:MediaRenderer:1
            
        """.trimIndent().replace("\n", "\r\n")

        val parsed = DlnaDiscovery.parseSsdpPacket(searchResp)
        assertNotNull(parsed)
        assertTrue(parsed.isSearchResponse)
        assertEquals("http://192.168.1.50:49152/description.xml", parsed.location)
        assertEquals("urn:schemas-upnp-org:device:MediaRenderer:1", parsed.st)
        assertEquals("uuid:abc-123", DlnaDiscovery.extractUdnFromUsn(parsed.usn))

        val notifyByebye = """
            NOTIFY * HTTP/1.1
            HOST: 239.255.255.250:1900
            NTS: ssdp:byebye
            USN: uuid:abc-123::upnp:rootdevice
            
        """.trimIndent().replace("\n", "\r\n")

        val parsedNotify = DlnaDiscovery.parseSsdpPacket(notifyByebye)
        assertNotNull(parsedNotify)
        assertFalse(parsedNotify.isSearchResponse)
        assertEquals("ssdp:byebye", parsedNotify.nts)
        assertEquals("uuid:abc-123", DlnaDiscovery.extractUdnFromUsn(parsedNotify.usn))

        val selfMSearch = "M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\n\r\n"
        assertNull(DlnaDiscovery.parseSsdpPacket(selfMSearch))
    }

    @Test
    fun virtualNetworkInterfaceKeywordsAreFilteredCaseInsensitively() {
        val virtualNames = listOf(
            "vEthernet (WSL)" to "Hyper-V Virtual Ethernet Adapter",
            "eth1" to "VMware Virtual Ethernet Adapter for VMnet8",
            "eth2" to "VirtualBox Host-Only Ethernet Adapter",
            "tun0" to "Clash Tunnel",
            "tap0" to "TAP-Windows Adapter V9",
            "wg0" to "WireGuard Tunnel",
            "Meta" to "Meta Tunnel",
            "docker0" to "Docker Bridge",
            "utun3" to "utun3",
            "zt0" to "ZeroTier One",
            "tailscale0" to "Tailscale Tunnel"
        )
        for ((name, display) in virtualNames) {
            assertTrue(
                DlnaDiscovery.isVirtualNetworkInterface(name, display),
                "Expected virtual interface for $name / $display"
            )
        }

        assertFalse(DlnaDiscovery.isVirtualNetworkInterface("wlan0", "Intel(R) Wi-Fi 6 AX201"))
        assertFalse(DlnaDiscovery.isVirtualNetworkInterface("eth0", "Realtek PCIe GbE Family Controller"))
    }

    @Test
    fun privateIpv4CheckMatchesRfc1918Only() {
        assertTrue(DlnaDiscovery.isPrivateIpv4(InetAddress.getByName("10.0.0.1")))
        assertTrue(DlnaDiscovery.isPrivateIpv4(InetAddress.getByName("172.16.0.1")))
        assertTrue(DlnaDiscovery.isPrivateIpv4(InetAddress.getByName("172.31.255.254")))
        assertTrue(DlnaDiscovery.isPrivateIpv4(InetAddress.getByName("192.168.1.100")))

        assertFalse(DlnaDiscovery.isPrivateIpv4(InetAddress.getByName("172.15.255.255")))
        assertFalse(DlnaDiscovery.isPrivateIpv4(InetAddress.getByName("172.32.0.1")))
        assertFalse(DlnaDiscovery.isPrivateIpv4(InetAddress.getByName("8.8.8.8")))
        assertFalse(DlnaDiscovery.isPrivateIpv4(InetAddress.getByName("127.0.0.1")))
        assertFalse(DlnaDiscovery.isPrivateIpv4(InetAddress.getByName("169.254.1.1")))
        assertFalse(DlnaDiscovery.isPrivateIpv4(InetAddress.getByName("fe80::1")))
    }
}
