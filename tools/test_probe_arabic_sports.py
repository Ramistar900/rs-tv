import unittest

from probe_arabic_sports import is_arabic_sports_channel, parse_playlist


class ArabicSportsProbeTest(unittest.TestCase):
    def test_selects_arabic_sports_channels_from_arab_countries(self):
        playlist = """#EXTM3U
#EXTINF:-1 tvg-id="BahrainSports1.bh@SD" tvg-country="BH" tvg-language="Arabic",Bahrain Sports 1
https://example.test/bahrain.m3u8
#EXTINF:-1 tvg-id="AlIraqiaSport.iq@SD" tvg-country="IQ" tvg-language="Arabic",Al Iraqia Sport
https://example.test/iraq.m3u8
#EXTINF:-1 tvg-id="AlJazeera.qa@SD" tvg-country="QA" tvg-language="Arabic",Al Jazeera Arabic
https://example.test/news.m3u8
#EXTINF:-1 tvg-id="ESPN.us@SD" tvg-country="US" tvg-language="English",ESPN
https://example.test/espn.m3u8
"""
        records = parse_playlist(playlist)
        selected = [item["name"] for item in records if is_arabic_sports_channel(item)]
        self.assertEqual(["Bahrain Sports 1", "Al Iraqia Sport"], selected)

    def test_preserves_arabic_named_sports_channel_without_language_metadata(self):
        playlist = """#EXTM3U
#EXTINF:-1 tvg-id="JordanSport.jo@SD" tvg-country="JO",Jordan Sport
https://example.test/jordan.m3u8
"""
        record = parse_playlist(playlist)[0]
        self.assertTrue(is_arabic_sports_channel(record))

    def test_does_not_treat_news_as_sports(self):
        playlist = """#EXTM3U
#EXTINF:-1 tvg-country="SY" tvg-language="Arabic",Syrian News
https://example.test/news.m3u8
"""
        record = parse_playlist(playlist)[0]
        self.assertFalse(is_arabic_sports_channel(record))


if __name__ == "__main__":
    unittest.main()
