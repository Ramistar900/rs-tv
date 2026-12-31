#!/usr/bin/env python3
"""Probe Arabic sports channel streams from the checked-in public catalogues.

The probe checks an HLS media segment where possible. A successful endpoint
check is not a full Android TV playback test and does not establish broadcast
rights. This script reports failures but does not remove or rewrite channels.
"""
from __future__ import annotations

import argparse
import json
import re
from pathlib import Path

from probe_channel_streams import probe_stream

ARAB_COUNTRIES = {
    "AE", "BH", "EG", "IQ", "JO", "KW", "LB", "LY", "MA",
    "OM", "PS", "QA", "SA", "SD", "SY", "TN", "YE", "TR",
}
SPORTS_PATTERN = re.compile(r"(?:sports?|رياض|الكأس|الكاس)", re.IGNORECASE)


def parse_playlist(content: str) -> list[dict[str, str]]:
    lines = [line.strip() for line in content.lstrip("\ufeff").splitlines() if line.strip()]
    if not lines or not lines[0].upper().startswith("#EXTM3U"):
        raise ValueError("Response is not an M3U playlist")

    records: list[dict[str, str]] = []
    pending_info: str | None = None
    for line in lines[1:]:
        if line.upper().startswith("#EXTINF:"):
            pending_info = line
            continue
        if line.startswith("#"):
            continue
        if pending_info is not None:
            name = pending_info.rsplit(",", 1)[-1].strip() if "," in pending_info else ""
            country_match = re.search(r'\btvg-country="([A-Z]{2})"', pending_info, re.IGNORECASE)
            language_match = re.search(r'\btvg-language="([^"]+)"', pending_info, re.IGNORECASE)
            id_match = re.search(r'\btvg-id="([^"]+)"', pending_info, re.IGNORECASE)
            records.append({
                "name": name or "قناة بدون اسم",
                "url": line,
                "country": country_match.group(1).upper() if country_match else "",
                "language": language_match.group(1) if language_match else "",
                "tvg_id": id_match.group(1) if id_match else "",
            })
            pending_info = None
    return records


def is_arabic_sports_channel(record: dict[str, str]) -> bool:
    if record.get("country", "").upper() not in ARAB_COUNTRIES:
        return False
    metadata = " ".join((record.get("name", ""), record.get("language", ""), record.get("tvg_id", "")))
    return bool(SPORTS_PATTERN.search(metadata))


def collect_channels(paths: list[Path]) -> list[dict[str, str]]:
    unique: dict[str, dict[str, str]] = {}
    for path in paths:
        if not path.exists():
            continue
        for record in parse_playlist(path.read_text(encoding="utf-8")):
            if is_arabic_sports_channel(record):
                unique.setdefault(record["url"], {**record, "catalogue": path.as_posix()})
    return list(unique.values())


def run(paths: list[Path]) -> dict:
    channels = collect_channels(paths)
    results = []
    for channel in channels:
        result = probe_stream(channel["url"])
        results.append({
            "name": channel["name"],
            "country": channel["country"],
            "tvg_id": channel["tvg_id"],
            "catalogue": channel["catalogue"],
            "status": result.get("status", "unknown"),
            "http_status": result.get("http_status"),
            "response_kind": result.get("response_kind"),
            "detail": result.get("detail"),
        })
    return {
        "channels_found": len(channels),
        "channels_checked": len(results),
        "working_endpoint_checks": sum(
            item["status"] in {"playback_segment_checked", "media_bytes_checked"}
            for item in results
        ),
        "results": results,
        "note": "Endpoint checks are not full device playback tests and do not establish broadcast rights. No channel entries are removed or modified.",
    }


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "--catalogues",
        nargs="*",
        default=[
            "catalog/official-broadcaster-verified.m3u",
            "catalog/community-verified-iptv.m3u",
        ],
    )
    parser.add_argument("--output", default="arabic-sports-probe-report.json")
    args = parser.parse_args()
    report = run([Path(item) for item in args.catalogues])
    Path(args.output).write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(report, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
