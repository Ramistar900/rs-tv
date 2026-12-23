package com.sinjartv.rstv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RemotePlaylistMergerTest {
    @Test
    fun mergesEquivalentUrlsAndRetainsSourceProvenance() {
        val snapshots = listOf(
            RemoteSourceSnapshot(
                id = "one",
                name = "Source One",
                provider = "Provider One",
                attribution = null,
                content = """
                    #EXTM3U
                    #EXTINF:-1 tvg-id="news.id",News
                    https://CDN.example:443/live.m3u8#first
                """.trimIndent()
            ),
            RemoteSourceSnapshot(
                id = "two",
                name = "Source Two",
                provider = "Provider Two",
                attribution = "Attribution",
                content = """
                    #EXTM3U
                    #EXTINF:-1 tvg-logo="https://cdn.example/logo.png" group-title="News",News HD
                    https://cdn.example/live.m3u8#second
                """.trimIndent()
            )
        )

        val merged = RemotePlaylistMerger.merge(snapshots)

        assertEquals(1, merged.size)
        assertEquals(setOf("one", "two"), merged.single().sourceIds)
        assertEquals(setOf("Source One", "Source Two"), merged.single().sourceNames)
        assertEquals(setOf("Provider One", "Provider Two"), merged.single().sourceProviders)
        assertEquals("news.id", merged.single().tvgId)
        assertEquals("News", merged.single().group)
        assertEquals("https://cdn.example/logo.png", merged.single().logoUrl)
    }

    @Test
    fun adultClassificationWinsWhenSourcesDisagreeAboutSameStream() {
        val regular = RemoteSourceSnapshot(
            id = "regular",
            name = "Regular source",
            provider = "Provider",
            attribution = null,
            content = """
                #EXTM3U
                #EXTINF:-1 group-title="Movies",Movie Channel
                https://cdn.example/shared.m3u8
            """.trimIndent()
        )
        val adult = RemoteSourceSnapshot(
            id = "adult",
            name = "Adult source",
            provider = "Provider",
            attribution = null,
            content = """
                #EXTM3U
                #EXTINF:-1 group-title="XXX",Restricted Channel
                https://cdn.example/shared.m3u8
            """.trimIndent()
        )

        val merged = RemotePlaylistMerger.merge(listOf(regular, adult))

        assertEquals(1, merged.size)
        assertEquals(AdultContentType.EXPLICIT, AdultContentPolicy.classify(merged.single()))
        assertEquals("Restricted Channel", merged.single().name)
    }

    @Test
    fun infersCountryFromCountryPackageWhenPlaylistEntryHasNoCountryTag() {
        val snapshot = RemoteSourceSnapshot(
            id = "iptv-org-jp",
            name = "IPTV-org — اليابان",
            provider = "iptv-org/iptv",
            attribution = null,
            content = """
                #EXTM3U
                #EXTINF:-1 group-title="News",Example Japan News
                https://jp.example/live.m3u8
            """.trimIndent()
        )

        val merged = RemotePlaylistMerger.merge(listOf(snapshot))

        assertEquals(1, merged.size)
        assertEquals("اليابان", merged.single().country)
    }

    @Test
    fun infersArabicCountryFromDynamicCountryPackageId() {
        val snapshot = RemoteSourceSnapshot(
            id = "iptv-org-sy",
            name = "IPTV-org — سوريا",
            provider = "iptv-org/iptv",
            attribution = null,
            content = """
                #EXTM3U
                #EXTINF:-1 group-title="News",Example Syria News
                https://sy.example/live.m3u8
            """.trimIndent()
        )

        val merged = RemotePlaylistMerger.merge(listOf(snapshot))

        assertEquals(1, merged.size)
        assertEquals("سوريا", merged.single().country)
    }

    @Test
    fun infersArabicCountryFromDouboCountryPackageId() {
        val snapshot = RemoteSourceSnapshot(
            id = "doubo-country-sy",
            name = "Doubo — سوريا",
            provider = "Doubo Public Channel Directory",
            attribution = "CC BY 4.0",
            content = """
                #EXTM3U
                #EXTINF:-1 group-title="News",Example Syria News
                https://sy.example/live.m3u8
            """.trimIndent()
        )

        val merged = RemotePlaylistMerger.merge(listOf(snapshot))

        assertEquals(1, merged.size)
        assertEquals("سوريا", merged.single().country)
    }

    @Test
    fun unifiedFrancePackageRemovesDuplicateStreamsAcrossProviders() {
        val sources = listOf(
            RemoteSourceSnapshot(
                id = "iptv-org-fr",
                name = "IPTV-org — فرنسا",
                provider = "iptv-org/iptv",
                attribution = null,
                content = """
                    #EXTM3U
                    #EXTINF:-1 group-title="News",France News
                    https://CDN.example:443/france/live.m3u8#iptv-org
                """.trimIndent()
            ),
            RemoteSourceSnapshot(
                id = "doubo-country-fr",
                name = "Doubo — فرنسا",
                provider = "Doubo Public Channel Directory",
                attribution = "CC BY 4.0",
                content = """
                    #EXTM3U
                    #EXTINF:-1 group-title="News",France News HD
                    https://cdn.example/france/live.m3u8#doubo
                """.trimIndent()
            )
        )

        val merged = RemotePlaylistMerger.merge(sources)

        assertEquals(1, merged.size)
        assertEquals("فرنسا", merged.single().country)
        assertEquals(setOf("iptv-org-fr", "doubo-country-fr"), merged.single().sourceIds)
    }

    @Test
    fun filtersEpisodeNamedEntriesOnlyFromCommunitySources() {
        val community = RemoteSourceSnapshot(
            id = "free-tv",
            name = "Community",
            provider = "Community Provider",
            attribution = null,
            content = """
                #EXTM3U
                #EXTINF:-1 group-title="Drama",ou Mais - S01E01 100
                https://cdn.example/episode-1.m3u8
                #EXTINF:-1 group-title="News",Example News Live
                https://cdn.example/news-live.m3u8
            """.trimIndent()
        )
        val official = community.copy(id = "doubo-country-fr", name = "Doubo")

        val communityChannels = RemotePlaylistMerger.merge(listOf(community))
        val officialChannels = RemotePlaylistMerger.merge(listOf(official))

        assertEquals(listOf("Example News Live"), communityChannels.map { it.name })
        assertEquals(2, officialChannels.size)
    }

    @Test
    fun keepsDifferentQueryTokensAsSeparateStreams() {
        val snapshots = listOf(
            RemoteSourceSnapshot(
                id = "one",
                name = "Source One",
                provider = "Provider One",
                attribution = null,
                content = """
                    #EXTM3U
                    #EXTINF:-1,Token One
                    https://cdn.example/live.m3u8?token=one
                    #EXTINF:-1,Token Two
                    https://cdn.example/live.m3u8?token=two
                """.trimIndent()
            )
        )

        assertEquals(2, RemotePlaylistMerger.merge(snapshots).size)
    }

    @Test
    fun keepsDifferentHeaderProfilesAsSeparateSources() {
        val first = RemoteSourceSnapshot(
            id = "one", name = "One", provider = "Provider", attribution = null,
            content = """
                #EXTM3U
                #EXTINF:-1,First
                #EXTVLCOPT:http-user-agent=PlayerA
                https://cdn.example/live.m3u8
            """.trimIndent()
        )
        val second = RemoteSourceSnapshot(
            id = "two", name = "Two", provider = "Provider", attribution = null,
            content = """
                #EXTM3U
                #EXTINF:-1,Second
                #EXTVLCOPT:http-user-agent=PlayerB
                https://cdn.example/live.m3u8
            """.trimIndent()
        )

        val merged = RemotePlaylistMerger.merge(listOf(first, second))

        assertEquals(2, merged.size)
        assertEquals("PlayerA", merged[0].httpHeaders["User-Agent"])
        assertEquals("PlayerB", merged[1].httpHeaders["User-Agent"])
    }

    @Test
    fun stripsFragmentButPreservesQueryWhenBuildingCanonicalKey() {
        assertEquals(
            "https://cdn.example:8443/live.m3u8?token=abc",
            RemotePlaylistMerger.canonicalStreamKey(
                "HTTPS://CDN.EXAMPLE:8443/live.m3u8?token=abc#player"
            )
        )
        assertTrue(
            RemotePlaylistMerger.canonicalStreamKey("https://cdn.example/live.m3u8?token=a") !=
                RemotePlaylistMerger.canonicalStreamKey("https://cdn.example/live.m3u8?token=b")
        )
    }
    @Test
    fun channelLazyIdentityRemovesExactDuplicatesButKeepsDifferentHeaderProfiles() {
        val first = RSTVChannel(
            name = "First", tvgId = null, group = null, logoUrl = null,
            streamUrl = "https://cdn.example/live.m3u8",
            httpHeaders = mapOf("User-Agent" to "PlayerA")
        )
        val duplicate = first.copy(name = "Duplicate metadata")
        val alternateProfile = first.copy(httpHeaders = mapOf("User-Agent" to "PlayerB"))

        val unique = listOf(first, duplicate, alternateProfile).distinctByStreamIdentity()

        assertEquals(2, unique.size)
        assertEquals(channelLazyItemKey(first), channelLazyItemKey(duplicate))
        assertTrue(channelLazyItemKey(first) != channelLazyItemKey(alternateProfile))
        assertEquals(unique.size, unique.map(::channelLazyItemKey).distinct().size)
    }

}
