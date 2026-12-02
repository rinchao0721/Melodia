package com.lin0721.linmusic.core.dlna

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class DlnaDeviceDescriptionTest {

    @Test
    fun parseStandardDescriptionWithUrlBase() {
        val xml = """
            <?xml version="1.0" encoding="utf-8"?>
            <root xmlns="urn:schemas-upnp-org:device-1-0">
              <URLBase>http://192.168.1.50:49152</URLBase>
              <device>
                <deviceType>urn:schemas-upnp-org:device:MediaRenderer:1</deviceType>
                <friendlyName>客厅小米电视</friendlyName>
                <manufacturer>Xiaomi</manufacturer>
                <modelName>MiTV4</modelName>
                <UDN>uuid:1234-5678</UDN>
                <serviceList>
                  <service>
                    <serviceType>urn:schemas-upnp-org:service:AVTransport:1</serviceType>
                    <controlURL>/upnp/control/AVTransport1</controlURL>
                  </service>
                  <service>
                    <serviceType>urn:schemas-upnp-org:service:RenderingControl:1</serviceType>
                    <controlURL>/upnp/control/RenderingControl1</controlURL>
                  </service>
                  <service>
                    <serviceType>urn:schemas-upnp-org:service:ConnectionManager:1</serviceType>
                    <controlURL>/upnp/control/ConnectionManager1</controlURL>
                  </service>
                </serviceList>
              </device>
            </root>
        """.trimIndent()

        val device = DlnaDeviceDescription.parse(xml, "http://192.168.1.50:49152/description.xml", nowMs = 1000L)
        assertNotNull(device)
        assertEquals("uuid:1234-5678", device.udn)
        assertEquals("客厅小米电视", device.friendlyName)
        assertEquals("Xiaomi", device.manufacturer)
        assertEquals("MiTV4", device.modelName)
        assertEquals("http://192.168.1.50:49152/upnp/control/AVTransport1", device.avTransportControlUrl)
        assertEquals("http://192.168.1.50:49152/upnp/control/RenderingControl1", device.renderingControlUrl)
        assertEquals("http://192.168.1.50:49152/upnp/control/ConnectionManager1", device.connectionManagerUrl)
        assertEquals(1000L, device.lastSeenMs)
    }

    @Test
    fun parseWithoutUrlBaseAndWithoutLeadingSlashInControlUrl() {
        val xml = """
            <root xmlns="urn:schemas-upnp-org:device-1-0">
              <device>
                <deviceType>urn:schemas-upnp-org:device:MediaRenderer:1</deviceType>
                <friendlyName>卧室音箱</friendlyName>
                <UDN>uuid:speaker-1</UDN>
                <serviceList>
                  <service>
                    <serviceType>urn:schemas-upnp-org:service:AVTransport:1</serviceType>
                    <controlURL>upnp/control/avt</controlURL>
                  </service>
                </serviceList>
              </device>
            </root>
        """.trimIndent()

        val device = DlnaDeviceDescription.parse(xml, "http://192.168.31.88:8080/dlna/desc.xml")
        assertNotNull(device)
        assertEquals("http://192.168.31.88:8080/dlna/upnp/control/avt", device.avTransportControlUrl)
        assertNull(device.renderingControlUrl)
        assertNull(device.connectionManagerUrl)
    }

    @Test
    fun parseWithNamespacePrefixesCaseInsensitiveAndNestedDeviceList() {
        val xml = """
            <!DOCTYPE root>
            <u:root xmlns:u="urn:schemas-upnp-org:device-1-0">
              <u:device>
                <u:deviceType>urn:schemas-upnp-org:device:Basic:1</u:deviceType>
                <u:friendlyName>RootGateway</u:friendlyName>
                <u:UDN>uuid:root-gateway</u:UDN>
                <u:deviceList>
                  <u:device>
                    <u:DEVICETYPE>urn:schemas-upnp-org:device:MediaRenderer:1</u:DEVICETYPE>
                    <u:FriendlyName>Nested TV</u:FriendlyName>
                    <u:udn>uuid:nested-tv</u:udn>
                    <u:serviceList>
                      <u:service>
                        <u:serviceType>urn:schemas-upnp-org:service:AVTransport:1</u:serviceType>
                        <u:ControlURL>/ctl/avt</u:ControlURL>
                      </u:service>
                    </u:serviceList>
                  </u:device>
                </u:deviceList>
              </u:device>
            </u:root>
        """.trimIndent()

        val device = DlnaDeviceDescription.parse(xml, "http://10.0.0.5:1900/desc.xml")
        assertNotNull(device)
        assertEquals("uuid:nested-tv", device.udn)
        assertEquals("Nested TV", device.friendlyName)
        assertEquals("http://10.0.0.5:1900/ctl/avt", device.avTransportControlUrl)
    }

    @Test
    fun parseReturnsNullWhenNoAvTransportServiceExists() {
        val xml = """
            <root xmlns="urn:schemas-upnp-org:device-1-0">
              <device>
                <deviceType>urn:schemas-upnp-org:device:InternetGatewayDevice:1</deviceType>
                <friendlyName>Router</friendlyName>
                <UDN>uuid:router</UDN>
                <serviceList>
                  <service>
                    <serviceType>urn:schemas-upnp-org:service:WANIPConnection:1</serviceType>
                    <controlURL>/ctl/IPConn</controlURL>
                  </service>
                </serviceList>
              </device>
            </root>
        """.trimIndent()

        assertNull(DlnaDeviceDescription.parse(xml, "http://192.168.1.1:5000/rootDesc.xml"))
    }

    @Test
    fun missingUrlBaseResolvesRelativeControlUrlAgainstDescriptionLocation() {
        val xml = """
            <root xmlns="urn:schemas-upnp-org:device-1-0">
              <device>
                <deviceType>urn:schemas-upnp-org:device:MediaRenderer:1</deviceType>
                <friendlyName>TV</friendlyName>
                <UDN>uuid:tv</UDN>
                <serviceList>
                  <service>
                    <serviceType>urn:schemas-upnp-org:service:AVTransport:1</serviceType>
                    <controlURL>AVTransport/control</controlURL>
                  </service>
                  <service>
                    <serviceType>urn:schemas-upnp-org:service:RenderingControl:1</serviceType>
                    <controlURL>/rc/control</controlURL>
                  </service>
                </serviceList>
              </device>
            </root>
        """.trimIndent()

        val device = assertNotNull(DlnaDeviceDescription.parse(xml, "http://192.168.1.60:8080/dmr/desc.xml"))
        assertEquals("http://192.168.1.60:8080/dmr/AVTransport/control", device.avTransportControlUrl)
        assertEquals("http://192.168.1.60:8080/rc/control", device.renderingControlUrl)
    }
}
