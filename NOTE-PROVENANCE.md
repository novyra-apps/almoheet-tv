# Source provenance

This repository is a **snapshot of the current source tree only** — it has no prior git history.

- Source: the private repository `novyra-apps/almoheet-tv-private` (kept private because its history contains a Firebase config, active subscription codes and a personal phone number).
- Snapshot taken: 2026-12-28, from that repository's `main` at commit `196cf9c` (v2.9).
- Removed before publication: `app/google-services.json` (Firebase project config), the real subscription codes and personal contact numbers in `app/src/main/assets/default_gist_db.json`, and the same phone number in `index.html`. Also dropped editor/build junk (`.idea/`, `.kotlin/`, `.ollamassist/`).
- **To build:** add your own `app/google-services.json` (Firebase) — the app uses Firebase Cloud Messaging. The shipped default database is now an empty template; add your own channels and subscription codes.

Everything else is the owner's code, unchanged.
