# RS TV IPTV Package Catalogue

RS TV discovers and imports live television through IPTV playlist sources (M3U/M3U8). The app does not tune satellite frequencies or require a dish: a satellite broadcaster is available only when an online stream is published and the source permits its use.

## IPTV packages are the channel-discovery entry point

The standalone «العالمية» tab and YouTube live-discovery tab are not part of the current navigation. The «مصادر IPTV» screen displays centrally discovered IPTV channels automatically, grouped by their channel category. Viewers can play a channel directly from this screen; the same channels are also included in «البث المباشر». No manual source addition or playlist download is required for the central catalogue. Optional local M3U imports remain separate from the central catalogue and the user's own local playlist.

The package directory is grouped by region and country. Arabic country packages are listed separately, including:
- سوريا، لبنان، العراق، فلسطين، الأردن، مصر، السعودية، الإمارات، البحرين، الكويت، قطر، عُمان، اليمن، السودان، ليبيا، تونس، الجزائر، المغرب، موريتانيا، الصومال، جيبوتي، وجزر القمر.
- Europe, North America (including the United States and Canada), Latin America and South America, East Asia, the rest of Asia, Africa, and Oceania.
- Additional category packages for movies, series, sports, news, documentary, music, children, and other classifications.

## Automatically synced official IPTV channels

The central «مصادر IPTV» catalogue includes a separate official-tier M3U feed generated from the **Nexonic Verified** playlist. The import keeps only entries that the upstream project classifies as its official tier (no `x-tier="community"`), and further requires HTTPS HLS `.m3u8` URLs, country/group metadata, and no embedded credentials or token/signature/expiry query parameters. Community-tier streams and radio-only stations are excluded even when they pass a technical check.

Initial catalogue snapshot (15 December 2026): **552 official-tier TV channel entries**, including **28 Arabic-language entries**. The upstream verified playlist is checked repeatedly and describes this subset as channels that broadcasters themselves publish free to the public. RS TV refreshes its filtered M3U snapshot daily through GitHub Actions; the app auto-syncs it every 6 hours without user setup or an APK update.

- Upstream verified playlist: https://nexonic-technologies.github.io/nexonic-iptv/playlists/verified.m3u
- Upstream tier and admission rules: https://github.com/nexonic-technologies/nexonic-iptv/blob/main/docs/TIERS.md
- Upstream attribution/licensing: https://github.com/nexonic-technologies/nexonic-iptv/blob/main/NOTICE.md

The upstream playlist/index data is CC0 1.0. This does **not** transfer ownership of channel names, trademarks, programmes, sports rights or other underlying content, and it is not a blanket rebroadcast licence for RS TV. Streams remain direct links to third-party broadcaster/CDN hosts; RS TV does not host, proxy, record or relay the video. Geographic restrictions and broadcaster terms still apply. A successful stream check is not a guarantee of playback on every device or in every country.

## Automatically synced community IPTV channels

The «مصادر IPTV» screen also includes a separate **community / unofficial** feed alongside the official broadcaster feed. The current snapshot contains **3,611 verified community live TV entries**, including **186 Arabic-language entries**. These are entries from public IPTV lists that the upstream project labels `x-tier="community"` and `x-status="verified"`; the upstream defines verified as a recent technical check (normally within seven days), not permission from a broadcaster.

Import filters require HTTPS HLS `.m3u8`, country and group metadata, no embedded credentials or token/signature/expiry query parameters, no page-only platforms, and no radio-only station names. Community and official entries remain in separate M3U files and are visibly labelled in the app. The list refreshes daily; the app auto-syncs every six hours.

- Upstream tier rules: https://github.com/nexonic-technologies/nexonic-iptv/blob/main/docs/TIERS.md
- Upstream community playlist: https://raw.githubusercontent.com/nexonic-technologies/nexonic-iptv/main/playlists/all.m3u
- Upstream data licence: CC0 1.0 for playlist/index data only.

**Important:** the upstream project explicitly says the community tier has no broadcaster-authorization basis. A working public stream is not proof of permission to redistribute, and this feed is not described as officially authorized or rights-cleared. Channel names/logos remain their owners' property; regional availability and terms may vary. RS TV links directly to third-party streams and does not host or relay video. No paywall, account login, tokenized stream or protection bypass is intentionally included. Reported rights concerns should be removed from the community feed.

### Free-Codecs category and country playlists

Fourteen Free-Codecs M3U sources are available as separate selectable packages: Public TV, Movies, Music, Kids, News, Entertainment, Documentary, Comedy, Travel, Animation, Series, United States, Netherlands and Japan. These are manual first-import packages (autoSync=false) so an unselected package does not add channels to Live. After a viewer downloads a package, the saved package can refresh on the normal six-hour schedule. Duplicate stream identities are merged only in the combined channel view; the original source package remains separately stored.

The Free-Codecs endpoints are candidate sources. The endpoint audit checks HTTP availability and M3U structure; it does not establish rights or guarantee playback in every territory/device.

## Country-package sources

### Doubo Public Channel Directory

RS TV includes the 124 country M3U packages currently published by Doubo and verified as available by the source audit. Four country codes (BI, GH, JO and XK) were excluded because their upstream package URLs returned 404 and were not published in the checked distribution. Each available country has a separate package, including Syria, Lebanon, Iraq, the United States, Canada and Türkiye. The source directory says it is updated daily and lists channels whose broadcasters make them freely and publicly available. Counts change and are not an RS TV verified-playback count.

Doubo describes its filtering policy as limiting entries to streams served from a broadcaster's own website, a broadcast-grade CDN or an official free platform; it says it excludes paid channels and channels subject to rights-holder objections. The directory/index data is CC BY 4.0 and RS TV displays attribution. This licence applies to the directory data, not the underlying programmes: stream/content rights remain with broadcasters, and geographic restrictions may apply. The directory also states that it does not provide or relay channel content.

- Directory and current counts: https://doubo.tv/en/playlists/
- Country data and methodology: https://doubo.tv/en/data/free-tv-channels/
- M3U country files are published under the directory's countries path.

### IPTV-org

The app also provides country and category playlists from IPTV-org. Its country package list is generated from country metadata in the bundled review catalogue and includes the Arab country codes even when the current snapshot has no candidate stream for that country. These are community-maintained discovery playlists. Their inclusion in an M3U index does not establish licensing, current availability, or successful playback.

The structured importer uses the upstream channels, streams, countries, languages, categories, logos, feeds and blocklist datasets. The bundled candidate snapshot in this branch was generated on 2026-11-08 and contained:
- 31,758 channel records in the upstream channel dataset;
- 18,637 stream records;
- 8,622 channel candidates with HTTPS streams;
- 180 represented countries with candidates.

These are candidate/metadata counts, not the number of unique working channels in the RS TV app. All imported records are marked candidate, not_reviewed, and unrated. The parser can index up to 50,000 candidate records, but that capacity limit is not a statement that 50,000 eligible channels currently exist.

## Deduplication and import behavior

- Each selected M3U source is downloaded separately, with HTTPS, size limits and redirect-host validation.
- Imported lists are stored in the IPTV source library, separate from the user's local playlist.
- When packages are merged, entries are deduplicated by canonical stream URL and HTTP-header profile. Identical URLs across country, language, category and global lists are not counted as additional channels.
- Country metadata is taken from the playlist entry when present; for country-specific packages, the country is inferred from the package identifier when the entry omits it.
- Selecting a package again refreshes that package. The user can clear the imported-source library without deleting their personal playlist or favourites.
- The automatic «مصادر IPTV» catalogue also displays centrally synced channels for direct playback; optional manually imported packages remain separate from the central catalogue.

Different URLs for the same broadcaster may still represent separate feeds or mirrors. Deduplication by URL does not prove that differently addressed feeds are different broadcasters, nor does matching channel names prove that two streams are the same.

## Rights, safety and availability

An HTTPS URL, public M3U file, or successful HTTP response is not by itself evidence of permission to redistribute or watch a channel. Country lists may include geo-restricted feeds, streams may stop working, and broadcaster rights vary by competition, programme and territory. RS TV must not add pirated sources, paid channels without a valid entitlement, DRM/access-control bypasses, anonymous file hosts, or channels whose rights/source cannot be established.

The app filters malformed and non-HTTPS playlist entries. The health scanner labels a stream `stale` after three consecutive 404 responses (including a first-segment 404); this is a technical availability label, not a rights rejection. Technical checks are diagnostic only; passing an endpoint or manifest check does not establish playback on every device or legal permission. Only entries with separate source/rights evidence and technical verification should be described as approved or licensed. The app must not promise that every channel is available in Türkiye.

## Movies and series packages

The IPTV Movies and Series category playlists represent linear television channels with schedules; they are not a library of on-demand film files or episode downloads. The existing Movies library remains a separate app feature. Metadata from sources such as TMDB does not itself supply a video stream or grant playback/redistribution rights.

## Quality labels

Imported quality labels are hints, not verified resolution. Show 4K UHD (2160p), Full HD (1080p), HD (720p), or SD only when the stream actually provides that rendition. Auto is the default; never upscale and label it as native 4K.

## Automated playlist quality audit

The read-only GitHub Actions workflow audits configured M3U endpoints for availability, playlist structure, unique HTTPS URL counts, and duplicates. Channel endpoint samples and a rotating 600-stream health batch run on pull requests as well as scheduled audits. Repeated missing endpoints and legacy redirect failures are prioritized for rechecking; a successful endpoint response still does not prove real-device playback or rights.

The health workflow must not relay, store, transcode or publish channel media. Reports are diagnostic and must not automatically promote sources to legally approved or guaranteed-working status.

## Legacy private-section data

The old «خاص»/PIN interface has been removed from app navigation. The change does not automatically erase any legacy files that may already exist in a user's separate private-package storage directory; unrelated local data is left untouched by the update.


## Shared live catalog (RS TV + ROYAL+)

The file `catalog/remote-sources.json` is read by **RS TV** and the **Sinjar TV section inside ROYAL+**. Updating that JSON changes the available source packages and direct IPTV channels without rebuilding either APK.

### Refresh behavior

- The catalog document is checked when the app opens and every 15 minutes by default.
- Sources marked autoSync=true are imported automatically. The 14 Free-Codecs packages are deliberately autoSync=false: they appear as separate selectable packages and are downloaded only when the viewer chooses them. Once a package is saved, it refreshes every 6 hours by default.
- Saved playlist sources are refreshed every 6 hours by default.
- Direct channels in `channels` appear in the live/source list after the next catalog refresh.
- RAMİ TV channels published through RAMİ NETWORK are fetched separately from the RAMİ NETWORK viewer endpoint.

### Add an IPTV playlist source

Add an object to `sources`:

```json
{
  "id": "provider-example",
  "name": "Example TV package",
  "description": "Authorized public playlist",
  "playlistUrl": "https://provider.example/playlist.m3u",
  "provider": "Example Provider",
  "attribution": "Example Provider",
  "allowedHosts": ["provider.example", "cdn.provider.example"],
  "enabled": true,
  "autoSync": true,
  "refreshIntervalMinutes": 360
}
```

- `id` must be unique and use lowercase letters, numbers, dots, underscores, or hyphens.
- Use HTTPS only. Do not put usernames, passwords, private tokens, or personal credentials in the URL.
- Include the playlist host and any authorized media/redirect hosts in `allowedHosts`.
- `autoSync` defaults to `true`; set it to `false` to show the source in the source picker without importing it automatically.
- `refreshIntervalMinutes` is clamped to 60–10080 minutes.

### Add a direct IPTV channel

Add an object to `channels`:

```json
{
  "id": "example-news",
  "name": "Example News",
  "tvgId": "example.news",
  "group": "News",
  "streamUrl": "https://cdn.provider.example/live/index.m3u8",
  "logoUrl": "https://cdn.provider.example/logos/example-news.png",
  "country": "TR",
  "provider": "Example Provider",
  "contentRating": "general",
  "enabled": true
}
```

Direct stream URLs and logos must use HTTPS. Channels are filtered by the apps' content-safety policy.

### RAMİ TV channels

Publish shared RAMİ TV channels through **RAMİ NETWORK**. Device-local file URIs from the standalone RS TV admin panel are not shareable with ROYAL+ or other devices; upload/publish the media through the network service first.

Only add channels and playlists that you own or are authorized to distribute.


## Expanded automatic Arabic, Kurdish and worldwide Internet-TV feeds

The shared remote catalog now auto-imports additional M3U language and worldwide feeds without requiring viewers to add a playlist manually:

- **Worldwide:** Doubo's global directory (all countries and supported categories).
- **Arabic:** Doubo's Arabic-language package and IPTV-org's Arabic-language discovery playlist.
- **Kurdish:** Doubo's Kurdish-language package and IPTV-org's Kurdish-language discovery playlist (Kurdish is listed as a separate language package; the upstream IPTV-org playlist index lists 35 Kurdish channel records at the time checked).

Doubo's directory reported **3,171 channels across 133 countries/regions** on 14 December 2026 and lists a separate Kurdish package of 17 channels. Its publisher says it selects streams published by broadcasters on their own sites, broadcast-grade CDNs or official free platforms, and its playlist/index selection is CC BY 4.0. This licence applies to the directory data, not to the programmes or channel trademarks. IPTV-org is a community-maintained discovery index; its language playlists are **unofficial candidates**, not broadcaster approvals. The Arabic and Kurdish feeds overlap with the worldwide and existing official/community feeds, so RS TV deduplicates identical stream URLs rather than counting playlist entries as new channels.

All added feeds are IPTV M3U playlists containing Internet stream references; they are not satellite-frequency lists. The import continues to reject non-HTTPS entries, and a playlist entry or a successful endpoint check does not guarantee playback in every country or establish permission to redistribute underlying programmes. Geo-restrictions and broadcaster terms still apply.

- Doubo worldwide playlist: https://cdn.jsdelivr.net/gh/streamline-iptv/iptv-playlists@dist/index.m3u
- Doubo Arabic playlist: https://cdn.jsdelivr.net/gh/streamline-iptv/iptv-playlists@dist/languages/ara.m3u
- Doubo Kurdish playlist: https://cdn.jsdelivr.net/gh/streamline-iptv/iptv-playlists@dist/languages/kur.m3u
- IPTV-org Arabic playlist: https://iptv-org.github.io/iptv/languages/ara.m3u
- IPTV-org Kurdish playlist: https://iptv-org.github.io/iptv/languages/kur.m3u


## Free-to-air satellite-labelled IPTV packages

RS TV exposes six separate Internet IPTV packages under three orbital groups:

- **Nilesat 7°W:** official-tier streams and community-tier streams.
- **Arabsat / Badr 26°E:** official-tier streams and community-tier streams.
- **Hot Bird 13°E:** official-tier streams and community-tier streams.

The package names identify channels cross-referenced against public Clear/FTA satellite lineups. They do **not** contain satellite frequencies, transponder captures, or a dish/tuner connection: every playable entry is an Internet HLS stream. A channel can be free-to-air by satellite without offering an Internet stream; such channels are intentionally not fabricated or included until a matching stream exists in the corresponding catalogue tier.

The official packages are built only from the existing official-broadcaster-verified M3U. The community packages are built only from the community-verified M3U and remain clearly labelled unofficial; technical verification is not broadcaster authorization or proof of redistribution rights. Paid, encrypted, DRM-protected, credential-bearing, and non-HTTPS stream URLs are excluded. Some channels can still be geo-restricted or temporarily offline.

The six generated snapshots are refreshed by the IPTV catalogue workflow whenever the official and community source lists are refreshed. Their allowlist and satellite references are maintained in `catalog/satellite-fta-channel-map.json`.

FTA reference pages checked on 26 December 2026:
- Nilesat 201 and the 7°W cluster: https://en.kingofsat.info/sat-nilesat201 and https://en.kingofsat.info/sat-ab7
- Arabsat / Badr 8: https://en.kingofsat.info/sat-badr8
- Hot Bird 13F/13G: https://en.kingofsat.info/tv.php?aff=lis&cl=&filtre=Clear&ordre=date_maj&pos=13E


### Expanded package snapshot (26 December 2026)

After matching the complete current Clear/FTA **TV-only** satellite tables against the two existing HTTPS IPTV tiers, the six packages contain:

| Orbital group | Official tier | Community tier | Package entries |
| --- | ---: | ---: | ---: |
| Nilesat 7°W | 6 | 37 | 43 |
| Arabsat / Badr 26°E | 6 | 18 | 24 |
| Hot Bird 13°E | 8 | 20 | 28 |
| **Total** | **20** | **75** | **95** |

There are 77 distinct stream URLs across the six packages (75 distinct displayed channel names). Counts are package entries, so the same channel can appear in more than one orbital group. The satellite reference tables are much larger than these numbers (for example, the 7°W Clear TV table lists hundreds of records); RS TV only includes entries for which the corresponding official/community Internet IPTV catalogue has a matching HTTPS stream. This prevents filling the package with satellite-only channel names that have no playable IPTV URL.

## Satellite free-to-air reception directory

The satellite reception directory is separate from Internet IPTV playlists. It is refreshed from the current KingOfSat free-to-air service tables for Nilesat 7°W, Arabsat/Badr 26°E and Hot Bird 13°E. Only Clear services with a video PID are imported as TV; radio and data-only rows are excluded. A satellite with no qualifying TV service remains visible with a zero count when that state is confirmed by the source (currently Badr 7).

Each service carries reception metadata such as frequency, polarisation, symbol rate, FEC, DVB standard, modulation, country, category, audio language codes and service/video identifiers. These fields do not contain or imply an Internet stream. A playback action must only be shown when a separate verified IPTV entry is matched.

The generated snapshot is bundled from `catalog/generated/satellite-fta-directory.json`. Official/community labels apply only to the separate IPTV stream catalogues and are not inferred for satellite RF services.


### Verified snapshot — 2026-12-27

The live import on 2026-12-27 produced 1,012 unique free-to-air TV services across the three orbital groups (1,059 distinct RF service/transponder records): Nilesat 7°W 442, Arabsat/Badr 26°E 332, and Hot Bird 13°E 238. Badr 7 remains listed in the Arabsat group with zero qualifying free-to-air TV services; radio-only entries are not counted. Exact-name matching against the separate orbital IPTV packages attached 90 HTTPS stream entries to 87 channel records. The remaining channels show reception parameters only; they do not get a playback button. These figures are a dated source snapshot, not a promise that all services are active or available in every region.
