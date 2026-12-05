# ADR-0012: Static-first distribution with a signed catalog, local first, own server later

- **Status:** Accepted (amended 2026-12-02: no Docker yet, see Amendment)
- **Date:** 2026-12-02
- **Deciders:** Owner (no own backend server yet, build locally, own server + domain later via Docker);
  development (format, signing, tooling)

## Context
Phase 3 must let the future launcher download official True mods safely. Only the team publishes content
until Phase 5. The owner already runs a server and wants the backend there later as a Docker container with
its own domain; for now everything is built and tested locally, prepared for an easy move.

## Options
1. API server with database now (NestJS + PostgreSQL) – more moving parts than needed before Phase 5.
2. Cloud object storage + CDN (e.g. Cloudflare R2) – new account and costs; owner prefers the own server.
3. **Static bundle + signed catalog, served by a small Docker container** – same bundle locally and on the
   server.

## Decision
Option 3.
- `backend/distribution/` (TypeScript, Node ≥ 22.18, no third-party dependencies): reads `fabric.mod.json` from
  built jars, builds the catalog (`catalog/v1/index.json`, schema in `src/catalog.ts`) with relative paths,
  SHA-512 and size per file, and signs it with Ed25519 (`index.json.sig`).
- Released files are immutable; publishing the same version with a different file is refused.
- `docker/` + `compose.yaml`: unprivileged nginx, read-only bundle mount, no directory listing, `no-cache` for the
  catalog, `immutable` caching for files, health endpoint.
- Keys: private key never in git (local `.keys/`, later a GitHub/server secret); the public key ships with the
  launcher.
- The API server of the architecture outline (NestJS/PostgreSQL) comes with Phase 5; the catalog format stays
  the contract.

## Consequences
- Running cost now: none. Moving to the server: copy folder/bundle, `docker compose up -d`, add the domain in
  the existing reverse proxy.
- CI proves the whole chain on every push: build real mod jars → publish → serve in Docker → download over
  HTTP → verify signature and hashes.
- Catalog expiry and a monotonic sequence (replay protection) were added in Phase 3.5; key rotation is a follow-up.

## Amendment 2026-12-02 – local only, Docker later
Owner decision: no Docker for now. Everything runs locally; it must be organised so that it can later be moved
into a container on the owner's server with little effort.
- The nginx container and `compose.yaml` were removed. A small dependency-free Node file server
  (`node src/cli.ts serve`, `src/server.ts`) serves the bundle locally and defines the **server contract**
  (URLs, cache headers, nosniff, 404 for everything else, no listing, GET/HEAD only), covered by unit tests.
- CI end-to-end now runs: build real mod jars → publish → serve locally → download over HTTP → verify.
- Kept for the move: self-contained bundle with relative paths, base URL as client configuration, key as a
  file path (secret later), host/port as options. The container definition is added in a later step, only
  after owner approval, and must keep the same server contract.
