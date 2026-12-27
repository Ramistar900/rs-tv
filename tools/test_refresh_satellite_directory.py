import unittest
from pathlib import Path
from tempfile import TemporaryDirectory

from refresh_satellite_directory import (
    SATELLITES, attach_internet_streams, build_directory, count_transponders,
    deduplicate_channel_rows, parse_iptv_package, parse_rows, validate_satellite_page,
)


class SatelliteDirectoryParserTests(unittest.TestCase):
    def setUp(self):
        self.group = SATELLITES[0]
        self.page = self.group["pages"][0]

    def test_parses_live_shape_clear_tv_and_transponder_data(self):
        html = """
        <table><tr>
          <td>7.0°W</td><td>Nilesat 201 12</td><td>11784.90 V</td>
          <td>4</td><td>Middle-East</td><td>DVB-S</td><td>QPSK</td>
          <td>27500</td><td>5/6</td><td></td><td>2026-12-24</td>
        </tr></table>
        <table><tr>
          <td><b>Transport Stream</b></td><td>42.2 Mb/s</td>
          <td></td><td>NID 2048 - TSID 18</td><td>2026-06-07</td>
        </tr></table>
        <table>
          <tr><td></td><td><a href="/channelhistory.php?ch=1001">Al Nahar</a></td>
            <td>Egypt</td><td>General</td><td>NILESAT</td><td>Clear</td>
            <td>1801</td><td>1801</td><td>1901 ara</td><td>801</td>
            <td>1801</td><td></td><td>2026-06-07</td></tr>
          <tr><td></td><td>Paid TV</td><td>France</td><td>Movies</td><td>Provider</td>
            <td>Viaccess</td><td>1900</td><td>1900</td><td>1901 fra</td><td>802</td>
            <td>1900</td><td></td><td>2026-06-07</td></tr>
          <tr><td></td><td>Radio One</td><td>Egypt</td><td>Music</td><td>NILESAT</td>
            <td>Clear</td><td>1802</td><td></td><td>1902 ara</td><td>803</td>
            <td>1802</td><td></td><td>2026-06-07</td></tr>
        </table>
        """
        rows = parse_rows(html, self.group, self.page)
        self.assertEqual(1, len(rows))
        row = rows[0]
        self.assertEqual("Al Nahar", row["name"])
        self.assertEqual(11784.9, row["frequency_mhz"])
        self.assertEqual("V", row["polarisation"])
        self.assertEqual(27500, row["symbol_rate"])
        self.assertEqual("5/6", row["fec"])
        self.assertEqual("DVB-S", row["standard"])
        self.assertEqual("QPSK", row["modulation"])
        self.assertEqual(1801, row["service_id"])
        self.assertEqual(1801, row["video_pid"])
        self.assertEqual(["ara"], row["language_codes"])
        self.assertEqual("FTA", row["encryption"])
        self.assertEqual("TV", row["media_type"])
        self.assertEqual("1001", row["channel_id"])

    def test_includes_requested_and_curated_orbital_groups(self):
        groups = {group["id"]: group for group in SATELLITES}
        for required in (
            "nilesat", "arabsat", "hotbird", "yahsat", "express-am6",
            "express-amu1", "amos", "amos4", "astra19", "astra28",
            "yamal", "turkmenalem", "turksat", "astra4", "eutelsat16",
            "eutelsat8w",
        ):
            self.assertIn(required, groups)

        self.assertEqual("52.5°E", groups["yahsat"]["position"])
        self.assertEqual("53°E", groups["express-am6"]["position"])
        self.assertEqual("36°E", groups["express-amu1"]["position"])
        self.assertEqual("19.2°E", groups["astra19"]["position"])
        self.assertEqual("28.2°E", groups["astra28"]["position"])

        slugs = [page["slug"] for group in SATELLITES for page in group["pages"]]
        self.assertEqual(len(slugs), len(set(slugs)))
        self.assertGreaterEqual(len(slugs), 20)
        self.assertTrue(any(page.get("allow_empty_tv") for group in SATELLITES for page in group["pages"]))

    def test_deduplicates_same_channel_across_transponders_but_counts_rf_carriers(self):
        rows = [
            {"id": "kos-10", "channel_id": "10", "name": "Example TV",
             "frequency_mhz": 11000.0, "polarisation": "H", "symbol_rate": 27500,
             "service_id": 100},
            {"id": "kos-10", "channel_id": "10", "name": "Example TV",
             "frequency_mhz": 11100.0, "polarisation": "V", "symbol_rate": 30000,
             "service_id": 100},
            {"id": "kos-11", "channel_id": "11", "name": "Other TV",
             "frequency_mhz": 11000.0, "polarisation": "H", "symbol_rate": 27500,
             "service_id": 101},
        ]
        unique = deduplicate_channel_rows(rows)
        self.assertEqual(["10", "11"], [row["channel_id"] for row in unique])
        self.assertEqual(2, len(unique))
        self.assertEqual(2, count_transponders(rows))

    def test_empty_or_unparseable_pages_do_not_produce_a_fake_catalogue(self):
        with self.assertRaises(RuntimeError):
            build_directory(fetch=lambda *_: "<html><body>blocked</body></html>", sleep_seconds=0)

    def test_every_physical_satellite_page_must_return_rows(self):
        calls = []

        def fetch(slug):
            calls.append(slug)
            if slug == "sat-nilesat301":
                return "<html><body>page without service rows</body></html>"
            return """
            <h1>Nilesat 201 (7.0°W)</h1><h4>Free To Air only</h4>
            <table><tr><td>7.0°W</td><td>Nilesat 201 12</td><td>11784.90 V</td>
            <td>4</td><td>Middle-East</td><td>DVB-S</td><td>QPSK</td>
            <td>27500</td><td>5/6</td></tr></table>
            <table><tr><td></td><td>Test channel</td><td>Egypt</td><td>General</td>
            <td>NILESAT</td><td>Clear</td><td>1801</td><td>1801</td>
            <td>1901 ara</td><td>801</td><td>1801</td><td></td><td>2026-06-07</td></tr></table>
            """

        with self.assertRaisesRegex(RuntimeError, "Nilesat 301"):
            build_directory(fetch=fetch, sleep_seconds=0)
        self.assertEqual(["sat-nilesat201", "sat-nilesat301"], calls)

    def test_verified_badr7_radio_only_page_is_kept_as_zero_tv(self):
        def make_page(group, page, with_tv=True):
            direction = "W" if "°W" in group["position"] else "E"
            degrees = float(group["position"].replace("°W", "").replace("°E", ""))
            position = f"{degrees:.1f}°{direction}"
            heading = f"<h1>{page['name']} ({group['position']})</h1>"
            transponder = f"""
            <table><tr><td>{position}</td><td>{page['name']} 1</td><td>11784.90 V</td>
            <td>4</td><td>Middle-East</td><td>DVB-S</td><td>QPSK</td>
            <td>27500</td><td>5/6</td><td></td><td>2026-12-27</td></tr></table>
            """
            if with_tv:
                service = """
                <table><tr><td></td><td>Test TV</td><td>Egypt</td><td>General</td>
                <td>NILESAT</td><td>Clear</td><td>1801</td><td>1801</td>
                <td>1901 ara</td><td>801</td><td>1801</td><td></td><td>2026-12-27</td></tr></table>
                """
            else:
                service = """
                <h4>9 record(s) - Free To Air only</h4>
                <table><tr><td></td><td>MFM Radio Casablanca</td><td></td><td></td>
                <td>MFM</td><td>Clear</td><td>1000</td><td></td><td>101 ara</td>
                <td>100</td><td>101</td><td></td><td>2026-12-27</td></tr></table>
                """
            return heading + "<h4>Free To Air only</h4>" + transponder + service

        def fetch(slug):
            for group in SATELLITES:
                for page in group["pages"]:
                    if page["slug"] == slug:
                        return make_page(group, page, with_tv=slug != "sat-badr7")
            raise AssertionError(f"Unexpected satellite page: {slug}")

        directory = build_directory(fetch=fetch, sleep_seconds=0)
        arabsat = next(x for x in directory["satellites"] if x["id"] == "arabsat")
        badr7 = next(x for x in arabsat["satellites"] if x["slug"] == "sat-badr7")
        self.assertEqual(0, badr7["channel_count"])
        self.assertEqual(0, badr7["transmission_count"])
        self.assertEqual("no_free_tv_services", badr7["status"])
        self.assertTrue(any(x["name"] == "Badr 8" for x in arabsat["satellites"]))

    def test_rejects_wrong_or_unfiltered_satellite_source_page(self):
        with self.assertRaisesRegex(RuntimeError, "Expected Nilesat 201"):
            validate_satellite_page(
                "<h1>Badr 8 (26.0°E)</h1><h4>Free To Air only</h4>",
                SATELLITES[0]["pages"][0],
            )
        with self.assertRaisesRegex(RuntimeError, "did not confirm the Clear/FTA filter"):
            validate_satellite_page(
                "<h1>Nilesat 201 (7.0°W)</h1>",
                SATELLITES[0]["pages"][0],
            )

    def test_exact_iptv_links_are_optional_and_never_fuzzy_matched(self):
        directory = {
            "satellites": [{
                "id": "nilesat",
                "channels": [
                    {"name": "Al Nahar", "id": "al-nahar"},
                    {"name": "Al Nahar Plus", "id": "al-nahar-plus"},
                ],
            }]
        }
        with TemporaryDirectory() as temp:
            root = Path(temp)
            (root / "catalog").mkdir()
            (root / "catalog" / "satellite-nilesat-official.m3u").write_text(
                "#EXTM3U\n#EXTINF:-1,Al Nahar\nhttps://official.example/live.m3u8\n",
                encoding="utf-8",
            )
            (root / "catalog" / "satellite-nilesat-community.m3u").write_text(
                "#EXTM3U\n#EXTINF:-1,Al Nahar\nhttps://community.example/live.m3u8\n"
                "#EXTINF:-1,Al Nahar HD Plus\nhttps://community.example/plus.m3u8\n",
                encoding="utf-8",
            )
            attach_internet_streams(directory, root=root)

        first, second = directory["satellites"][0]["channels"]
        self.assertEqual(2, first["internet_stream_count"])
        self.assertEqual(
            ["official", "community"],
            [item["tier"] for item in first["internet_streams"]],
        )
        self.assertEqual(0, second["internet_stream_count"])
        self.assertEqual([], second["internet_streams"])


if __name__ == "__main__":
    unittest.main()
