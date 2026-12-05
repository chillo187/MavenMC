# Moving the distribution to our own server – preparation (Phase 3.6)

Status: **not started.** Owner decision 2026-12-02: everything stays local; Docker on the owner's existing
server with its own domain is a separate, later step that starts only with owner approval. This guide lists
what that step involves, so it stays small.

## What stays exactly the same
| Part | Why it does not change |
|------|------------------------|
| Bundle (`catalog/v1/...`, `files/...`) | Self-contained, relative paths only; built by the workflow "Publish catalog". |
| Catalog format, signature, public key | The launcher verifies signature + SHA-512 – the transport (HTTP/HTTPS, CDN) is untrusted anyway. |
| Signing key | Stays a GitHub secret; never copied to the server (the server only serves files). |
| Server contract | URLs and headers defined and tested in `backend/distribution/src/server.ts`. |

## What the later step adds
1. **Container:** a container definition that serves the bundle read-only and keeps the server contract
   (`/health`, `/catalog/` no-cache, `/files/` immutable, nosniff, 404 + no listing elsewhere, GET/HEAD only).
   Either the existing Node server (`node src/cli.ts serve --host 0.0.0.0`) in a minimal Node image, or a
   static web server configured with the same rules – decided then in a short ADR. Runs as a non-root user,
   read-only file system, bundle mounted read-only, only port 8080 inside the server network.
2. **Domain + TLS:** a subdomain (e.g. `dl.<domain>`) in the existing reverse proxy, HTTPS only, forwarding to
   the container. Owner decision: domain name.
3. **Upload of the bundle:** first manually (download the artifact, copy `publish/` to the server). Later
   optionally automatic from the workflow – needs a deploy credential (SSH key with access only to the
   bundle folder) as a GitHub secret; owner decision.
4. **Regular re-publishing:** the catalog expires after `valid_days` (default 30). Before going live, add a
   scheduled run of "Publish catalog" (e.g. weekly) plus the upload.
5. **Launcher configuration:** base URL `https://dl.<domain>` instead of `http://127.0.0.1:8080`.
6. **Check:** `node src/cli.ts verify --url https://dl.<domain> --pubkey release/catalog-signing.public.pem`
   must report "verify OK".

## Checklist before going live (owner approval)
- [ ] Domain chosen, DNS record created, TLS certificate in the reverse proxy.
- [ ] Container runs non-root, read-only, with health check; only the reverse proxy is reachable from outside.
- [ ] Bundle copied; `verify --url` OK from outside.
- [ ] Scheduled catalog re-publishing in place.
- [ ] Downloads still not announced publicly until the launcher exists and the owner approves.
