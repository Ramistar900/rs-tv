#!/usr/bin/env python3
"""Probe the 15 Free-Codecs M3U sources and sample their actual stream endpoints."""
import argparse, json, sys, urllib.error, urllib.parse, urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
UA = "RS-TV-Android/1.0"

def fetch(url, limit, extra=None):
    headers = {"User-Agent": UA, "Accept": "audio/x-mpegurl,application/vnd.apple.mpegurl,text/plain,video/*,*/*", "Cache-Control": "no-cache"}
    headers.update(extra or {})
    try:
        with urllib.request.urlopen(urllib.request.Request(url, headers=headers), timeout=18) as r:
            final = r.geturl()
            body = r.read(limit)
            return {"ok": 200 <= r.status < 300 and urllib.parse.urlsplit(final).scheme == "https",
                    "status": r.status, "type": r.headers.get("Content-Type", ""), "final": final,
                    "body": body, "error": None if urllib.parse.urlsplit(final).scheme == "https" else "non_https_redirect"}
    except urllib.error.HTTPError as e:
        return {"ok": False, "status": e.code, "type": e.headers.get("Content-Type", ""), "final": e.geturl(), "body": b"", "error": f"http_{e.code}"}
    except Exception as e:
        return {"ok": False, "status": None, "type": "", "final": url, "body": b"", "error": type(e).__name__}

def parse_entries(content):
    result, name = [], ""
    for raw in content.lstrip("\ufeff").splitlines():
        line = raw.strip()
        if line.upper().startswith("#EXTINF:"):
            name = line.rsplit(",", 1)[-1].strip() or "Unnamed channel"
        elif line.startswith(("https://", "http://")):
            result.append((name or "Unnamed channel", line)); name = ""
    return result

def first_media_uri(content, base):
    lines = [x.strip() for x in content.splitlines() if x.strip()]
    for i, line in enumerate(lines):
        if line.startswith(("#EXT-X-STREAM-INF:", "#EXTINF:")):
            for candidate in lines[i+1:]:
                if not candidate.startswith("#"):
                    return urllib.parse.urljoin(base, candidate)
    return None

def probe(name, url):
    r = fetch(url, 65536, {"Range": "bytes=0-65535"})
    host = urllib.parse.urlsplit(r["final"]).hostname
    out = {"channel": name, "host": host, "http_status": r["status"], "content_type": r["type"], "status": "unreachable", "detail": r["error"]}
    if not r["ok"] or not r["body"]: return out
    body = r["body"]; text = body.decode("utf-8", "replace").lstrip("\ufeff\r\n ")
    if text.startswith("#EXTM3U"):
        nxt = first_media_uri(text, r["final"])
        if not nxt: out.update(status="manifest_without_media_uri", detail="no_variant_or_segment"); return out
        nested = fetch(nxt, 65536, {"Range": "bytes=0-65535"})
        if not nested["ok"] or not nested["body"]:
            out.update(status="manifest_valid_segment_unavailable", detail=nested["error"] or f"http_{nested['status']}"); return out
        nested_text = nested["body"].decode("utf-8", "replace").lstrip("\ufeff\r\n ")
        if nested_text.startswith("#EXTM3U"):
            segment_url = first_media_uri(nested_text, nested["final"])
            if not segment_url: out.update(status="media_playlist_without_segment", detail="no_segment"); return out
            segment = fetch(segment_url, 4096, {"Range": "bytes=0-2047"})
            out.update(status="hls_first_segment_checked" if segment["ok"] and segment["body"] else "hls_segment_unavailable",
                       detail=f"{len(segment['body'])}_bytes" if segment["ok"] else segment["error"])
        else: out.update(status="hls_variant_bytes_received", detail=f"{len(nested['body'])}_bytes")
    elif text[:100].lower().startswith(("<!doctype html", "<html")):
        out.update(status="html_instead_of_media", detail="upstream_returned_html")
    else: out.update(status="direct_media_bytes_received", detail=f"{len(body)}_bytes")
    return out

def audit():
    catalog = json.loads((ROOT / "catalog/remote-sources.json").read_text(encoding="utf-8"))
    sources = [s for s in catalog.get("sources", []) if s.get("id", "").startswith("free-codecs-")]
    reports = []
    for source in sources:
        r = fetch(source["playlistUrl"], 4*1024*1024)
        valid = r["ok"] and r["body"].lstrip().startswith(b"#EXTM3U")
        item = {"source_id": source["id"], "name": source.get("name", source["id"]),
                "playlist_status": "ok" if valid else "failed", "playlist_http_status": r["status"],
                "playlist_error": r["error"], "entries": 0, "samples": []}
        if valid:
            entries = parse_entries(r["body"].decode("utf-8", "replace")); item["entries"] = len(entries)
            seen = set()
            for name, url in entries:
                if url in seen: continue
                seen.add(url); item["samples"].append(probe(name, url))
                if len(item["samples"]) == 2: break
        reports.append(item)
    statuses = sorted({x["status"] for s in reports for x in s["samples"]})
    return {"sources_expected": len(sources), "sources_reachable": sum(x["playlist_status"]=="ok" for x in reports),
            "total_entries_in_fetched_prefixes": sum(x["entries"] for x in reports),
            "sampled_streams": sum(len(x["samples"]) for x in reports),
            "stream_status_totals": {k: sum(y["status"]==k for x in reports for y in x["samples"]) for k in statuses},
            "sources": reports,
            "note": "Samples only; endpoint reachability/segment bytes do not prove Android decoder compatibility or redistribution rights."}

if __name__ == "__main__":
    p=argparse.ArgumentParser(); p.add_argument("--output", default="free-codecs-link-report.json"); a=p.parse_args()
    report=audit(); Path(a.output).write_text(json.dumps(report,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    print(json.dumps({k:v for k,v in report.items() if k!="sources"},ensure_ascii=False,indent=2))
    for s in report["sources"]:
        print(f'{s["source_id"]}: playlist={s["playlist_status"]} entries={s["entries"]} samples={",".join(x["status"] for x in s["samples"]) or "none"}')
    if not report["sources_expected"]: sys.exit(2)
