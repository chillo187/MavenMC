/**
 * Builds the publish bundle: a directory with exactly the layout the web server serves.
 *
 *   <out>/catalog/v1/index.json       signed catalog
 *   <out>/catalog/v1/index.json.sig   Ed25519 signature (base64)
 *   <out>/files/<modId>/<version>/<jar>
 *   <out>/files/<modId>/icon.png
 *
 * Re-running with more jars adds versions; existing files are never changed (releases are immutable).
 * Every run increases the catalog sequence and sets a new expiry (see Catalog).
 */
import { existsSync, mkdirSync, readFileSync, readdirSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import {
  addVersion,
  CATALOG_PATH,
  emptyCatalog,
  isSafePath,
  nextSequence,
  serialize,
  SIGNATURE_PATH,
  validate,
  type Catalog,
} from "./catalog.ts";
import { readModMetadata } from "./modmeta.ts";
import { sha512Hex, signBytes } from "./signing.ts";

export interface PublishOptions {
  jarsDir: string;
  outDir: string;
  privateKeyPem: string;
  channel: "internal" | "beta" | "release";
  now?: string;
  /** How long clients accept the catalog (default 30 days); the catalog must be re-published before that. */
  validDays?: number;
  /** Release time per jar file name (e.g. from GitHub releases); default: now. Keeps rebuilds reproducible. */
  releasedAt?: Record<string, string>;
  /** Withdrawn versions as "modId@version" (rollback). */
  yanked?: string[];
}

export const DEFAULT_VALID_DAYS = 30;

export function publish(options: PublishOptions): Catalog {
  const now = options.now ?? new Date().toISOString();
  const catalogFile = join(options.outDir, CATALOG_PATH);
  let catalog: Catalog = existsSync(catalogFile) ? JSON.parse(readFileSync(catalogFile, "utf8")) : emptyCatalog(now);

  const jars = readdirSync(options.jarsDir)
    .filter((name) => name.endsWith(".jar") && !name.endsWith("-sources.jar"))
    .sort();
  if (jars.length === 0) {
    throw new Error(`no mod jars in ${options.jarsDir}`);
  }
  for (const jarName of jars) {
    const jar = readFileSync(join(options.jarsDir, jarName));
    const meta = readModMetadata(jar);
    const path = `files/${meta.id}/${meta.version}/${jarName}`;
    // Check before writing anything: id, version and file name come from the jar and must not leave the bundle.
    if (!isSafePath(path) || (meta.icon && !isSafePath(`files/${meta.id}/${meta.icon.name}`))) {
      throw new Error(`${jarName}: unsafe id, version or file name ('${path}')`);
    }
    writeImmutable(join(options.outDir, path), jar);
    let icon;
    if (meta.icon) {
      const iconPath = `files/${meta.id}/${meta.icon.name}`;
      writeFileSync(ensureDir(join(options.outDir, iconPath)), meta.icon.data);
      icon = { path: iconPath, size: meta.icon.data.length, sha512: sha512Hex(meta.icon.data) };
    }
    catalog = addVersion(catalog, { id: meta.id, name: meta.name, description: meta.description, icon }, {
      version: meta.version,
      minecraft: meta.minecraft,
      loader: "fabric",
      channel: options.channel,
      releasedAt: options.releasedAt?.[jarName] ?? now,
      file: { path, size: jar.length, sha512: sha512Hex(jar) },
      dependencies: meta.dependencies,
    });
  }
  const yanked = new Set(options.yanked ?? []);
  for (const entry of yanked) {
    const [id, version] = entry.split("@");
    if (!catalog.mods.some((m) => m.id === id && m.versions.some((v) => v.version === version))) {
      throw new Error(`yanked entry '${entry}' matches no published version`);
    }
  }
  const validDays = options.validDays ?? DEFAULT_VALID_DAYS;
  if (!(validDays > 0 && validDays <= 365)) {
    throw new Error("validDays must be between 1 and 365");
  }
  catalog = {
    ...catalog,
    sequence: nextSequence(catalog.sequence ?? 0, now),
    generatedAt: now,
    expiresAt: new Date(Date.parse(now) + validDays * 86_400_000).toISOString(),
    mods: catalog.mods.map((m) => ({
      ...m,
      versions: m.versions.map(({ yanked: _old, ...v }) => (yanked.has(`${m.id}@${v.version}`) ? { ...v, yanked: true } : v)),
    })),
  };
  const problems = validate(catalog);
  if (problems.length > 0) {
    throw new Error("catalog invalid:\n  " + problems.join("\n  "));
  }
  const bytes = serialize(catalog);
  writeFileSync(ensureDir(catalogFile), bytes);
  writeFileSync(join(options.outDir, SIGNATURE_PATH), signBytes(bytes, options.privateKeyPem));
  return catalog;
}

function writeImmutable(file: string, data: Buffer): void {
  if (existsSync(file)) {
    if (!readFileSync(file).equals(data)) {
      throw new Error(`${file} already exists with different content (releases are immutable)`);
    }
    return;
  }
  writeFileSync(ensureDir(file), data);
}

function ensureDir(file: string): string {
  mkdirSync(dirname(file), { recursive: true });
  return file;
}
