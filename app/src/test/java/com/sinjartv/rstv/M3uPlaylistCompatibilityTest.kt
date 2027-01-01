package com.sinjartv.rstv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uPlaylistCompatibilityTest {
    @Test
    fun keepsEpisodeNamedEntriesAndHttpStreamsThatVlcCanPlay() {
        val playlist = """#EXTM3U
#EXTINF:-1 group-title="Series",Drama S01E03
http://media.example.test/episode.ts
#EXTINF:-1 group-title="Sports",Sports HD
https://media.example.test/live.m3u8
"""
        val parsed = M3uPlaylistParser.parse(playlist)

        assertTrue(parsed.isValidPlaylist)
        assertEquals(2, parsed.channels.size)
        assertEquals("Drama S01E03", parsed.channels[0].name)
        assertEquals("http://media.example.test/episode.ts", parsed.channels[0].streamUrl)
        assertEquals("Sports HD", parsed.channels[1].name)
        assertEquals(0, parsed.skippedUnsafeLinks)
    }

    @Test
    fun keepsDifferentChannelNamesEvenWhenTheyShareOneStream() {
        val playlist = """#EXTM3U
#EXTINF:-1,Channel One
https://media.example.test/shared.m3u8
#EXTINF:-1,Channel Two
https://media.example.test/shared.m3u8
"""
        val parsed = M3uPlaylistParser.parse(playlist)
        val merged = RemotePlaylistMerger.merge(
            listOf(RemoteSourceSnapshot("test-source", "Test", "Test", null, playlist))
        )

        assertEquals(2, parsed.channels.size)
        assertEquals(2, merged.size)
        assertEquals(setOf("Channel One", "Channel Two"), merged.map { it.name }.toSet())
    }

    @Test
    fun acceptsUtf8BomAndWindowsLineEndings() {
        val playlist = "\uFEFF#EXTM3U\r\n#EXTINF:-1,News\r\nhttps://media.example.test/news.m3u8\r\n"
        val parsed = M3uPlaylistParser.parse(playlist)

        assertTrue(parsed.isValidPlaylist)
        assertEquals(1, parsed.channels.size)
        assertEquals("News", parsed.channels.single().name)
    }
}
