import { strict as assert } from "node:assert";
import { cpSync, existsSync, mkdtempSync, readFileSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { test } from "node:test";
import { addVersion, CATALOG_PATH, emptyCatalog, SIGNATURE_PATH, validate } from "../src/catalog.ts";
import { readModMetadata } from "../src/modmeta.ts";
import { publish } from "../src/publish.ts";
import { generateKeyPair, publicKeyOf, sha512Hex, signBytes, verifyBytes } from "../src/signing.ts";
import { serve } from "../src/server.ts";
import { httpFetcher, localFetcher, verifyBundle } from "../src/verify.ts";

const FIXTURES = new URL("./fixtures/", import.meta.url).pathname;
const JAR = "true_example-1.0.0+mc26.3.jar";

function setup() {
  const dir = mkdtempSync(join(tmpdir(), "mavenmc-dist-"));
  const jars = join(dir, "jars");
  cpSync(FIXTURES, jars, { recursive: true });
  return { dir, jars, out: join(dir, "publish"), keys: generateKeyPair() };
}

test("reads Fabric metadata, dependencies and icon from a jar", () => {
  const meta = readModMetadata(readFileSync(join(FIXTURES, JAR)));
  assert.equal(meta.id, "true_example");
  assert.equal(meta.version, "1.0.0+mc26.3");
  assert.equal(meta.minecraft, "26.3");
  assert.deepEqual(meta.dependencies.find((d) => d.id === "true_core"), { id: "true_core", kind: "required", range: ">=0.1.0" });
  assert.deepEqual(meta.dependencies.find((d) => d.id === "true_modmenu"), { id: "true_modmenu", kind: "suggested", range: "*" });
  assert.equal(meta.icon?.name, "icon.png");
});

test("libraries bundled inside the jar are no dependencies", () => {
  const jar = readFileSync(new URL("./fixtures-bundled/true_bundled-1.0.0+mc26.3.jar", import.meta.url).pathname);
  const meta = readModMetadata(jar);
  assert.equal(meta.dependencies.find((d) => d.id === "example_library"), undefined);
  assert.deepEqual(meta.dependencies.find((d) => d.id === "fabric-api"), { id: "fabric-api", kind: "required", range: "*" });
  assert.deepEqual(meta.dependencies.find((d) => d.id === "bendable_cuboids"), { id: "bendable_cuboids", kind: "recommended", range: ">=2.1.0" });
});

test("signatures verify and detect changes", () => {
  const keys = generateKeyPair();
  const data = Buffer.from("catalog");
  const signature = signBytes(data, keys.privatePem);
  assert.ok(verifyBytes(data, signature, keys.publicPem));
  assert.ok(!verifyBytes(Buffer.from("catalog!"), signature, keys.publicPem));
  assert.ok(!verifyBytes(data, signature, generateKeyPair().publicPem), "other key must fail");
});

test("publish creates a signed bundle that verifies", async () => {
  const { jars, out, keys } = setup();
  const catalog = publish({ jarsDir: jars, outDir: out, privateKeyPem: keys.privatePem, channel: "internal", now: "2026-12-02T22:00:00Z" });

  assert.equal(catalog.mods.length, 1);
  assert.equal(catalog.mods[0].versions[0].file.path, `files/true_example/1.0.0+mc26.3/${JAR}`);
  assert.equal(catalog.mods[0].icon?.path, "files/true_example/icon.png");
  const result = await verifyBundle(localFetcher(out), keys.publicPem);
  assert.deepEqual(result.problems, []);
  assert.equal(result.filesChecked, 2);
});

test("publishing again is idempotent and keeps older versions", () => {
  const { jars, out, keys } = setup();
  publish({ jarsDir: jars, outDir: out, privateKeyPem: keys.privatePem, channel: "internal", now: "2026-12-02T22:00:00Z" });
  const again = publish({ jarsDir: jars, outDir: out, privateKeyPem: keys.privatePem, channel: "internal", now: "2026-12-03T10:00:00Z" });
  assert.equal(again.mods[0].versions.length, 1);
});

test("tampered files and catalogs are rejected", async () => {
  const { jars, out, keys } = setup();
  publish({ jarsDir: jars, outDir: out, privateKeyPem: keys.privatePem, channel: "internal" });

  const jarPath = join(out, "files/true_example/1.0.0+mc26.3", JAR);
  const jar = readFileSync(jarPath);
  jar[jar.length - 30] ^= 0xff;
  writeFileSync(jarPath, jar);
  const fileTampered = await verifyBundle(localFetcher(out), keys.publicPem);
  assert.ok(!fileTampered.ok);
  assert.match(fileTampered.problems.join("\n"), /SHA-512 mismatch/);

  const catalogPath = join(out, CATALOG_PATH);
  writeFileSync(catalogPath, readFileSync(catalogPath, "utf8").replace("Test fixture.", "Evil."));
  const catalogTampered = await verifyBundle(localFetcher(out), keys.publicPem);
  assert.deepEqual(catalogTampered.problems, ["catalog signature is invalid"]);
  assert.ok(readFileSync(join(out, SIGNATURE_PATH), "utf8").length > 0);
});

test("released versions are immutable", () => {
  const base = emptyCatalog("2026-12-02T00:00:00Z");
  const mod = { id: "true_x", name: "X", description: "" };
  const version = (sha: string) => ({
    version: "1.0.0", minecraft: "26.3", loader: "fabric" as const, channel: "internal" as const, releasedAt: "2026-12-02T00:00:00Z",
    file: { path: "files/true_x/1.0.0/x.jar", size: 1, sha512: sha.repeat(128) }, dependencies: [],
  });
  const first = addVersion(base, mod, version("a"));
  assert.throws(() => addVersion(first, mod, version("b")), /immutable/);
});

test("validation rejects unsafe paths and bad hashes", () => {
  const catalog = emptyCatalog("now");
  catalog.mods.push({
    id: "true_x", name: "X", description: "",
    versions: [{ version: "1", minecraft: "26.3", loader: "fabric", channel: "internal", releasedAt: "now",
      file: { path: "files/../../etc/passwd", size: 1, sha512: "zz" }, dependencies: [] }],
  });
  const problems = validate(catalog).join("\n");
  assert.match(problems, /unsafe path/);
  assert.match(problems, /invalid sha512/);
  assert.equal(sha512Hex(Buffer.from("")).length, 128);
});

test("local server serves the bundle with the agreed URLs and headers", async () => {
  const { jars, out, keys } = setup();
  publish({ jarsDir: jars, outDir: out, privateKeyPem: keys.privatePem, channel: "internal" });
  writeFileSync(join(out, "..", "secret.txt"), "outside the bundle");
  const { server, url } = await serve({ dir: out, port: 0 });
  try {
    const health = await fetch(`${url}/health`);
    assert.equal(health.status, 200);
    const catalog = await fetch(`${url}/${CATALOG_PATH}`);
    assert.equal(catalog.status, 200);
    assert.equal(catalog.headers.get("cache-control"), "no-cache");
    assert.equal(catalog.headers.get("x-content-type-options"), "nosniff");
    const mod = (await catalog.json()).mods[0];
    const jar = await fetch(`${url}/${mod.versions[0].file.path}`);
    assert.equal(jar.status, 200);
    assert.match(jar.headers.get("cache-control") ?? "", /immutable/);
    await jar.arrayBuffer();
    assert.equal((await fetch(`${url}/`)).status, 404, "no listing");
    assert.equal((await fetch(`${url}/files/`)).status, 404, "no directory listing");
    assert.equal((await fetch(`${url}/files/..%2F..%2Fsecret.txt`)).status, 404, "no path traversal");
    assert.equal((await fetch(`${url}/${CATALOG_PATH}`, { method: "POST" })).status, 405);
    const result = await verifyBundle(httpFetcher(url), keys.publicPem);
    assert.ok(result.ok, result.problems.join("; "));
  } finally {
    server.close();
  }
});

test("catalog expires and old catalogs are refused (replay protection)", async () => {
  const { jars, out, keys } = setup();
  const first = publish({ jarsDir: jars, outDir: out, privateKeyPem: keys.privatePem, channel: "internal", now: "2026-12-01T00:00:00.000Z", validDays: 30 });
  assert.equal(first.expiresAt, "2026-12-31T00:00:00.000Z");
  const fetcher = localFetcher(out);
  assert.ok((await verifyBundle(fetcher, keys.publicPem, { now: "2026-12-30T00:00:00.000Z" })).ok);
  const expired = await verifyBundle(fetcher, keys.publicPem, { now: "2026-12-31T00:00:01.000Z" });
  assert.ok(!expired.ok && expired.problems.some((p) => p.includes("expired")));

  const oldBytes = readFileSync(join(out, CATALOG_PATH));
  const oldSig = readFileSync(join(out, SIGNATURE_PATH));
  // Same "now" as before: the sequence must still increase.
  const second = publish({ jarsDir: jars, outDir: out, privateKeyPem: keys.privatePem, channel: "internal", now: "2026-12-01T00:00:00.000Z" });
  assert.ok(second.sequence > first.sequence);
  // An attacker serves the older, validly signed catalog again: a client that saw the newer one refuses it.
  writeFileSync(join(out, CATALOG_PATH), oldBytes);
  writeFileSync(join(out, SIGNATURE_PATH), oldSig);
  const now = "2026-12-02T00:00:00.000Z";
  assert.ok((await verifyBundle(fetcher, keys.publicPem, { now })).ok, "signature itself is still valid");
  const replay = await verifyBundle(fetcher, keys.publicPem, { now, minSequence: second.sequence });
  assert.ok(!replay.ok && replay.problems.some((p) => p.includes("replayed")));
});

test("yanked versions are marked, release times are taken from the release", () => {
  const { jars, out, keys } = setup();
  const catalog = publish({
    jarsDir: jars, outDir: out, privateKeyPem: keys.privatePem, channel: "internal",
    releasedAt: { [JAR]: "2026-11-30T12:00:00Z" }, yanked: ["true_example@1.0.0+mc26.3"],
  });
  const version = catalog.mods[0].versions[0];
  assert.equal(version.releasedAt, "2026-11-30T12:00:00Z");
  assert.equal(version.yanked, true);
  // Un-yank: the list is the source of truth on every run.
  const again = publish({ jarsDir: jars, outDir: out, privateKeyPem: keys.privatePem, channel: "internal" });
  assert.equal(again.mods[0].versions[0].yanked, undefined);
  assert.throws(() => publish({ jarsDir: jars, outDir: out, privateKeyPem: keys.privatePem, channel: "internal", yanked: ["true_example@9.9.9"] }), /matches no published version/);
});

test("the public key can be derived from the signing key", () => {
  const keys = generateKeyPair();
  assert.equal(publicKeyOf(keys.privatePem), keys.publicPem);
});

test("jars with unsafe ids or versions are refused before anything is written", () => {
  const { dir, keys } = setup();
  const out = join(dir, "publish-unsafe");
  const jars = new URL("./fixtures-unsafe/", import.meta.url).pathname;
  assert.throws(() => publish({ jarsDir: jars, outDir: out, privateKeyPem: keys.privatePem, channel: "internal" }), /unsafe/);
  assert.ok(!existsSync(join(dir, "escaped")) && !existsSync(out), "nothing written");
});
