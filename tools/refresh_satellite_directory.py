#!/usr/bin/env python3
"""Refresh the satellite FTA transponder directory for 7W, 26E and 13E.

This catalogue is RF reception metadata, not an IPTV playlist. It deliberately
contains no stream URLs. Only rows returned by KingOfSat's Clear-only filter
are accepted; the app must never infer playback availability from an FTA row.
"""
from __future__ import annotations

import argparse
import json
import re
import time
from datetime import datetime, timezone
from html.parser import HTMLParser
from pathlib import Path
from urllib.parse import urlencode
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / "catalog" / "satellite-fta-directory.json"
BASE = "https://en.kingofsat.info/find2.php"
USER_AGENT = "RS-TV-SatelliteDirectory/1.0 (+https://github.com/Ramistar900/rs-tv)"
PAGE_SIZE = 50
SATELLITES = [
    {"id": "nilesat", "name": "نايل سات", "position": "7°W", "query_position": "7W",
     "satellites": ["Nilesat 201", "Nilesat 301", "Eutelsat 7 West A"]},
    {"id": "arabsat", "name": "عرب سات / بدر", "position": "26°E", "query_position": "26E",
     "satellites": ["Badr 7", "Badr 8"]},
    {"id": "hotbird", "name": "هوت بيرد", "position": "13°E", "query_position": "13E",
     "satellites": ["Hot Bird 13F", "Hot Bird 13G"]},
]
FREQUENCY_RE = re.compile(r"(?<!\d)(\d{4,5}(?:\.\d{1,2})?)\s*(MHz)?\s*([HVL R])", re.I)
SR_RE = re.compile(r"(?:SR\s*:?\s*)?(\d{4,6})\s*(?:FEC\s*:?\s*([0-9/]+))?", re.I)
POLARISATIONS = {"H": "H", "V": "V", "L": "L", "R": "R"}


class TableParser(HTMLParser):
    """Extract text cells and links from HTML table rows without third-party deps."""
    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.rows = []
        self._row = None
        self._cell = None
        self._anchor = None

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if tag == "tr":
            self._row = {"cells": [], "links": []}
        elif tag in ("td", "th") and self._row is not None:
            self._cell = []
        elif tag == "a" and self._row is not None:
            self._anchor = {"href": attrs.get("href", ""), "text": []}

    def handle_data(self, data):
        value = " ".join(data.split())
        if not value:
            return
        if self._cell is not None:
            self._cell.append(value)
        if self._anchor is not None:
            self._anchor["text"].append(value)

    def handle_endtag(self, tag):
        if tag == "a" and self._anchor is not None:
            link = self._anchor
            self._row["links"].append({
                "href": link["href"],
                "text": " ".join(link["text"]).strip(),
            })
            self._anchor = None
        elif tag in ("td", "th") and self._cell is not None:
            self._row["cells"].append(" ".join(self._cell).strip())
            self._cell = None
        elif tag == "tr" and self._row is not None:
            if self._row["cells"]:
                self.rows.append(self._row)
            self._row = None
            self._cell = None
            self._anchor = None


def parse_rows(html: str, satellite: dict) -> list[dict]:
    parser = TableParser()
    parser.feed(html)
    results = []
    current_tp = {}
    for row in parser.rows:
        cells = [re.sub(r"\s+", " ", c).strip() for c in row["cells"]]
        joined = " | ".join(cells)
        freq = FREQUENCY_RE.search(joined)
        if freq:
            current_tp = {
                "frequency_mhz": float(freq.group(1)),
                "polarisation": POLARISATIONS[freq.group(3).upper()],
                "symbol_rate": None,
                "fec": None,
                "standard": None,
                "modulation": None,
            }
            sr = SR_RE.search(joined[freq.end():])
            if sr:
                current_tp["symbol_rate"] = int(sr.group(1))
                current_tp["fec"] = sr.group(2)
            for value in cells:
                if "DVB-S" in value.upper():
                    current_tp["standard"] = value
                if "QPSK" in value.upper() or "8PSK" in value.upper():
                    current_tp["modulation"] = value
        if not current_tp or not cells:
            continue
        # Channel rows expose a channel-detail link and a literal Clear encryption cell.
        clear = any(value.casefold() == "clear" for value in cells)
        if not clear:
            continue
        links = [x for x in row["links"] if x["text"] and x["href"]]
        channel_link = next((x for x in links if "detail" in x["href"].lower()), None)
        if not channel_link:
            continue
        name = channel_link["text"]
        if name.lower() in {"image", "logo"}:
            continue
        country = cells[1] if len(cells) > 1 else None
        category = cells[2] if len(cells) > 2 else None
        sid = next((int(v) for v in cells if v.isdigit() and 0 < int(v) < 65536), None)
        results.append({
            "id": re.sub(r"[^a-z0-9]+", "-", name.casefold()).strip("-"),
            "name": name,
            "country": country if country and country != "undefined" else None,
            "category": category if category and category != "undefined" else None,
            "satellite": satellite["name"],
            "orbital_position": satellite["position"],
            "frequency_mhz": current_tp["frequency_mhz"],
            "polarisation": current_tp["polarisation"],
            "symbol_rate": current_tp["symbol_rate"],
            "fec": current_tp["fec"],
            "standard": current_tp["standard"],
            "modulation": current_tp["modulation"],
            "encryption": "FTA",
            "source": "KingOfSat",
            "source_url": "https://en.kingofsat.info" + (channel_link["href"] if channel_link["href"].startswith("/") else "/" + channel_link["href"]),
        })
    return results


def fetch_page(position: str, offset: int, timeout: int = 45) -> str:
    params = {
        "aff": "zap", "filtre": "Clear", "find2_opts": "1", "media": "tv",
        "lim": str(offset), "ordre": "freq", "pos": position, "standard": "All",
    }
    url = BASE + "?" + urlencode(params)
    request = Request(url, headers={"User-Agent": USER_AGENT, "Accept": "text/html"})
    with urlopen(request, timeout=timeout) as response:
        if response.status != 200:
            raise RuntimeError(f"KingOfSat returned HTTP {response.status} for {position}")
        return response.read().decode("utf-8", errors="replace")


def build_directory(fetch=fetch_page, sleep_seconds=0.5):
    generated = datetime.now(timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z")
    groups = []
    for satellite in SATELLITES:
        rows = []
        for offset in range(0, PAGE_SIZE * 30, PAGE_SIZE):
            html = fetch(satellite["query_position"], offset)
            page_rows = parse_rows(html, satellite)
            rows.extend(page_rows)
            if len(page_rows) < PAGE_SIZE:
                break
            time.sleep(sleep_seconds)
        # Preserve distinct transponders; remove only exact duplicate service/transponder rows.
        unique = {}
        for row in rows:
            key = (row["id"], row["frequency_mhz"], row["polarisation"], row["symbol_rate"])
            unique[key] = row
        services = list(unique.values())
        if not services:
            raise RuntimeError(f"No FTA TV rows parsed for {satellite['id']}; refusing to overwrite catalogue")
        groups.append({
            **satellite,
            "source_url": f"https://en.kingofsat.info/find2.php?filtre=Clear&pos={satellite['query_position']}",
            "channel_count": len({row["id"] for row in services}),
            "transmission_count": len(services),
            "channels": sorted(services, key=lambda x: (x["name"].casefold(), x["frequency_mhz"])),
        })
    return {
        "schema_version": 1,
        "generated_at_utc": generated,
        "catalogue_type": "satellite_rf_fta_directory",
        "important": "FTA satellite reception metadata only. No Internet stream or playback rights are implied.",
        "encryption_policy": "Only Clear/FTA rows from the source filter are accepted; encrypted rows are excluded.",
        "source": "KingOfSat",
        "satellites": groups,
    }


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    directory = build_directory()
    rendered = json.dumps(directory, ensure_ascii=False, indent=2) + "\n"
    if args.check:
        if not OUTPUT.exists() or OUTPUT.read_text(encoding="utf-8") != rendered:
            raise SystemExit("Satellite FTA directory snapshot is missing or stale")
    else:
        OUTPUT.parent.mkdir(parents=True, exist_ok=True)
        temp = OUTPUT.with_suffix(".json.tmp")
        temp.write_text(rendered, encoding="utf-8")
        temp.replace(OUTPUT)
    print(json.dumps({
        "generated_at_utc": directory["generated_at_utc"],
        "satellites": {x["id"]: {"channels": x["channel_count"], "transmissions": x["transmission_count"]} for x in directory["satellites"]},
    }, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
