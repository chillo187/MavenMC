/** Reads the Fabric metadata (fabric.mod.json) and icon of a mod jar. */
import { readEntry } from "./zip.ts";
import type { CatalogDependency, DependencyKind } from "./catalog.ts";

export interface ModMetadata {
  id: string;
  version: string;
  name: string;
  description: string;
  minecraft: string;
  dependencies: CatalogDependency[];
  icon?: { name: string; data: Buffer };
}

const KINDS: Record<string, DependencyKind> = {
  depends: "required",
  recommends: "recommended",
  suggests: "suggested",
  conflicts: "conflicts",
  breaks: "breaks",
};

export function readModMetadata(jar: Buffer): ModMetadata {
  const raw = readEntry(jar, "fabric.mod.json");
  if (!raw) {
    throw new Error("fabric.mod.json not found – not a Fabric mod jar");
  }
  const json = JSON.parse(raw.toString("utf8"));
  if (typeof json.id !== "string" || typeof json.version !== "string") {
    throw new Error("fabric.mod.json needs string 'id' and 'version'");
  }
  if (json.version.includes("${")) {
    throw new Error(`unexpanded version '${json.version}' – use the built jar, not the sources`);
  }
  const dependencies: CatalogDependency[] = [];
  for (const [key, kind] of Object.entries(KINDS)) {
    for (const [id, range] of Object.entries(json[key] ?? {})) {
      dependencies.push({ id, kind, range: Array.isArray(range) ? range.join(" || ") : String(range) });
    }
  }
  const minecraftRange = (json.depends?.minecraft ?? "") as string | string[];
  const minecraft = String(Array.isArray(minecraftRange) ? minecraftRange[0] : minecraftRange).replace(/^[~^>=<]+/, "") || "unknown";
  let icon: ModMetadata["icon"];
  if (typeof json.icon === "string") {
    const data = readEntry(jar, json.icon);
    if (data) {
      icon = { name: json.icon.split("/").pop() ?? "icon.png", data };
    }
  }
  return {
    id: json.id,
    version: json.version,
    name: typeof json.name === "string" ? json.name : json.id,
    description: typeof json.description === "string" ? json.description : "",
    minecraft,
    dependencies,
    icon,
  };
}
