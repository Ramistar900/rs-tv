import unittest

from refresh_official_iptv import build_playlist, is_official_https_hls, select_official_entries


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

    def test_deduplicates_by_stream_url(self):
        meta = '#EXTINF:-1 tvg-name="Public TV" tvg-country="GB" group-title="United Kingdom",Public TV'
        content = "#EXTM3U\n" + meta + "\nhttps://cdn.example.org/live/index.m3u8\n" + meta + "\nhttps://cdn.example.org/live/index.m3u8\n"
        self.assertEqual(len(select_official_entries(content)), 1)

    def test_refuses_small_output(self):
        with self.assertRaises(RuntimeError):
            build_playlist([])


if __name__ == "__main__":
    unittest.main()
