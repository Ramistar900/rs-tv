#!/usr/bin/env python3
"""Refresh the RS TV list from Nexonic's verified official-tier M3U entries.

Community-tier entries are deliberately excluded. This script downloads only the
playlist metadata; it never downloads or relays channel media.
"""
from __future__ import annotations

import re
import urllib.request
from pathlib import Path
from urllib.parse import parse_qsl, urlsplit

UPSTREAM = "https://raw.githubusercontent.com/nexonic-technologies/nexonic-iptv/main/playlists/verified.m3u"
OUTPUT = Path("catalog/official-broadcaster-verified.m3u")
MAX_BYTES = 8 * 1024 * 1024
MIN_CHANNELS = 100
ATTRIBUTE = re.compile(r"""([A-Za-z0-9_-]+)[ ]*=[ ]*("([^"]*)"|'([^']*)'|([^ ,]+))""")
BLOCKED_HOSTS = ("youtube.com", "youtu.be", "googlevideo.com", "twitch.tv", "facebook.com", "dailymotion.com")


def attributes(extinf: str) -> dict[str, str]:
    result = {}
    for match in ATTRIBUTE.finditer(extinf.split(",", 1)[0]):
        result[match.group(1).lower()] = next((v for v in match.groups()[2:] if v is not None), "")
    return result


def is_official_https_hls(extinf: str, stream_url: str) -> bool:
    attrs = attributes(extinf)
    tier = attrs.get("x-tier", "official").strip().lower()
    if tier != "official":
        return False
    try:
        uri = urlsplit(stream_url.strip())
        host = (uri.hostname or "").lower().rstrip(".")
        if uri.scheme.lower() != "https" or not host or uri.username or uri.password:
            return False
        if not uri.path.lower().endswith(".m3u8"):
            return False
        if any(host == blocked or host.endswith("." + blocked) for blocked in BLOCKED_HOSTS):
            return False
        if any(key.lower() in {"token", "access_token", "signature", "sig", "expires", "expiry", "auth"} for key, _ in parse_qsl(uri.query, keep_blank_values=True)):
            return False
    except ValueError:
        return False
    name = attrs.get("tvg-name") or extinf.split(",", 1)[-1].strip()
    if "radio" in name.lower() and "tv" not in name.lower():
        return False
    return bool(attrs.get("group-title") and attrs.get("tvg-country") and name)


def select_official_entries(content: str) -> list[tuple[str, str]]:
    lines = content.splitlines()
    if not lines or not lines[0].strip().upper().startswith("#EXTM3U"):
        raise ValueError("Upstream document is not an M3U playlist")
    selected = []
    pending = None
    for raw in lines[1:]:
        line = raw.strip()
        if not line:
            continue
        if line.upper().startswith("#EXTINF:"):
            pending = line
        elif line.startswith("#"):
            continue
        elif pending is not None:
            if is_official_https_hls(pending, line):
                selected.append((pending, line))
            pending = None
    # Stable de-duplication by exact stream URL.
    unique = {}
    for meta, url in selected:
        unique.setdefault(url, (meta, url))
    return list(unique.values())


def fetch_upstream() -> str:
    request = urllib.request.Request(UPSTREAM, headers={"User-Agent": "RS-TV-Catalogue-Refresh/1.0"})
    with urllib.request.urlopen(request, timeout=30) as response:
        if response.status != 200:
            raise RuntimeError(f"Upstream HTTP {response.status}")
        data = response.read(MAX_BYTES + 1)
    if len(data) > MAX_BYTES:
        raise RuntimeError("Upstream playlist exceeds the size limit")
    return data.decode("utf-8-sig")


def build_playlist(entries: list[tuple[str, str]]) -> str:
    if len(entries) < MIN_CHANNELS:
        raise RuntimeError(f"Only {len(entries)} official HTTPS HLS channels passed; refusing to replace the catalogue")
    rows = [
        "#EXTM3U",
        "# RS TV curated feed: Nexonic Verified official tier only; community-tier entries excluded.",
        "# Playlist/index data is CC0 1.0; broadcaster programme rights and regional limits still apply.",
    ]
    for meta, url in entries:
        rows.extend((meta, url))
    return "\n".join(rows) + "\n"


def main() -> None:
    entries = select_official_entries(fetch_upstream())
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text(build_playlist(entries), encoding="utf-8")
    print(f"Published {len(entries)} official-tier HTTPS HLS channel entries to {OUTPUT}")


if __name__ == "__main__":
    main()
