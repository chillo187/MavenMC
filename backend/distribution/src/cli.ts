/**
 * MavenMC distribution CLI.
 *
 *   node src/cli.ts keygen  --out <dir>
 *   node src/cli.ts pubkey  --key <private.pem>                       (prints the matching public key)
 *   node src/cli.ts publish --jars <dir> --out <publish dir> --key <private.pem> [--channel internal|beta|release]
 *                           [--valid-days 30] [--released-at <map.json>] [--yanked <yanked.txt>]
 *   node src/cli.ts verify  (--dir <publish dir> | --url <base url>) --pubkey <public.pem> [--min-sequence <n>]
 *   node src/cli.ts serve   --dir <publish dir> [--port 8080] [--host 127.0.0.1]
 */
import { existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { join } from "node:path";
import { publish } from "./publish.ts";
import { serve } from "./server.ts";
import { generateKeyPair, publicKeyOf } from "./signing.ts";
import { httpFetcher, localFetcher, verifyBundle } from "./verify.ts";

function args(): Map<string, string> {
  const map = new Map<string, string>();
  const list = process.argv.slice(3);
  for (let i = 0; i < list.length; i += 2) {
    map.set(list[i].replace(/^--/, ""), list[i + 1]);
  }
  return map;
}

/** Non-empty lines without comments ("#"). */
function readList(file: string): string[] {
  return readFileSync(file, "utf8")
    .split("\n")
    .map((line) => line.replace(/#.*/, "").trim())
    .filter((line) => line.length > 0);
}

function required(map: Map<string, string>, name: string): string {
  const value = map.get(name);
  if (!value) {
    console.error(`missing --${name}`);
    process.exit(2);
  }
  return value;
}

const command = process.argv[2];
const options = args();
if (command === "keygen") {
  const out = required(options, "out");
  const privateFile = join(out, "catalog-signing.private.pem");
  if (existsSync(privateFile)) {
    console.error(`${privateFile} exists – refusing to overwrite a signing key`);
    process.exit(1);
  }
  mkdirSync(out, { recursive: true });
  const keys = generateKeyPair();
  writeFileSync(privateFile, keys.privatePem, { mode: 0o600 });
  writeFileSync(join(out, "catalog-signing.public.pem"), keys.publicPem);
  console.log(`keys written to ${out} (keep the private key secret)`);
} else if (command === "pubkey") {
  process.stdout.write(publicKeyOf(readFileSync(required(options, "key"), "utf8")));
} else if (command === "publish") {
  const channel = options.get("channel") ?? "internal";
  if (!["internal", "beta", "release"].includes(channel)) {
    console.error(`unknown channel '${channel}'`);
    process.exit(2);
  }
  const catalog = publish({
    jarsDir: required(options, "jars"),
    outDir: required(options, "out"),
    privateKeyPem: readFileSync(required(options, "key"), "utf8"),
    channel: channel as "internal" | "beta" | "release",
    validDays: options.has("valid-days") ? Number(options.get("valid-days")) : undefined,
    releasedAt: options.has("released-at") ? JSON.parse(readFileSync(options.get("released-at")!, "utf8")) : undefined,
    yanked: options.has("yanked") ? readList(options.get("yanked")!) : undefined,
  });
  const versions = catalog.mods.reduce((n, m) => n + m.versions.length, 0);
  console.log(
    `catalog: ${catalog.mods.length} mods, ${versions} versions, sequence ${catalog.sequence}, expires ${catalog.expiresAt}`,
  );
} else if (command === "verify") {
  const fetcher = options.has("url") ? httpFetcher(options.get("url")!) : localFetcher(required(options, "dir"));
  const result = await verifyBundle(fetcher, readFileSync(required(options, "pubkey"), "utf8"), {
    minSequence: options.has("min-sequence") ? Number(options.get("min-sequence")) : undefined,
  });
  if (result.ok) {
    console.log(`[distribution] verify OK: signature valid, ${result.filesChecked} files checked`);
  } else {
    console.error("verify FAILED:\n  " + result.problems.join("\n  "));
    process.exit(1);
  }
} else if (command === "serve") {
  const dir = required(options, "dir");
  if (!existsSync(join(dir, "catalog", "v1", "index.json"))) {
    console.error(`[distribution] no catalog found in '${dir}' (expected ${join(dir, "catalog", "v1", "index.json")}).`);
    console.error("Unzip the 'distribution-bundle' artifact into this folder first.");
    process.exit(1);
  }
  const { url } = await serve({
    dir,
    port: Number(options.get("port") ?? 8080),
    host: options.get("host") ?? "127.0.0.1",
  });
  console.log(`[distribution] serving on ${url} (Ctrl+C to stop)`);
} else {
  console.error("usage: keygen | pubkey | publish | verify | serve (see src/cli.ts)");
  process.exit(2);
}
