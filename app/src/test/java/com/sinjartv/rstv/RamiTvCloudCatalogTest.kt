package com.sinjartv.rstv

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RamiTvCloudCatalogTest {
    @Test
    fun parsesCurrentArrayCatalogResponse() {
        val root = JSONObject(
            """{"success":true,"channels":[{"channel":"1","videoCount":1,"totalDuration":22245},{"channel":"2","videoCount":0,"totalDuration":0},{"channel":"bad","videoCount":3}]}"""
        )

        assertEquals(listOf("1"), parseRamiTvCloudChannelIds(root))
    }

    @Test
    fun parsesObjectCatalogResponseAndSortsChannelNumbers() {
        val root = JSONObject(
            """{"success":true,"channels":{"12":{"videoCount":2},"2":{"videoCount":1},"3":{"videoCount":0},"invalid":{"videoCount":4}}}"""
        )

        assertEquals(listOf("2", "12"), parseRamiTvCloudChannelIds(root))
    }

    @Test
    fun ignoresChannelNumbersOutsideOneThroughTwenty() {
        val root = JSONObject(
            """{"success":true,"channels":[{"channel":"1","videoCount":1},{"channel":"20","videoCount":2},{"channel":"21","videoCount":9},{"channel":"0","videoCount":3}]}"""
        )

        assertEquals(listOf("1", "20"), parseRamiTvCloudChannelIds(root))
    }

    @Test
    fun rejectsUnsuccessfulCatalogResponse() {
        val root = JSONObject("""{"success":false,"channels":[]}""")

        assertThrows(IllegalArgumentException::class.java) {
            parseRamiTvCloudChannelIds(root)
        }
    }

    @Test
    fun acceptsStableVcdnWorkerLinksAndClassifiesThemAsHls() {
        val url = "https://ramitv.taimd359.workers.dev/vcdn/play/15870cbf-2629-4eb5-b054-efbd6ed75f92"
        assertEquals(true, isSupportedRamiTvMediaUrl(url))
        assertEquals("hls", ramiTvMediaType(url))
    }

    @Test
    fun rejectsUntrustedVcdnHostsAndModifiedStableLinks() {
        assertEquals(false, isSupportedRamiTvMediaUrl("https://example.com/vcdn/play/15870cbf-2629-4eb5-b054-efbd6ed75f92"))
        assertEquals(false, isSupportedRamiTvMediaUrl("https://ramitv.taimd359.workers.dev/vcdn/play/15870cbf-2629-4eb5-b054-efbd6ed75f92?x=1"))
        assertEquals(false, isSupportedRamiTvMediaUrl("http://ramitv.taimd359.workers.dev/vcdn/play/15870cbf-2629-4eb5-b054-efbd6ed75f92"))
    }
}
