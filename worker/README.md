# RAMI TV shared Worker

The Android app and all installed viewers use this Worker as the shared RAMI TV channel catalog. A channel is visible to viewers only when it has at least one valid video and its `published` flag is enabled.

## Runtime secrets

Configure these in Cloudflare Workers → `ramitv` → Settings → Variables and Secrets:

| Name | Type | Purpose |
|---|---|---|
| `GITHUB_TOKEN` | Secret | GitHub token with permission to edit the RAMI TV Gist |
| `ADMIN_TOKEN` | Secret | Private administration bearer token (at least 32 characters) |
| `VCDN_API_KEY` | Secret, optional | Only needed for the diagnostic `/vcdn/video/{id}` endpoint |

The Android administration screen sends `ADMIN_TOKEN` only over HTTPS in an Authorization header. The Worker uses `GITHUB_TOKEN` server-side. Never put either secret in source code, public JSON, APK defaults, logs, or chat messages. If a saved Cloudflare secret is unknown, replace it with a newly generated secret in Cloudflare and update the corresponding private configuration; it cannot be read back from Cloudflare.

## Public viewer endpoints

- `GET /health`
- `GET /api/channels` — published channels only
- `GET /api/channel/{number}` — synchronized playlist and current playback position
- `GET /logo/{number}` — shared channel logo
- `GET /vcdn/play/{uuid}` — fresh VCDN HLS redirect

The Android client refreshes the shared channel list periodically and keeps its last valid snapshot if the network is temporarily unavailable. A new channel appears to viewers only after it contains a valid video and is published.

## Authenticated administration

All administration requests require `Authorization: Bearer ADMIN_TOKEN`.

- `GET /admin/catalog` — list all channels, including unpublished channels
- `POST /admin/catalog/initialize` — normalize the existing catalog without replacing its channel content
- `POST /admin/channels` with optional `{"name":"Channel name"}` — create the next channel number
- `GET /admin/channel/{number}` — read a channel's videos
- `PATCH /admin/channel/{number}` with any of `name`, `logoUrl`, `logoSizeDp`, `logoPosition`, `enabled` — update metadata without overwriting omitted fields
- `POST /admin/channel/{number}` with `{"action":"append","video":{"url":"https://archive.org/download/example/video.mp4","duration":21600,"type":"mp4"}}` — append a video without duplicating an existing URL
- `POST /admin/channel/{number}` with `{"action":"setEnabled","enabled":true}` — publish or unpublish a channel without deleting videos
- `POST /admin/channel/{number}` with `{"action":"uploadLogo","mime":"image/jpeg","base64":"..."}` — store a shared logo
- `POST /admin/channel/{number}/videos` — append a video using the alternate route
- `PATCH /admin/channel/{number}/videos/{index}` — update a video
- `DELETE /admin/channel/{number}/videos/{index}` — remove a video

Media URLs must be HTTPS Archive.org URLs or approved stable VCDN playback URLs. MP4 and HLS media are played directly by Android; the Worker does not proxy large media files.

## Data safety and playback

1. The existing `tv.json` Gist is the source of truth. Writes preserve unrelated legacy fields and existing channel entries.
2. The Worker invalidates its catalog cache after every successful write. Public reads use a short cache window.
3. Playback position is derived from UTC time and configured video durations; clients use `serverTimeMs` and `offsetSeconds` to seek to the synchronized position.
4. This is synchronized scheduled VOD, not a live encoder; exact frame/audio synchronization across devices and networks is not guaranteed.
5. The Worker limits each channel to 500 videos and media duration to seven days per item. Gist read-modify-write operations can conflict if multiple administrators edit simultaneously; use one administration device at a time.
6. An empty channel is not playable or visible to viewers until a valid video is added and the channel is published.

## Tests and deployment

Run isolated tests with:

```sh
cd worker
node --test *.test.js
npx wrangler@4 deploy --dry-run --config wrangler.toml
```

The Wrangler configuration points to `ramitv-worker-candidate.js`. Production deployment is manual from `main` only and is guarded by a live-catalog preflight. Do not run a production deployment until the catalog preflight passes and the deployment has been explicitly approved.
