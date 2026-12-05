# MavenMC distribution (Phase 3)

Signed mod catalog, publish bundle and a small local file server. **Local only for now – no Docker** (owner
decision 2026-12-02); the layout is prepared so that it can move into a container on our own server later. No third-party dependencies (Node ≥ 22.18,
TypeScript run directly by Node). Design: ADR-0012, plan: `docs/phases/PHASE_03.md`.

## Commands (run in this folder)
```bash
npm test                                                     # unit tests
node src/cli.ts keygen  --out .keys                          # once: signing key pair (private key stays secret)
node src/cli.ts pubkey  --key .keys/catalog-signing.private.pem   # print the matching public key
node src/cli.ts publish --jars jars --out publish --key .keys/catalog-signing.private.pem
node src/cli.ts serve   --dir publish                        # serve ./publish on http://127.0.0.1:8080 (Ctrl+C stops)
node src/cli.ts verify  --url http://127.0.0.1:8080 --pubkey .keys/catalog-signing.public.pem   # in a second window
```

Official bundles are built by the workflow **Publish catalog** (`docs/guides/PUBLISHING_THE_CATALOG.md`).

## Bundle layout (identical locally and on the server)
```
publish/catalog/v1/index.json        signed catalog (schema: src/catalog.ts)
publish/catalog/v1/index.json.sig    Ed25519 signature (base64)
publish/files/<modId>/<version>/<mod>.jar
publish/files/<modId>/icon.png
```
All catalog paths are relative – the launcher only needs the base URL (`http://localhost:8080` today,
`https://<domain>` later).

## Server contract (what a later server must keep)
Defined and tested in `src/server.ts`: `/health`; `/catalog/...` with `Cache-Control: no-cache`; `/files/...` with
`Cache-Control: public, max-age=31536000, immutable`; `X-Content-Type-Options: nosniff`; everything else 404,
no directory listing, GET/HEAD only.

## Prepared for the move to our own server (later, only with owner approval)
Everything that changes between local and server is kept outside the code:
- **Bundle:** the `publish/` folder is self-contained (relative paths) – copy it as it is.
- **Base URL:** client configuration (`http://127.0.0.1:8080` today, `https://<domain>` later).
- **Signing key:** a file path today (`.keys/`, gitignored), a secret on the server or in CI later.
- **Port/host:** `--port`/`--host` options.

The later step adds a container definition (Docker) that runs the same server contract, then the domain in the
existing reverse proxy. Nothing in the catalog or the launcher changes.
