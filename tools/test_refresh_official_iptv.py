import unittest

from refresh_official_iptv import (build_community_playlist, build_playlist, is_community_https_hls, is_official_https_hls, select_community_entries, select_official_entries)


class OfficialIptvRefreshTests(unittest.TestCase):
    def test_accepts_official_https_hls_entry(self):
        meta = '#EXTINF:-1 tvg-name="Public TV" tvg-country="GB" group-title="United Kingdom",Public TV'
        self.assertTrue(is_official_https_hls(meta, "https://cdn.example.org/live/index.m3u8"))

    def test_rejects_community_entry(self):
        meta = '#EXTINF:-1 tvg-name="Community TV" tvg-country="GB" group-title="United Kingdom" x-tier="community",Community TV'
        self.assertFalse(is_official_https_hls(meta, "https://cdn.example.org/live/index.m3u8"))

    def test_rejects_http_and_signed_urls(self):
        meta = '#EXTINF:-1 tvg-name="Public TV" tvg-country="GB" group-title="United Kingdom",Public TV'
        self.assertFalse(is_official_https_hls(meta, "http://cdn.example.org/live/index.m3u8"))
        self.assertFalse(is_official_https_hls(meta, "https://cdn.example.org/live/index.m3u8?token=secret"))

    def test_rejects_radio_only_stations(self):
        meta = '#EXTINF:-1 tvg-name="Radio Ideal" tvg-country="HN" group-title="Honduras",Radio Ideal'
        self.assertFalse(is_official_https_hls(meta, "https://cdn.example.org/live/index.m3u8"))

    def test_keeps_tv_branded_radio_channel(self):
        meta = '#EXTINF:-1 tvg-name="Radio Suyai TV" tvg-country="CL" group-title="Chile",Radio Suyai TV'
        self.assertTrue(is_official_https_hls(meta, "https://cdn.example.org/live/index.m3u8"))


    def test_accepts_verified_community_https_hls_entry(self):
        meta = '#EXTINF:-1 tvg-name="Public List TV" tvg-country="GB" group-title="United Kingdom" x-tier="community" x-status="verified",Public List TV'
        self.assertTrue(is_community_https_hls(meta, "https://cdn.example.org/live/index.m3u8"))

    def test_rejects_unverified_or_official_entries_from_community_feed(self):
        meta = '#EXTINF:-1 tvg-name="Unverified TV" tvg-country="GB" group-title="United Kingdom" x-tier="community" x-status="untested",Unverified TV'
        official = '#EXTINF:-1 tvg-name="Official TV" tvg-country="GB" group-title="United Kingdom" x-tier="official" x-status="verified",Official TV'
        self.assertFalse(is_community_https_hls(meta, "https://cdn.example.org/live/index.m3u8"))
        self.assertFalse(is_community_https_hls(official, "https://cdn.example.org/live/index.m3u8"))

    def test_community_feed_excludes_radio_and_tokenized_streams(self):
        radio = '#EXTINF:-1 tvg-name="Radio Example" tvg-country="GB" group-title="United Kingdom" x-tier="community" x-status="verified",Radio Example'
        tv = '#EXTINF:-1 tvg-name="Example TV" tvg-country="GB" group-title="United Kingdom" x-tier="community" x-status="verified",Example TV'
        self.assertFalse(is_community_https_hls(radio, "https://cdn.example.org/live/index.m3u8"))
        self.assertFalse(is_community_https_hls(tv, "https://cdn.example.org/live/index.m3u8?token=secret"))

    def test_preserves_episode_labelled_entries_in_community_feed(self):
        series = '#EXTINF:-1 tvg-name="Example Series - S01E01" tvg-country="GB" group-title="Drama" x-tier="community" x-status="verified",Example Series - S01E01'
        episode = '#EXTINF:-1 tvg-name="Episode 2" tvg-country="GB" group-title="Drama" x-tier="community" x-status="verified",Episode 2'
        arabic = '#EXTINF:-1 tvg-name="الموسم 2 الحلقة 3" tvg-country="SY" group-title="Drama" x-tier="community" x-status="verified",الموسم 2 الحلقة 3'
        content = (
            "#EXTM3U\n"
            + series + "\nhttps://cdn.example.org/series.m3u8\n"
            + episode + "\nhttps://cdn.example.org/episode.m3u8\n"
            + arabic + "\nhttps://cdn.example.org/arabic.m3u8\n"
        )
        selected = select_community_entries(content)
        self.assertEqual(3, len(selected))
        self.assertEqual(
            {"https://cdn.example.org/series.m3u8", "https://cdn.example.org/episode.m3u8", "https://cdn.example.org/arabic.m3u8"},
            {url for _, url in selected},
        )

    def test_deduplicates_community_entries(self):
        meta = '#EXTINF:-1 tvg-name="Community TV" tvg-country="GB" group-title="United Kingdom" x-tier="community" x-status="verified",Community TV'
        content = "#EXTM3U\n" + meta + "\nhttps://cdn.example.org/live/index.m3u8\n" + meta + "\nhttps://cdn.example.org/live/index.m3u8\n"
        self.assertEqual(len(select_community_entries(content)), 1)

    def test_refuses_small_community_feed(self):
        with self.assertRaises(RuntimeError):
            build_community_playlist([])

    def test_deduplicates_by_stream_url(self):
        meta = '#EXTINF:-1 tvg-name="Public TV" tvg-country="GB" group-title="United Kingdom",Public TV'
        content = "#EXTM3U\n" + meta + "\nhttps://cdn.example.org/live/index.m3u8\n" + meta + "\nhttps://cdn.example.org/live/index.m3u8\n"
        self.assertEqual(len(select_official_entries(content)), 1)

    def test_refuses_small_output(self):
        with self.assertRaises(RuntimeError):
            build_playlist([])


if __name__ == "__main__":
    unittest.main()
