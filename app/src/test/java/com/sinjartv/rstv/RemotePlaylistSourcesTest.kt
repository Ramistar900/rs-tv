package com.sinjartv.rstv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI

class RemotePlaylistSourcesTest {
    @Test
    fun allRemotePlaylistSourcesUseHttpsAndApprovedHosts() {
        assertTrue(RemotePlaylistSources.playlists.isNotEmpty())
        (RemotePlaylistSources.playlists + RemotePlaylistSources.countryPackages(listOf("SY", "LB", "IQ", "US", "CA")) + RemotePlaylistSources.douboCountryPackages()).forEach { source ->
            val uri = URI(source.playlistUrl)
            assertTrue(source.id.isNotBlank())
            assertTrue(uri.scheme.equals("https", ignoreCase = true))
            assertTrue(uri.host.lowercase() in source.allowedHosts)
            assertFalse(uri.userInfo != null)
        }
    }

    @Test
    fun douboListsAllowOnlyKnownJsDelivrRedirectHosts() {
        val douboSources = RemotePlaylistSources.playlists.filter { it.id.startsWith("doubo-") } + RemotePlaylistSources.douboCountryPackages()
        assertTrue(douboSources.isNotEmpty())
        douboSources.forEach { source ->
            assertTrue("cdn.jsdelivr.net" in source.allowedHosts)
            assertTrue("fastly.jsdelivr.net" in source.allowedHosts)
            assertTrue("gcore.jsdelivr.net" in source.allowedHosts)
            assertTrue("testingcf.jsdelivr.net" in source.allowedHosts)
            assertFalse("untrusted.example" in source.allowedHosts)
        }
    }

    @Test
    fun catalogueIncludesIptvGlobalRegionalMovieAndSeriesPlaylists() {
        val ids = RemotePlaylistSources.playlists.map { it.id }.toSet()
        listOf(
            "doubo-world", "doubo-arabic", "doubo-turkey", "doubo-sports",
            "iptv-org-world", "iptv-org-arab", "iptv-org-turkey", "iptv-org-sports",
            "iptv-org-movies", "iptv-org-series", "iptv-org-europe",
            "iptv-org-western-europe", "iptv-org-east-asia",
            "iptv-org-north-america", "iptv-org-south-america",
            "iptv-org-latin-america", "iptv-org-us", "iptv-org-ca",
            "iptv-org-cn", "iptv-org-jp", "iptv-org-kr", "iptv-org-ru"
        ).forEach { assertTrue("Missing IPTV package: $it", it in ids) }
    }

    @Test
    fun countryPackagesSeparateArabCountriesAndCoverMajorRegions() {
        val packages = (RemotePlaylistSources.playlists + RemotePlaylistSources.countryPackages(
            listOf("SY", "LB", "IQ", "US", "CA", "DE", "FR", "BR", "JP", "ZA")
        )).associateBy { it.id }

        assertTrue("iptv-org-sy" in packages)
        assertTrue("iptv-org-lb" in packages)
        assertTrue("iptv-org-iq" in packages)
        assertEquals("IPTV-org — سوريا", packages.getValue("iptv-org-sy").name)
        assertEquals("IPTV-org — لبنان", packages.getValue("iptv-org-lb").name)
        assertEquals("IPTV-org — العراق", packages.getValue("iptv-org-iq").name)
        assertEquals("الدول العربية", packages.getValue("iptv-org-sy").packageGroup)
        assertEquals("أمريكا الشمالية", packages.getValue("iptv-org-us").packageGroup)
        assertEquals("أمريكا الشمالية", packages.getValue("iptv-org-ca").packageGroup)
        assertEquals("الدول الأوروبية", packages.getValue("iptv-org-de").packageGroup)
        assertEquals("شرق آسيا", packages.getValue("iptv-org-jp").packageGroup)
        assertEquals("الدول الإفريقية", packages.getValue("iptv-org-za").packageGroup)
        assertEquals("باقات عربية مجمعة", RemotePlaylistSources.packageGroupFor("iptv-org-arab"))
        assertEquals("باقات عربية مجمعة", RemotePlaylistSources.packageGroupFor("doubo-arabic"))
        assertEquals("باقات تركيا", RemotePlaylistSources.packageGroupFor("doubo-turkey"))
    }

    @Test
    fun generatedCountryPackagesAreUniqueAndUseOfficialIptvOrgCountryPaths() {
        val packages = RemotePlaylistSources.countryPackages(
            listOf("SY", "LB", "IQ", "SY", "US", "CA", "DE", "JP", "BR")
        )
        assertEquals(packages.size, packages.map { it.id }.distinct().size)
        assertEquals(packages.size, packages.map { it.playlistUrl }.distinct().size)
        val existingUrls = RemotePlaylistSources.playlists.map { it.playlistUrl }.toSet()
        assertTrue(packages.none { it.playlistUrl in existingUrls })
        packages.forEach { source ->
            assertEquals("iptv-org/iptv", source.provider)
            assertTrue(source.playlistUrl.startsWith("https://iptv-org.github.io/iptv/countries/"))
            assertTrue(source.playlistUrl.endsWith(".m3u"))
        }
    }

    @Test
    fun douboCountryPackagesCoverAll128PublishedCountriesWithoutDuplicates() {
        val packages = RemotePlaylistSources.douboCountryPackages()
        assertEquals(128, packages.size)
        assertEquals(128, packages.map { it.id }.distinct().size)
        assertEquals(128, packages.map { it.playlistUrl }.distinct().size)

        val byId = packages.associateBy { it.id }
        listOf("sy", "lb", "iq", "us", "ca", "de", "fr", "gb", "tr").forEach { code ->
            assertTrue("Missing Doubo country: $code", "doubo-country-$code" in byId)
        }
        assertEquals("الدول العربية", byId.getValue("doubo-country-sy").packageGroup)
        assertEquals("الدول العربية", byId.getValue("doubo-country-lb").packageGroup)
        assertEquals("الدول العربية", byId.getValue("doubo-country-iq").packageGroup)
        assertEquals("أمريكا الشمالية", byId.getValue("doubo-country-us").packageGroup)
        assertEquals("أمريكا الشمالية", byId.getValue("doubo-country-ca").packageGroup)
        assertEquals("باقات تركيا", byId.getValue("doubo-country-tr").packageGroup)
        assertTrue(byId.getValue("doubo-country-gb").playlistUrl.endsWith("/countries/uk.m3u"))
        packages.forEach { source ->
            assertEquals("Doubo Public Channel Directory", source.provider)
            assertTrue(source.playlistUrl.startsWith("https://cdn.jsdelivr.net/gh/streamline-iptv/iptv-playlists@dist/countries/"))
            assertTrue(source.playlistUrl.endsWith(".m3u"))
            assertTrue("cdn.jsdelivr.net" in source.allowedHosts)
            assertFalse(source.attribution.isNullOrBlank())
        }
    }

    @Test
    fun countrySourcesArePresentedAsOneCombinedPackagePerCountry() {
        val sources = RemotePlaylistSources.playlists +
            RemotePlaylistSources.countryPackages(listOf("FR", "BE")) +
            RemotePlaylistSources.douboCountryPackages()
        val packages = RemotePlaylistSources.displayPackages(sources)

        listOf("FR", "BE").forEach { code ->
            val countryPackage = packages.single { it.id == "country-$code" }
            assertEquals(1, packages.count { it.id == "country-$code" })
            assertTrue(countryPackage.sources.size >= 2)
            assertTrue(countryPackage.sources.any { it.provider == "iptv-org/iptv" })
            assertTrue(countryPackage.sources.any { it.provider == "Doubo Public Channel Directory" })
            assertEquals("الدول الأوروبية", countryPackage.packageGroup)
            assertEquals(countryPackage.sources.size, countryPackage.sources.map { it.playlistUrl }.distinct().size)
        }
    }

    @Test
    fun turkeyAliasPackagesAlsoCollapseIntoOneCountryCard() {
        val sources = RemotePlaylistSources.playlists +
            RemotePlaylistSources.douboCountryPackages()
        val packages = RemotePlaylistSources.displayPackages(sources)

        val turkey = packages.single { it.id == "country-TR" }
        assertEquals("تركيا", turkey.name)
        assertTrue(turkey.sources.any { it.id == "iptv-org-turkey" })
        assertTrue(turkey.sources.any { it.id == "doubo-turkey" })
        assertEquals(2, turkey.sources.size)
    }

    @Test
    fun arabicCountryNamesAlsoAppearOnlyOnceAcrossTwoProviders() {
        val sources = RemotePlaylistSources.playlists +
            RemotePlaylistSources.countryPackages(listOf("SY", "LB", "IQ")) +
            RemotePlaylistSources.douboCountryPackages()
        val packages = RemotePlaylistSources.displayPackages(sources)

        listOf("SY", "LB", "IQ").forEach { code ->
            assertEquals(1, packages.count { it.id == "country-$code" })
        }
    }

    @Test
    fun groupedIndexesAreExplicitlySameProviderAndPortugueseListHasAttribution() {
        val sources = RemotePlaylistSources.playlists.associateBy { it.id }
        listOf(
            "iptv-org-country-index",
            "iptv-org-language-index",
            "iptv-org-category-index",
            "iptv-org-region-index"
        ).forEach { id ->
            assertTrue(sources.getValue(id).provider == "iptv-org/iptv")
        }
        val romaxa = sources.getValue("romaxa-world-auto-checked")
        assertTrue(romaxa.playlistUrl == "https://raw.githubusercontent.com/Romaxa55/world_ip_tv/master/output/index.m3u")
        assertTrue(romaxa.provider == "Romaxa55/world_ip_tv")
        val portuguese = sources.getValue("m3upt-portuguese")
        assertTrue(portuguese.playlistUrl.endsWith("/M3UPT.m3u"))
        assertFalse(portuguese.attribution.isNullOrBlank())
    }
    @Test
    fun communitySectionDoesNotAbsorbDouboOrIptvOrgPackages() {
        assertEquals(
            setOf("free-tv", "freecasthub", "m3upt-portuguese", "romaxa-world-auto-checked", "nexonic-community-verified"),
            RemotePlaylistSources.communitySourceIds
        )
        assertTrue(RemotePlaylistSources.isCommunitySource("nexonic-community-verified"))
        assertTrue(RemotePlaylistSources.isCommunitySource("free-tv"))
        assertTrue(RemotePlaylistSources.isCommunitySource("freecasthub"))
        assertTrue(RemotePlaylistSources.isCommunitySource("m3upt-portuguese"))
        assertTrue(RemotePlaylistSources.isCommunitySource("romaxa-world-auto-checked"))
        assertFalse(RemotePlaylistSources.isCommunitySource("doubo-world"))
        assertFalse(RemotePlaylistSources.isCommunitySource("doubo-arabic"))
        assertFalse(RemotePlaylistSources.isCommunitySource("iptv-org-world"))
        assertFalse(RemotePlaylistSources.isCommunitySource("iptv-org-arabic-language"))
        assertFalse(RemotePlaylistSources.isCommunitySource("nexonic-official-verified"))

        val packages = RemotePlaylistSources.displayPackages(RemotePlaylistSources.playlists)
        assertTrue(packages.any { item -> item.sources.any { it.id == "doubo-world" } })
        assertTrue(packages.any { item -> item.sources.any { it.id == "iptv-org-world" } })
    }


    @Test
    fun freeCodecsCategoriesStaySeparateAndCountryListsUseCountryGroups() {
        val categoryIds = listOf(
            "public", "movies", "music", "kids", "news", "entertainment",
            "documentary", "comedy", "travel", "animation", "series"
        )
        val categorySources = categoryIds.map { id ->
            RemotePlaylistSource(
                id = "free-codecs-$id",
                name = "Free-Codecs — $id",
                description = "Free-Codecs category test",
                playlistUrl = "https://www.free-codecs.com/tv/$id.m3u",
                provider = "Free-Codecs",
                allowedHosts = setOf("www.free-codecs.com", "free-codecs.com")
            )
        }
        val countrySources = listOf("us", "nl", "jp").map { code ->
            RemotePlaylistSource(
                id = "free-codecs-$code",
                name = "Free-Codecs — $code",
                description = "Free-Codecs country test",
                playlistUrl = "https://www.free-codecs.com/tv/$code.m3u",
                provider = "Free-Codecs",
                allowedHosts = setOf("www.free-codecs.com", "free-codecs.com")
            )
        }

        val packages = RemotePlaylistSources.displayPackages(categorySources + countrySources)
        assertEquals(11, packages.count { it.id.startsWith("free-codecs-") })
        assertEquals(3, packages.count { it.id.startsWith("country-") })
        assertEquals("القنوات العامة", packages.single { it.id == "free-codecs-public" }.packageGroup)
        assertEquals("قنوات الموسيقى", packages.single { it.id == "free-codecs-music" }.packageGroup)
        assertEquals("قنوات الأطفال", packages.single { it.id == "free-codecs-kids" }.packageGroup)
        assertEquals("القنوات الإخبارية", packages.single { it.id == "free-codecs-news" }.packageGroup)
        assertEquals("قنوات الترفيه", packages.single { it.id == "free-codecs-entertainment" }.packageGroup)
        assertEquals("القنوات الوثائقية", packages.single { it.id == "free-codecs-documentary" }.packageGroup)
        assertEquals("قنوات الكوميديا", packages.single { it.id == "free-codecs-comedy" }.packageGroup)
        assertEquals("قنوات السفر والسياحة", packages.single { it.id == "free-codecs-travel" }.packageGroup)
        assertEquals("قنوات الرسوم المتحركة", packages.single { it.id == "free-codecs-animation" }.packageGroup)
        assertEquals("قنوات المسلسلات", packages.single { it.id == "free-codecs-series" }.packageGroup)
        assertEquals("أمريكا الشمالية", packages.single { it.id == "country-US" }.packageGroup)
        assertEquals("الدول الأوروبية", packages.single { it.id == "country-NL" }.packageGroup)
        assertEquals("شرق آسيا", packages.single { it.id == "country-JP" }.packageGroup)
        assertTrue(packages.single { it.id == "country-US" }.sources.any { it.id == "free-codecs-us" })
        assertTrue(packages.single { it.id == "country-NL" }.sources.any { it.id == "free-codecs-nl" })
        assertTrue(packages.single { it.id == "country-JP" }.sources.any { it.id == "free-codecs-jp" })
    }

    @Test
    fun satelliteOfficialAndCommunityPackagesStaySeparateUnderTheirOrbitalGroups() {
        val ids = listOf(
            "satellite-nilesat-official", "satellite-nilesat-community",
            "satellite-arabsat-official", "satellite-arabsat-community",
            "satellite-hotbird-official", "satellite-hotbird-community"
        )
        val sources = RemotePlaylistSources.playlists.filter { it.id in ids }
        assertEquals(6, sources.size)
        assertFalse(sources.any { RemotePlaylistSources.isCommunitySource(it.id) })

        val packages = RemotePlaylistSources.displayPackages(sources)
        assertEquals(6, packages.size)
        assertEquals(2, packages.count { it.packageGroup == "نايل سات — 7°W" })
        assertEquals(2, packages.count { it.packageGroup == "عرب سات/بدر — 26°E" })
        assertEquals(2, packages.count { it.packageGroup == "هوت بيرد — 13°E" })

        assertTrue(packages.any { it.id == "satellite-nilesat-official" })
        assertTrue(packages.any { it.id == "satellite-nilesat-community" })
        assertTrue(packages.any { it.id == "satellite-arabsat-official" })
        assertTrue(packages.any { it.id == "satellite-arabsat-community" })
        assertTrue(packages.any { it.id == "satellite-hotbird-official" })
        assertTrue(packages.any { it.id == "satellite-hotbird-community" })
    }

}
