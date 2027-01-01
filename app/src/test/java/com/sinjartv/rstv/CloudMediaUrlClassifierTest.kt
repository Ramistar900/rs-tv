package com.sinjartv.rstv

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudMediaUrlClassifierTest {
    @Test
    fun identifiesArchiveHlsPlaylistsOverHttpAndHttps() {
        assertTrue(CloudMediaUrlClassifier.isHlsPlaylistUrl("https://archive.org/download/demo/live.m3u8"))
        assertTrue(CloudMediaUrlClassifier.isHlsPlaylistUrl("https://ia601004.us.archive.org/25/items/demo/master.M3U8"))
        assertTrue(CloudMediaUrlClassifier.isHlsPlaylistUrl("http://archive.org/download/demo/live.m3u8"))
        assertTrue(CloudMediaUrlClassifier.isHlsPlaylistUrl("http://archive.org/download/demo/live.m3u8?token=abc"))
    }

    @Test
    fun identifiesStableVcdnHlsRedirectsWithoutFileExtensions() {
        assertTrue(
            CloudMediaUrlClassifier.isHlsPlaylistUrl(
                "https://ramitv.taimd359.workers.dev/vcdn/play/15870cbf-2629-4eb5-b054-efbd6ed75f92"
            )
        )
    }

    @Test
    fun doesNotMisclassifyMp4OrUnsafeUrlsAsHls() {
        assertFalse(CloudMediaUrlClassifier.isHlsPlaylistUrl("https://archive.org/download/demo/movie.mp4"))
        assertFalse(CloudMediaUrlClassifier.isHlsPlaylistUrl("ftp://archive.org/download/demo/live.m3u8"))
        assertFalse(CloudMediaUrlClassifier.isHlsPlaylistUrl("https://user:pass@archive.org/live.m3u8"))
        assertFalse(CloudMediaUrlClassifier.isHlsPlaylistUrl("not a url"))
    }

    @Test
    fun retriesExtensionlessRedirectAsHlsOnlyAfterUnsupportedProgressiveInput() {
        assertTrue(
            CloudMediaUrlClassifier.shouldTryHlsFallback(
                "https://broadcaster.example/live/channel",
                fallbackAlreadyAttempted = false,
                unsupportedProgressiveInput = true
            )
        )
        assertFalse(
            CloudMediaUrlClassifier.shouldTryHlsFallback(
                "https://broadcaster.example/live/channel",
                fallbackAlreadyAttempted = true,
                unsupportedProgressiveInput = true
            )
        )
        assertFalse(
            CloudMediaUrlClassifier.shouldTryHlsFallback(
                "https://broadcaster.example/live/channel",
                fallbackAlreadyAttempted = false,
                unsupportedProgressiveInput = false
            )
        )
        assertFalse(
            CloudMediaUrlClassifier.shouldTryHlsFallback(
                "https://broadcaster.example/live/channel.m3u8",
                fallbackAlreadyAttempted = false,
                unsupportedProgressiveInput = true
            )
        )
    }
}
