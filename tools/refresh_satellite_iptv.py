#!/usr/bin/env python3
"""Build six satellite-labelled Internet IPTV packages from reviewed source tiers.

The satellite names describe public FTA lineups at the orbital slot. The M3U files
contain Internet stream URLs, not captured satellite transponder signals.
"""
from __future__ import annotations

import argparse
import json
import re
import unicodedata
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parents[1]
MANIFEST_PATH = ROOT / "catalog" / "satellite-fta-channel-map.json"


def normalize_channel_name(value: str) -> str:
    value = unicodedata.normalize("NFKD", value.casefold())
    value = "".join(character for character in value if not unicodedata.combining(character))
    value = re.sub(r"[^a-z0-9\u0600-\u06ff]+", "", value)
    return value


def parse_m3u_entries(content: str) -> list[dict[str, str]]:
    """Read EXTINF records and their first HTTPS media URL."""
    lines = content.lstrip("\ufeff").splitlines()
    entries: list[dict[str, str]] = []
    for index, line in enumerate(lines):
        if not line.startswith("#EXTINF:"):
            continue
        name = line.rsplit(",", 1)[-1].strip()
        if not name:
            continue
        block = [line]
        stream_url = ""
        for candidate in lines[index + 1 :]:
            if candidate.startswith("#EXTINF:"):
                break
            stripped = candidate.strip()
            if not stripped:
                continue
            if stripped.lower().startswith("https://"):
                stream_url = stripped
                break
            if stripped.startswith("#"):
                block.append(stripped)
        if stream_url:
            entries.append({"name": name, "extinf_block": "\n".join(block), "url": stream_url})
    return entries


def build_playlist(
    satellite: dict[str, Any],
    tier: str,
    source_content: str,
) -> tuple[str, list[str], list[str]]:
    if tier not in ("official", "community"):
        raise ValueError(f"Unsupported tier: {tier}")

    requested_names = satellite[f"{tier}Names"]
    source_by_name: dict[str, dict[str, str]] = {}
    for entry in parse_m3u_entries(source_content):
        source_by_name.setdefault(normalize_channel_name(entry["name"]), entry)

    selected: list[dict[str, str]] = []
    missing: list[str] = []
    for requested_name in requested_names:
        entry = source_by_name.get(normalize_channel_name(requested_name))
        if entry is None:
            missing.append(requested_name)
        else:
            selected.append(entry)

    minimum = int(satellite.get(f"minimum{tier.title()}", 1))
    if len(selected) < minimum:
        raise ValueError(
            f"{satellite['id']} {tier}: only {len(selected)} channels matched; "
            f"minimum is {minimum}"
        )

    seen_urls: set[str] = set()
    unique: list[dict[str, str]] = []
    for entry in selected:
        if entry["url"] in seen_urls:
            continue
        seen_urls.add(entry["url"])
        unique.append(entry)

    tier_label = (
        "Official Free-to-Air Streams"
        if tier == "official"
        else "Community Free Streams"
    )
    header = [
        "#EXTM3U",
        f"# RS-TV satellite package: {satellite['name']} {satellite['orbitalPosition']} — {tier_label}",
        "# Internet IPTV links selected from the existing upstream tier; this is not a satellite transponder feed.",
        f"# Satellite free-to-air reference status checked {satellite.get('checkedAt', 'unknown')}; stream playback/territory may vary.",
    ]
    body: list[str] = []
    for entry in unique:
        body.extend((entry["extinf_block"], entry["url"]))
    return "\n".join(header + body) + "\n", [entry["name"] for entry in unique], missing


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument(
        "--check",
        action="store_true",
        help="fail when the committed satellite M3U snapshots differ from generated output",
    )
    args = parser.parse_args()

    manifest = json.loads(MANIFEST_PATH.read_text(encoding="utf-8"))
    stale: list[str] = []
    for satellite in manifest["satellites"]:
        for tier in ("official", "community"):
            source_path = ROOT / manifest["tiers"][tier]["input"]
            source_text = source_path.read_text(encoding="utf-8")
            output, selected, missing = build_playlist(satellite, tier, source_text)
            output_path = ROOT / "catalog" / f"satellite-{satellite['id']}-{tier}.m3u"

            if args.check:
                if not output_path.exists():
                    stale.append(str(output_path.relative_to(ROOT)) + " (missing)")
                else:
                    existing = output_path.read_text(encoding="utf-8")
                    if existing != output:
                        mismatch = next(
                            (position for position, (left, right) in enumerate(zip(existing, output)) if left != right),
                            min(len(existing), len(output)),
                        )
                        print(
                            f"Snapshot mismatch {output_path.relative_to(ROOT)} at char {mismatch}; "
                            f"existing={existing[max(0, mismatch - 50):mismatch + 100]!r}; "
                            f"generated={output[max(0, mismatch - 50):mismatch + 100]!r}; "
                            f"lengths existing={len(existing)} generated={len(output)}"
                        )
                        stale.append(str(output_path.relative_to(ROOT)))
            else:
                output_path.write_text(output, encoding="utf-8")

            summary = f"{satellite['name']} {satellite['orbitalPosition']} / {tier}: {len(selected)} channels"
            if missing:
                summary += "; unmatched allowlist names: " + ", ".join(missing)
            print(summary)

    if stale:
        print("Satellite playlist snapshots are stale: " + ", ".join(stale))
        print("Run: python tools/refresh_satellite_iptv.py")
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
