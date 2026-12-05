/**
 * Catalog format v1 – the contract between the distribution side and the MavenMC Launcher.
 *
 * All paths are relative to the catalog root, so the same bundle works on localhost, on our own server
 * behind a domain, or behind a CDN without changes (base URL is client configuration).
 */
export const CATALOG_SCHEMA_VERSION = 1;
export const CATALOG_PATH = "catalog/v1/index.json";
export const SIGNATURE_PATH = "catalog/v1/index.json.sig";

export type DependencyKind = "required" | "recommended" | "suggested" | "conflicts" | "breaks";

export interface CatalogFile {
  /** Path relative to the catalog root, e.g. "files/true_timber/0.1.0+mc26.3/true_timber-0.1.0+mc26.3.jar". */
  path: string;
  size: number;
  /** Lower-case hex SHA-512 of the file. */
  sha512: string;
}

export interface CatalogDependency {
  id: string;
  kind: DependencyKind;
  /** Version range as written in fabric.mod.json (string or list joined by " || "). */
  range: string;
}

export interface CatalogVersion {
  /** Full version, e.g. "0.1.0+mc26.3". */
  version: string;
  minecraft: string;
  loader: "fabric";
  channel: "internal" | "beta" | "release";
  releasedAt: string;
  file: CatalogFile;
  dependencies: CatalogDependency[];
  /** Withdrawn (rollback): the file stays downloadable for existing installs, but is never offered for new ones. */
  yanked?: boolean;
}

export interface CatalogMod {
  id: string;
  name: string;
  description: string;
  icon?: CatalogFile;
  /** Newest first. */
  versions: CatalogVersion[];
}

export interface Catalog {
  schemaVersion: number;
  /**
   * Increases with every published catalog. Clients remember the highest value they accepted and refuse a
   * lower one, so an attacker cannot serve an old (validly signed) catalog again (replay/rollback protection).
   */
  sequence: number;
  generatedAt: string;
  /** Clients refuse the catalog after this time (protection against serving a stale catalog forever). */
  expiresAt: string;
  mods: CatalogMod[];
}

export function emptyCatalog(now: string): Catalog {
  return { schemaVersion: CATALOG_SCHEMA_VERSION, sequence: 0, generatedAt: now, expiresAt: now, mods: [] };
}

/** Next sequence: strictly greater than the previous one and at least the current time in seconds. */
export function nextSequence(previous: number, now: string): number {
  return Math.max(previous + 1, Math.floor(Date.parse(now) / 1000));
}

/**
 * Adds a version to the catalog (or replaces the mod metadata). Publishing the same version again with a
 * different file is refused: released files are immutable.
 */
export function addVersion(catalog: Catalog, mod: Omit<CatalogMod, "versions">, version: CatalogVersion): Catalog {
  const mods = catalog.mods.map((m) => ({ ...m, versions: [...m.versions] }));
  let entry = mods.find((m) => m.id === mod.id);
  if (!entry) {
    entry = { ...mod, versions: [] };
    mods.push(entry);
  } else {
    entry.name = mod.name;
    entry.description = mod.description;
    entry.icon = mod.icon ?? entry.icon;
  }
  const existing = entry.versions.find((v) => v.version === version.version);
  if (existing) {
    if (existing.file.sha512 !== version.file.sha512) {
      throw new Error(`${mod.id} ${version.version} is already published with a different file (releases are immutable)`);
    }
    return { ...catalog, mods: sortMods(mods) };
  }
  entry.versions.push(version);
  entry.versions.sort((a, b) => b.releasedAt.localeCompare(a.releasedAt) || b.version.localeCompare(a.version));
  return { ...catalog, mods: sortMods(mods) };
}

function sortMods(mods: CatalogMod[]): CatalogMod[] {
  return mods.sort((a, b) => a.id.localeCompare(b.id));
}

const SAFE_PATH = /^files\/[a-z0-9_.+-]+(\/[A-Za-z0-9_.+-]+)+$/;
const HEX512 = /^[0-9a-f]{128}$/;

/** True for a relative bundle path below files/ without "..", absolute parts or unusual characters. */
export function isSafePath(path: string): boolean {
  return SAFE_PATH.test(path) && !path.split("/").some((part) => part === "." || part === "..");
}

/** Structural validation; returns a list of problems (empty = valid). */
export function validate(catalog: Catalog): string[] {
  const problems: string[] = [];
  if (catalog.schemaVersion !== CATALOG_SCHEMA_VERSION) {
    problems.push(`unsupported schemaVersion ${catalog.schemaVersion}`);
  }
  if (!Number.isSafeInteger(catalog.sequence) || catalog.sequence <= 0) problems.push("invalid sequence");
  if (Number.isNaN(Date.parse(catalog.expiresAt)) || Number.isNaN(Date.parse(catalog.generatedAt))) {
    problems.push("invalid generatedAt/expiresAt");
  } else if (Date.parse(catalog.expiresAt) <= Date.parse(catalog.generatedAt)) {
    problems.push("expiresAt must be after generatedAt");
  }
  const ids = new Set<string>();
  for (const mod of catalog.mods ?? []) {
    if (!/^[a-z][a-z0-9_-]{1,63}$/.test(mod.id)) problems.push(`invalid mod id '${mod.id}'`);
    if (ids.has(mod.id)) problems.push(`duplicate mod id '${mod.id}'`);
    ids.add(mod.id);
    const files = [...mod.versions.map((v) => v.file), ...(mod.icon ? [mod.icon] : [])];
    for (const file of files) {
      if (!isSafePath(file.path)) problems.push(`${mod.id}: unsafe path '${file.path}'`);
      if (!HEX512.test(file.sha512)) problems.push(`${mod.id}: invalid sha512 for '${file.path}'`);
      if (!Number.isInteger(file.size) || file.size <= 0) problems.push(`${mod.id}: invalid size for '${file.path}'`);
    }
    const versions = new Set<string>();
    for (const v of mod.versions) {
      if (versions.has(v.version)) problems.push(`${mod.id}: duplicate version ${v.version}`);
      versions.add(v.version);
    }
  }
  return problems;
}

/** Stable, pretty JSON (the exact bytes that are signed). */
export function serialize(catalog: Catalog): Buffer {
  return Buffer.from(JSON.stringify(catalog, null, 2) + "\n", "utf8");
}
