# Security

## Principles
- Least privilege, defense in depth, secure defaults.
- No secrets in the repository. `.env.example` documents variables; real values live in
  environment variables, GitHub Actions secrets or a secret manager.
- All user-supplied data is untrusted (packets, manifests, uploads, API requests).

## Mods
- Server validates every client packet: sender permissions, value ranges, rate limits,
  existence/reach of targeted entities/blocks.
- No remote code loading, no reflection-based loading of user-provided classes.
- No network calls from mods without explicit, documented purpose (no telemetry by default).

## Supply chain
- Dependencies only from trusted repositories (Fabric Maven, Mojang, Maven Central).
- Gradle wrapper checksum verified (`distributionSha256Sum`), dependency verification considered in Phase 1.
- Published artifacts carry SHA-512 hashes; the catalog is signed with Ed25519 (ADR-0012), has an expiry and a
  monotonic sequence (replay protection). Signing key only as GitHub secret `CATALOG_SIGNING_KEY` + owner backup.
- Workflows: least-privilege `permissions`, inputs passed via environment variables (never pasted into
  scripts), secrets only in the step that needs them.
- The launcher verifies hashes before loading any file.

## Launcher & accounts (Phase 4)
- Only the official Microsoft OAuth flow. We never see or store user passwords.
- Tokens in the OS credential store (Windows Credential Manager / macOS Keychain).
- Launcher updates signed.

## Community platform (Phase 5)
- Packs are data only: JSON schema validation, size limits, allow-listed config keys/value ranges.
- No user-uploaded executables (JAR, scripts, datapacks with functions – to be reviewed).
- Moderation and reporting workflows.

## Backend / servers (Phase 3, 6)
- TLS everywhere, parameterized SQL, input validation, rate limiting, audit logs for admin actions.
- Admin dashboard behind strong auth (MFA).
- Multiplayer servers in online mode only; server-authoritative gameplay; cosmetic shop
  compliant with Minecraft Usage Guidelines.

## Reporting vulnerabilities
A security contact and disclosure process will be defined before the first public release.
