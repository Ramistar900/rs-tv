# Sinjar TV Core

Shared Android library for the UI-independent SINJAR TV domain layer.

It owns:
- M3U parsing and channel models
- HTTPS and stream-header validation
- Remote IPTV source catalog, downloading, and duplicate-safe merging
- Per-installation favourites and viewing-history persistence
- Mature-content classification and parental-access storage

The host application retains its existing package ID, application context, UI, and Media3 playback surface. The core classes intentionally keep the existing `com.sinjartv.rstv` package so callers and persisted data semantics remain stable.

Do not change production RAMI TV channels, Worker endpoints, or catalog sources as part of this module.
