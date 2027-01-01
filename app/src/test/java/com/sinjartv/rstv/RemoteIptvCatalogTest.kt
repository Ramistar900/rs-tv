package com.sinjartv.rstv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteIptvCatalogTest {
    @Test
    fun readsAllFifteenFreeCodecsPlaylistsAsIndependentlyDownloadableSources() {
        val resource = javaClass.classLoader?.getResource("remote-sources.json")
        assertNotNull("catalog/remote-sources.json must be available to unit tests", resource)
        val catalogJson = resource!!.openStream().bufferedReader(Charsets.UTF_8).use { it.readText() }

        val catalog = RemoteIptvCatalog.parse(catalogJson)
        val definitions = catalog.sources.filter { it.source.id.startsWith("free-codecs-") }

        val expected = mapOf(
            "free-codecs-public" to "https://www.free-codecs.com/tv/public.m3u",
            "free-codecs-movies" to "https://www.free-codecs.com/tv/movies.m3u",
            "free-codecs-music" to "https://www.free-codecs.com/tv/music.m3u",
            "free-codecs-kids" to "https://www.free-codecs.com/tv/kids.m3u",
            "free-codecs-news" to "https://www.free-codecs.com/tv/news.m3u",
            "free-codecs-entertainment" to "https://www.free-codecs.com/tv/entertainment.m3u",
            "free-codecs-documentary" to "https://www.free-codecs.com/tv/documentary.m3u",
            "free-codecs-comedy" to "https://www.free-codecs.com/tv/comedy.m3u",
            "free-codecs-travel" to "https://www.free-codecs.com/tv/travel.m3u",
            "free-codecs-animation" to "https://www.free-codecs.com/tv/animation.m3u",
            "free-codecs-series" to "https://www.free-codecs.com/tv/series.m3u",
            "free-codecs-us" to "https://www.free-codecs.com/tv/us.m3u",
            "free-codecs-nl" to "https://www.free-codecs.com/tv/nl.m3u",
            "free-codecs-jp" to "https://www.free-codecs.com/tv/jp.m3u",
            "free-codecs-sports" to "https://www.free-codecs.com/tv/sports.m3u"
        )

        assertEquals("The central catalog must expose exactly the 15 requested playlists", 15, definitions.size)
        assertEquals(expected, definitions.associate { it.source.id to it.source.playlistUrl })
        definitions.forEach { definition ->
            assertFalse("Free-Codecs sources must remain manual-download only: ${definition.source.id}", definition.autoSync)
            assertEquals(
                setOf("www.free-codecs.com", "free-codecs.com"),
                definition.source.allowedHosts
            )
        }
    }

    @Test
    fun allFifteenCatalogSourcesEnterTheSameChannelEngineAndKeepSeparateCards() {
        val resource = requireNotNull(javaClass.classLoader?.getResource("remote-sources.json"))
        val catalogJson = resource.openStream().bufferedReader(Charsets.UTF_8).use { it.readText() }
        val definitions = RemoteIptvCatalog.parse(catalogJson).sources
            .filter { it.source.id.startsWith("free-codecs-") }

        val availableSources = RemotePlaylistSources.withCatalogSources(
            builtInSources = RemotePlaylistSources.playlists,
            catalogSources = definitions.map { it.source }
        )
        val packages = RemotePlaylistSources.displayPackages(availableSources)
        val freeCodecsPackages = packages.filter { item ->
            item.sources.any { it.id.startsWith("free-codecs-") }
        }
        val displayedIds = freeCodecsPackages.flatMap { item -> item.sources.map { it.id } }

        assertEquals(15, displayedIds.size)
        assertEquals(15, displayedIds.toSet().size)
        assertEquals(15, displayedIds.count { it.startsWith("free-codecs-") })
        assertEquals(
            "قنوات الرياضة",
            freeCodecsPackages.single { item -> item.sources.any { it.id == "free-codecs-sports" } }.packageGroup
        )
        assertEquals(
            "قنوات الأفلام",
            freeCodecsPackages.single { item -> item.sources.any { it.id == "free-codecs-movies" } }.packageGroup
        )
        assertEquals(
            "قنوات المسلسلات",
            freeCodecsPackages.single { item -> item.sources.any { it.id == "free-codecs-series" } }.packageGroup
        )
        assertEquals(
            "أمريكا الشمالية",
            freeCodecsPackages.single { item -> item.sources.any { it.id == "free-codecs-us" } }.packageGroup
        )
        assertEquals(
            "الدول الأوروبية",
            freeCodecsPackages.single { item -> item.sources.any { it.id == "free-codecs-nl" } }.packageGroup
        )
        assertEquals(
            "شرق آسيا",
            freeCodecsPackages.single { item -> item.sources.any { it.id == "free-codecs-jp" } }.packageGroup
        )
    }
}
