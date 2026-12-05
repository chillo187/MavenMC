/**
 * Verifies a publish bundle the way the launcher will: signature of the catalog first, then size and SHA-512
 * of every referenced file. Works on a local directory or over HTTP (the deployed server).
 */
import { readFileSync } from "node:fs";
import { join } from "node:path";
import { CATALOG_PATH, SIGNATURE_PATH, validate, type Catalog } from "./catalog.ts";
import { sha512Hex, verifyBytes } from "./signing.ts";

export type Fetcher = (path: string) => Promise<Buffer>;

export function localFetcher(root: string): Fetcher {
  return async (path) => readFileSync(join(root, path));
}

export function httpFetcher(baseUrl: string): Fetcher {
  const base = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
  return async (path) => {
    const response = await fetch(new URL(path, base), { signal: AbortSignal.timeout(60_000) });
    if (!response.ok) {
      throw new Error(`${response.status} for ${path}`);
    }
    return Buffer.from(await response.arrayBuffer());
  };
}

export interface VerifyResult {
  ok: boolean;
  problems: string[];
  catalog?: Catalog;
  filesChecked: number;
}

export interface VerifyOptions {
  /** Current time (default: now). The catalog is refused after its expiresAt. */
  now?: string;
  /** Highest sequence the client accepted before; a lower one is refused (replay protection). */
  minSequence?: number;
}

export async function verifyBundle(
  fetchFile: Fetcher,
  publicKeyPem: string,
  options: VerifyOptions = {},
): Promise<VerifyResult> {
  const problems: string[] = [];
  const bytes = await fetchFile(CATALOG_PATH);
  const signature = (await fetchFile(SIGNATURE_PATH)).toString("utf8");
  if (!verifyBytes(bytes, signature, publicKeyPem)) {
    return { ok: false, problems: ["catalog signature is invalid"], filesChecked: 0 };
  }
  const catalog: Catalog = JSON.parse(bytes.toString("utf8"));
  problems.push(...validate(catalog));
  const now = Date.parse(options.now ?? new Date().toISOString());
  if (Date.parse(catalog.expiresAt) <= now) {
    problems.push(`catalog expired at ${catalog.expiresAt}`);
  }
  if (options.minSequence !== undefined && !(catalog.sequence >= options.minSequence)) {
    problems.push(`catalog sequence ${catalog.sequence} is older than ${options.minSequence} (replayed catalog)`);
  }
  let filesChecked = 0;
  for (const mod of catalog.mods) {
    const files = [...mod.versions.map((v) => v.file), ...(mod.icon ? [mod.icon] : [])];
    for (const file of files) {
      try {
        const data = await fetchFile(file.path);
        if (data.length !== file.size) problems.push(`${file.path}: size ${data.length} != ${file.size}`);
        if (sha512Hex(data) !== file.sha512) problems.push(`${file.path}: SHA-512 mismatch`);
        filesChecked++;
      } catch (error) {
        problems.push(`${file.path}: ${(error as Error).message}`);
      }
    }
  }
  return { ok: problems.length === 0, problems, catalog, filesChecked };
}
