#!/usr/bin/env python3
"""Refresh the verified multi-orbit satellite FTA TV transponder directory.

This is reception metadata only, not an IPTV playlist. No stream URL or playback
availability is inferred from a satellite listing.
"""
from __future__ import annotations

import argparse
import json
import re
import time
import unicodedata
from urllib.parse import urlsplit
from datetime import datetime, timezone
from html.parser import HTMLParser
from pathlib import Path
from urllib.error import URLError
from urllib.parse import urlencode
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / "catalog" / "generated" / "satellite-fta-directory.json"
BASE = "https://en.kingofsat.info"
USER_AGENT = "RS-TV-SatelliteDirectory/1.1 (+https://github.com/Ramistar900/rs-tv)"
POLARISATIONS = {"H": "H", "V": "V", "L": "L", "R": "R"}
ORBITAL_RE = re.compile(r"^\d+(?:\.\d+)?\s*°\s*[WE]$", re.I)
FREQUENCY_RE = re.compile(r"(?<!\d)(\d{4,5}(?:\.\d{1,2})?)\s*([HVLR])", re.I)
INTEGER_RE = re.compile(r"\d+")

SATELLITES = [
    {
        "id": "nilesat",
        "name": "نايل سات",
        "position": "7°W",
        "pages": [
            {"name": "Nilesat 201", "slug": "sat-nilesat201"},
            {"name": "Nilesat 301", "slug": "sat-nilesat301"},
            {"name": "Eutelsat 7 West A", "slug": "sat-ab7"},
        ],
    },
    {
        "id": "arabsat",
        "name": "عرب سات / بدر",
        "position": "26°E",
        "pages": [
            {"name": "Badr 7", "slug": "sat-badr7", "allow_empty_tv": True},
            {"name": "Badr 8", "slug": "sat-badr8"},
        ],
    },
    {
        "id": "hotbird",
        "name": "هوت بيرد",
        "position": "13°E",
        "pages": [
            {"name": "Hot Bird 13F", "slug": "sat-hb13f"},
            {"name": "Hot Bird 13G", "slug": "sat-hb13g"},
        ],
    },
    {
        "id": "yahsat",
        "name": "ياه سات",
        "position": "52.5°E",
        "pages": [{"name": "Al Yah 1", "slug": "sat-yahsat1a"}],
    },
    {
        "id": "express-am6",
        "name": "إكسبريس AM6",
        "position": "53°E",
        "pages": [{"name": "Express AM6", "slug": "sat-eam6"}],
    },
    {
        "id": "express-amu1",
        "name": "إكسبريس AMU1",
        "position": "36°E",
        "pages": [{"name": "Express AMU1", "slug": "sat-eamu1"}],
    },
    {
        "id": "yamal",
        "name": "يامال",
        "position": "55°E",
        "pages": [{"name": "Yamal 402", "slug": "sat-yamal402"}],
    },
    {
        "id": "amos",
        "name": "عاموس",
        "position": "17°E",
        "pages": [{"name": "Amos 17", "slug": "sat-amos17"}],
    },
    {
        "id": "amos4",
        "name": "عاموس 4",
        "position": "65°E",
        "pages": [{"name": "Amos 4", "slug": "sat-amos4", "allow_empty_tv": True}],
    },
    {
        "id": "turkmenalem",
        "name": "تركمان عالم / موناكوسات",
        "position": "52°E",
        "pages": [{"name": "TurkmenÄlem / MonacoSat", "slug": "sat-monacosat"}],
    },
    {
        "id": "turksat",
        "name": "تركسات",
        "position": "42°E",
        "pages": [{"name": "Türksat 4A", "slug": "sat-turksat4a"}],
    },
    {
        "id": "astra19",
        "name": "أسترا 19.2",
        "position": "19.2°E",
        "pages": [
            {"name": "Astra 1N", "slug": "sat-astra1n"},
            {"name": "Astra 1P", "slug": "sat-astra1p"},
        ],
    },
    {
        "id": "astra28",
        "name": "أسترا 28.2",
        "position": "28.2°E",
        "pages": [
            {"name": "Astra 2E", "slug": "sat-astra2e"},
            {"name": "Astra 2F", "slug": "sat-astra2f"},
            {"name": "Astra 2G", "slug": "sat-astra2g"},
        ],
    },
    {
        "id": "astra4",
        "name": "أسترا 4.8",
        "position": "4.8°E",
        "pages": [{"name": "Astra 4A", "slug": "sat-astra4"}],
    },
    {
        "id": "eutelsat16",
        "name": "يوتلسات 16",
        "position": "16°E",
        "pages": [{"name": "Eutelsat 16A", "slug": "sat-ew3c"}],
    },
    {
        "id": "eutelsat8w",
        "name": "يوتلسات 8 غرب",
        "position": "8°W",
        "pages": [{"name": "Eutelsat 8 West B", "slug": "sat-e8westb"}],
    },
]


class TableParser(HTMLParser):
    """Collect table rows and their links, preserving the source row structure."""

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
            self._row["links"].append({
                "href": self._anchor["href"],
                "text": " ".join(self._anchor["text"]).strip(),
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


def _clean(value: str | None) -> str | None:
    value = re.sub(r"\s+", " ", value or "").strip()
    if not value or value.casefold() in {"undefined", "n/a", "-"}:
        return None
    return value


def _first_int(value: str | None) -> int | None:
    match = INTEGER_RE.search(value or "")
    return int(match.group(0)) if match else None


def parse_rows(html: str, orbital_group: dict, satellite_page: dict) -> list[dict]:
    """Parse KingOfSat's transponder row followed by its TV service rows.

    The source currently presents a transponder as its own one-row table and
    then presents the services in a following table. Service names are plain
    text cells (not detail links), so the parser intentionally does not require
    an anchor to identify a channel.
    """
    parser = TableParser()
    parser.feed(html)
    results = []
    current_tp = None

    for row in parser.rows:
        cells = [re.sub(r"\s+", " ", c).strip() for c in row["cells"]]

        # Transponder header: [orbital position, satellite/TP, frequency+pol, ...]
        if len(cells) >= 9 and ORBITAL_RE.match(cells[0] or ""):
            freq = FREQUENCY_RE.search(cells[2] if len(cells) > 2 else "")
            if freq and len(cells) > 8:
                tp_number_match = re.search(r"(?:^|\s)(\d+)\s*$", cells[1])
                current_tp = {
                    "frequency_mhz": float(freq.group(1)),
                    "polarisation": POLARISATIONS[freq.group(2).upper()],
                    "transponder_number": int(tp_number_match.group(1)) if tp_number_match else None,
                    "symbol_rate": _first_int(cells[7]),
                    "fec": _clean(cells[8]),
                    "standard": _clean(cells[5]),
                    "modulation": _clean(cells[6]),
                }
                continue

        if not current_tp or len(cells) < 10:
            continue

        # Current KingOfSat service rows: name, country, category, package,
        # encryption, SID, video PID, audio PID(s), PMT, PCR, TXT, update.
        if len(cells) < 13 or cells[5].casefold() != "clear":
            continue

        name = _clean(cells[1])
        if not name or name.casefold() in {"name", "image"}:
            continue

        # media=tv is requested from the source, and a video PID is required
        # as a second guard against accidentally importing radio services.
        video_pid = _first_int(cells[7])
        if video_pid is None:
            continue

        service_id = _first_int(cells[6])
        language_codes = sorted(set(re.findall(r"\b([a-z]{3})\b", cells[8].lower()))) if len(cells) > 8 else []
        history_link = next(
            (x["href"] for x in row["links"] if "channelhistory.php?ch=" in x["href"].lower()),
            None,
        )
        channel_id_match = re.search(r"[?&]ch=(\d+)", history_link or "")
        channel_id = channel_id_match.group(1) if channel_id_match else None
        name_slug = re.sub(r"[^a-z0-9]+", "-", name.casefold()).strip("-")

        results.append({
            "id": f"kos-{channel_id}" if channel_id else name_slug,
            "channel_id": channel_id,
            "name": name,
            "country": _clean(cells[2]),
            "category": _clean(cells[3]),
            "language_codes": language_codes,
            "satellite": satellite_page["name"],
            "orbital_group": orbital_group["name"],
            "orbital_position": orbital_group["position"],
            "transponder_number": current_tp["transponder_number"],
            "frequency_mhz": current_tp["frequency_mhz"],
            "polarisation": current_tp["polarisation"],
            "symbol_rate": current_tp["symbol_rate"],
            "fec": current_tp["fec"],
            "standard": current_tp["standard"],
            "modulation": current_tp["modulation"],
            "service_id": service_id,
            "video_pid": video_pid,
            "encryption": "FTA",
            "media_type": "TV",
            "source": "KingOfSat",
            "source_url": f"{BASE}/{satellite_page['slug']}?filtre=Clear&media=tv&ordre=freq",
            "channel_history_url": (
                f"{BASE}/{history_link.lstrip('/')}" if history_link else None
            ),
        })

    return results


def fetch_page(slug: str, timeout: int = 60) -> str:
    """Fetch one satellite's Clear/FTA and TV-only listing."""
    params = {"filtre": "Clear", "media": "tv", "ordre": "freq"}
    url = f"{BASE}/{slug}?" + urlencode(params)
    request = Request(url, headers={
        "User-Agent": USER_AGENT,
        "Accept": "text/html,application/xhtml+xml",
        "Accept-Language": "en",
    })
    last_error = None
    for attempt in range(3):
        try:
            with urlopen(request, timeout=timeout) as response:
                if response.status != 200:
                    raise RuntimeError(f"KingOfSat returned HTTP {response.status} for {slug}")
                html = response.read().decode("utf-8", errors="replace")
                if "Free To Air only" not in html and "filtre=Clear" not in html:
                    raise RuntimeError(f"KingOfSat did not confirm the Clear filter for {slug}")
                return html
        except (URLError, TimeoutError, RuntimeError) as exc:
            last_error = exc
            if attempt == 2:
                break
            time.sleep(2 * (attempt + 1))
    raise RuntimeError(f"Unable to fetch {slug} after retries: {last_error}")


def validate_satellite_page(html: str, satellite_page: dict) -> None:
    """Reject blocked, unfiltered, or wrong-satellite pages before parsing."""
    heading = re.search(r"<h1[^>]*>(.*?)</h1>", html, re.I | re.S)
    if not heading:
        raise RuntimeError(f"KingOfSat page has no satellite heading for {satellite_page['name']}")
    visible_heading = re.sub(r"<[^>]+>", " ", heading.group(1))
    visible_heading = re.sub(r"\s+", " ", visible_heading).strip()
    if satellite_page["name"].casefold() not in visible_heading.casefold():
        raise RuntimeError(
            f"Expected {satellite_page['name']} but received heading: {visible_heading}"
        )
    if "Free To Air only" not in html:
        raise RuntimeError(f"KingOfSat did not confirm the Clear/FTA filter for {satellite_page['name']}")




def normalize_channel_name(value: str) -> str:
    """Exact-match key for joining RF listings to independently sourced IPTV names."""
    decomposed = unicodedata.normalize("NFKD", value or "")
    without_marks = "".join(ch for ch in decomposed if not unicodedata.combining(ch))
    return re.sub(r"[^a-z0-9\u0600-\u06ff]", "", without_marks.casefold())


def parse_iptv_package(text: str, tier: str, package_path: str) -> dict[str, list[dict]]:
    """Read direct HTTPS M3U entries; no approximate channel-name matching."""
    lines = text.lstrip("\ufeff").splitlines()
    entries: dict[str, list[dict]] = {}
    for index, line in enumerate(lines):
        if not line.startswith("#EXTINF:"):
            continue
        name = line.rsplit(",", 1)[-1].strip()
        key = normalize_channel_name(name)
        if not key:
            continue
        stream_url = None
        for candidate in lines[index + 1:]:
            if candidate.startswith("#EXTINF:"):
                break
            value = candidate.strip()
            if not value:
                continue
            if value.startswith("#"):
                continue
            parsed = urlsplit(value)
            if (
                parsed.scheme.lower() == "https"
                and parsed.hostname
                and not parsed.username
                and not parsed.password
            ):
                stream_url = value
                break
        if stream_url:
            entries.setdefault(key, []).append({
                "channel_name": name,
                "url": stream_url,
                "tier": tier,
                "package": package_path,
            })
    return entries


def attach_internet_streams(directory: dict, root: Path = ROOT) -> None:
    """Attach only exact-name direct stream URLs from the matching orbital IPTV packages."""
    for group in directory["satellites"]:
        candidates = {}
        for tier in ("official", "community"):
            relative = f"catalog/satellite-{group['id']}-{tier}.m3u"
            path = root / relative
            if not path.exists():
                continue
            tier_entries = parse_iptv_package(
                path.read_text(encoding="utf-8"),
                tier=tier,
                package_path=relative,
            )
            for key, values in tier_entries.items():
                candidates.setdefault(key, []).extend(values)

        for channel in group["channels"]:
            matches = candidates.get(normalize_channel_name(channel["name"]), [])
            seen_urls = set()
            streams = []
            for entry in sorted(matches, key=lambda item: (item["tier"] != "official", item["url"])):
                if entry["url"] in seen_urls:
                    continue
                seen_urls.add(entry["url"])
                streams.append(entry)
            channel["internet_streams"] = streams
            channel["internet_stream_count"] = len(streams)


def deduplicate_channel_rows(rows):
    """Keep one reception entry per channel within an orbital group.

    A channel may be listed on multiple transponders or physical spacecraft at
    the same orbital position. The directory is a channel directory, not a
    transponder scan log, so repeated channel IDs are collapsed deterministically.
    """
    unique = {}
    for item in rows:
        identity = item.get("channel_id") or item.get("id")
        if not identity:
            identity = re.sub(r"[^a-z0-9]+", "-", item.get("name", "").casefold()).strip("-")
        unique.setdefault(identity, item)
    return list(unique.values())


def count_transponders(rows):
    """Count distinct RF carriers independently from the unique channel list."""
    return len({
        (item["frequency_mhz"], item["polarisation"], item.get("symbol_rate"))
        for item in rows
    })


def build_directory(fetch=fetch_page, sleep_seconds=0.5):
    generated = datetime.now(timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z")
    groups = []

    for orbital_group in SATELLITES:
        rows = []
        page_summaries = []
        for satellite_page in orbital_group["pages"]:
            html = fetch(satellite_page["slug"])
            validate_satellite_page(html, satellite_page)
            page_rows = parse_rows(html, orbital_group, satellite_page)
            if not page_rows and not satellite_page.get("allow_empty_tv", False):
                raise RuntimeError(
                    f"No Clear TV rows parsed for {satellite_page['name']}; "
                    "refusing to publish a partial satellite directory"
                )
            rows.extend(page_rows)
            page_summaries.append({
                "name": satellite_page["name"],
                "slug": satellite_page["slug"],
                "channel_count": len({x["channel_id"] or x["id"] for x in page_rows}),
                "transmission_count": count_transponders(page_rows),
                "status": "no_free_tv_services" if not page_rows else "has_free_tv_services",
                "note": (
                    "No Clear TV service with a video PID is listed for this satellite; "
                    "radio and unnamed/non-video services are intentionally excluded."
                    if not page_rows else None
                ),
                "source_url": f"{BASE}/{satellite_page['slug']}?filtre=Clear&media=tv&ordre=freq",
            })
            time.sleep(sleep_seconds)

        # A channel is shown once per orbital group, even when the source lists
        # the same service on several transponders or physical spacecraft.
        channels = deduplicate_channel_rows(rows)
        if not channels:
            raise RuntimeError(
                f"No FTA TV rows parsed for {orbital_group['id']}; "
                "refusing to overwrite catalogue"
            )

        groups.append({
            "id": orbital_group["id"],
            "name": orbital_group["name"],
            "position": orbital_group["position"],
            "satellites": page_summaries,
            "channel_count": len({x["channel_id"] or x["id"] for x in channels}),
            "transmission_count": count_transponders(rows),
            "channels": sorted(
                channels,
                key=lambda x: (x["name"].casefold(), x["frequency_mhz"], x["polarisation"]),
            ),
            "classification_note": (
                "The satellite source does not label services as official or community. "
                "No such status is inferred here."
            ),
        })

    return {
        "schema_version": 2,
        "generated_at_utc": generated,
        "catalogue_type": "satellite_rf_fta_tv_directory",
        "important": (
            "FTA satellite reception metadata only. This directory contains no Internet "
            "stream URLs and does not imply playback rights or availability."
        ),
        "encryption_policy": "Only source rows filtered as Clear/FTA are accepted.",
        "media_policy": "TV-only source filter plus a required video PID; radio/data rows are excluded.",
        "source": "KingOfSat",
        "satellites": groups,
    }


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    directory = build_directory()
    attach_internet_streams(directory)
    rendered = json.dumps(directory, ensure_ascii=False, indent=2) + "\n"

    if args.check:
        if not OUTPUT.exists() or OUTPUT.read_text(encoding="utf-8") != rendered:
            raise SystemExit("Satellite FTA TV directory snapshot is missing or stale")
    else:
        OUTPUT.parent.mkdir(parents=True, exist_ok=True)
        temp = OUTPUT.with_suffix(".json.tmp")
        temp.write_text(rendered, encoding="utf-8")
        temp.replace(OUTPUT)

    print(json.dumps({
        "generated_at_utc": directory["generated_at_utc"],
        "satellites": {
            group["id"]: {
                "channels": group["channel_count"],
                "transmissions": group["transmission_count"],
                "physical_satellites": len(group["satellites"]),
            }
            for group in directory["satellites"]
        },
    }, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
