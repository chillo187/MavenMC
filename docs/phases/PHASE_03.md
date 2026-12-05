# Phase 3 – Distribution Backend

- **Status:** Started 2026-12-02 (owner approval). All packages done 2026-12-03 – **completed, approved by the owner 2026-12-03.** Runs in parallel with the mod track (Phase 2 closes with its
  third mod, True InventoryHUD).
- **Goal:** True mods can be released from the repository and downloaded safely by the future MavenMC
  Launcher (Phase 4): a catalog of all mods and versions, file storage with fast downloads, integrity
  checks, and an admin release flow.

## Approach (owner decision 2026-12-02, ADR-0012)
- **No backend server and no Docker yet** (owner decisions 2026-12-02). Everything is built and tested locally.
  It is organised so that it can later move into a Docker container on the owner's existing server with its
  own domain: self-contained bundle, relative URLs, base URL is client configuration, key path and port are
  options, the server contract (URLs + headers) is fixed and tested.
- **Catalog = signed JSON** (mods, versions, Minecraft/loader, dependencies, size, SHA-512, relative paths),
  generated from built mod jars; Ed25519 signature; launcher verifies signature and every hash.
- **Local file server:** `node src/cli.ts serve` (`src/server.ts`, no dependencies) – defines the server contract.
- **Later (Phase 5):** real API (NestJS + PostgreSQL) for user content; the catalog format stays the contract.
- Cloud storage/CDN (e.g. Cloudflare R2) is not used for now; can be added in front of the server later.

## Packages
| # | Package | Status |
|---|---------|--------|
| 3.1 | Plan, ADR-0012, owner decisions | ✅ |
| 3.2 | Catalog format, generator from built jars, validation | ✅ (unit tests) |
| 3.3 | Ed25519 signing and verification (local and over HTTP) | ✅ (unit tests incl. tampering) |
| 3.4 | Local hosting: local file server (no Docker); CI end-to-end with real mod jars | ✅ (changed 2026-12-02: Docker removed) |
| 3.5 | Release flow: workflow "Publish catalog" builds the signed bundle from all mod releases (artifact), key as GitHub secret, catalog expiry + sequence (replay protection), rollback via `yanked.txt` | ✅ (2026-12-03: owner set the secret; first real bundle built, public key committed) |
| 3.6 | Move preparation guide (`docs/guides/SERVER_MOVE_PREPARATION.md`), security review, docs, completion report | ✅ |
| later | Docker container on the owner's server + domain – a separate step, only after owner approval | not planned yet |

## Owner decisions
1. Approach: no own backend server for now; local first; later Docker on the existing server – **decided**.
2. Docker, domain and server details – later, as a separate step (owner decision 2026-12-02: local only for now).
3. Visibility: downloads not announced publicly before the launcher exists and the owner approves.
4. Costs: none for now.

## Acceptance criteria
- A True mod release appears in the signed catalog within one workflow run.
- Files are downloadable from the local server; hash and signature verification succeeds; a tampered file or
  catalog is rejected (tests).
- No secrets in the repository; minimal permissions for CI tokens.
- Documented release and rollback procedure and a move-preparation guide; completion report.

## Security review (3.6, 2026-12-03)
| Area | Finding | Result |
|------|---------|--------|
| Publishing | Mod id/version from a jar were used in file paths before validation (path traversal when publishing a malicious jar). | **Fixed:** paths checked before anything is written; test. |
| Jar reading | Deflated entries had no size limit ("zip bomb"). | **Fixed:** 16 MiB limit per entry, entry count limit. |
| Local server | A read error on a file could crash the server. | **Fixed:** stream errors close only that request. Traversal, listing and methods were already covered (test). |
| Downloads (verify / launcher) | No timeout. | **Fixed:** 60 s timeout. Launcher (Phase 4) adds size limits and its own timeouts. |
| Workflows | Free-text inputs (`valid_days`, release `tag`, benchmark `repetitions`) were pasted into shell scripts (script injection by anyone allowed to start a workflow). | **Fixed:** passed as environment variables and validated. |
| Secrets | Signing key only in GitHub secret + owner backup; written to a 0600 temp file, deleted at the end, never printed; public key committed and compared on every run. `git grep "PRIVATE KEY"`: no hits. | OK |
| Permissions | All workflows `contents: read`, except the internal mod release (`contents: write`, needed for releases). | OK |
| Catalog trust | Signature, SHA-512 per file, expiry, sequence; tampered files/catalogs and replayed catalogs rejected (tests). | OK |
| Supply chain | `backend/distribution` has no third-party dependencies. GitHub actions are pinned to major versions (official `actions/*`, `gradle/actions`), not commit SHAs. | Accepted risk, re-check before public release. |
| Open (later) | Key rotation procedure; launcher stores the highest accepted sequence (Phase 4); server hardening (separate server step). | Documented follow-ups. |

## Completion report (2026-12-03)
**Result:** True mods can be released and turned into a signed, verifiable distribution bundle with one
workflow run – fully local, no server, no Docker, no costs.

- **Delivered:** catalog format v1 (`src/catalog.ts`), generator from built jars, Ed25519 signing, verification
  from disk and over HTTP, local file server defining the server contract, workflow "Publish catalog" with the
  owner's key (secret set 2026-12-03, public key committed), expiry + sequence, rollback via `yanked.txt`.
- **Tests:** 12 unit tests (metadata, signing, publish, immutability, tampering, replay/expiry, yanking, local
  server headers/traversal, unsafe jars); CI end-to-end on every push with the real mod jars; first real
  bundle: 2 mods, 4 files, "verify OK".
- **Acceptance criteria:** all met – release → catalog in one run; download + verification from the local
  server, tampering rejected; no secrets in the repository, minimal CI permissions; release/rollback guide
  (`docs/guides/PUBLISHING_THE_CATALOG.md`) and move-preparation guide (`docs/guides/SERVER_MOVE_PREPARATION.md`).
- **Changed during the phase:** Docker removed again (owner decision 2026-12-02) – replaced by the local server.
- **Deferred:** server + Docker + domain (separate step, owner approval); scheduled re-publishing (with the
  server); key rotation; admin UI and API server (Phase 5).
- **Lessons:** GitHub refuses tag pushes and sometimes push triggers from this environment – workflows are
  started with `workflow_dispatch`; workflow inputs always go through environment variables.
