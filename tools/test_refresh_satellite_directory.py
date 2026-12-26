import unittest

from refresh_satellite_directory import SATELLITES, parse_rows


class SatelliteDirectoryParserTests(unittest.TestCase):
    def test_parses_clear_tv_and_transponder_data(self):
        html = """
        <table>
          <tr><td>7.0°W</td><td>Nilesat 201</td><td>12148.80 H</td>
              <td>DVB-S</td><td>QPSK</td><td>27500</td><td>3/4</td></tr>
          <tr><td><a href="/detail-sbc">SBC</a></td><td>Saudi Arabia</td>
              <td>Various</td><td>SBA</td><td>Clear</td><td>2603</td></tr>
          <tr><td><a href="/detail-encrypted">Paid TV</a></td><td>France</td>
              <td>Movies</td><td>Provider</td><td>Viaccess</td><td>100</td></tr>
        </table>
        """
        rows = parse_rows(html, SATELLITES[0])
        self.assertEqual(1, len(rows))
        row = rows[0]
        self.assertEqual("SBC", row["name"])
        self.assertEqual(12148.8, row["frequency_mhz"])
        self.assertEqual("H", row["polarisation"])
        self.assertEqual("FTA", row["encryption"])
        self.assertEqual("نايل سات", row["satellite"])

    def test_keeps_each_orbital_package_separate(self):
        self.assertEqual(["7W", "26E", "13E"], [x["query_position"] for x in SATELLITES])
        self.assertEqual(["nilesat", "arabsat", "hotbird"], [x["id"] for x in SATELLITES])

    def test_empty_or_unparseable_pages_do_not_produce_a_fake_catalogue(self):
        with self.assertRaises(RuntimeError):
            from refresh_satellite_directory import build_directory
            build_directory(fetch=lambda *_: "<html><body>blocked</body></html>", sleep_seconds=0)


if __name__ == "__main__":
    unittest.main()
