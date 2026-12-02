# RAMI TV Worker

This Worker exposes the shared RAMI TV channel catalog and a protected endpoint for updating the existing GitHub Gist.

## Cloudflare setup

Deploy `worker/ramitv.js` as a **Module Worker**.

In Cloudflare Dashboard → Workers & Pages → `ramitv` → Settings → Variables and Secrets, add:

| Name | Type | Value |
|---|---|---|
| `GITHUB_TOKEN` | Secret | A GitHub token that can edit the RAMI TV Gist |
| `ADMIN_TOKEN` | Secret | A long random secret, at least 32 characters |
| `GIST_ID` | Variable (optional) | `061b27eb6e7edb76a637021ae66e600e` |

Do not put either secret in an Android app, Git repository, public JSON file, or chat message. The app must send only the `ADMIN_TOKEN` in an HTTPS Authorization header to the Worker. The Worker uses `GITHUB_TOKEN` server-side to update the Gist.

**If the existing `ADMIN_TOKEN` value is unknown:** it cannot be read back from Cloudflare after it has been saved as a Secret. Do not try to extract it from the APK, repository, or logs. Generate a new random value of at least 32 characters, replace the `ADMIN_TOKEN` Worker Secret in the Cloudflare dashboard, and update the matching GitHub Actions secret if the deployment workflow requires it. Keep the value private; never commit it or paste it into chat. Verify the new value by calling the protected admin catalog endpoint from the administration UI. The Android app should not contain a built-in default admin token.

For the GitHub token, grant only the permission required to edit Gists. Do not use a broad repository or account token if a narrower token is available.

## Endpoints

Public:

- `GET /health`
- `GET /api/channels`
- `GET /api/channel/1`
- `GET /1`
- `GET /1.m3u8` (redirects only when the active item is HLS)

Protected administration (POST JSON, Authorization: Bearer ADMIN_TOKEN):

- `POST /admin/channel/9` with `{"action":"create"}`
- `POST /admin/channel/9` with `{"action":"append","video":{"url":"https://archive.org/download/example/video.mp4","duration":3600,"type":"mp4"}}`
- `POST /admin/channel/9` with `{"action":"replace","videos":[...]}`
- `POST /admin/channel/9` with `{"action":"remove","index":0}`
- `POST /admin/channel/9` with `{"action":"delete"}`

Media URLs must be HTTPS Archive.org URLs. MP4 and HLS media are played directly by the Android player; this Worker does not proxy the media bytes.

## Shared logo library

The current Worker candidate also supports a reusable logo library stored alongside the existing channel catalog in the same GitHub Gist. It does not require a new Cloudflare bucket or a separate paid storage service.

Protected endpoints (send `Authorization: Bearer ADMIN_TOKEN`):

- `GET /admin/logos` — list logo IDs, names, and stable URLs.
- `POST /admin/logos` — upload a new logo using JSON fields `name`, `mime`, and `base64`. A new UUID and URL are generated.
- `PUT /admin/logos/{uuid}` — explicitly replace the image for an existing library entry. Its URL and name stay unchanged, so every channel using that URL receives the replacement.
- `PATCH /admin/channel/{channel}` with `logoUrl`, `logoSizeDp`, and `logoPosition` — attach a library URL to a channel while keeping size and position channel-specific.

Public logo URLs use `GET /logo/{uuid}`. The legacy numeric `GET /logo/{channel}` route remains supported. Uploading a new logo never changes any channel automatically; the admin must select it and save the channel settings. Replacing an existing library logo is a separate, explicit action and affects every channel already using its stable URL. Images are compressed by the Android admin UI to a maximum of 350 KiB before upload.

## Important deployment notes

1. The current channel JSON is the source of truth. Existing entries are preserved when one channel is changed.
2. Public catalog reads are cached for up to 10 seconds at the Worker fetch cache. After an admin update, allow this short cache window for all viewers to see the new catalog.
3. Playback position is calculated from Unix UTC time and the configured durations. The Android apps must account for network delay using `serverTimeMs`, seek to `offsetSeconds`, and move to the next item when that item's configured duration expires.
4. This is synchronized VOD scheduling, not a true shared live encoder. Exact frame/audio synchronization cannot be guaranteed across different networks and devices.
5. The admin API currently limits request and JSON file size to 64 KiB and 500 items per channel. Large channel catalogs may need a different storage design.
6. Gist read-modify-write operations can conflict if two administrators edit simultaneously. Use one administration device at a time until conflict detection/locking is added.
7. A channel with an empty list can be created first, but it will not appear as playable until at least one valid video is added.
8. Do not deploy until the two Worker secrets have been configured and the public read endpoints have been tested.
