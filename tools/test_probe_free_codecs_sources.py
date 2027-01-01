import unittest
from probe_free_codecs_sources import parse_entries, first_media_uri

class FreeCodecsProbeTests(unittest.TestCase):
    def test_parse_entries(self):
        self.assertEqual(parse_entries("#EXTM3U\n#EXTINF:-1,One\nhttps://a.example/live.m3u8\n"),
                         [("One", "https://a.example/live.m3u8")])
    def test_resolve_variant_and_segment(self):
        self.assertEqual(first_media_uri("#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=1\nsub/list.m3u8\n",
                                         "https://a.example/master.m3u8"),
                         "https://a.example/sub/list.m3u8")
        self.assertEqual(first_media_uri("#EXTM3U\n#EXTINF:6,\nseg.ts\n",
                                         "https://a.example/sub/list.m3u8"),
                         "https://a.example/sub/seg.ts")
    def test_no_media(self):
        self.assertIsNone(first_media_uri("#EXTM3U\n#EXT-X-ENDLIST\n", "https://a.example/a.m3u8"))

if __name__ == "__main__": unittest.main()
