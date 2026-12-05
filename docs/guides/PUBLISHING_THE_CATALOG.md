# Publishing the catalog (Phase 3.5)

The catalog is the signed list of all True mod versions the MavenMC Launcher may install
(format: `backend/distribution/src/catalog.ts`, design: ADR-0012). For now everything stays local: the
workflow produces a downloadable bundle, nothing is uploaded to a server.

## Flow
1. Release a mod as before (`docs/guides/RELEASING_A_MOD.md`) → internal pre-release with the jar.
2. Run the workflow **Publish catalog** (Actions → Publish catalog → Run workflow, or
   `gh api -X POST repos/chillo187/MavenMC/actions/workflows/publish-catalog.yml/dispatches -f ref=main`).
   It downloads the jars of **all** mod releases, builds the bundle, signs it with `CATALOG_SIGNING_KEY`,
   verifies it (from disk and over HTTP with the local server) and stores it as artifact
   `distribution-bundle` (kept 90 days).
3. Later, when the server exists, the same bundle is copied there (separate step, owner approval).

The catalog is rebuilt from the releases on every run, so the GitHub releases are the source of truth.
Release times come from the releases, so a rebuild produces the same entries.

## Expiry and replay protection
- `expiresAt` (input `valid_days`, default 30): the launcher refuses the catalog afterwards, so a stale
  catalog cannot be served forever. Re-publish before it expires (later: a scheduled run).
- `sequence` increases with every run; the launcher remembers the highest one it accepted and refuses older
  catalogs, even if they are validly signed.

## Rollback (withdraw a version)
Add `<modId>@<version>` to `backend/distribution/release/yanked.txt`, merge, run the workflow. The version is
marked `yanked`: existing installs keep working, new installs never get it. Removing the line undoes it.
Releases and files are never changed or deleted.

## Signing key
- Ed25519 private key in the repository secret `CATALOG_SIGNING_KEY` (set once by the owner). It is never
  in git and never printed. The workflow writes it to a temporary file and deletes it at the end.
- The public key is committed as `backend/distribution/release/catalog-signing.public.pem` and will ship with
  the launcher. The workflow refuses to sign if secret and committed public key do not match.
- Owner keeps a backup of the private key outside the repository (password manager). Losing it means a new
  key and a launcher update; leaking it means the same plus rotating immediately (key rotation: follow-up).
- `test_key: true` runs the workflow with a throwaway key (artifact `distribution-bundle-TEST`) – for testing only.
