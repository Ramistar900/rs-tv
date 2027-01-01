import json
import sys
import unittest
from pathlib import Path

TOOLS_DIR = Path(__file__).resolve().parent
ROOT = TOOLS_DIR.parent
sys.path.insert(0, str(TOOLS_DIR))

import refresh_satellite_iptv as satellite_builder


class SatelliteIptvBuilderTests(unittest.TestCase):
    def test_exact_name_matching_does_not_accept_fuzzy_near_matches(self):
        satellite = {
            "id": "test",
            "name": "Test",
            "orbitalPosition": "1°W",
            "officialNames": ["Al Sharqiya"],
            "minimumOfficial": 1,
        }
        source = (
            "#EXTM3U\n"
            '#EXTINF:-1 group-title="News",Al Sharqiya HD Extra\nhttps://cdn.example/wrong.m3u8\n'
            '#EXTINF:-1 group-title="News",Al Sharqiya\nhttps://cdn.example/right.m3u8\n'
        )
        output, selected, missing = satellite_builder.build_playlist(satellite, "official", source)
        self.assertEqual(["Al Sharqiya"], selected)
        self.assertEqual([], missing)
        self.assertIn("https://cdn.example/right.m3u8", output)
        self.assertNotIn("https://cdn.example/wrong.m3u8", output)

    def test_duplicate_stream_urls_are_removed(self):
        satellite = {
            "id": "test",
            "name": "Test",
            "orbitalPosition": "1°W",
            "communityNames": ["Channel One", "Channel Two"],
            "minimumCommunity": 1,
        }
        source = (
            "#EXTM3U\n"
            '#EXTINF:-1,Channel One\nhttps://cdn.example/shared.m3u8\n'
            '#EXTINF:-1,Channel Two\nhttps://cdn.example/shared.m3u8\n'
        )
        output, selected, missing = satellite_builder.build_playlist(satellite, "community", source)
        self.assertEqual(["Channel One"], selected)
        self.assertEqual([], missing)
        self.assertEqual(1, output.count("https://cdn.example/shared.m3u8"))

    def test_all_six_current_satellite_packages_match_their_own_source_tier(self):
        manifest = json.loads(
            (ROOT / "catalog" / "satellite-fta-channel-map.json").read_text(encoding="utf-8")
        )
        self.assertEqual(3, len(manifest["satellites"]))
        for satellite in manifest["satellites"]:
            for tier in ("official", "community"):
                source_path = ROOT / manifest["tiers"][tier]["input"]
                source = source_path.read_text(encoding="utf-8")
                output, selected, missing = satellite_builder.build_playlist(satellite, tier, source)
                self.assertTrue(selected, f"{satellite['id']} {tier} unexpectedly empty")
                known_unavailable = set(satellite.get(f"knownUnavailable{tier.title()}Names", []))
                unexpected_missing = sorted(set(missing) - known_unavailable)
                self.assertFalse(
                    unexpected_missing,
                    f"{satellite['id']} {tier} has undocumented missing names: {unexpected_missing}",
                )
                self.assertTrue(output.startswith("#EXTM3U"))
                self.assertIn("Internet IPTV links selected from the current upstream tier", output)

    def test_channel_name_normalization_handles_diacritics(self):
        self.assertEqual(
            satellite_builder.normalize_channel_name("TRT Kurdî"),
            satellite_builder.normalize_channel_name("TRT Kurdi"),
        )

    def test_only_https_urls_are_parsed(self):
        source = (
            "#EXTM3U\n"
            '#EXTINF:-1,Safe Channel\nhttps://cdn.example/safe.m3u8\n'
            '#EXTINF:-1,Insecure Channel\nhttp://cdn.example/insecure.m3u8\n'
        )
        names = [entry["name"] for entry in satellite_builder.parse_m3u_entries(source)]
        self.assertEqual(["Safe Channel"], names)


if __name__ == "__main__":
    unittest.main()
