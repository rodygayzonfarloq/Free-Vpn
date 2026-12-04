package com.indiavpn.lite.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerParserTest {

    private val sample = """
        {
          "updated": "2026-11-10 19:13 UTC",
          "servers": [
            {"name":"KR-125-133-234-181","source":"vpngate","ip":"125.133.234.181","country":"Korea Republic of",
             "speed_mbps":838.4,"ping_ms":"29","connect_seconds":3.0,"url":"https://example.com/a.ovpn"},
            {"name":"IN-49-205-97-172","source":"vpngate","ip":"49.205.97.172","country":"India",
             "speed_mbps":42.6,"ping_ms":"20","connect_seconds":3.0,"url":"https://example.com/b.ovpn"},
            {"name":"broken-entry-without-url","ip":"1.1.1.1"}
          ]
        }
    """.trimIndent()

    @Test
    fun parsesServersAndSkipsBrokenEntries() {
        val list = ServerParser.parse(sample)
        assertEquals(2, list.size)
        assertEquals("KR", list[0].code)
        assertEquals(29, list[0].pingMs)
        assertEquals(838.4, list[0].speedMbps, 0.001)
        assertTrue(list[1].isIndia)
    }

    @Test
    fun readsUpdatedLabel() {
        assertEquals("2026-11-10 19:13 UTC", ServerParser.updatedLabel(sample))
    }

    @Test
    fun indiaIsPinnedFirstInGroups() {
        val groups = CountryGroup.group(ServerParser.parse(sample))
        assertEquals("IN", groups[0].code)
        assertEquals("KR", groups[1].code)
    }

    @Test
    fun flagEmojiFromCode() {
        assertEquals("\uD83C\uDDEE\uD83C\uDDF3", Server.flagFor("IN"))
        assertEquals("\uD83C\uDF10", Server.flagFor(""))
    }
}
