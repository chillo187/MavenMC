// Calls into the Rust core (src-tauri/src/lib.rs). Outside Tauri (plain browser during UI work) the calls
// fall back to defaults so the UI can still be viewed.
import { invoke } from "@tauri-apps/api/core";

export interface Settings {
  catalogUrl: string;
  offlineName: string;
  maxMemoryMb: number;
}

const inTauri = "__TAURI_INTERNALS__" in window;

export async function getSettings(): Promise<Settings> {
  return inTauri ? invoke<Settings>("get_settings") : { catalogUrl: "http://127.0.0.1:8080", offlineName: "Tester", maxMemoryMb: 4096 };
}

export async function saveSettings(settings: Settings): Promise<Settings> {
  return inTauri ? invoke<Settings>("save_settings", { settings }) : settings;
}

export async function appVersion(): Promise<string> {
  return inTauri ? invoke<string>("app_version") : "dev";
}

export interface Dependency {
  id: string;
  kind: string;
  range: string;
}

export interface ModVersion {
  version: string;
  minecraft: string;
  channel: string;
  releasedAt: string;
  yanked: boolean;
  size: number;
  dependencies: Dependency[];
}

export interface CatalogMod {
  id: string;
  name: string;
  description: string;
  icon: string | null;
  versions: ModVersion[];
}

export interface CatalogView {
  source: "server" | "offline";
  offlineReason: string | null;
  sequence: number;
  expiresAt: string;
  mods: CatalogMod[];
}

const sample: CatalogView = {
  source: "server",
  offlineReason: null,
  sequence: 1,
  expiresAt: "2027-01-01T00:00:00Z",
  mods: [
    {
      id: "true_timber",
      name: "True Timber",
      description: "Ganze Bäume auf einmal fällen.",
      icon: null,
      versions: [{ version: "0.1.0+mc26.3", minecraft: "26.3", channel: "internal", releasedAt: "2026-12-02T12:00:00Z", yanked: false, size: 90000, dependencies: [{ id: "fabric-api", kind: "depends", range: "*" }] }],
    },
  ],
};

/** Downloads and verifies the catalog in the Rust core; throws a German error text when refused. */
export async function loadCatalog(): Promise<CatalogView> {
  return inTauri ? invoke<CatalogView>("load_catalog") : sample;
}

export interface InstalledMod {
  id: string;
  name: string;
  version: string;
  fileName: string;
  size: number;
  sha512: string;
  explicit: boolean;
}

export interface Instance {
  id: string;
  name: string;
  minecraft: string;
  loader: string;
  createdAt: string;
  mods: InstalledMod[];
}

let browserInstances: Instance[] = [];

function browserInstance(name: string, mods: string[]): Instance {
  return {
    id: name.toLowerCase().replace(/[^a-z0-9]+/g, "-") || "modpack",
    name,
    minecraft: "26.3",
    loader: "fabric",
    createdAt: new Date().toISOString(),
    mods: mods.map((id) => ({ id, name: id, version: "dev", fileName: `${id}.jar`, size: 0, sha512: "", explicit: true })),
  };
}

export async function listInstances(): Promise<Instance[]> {
  return inTauri ? invoke<Instance[]>("list_instances") : browserInstances;
}

export async function createInstance(name: string, mods: string[]): Promise<Instance> {
  if (inTauri) return invoke<Instance>("create_instance", { name, mods });
  const created = browserInstance(name, mods);
  browserInstances = [...browserInstances, created];
  return created;
}

export async function renameInstance(id: string, name: string): Promise<Instance> {
  if (inTauri) return invoke<Instance>("rename_instance", { id, name });
  browserInstances = browserInstances.map((i) => (i.id === id ? { ...i, name } : i));
  return browserInstances.find((i) => i.id === id)!;
}

export async function deleteInstance(id: string): Promise<void> {
  if (inTauri) return invoke<void>("delete_instance", { id });
  browserInstances = browserInstances.filter((i) => i.id !== id);
}

export async function setInstanceMods(id: string, mods: string[]): Promise<Instance> {
  if (inTauri) return invoke<Instance>("set_instance_mods", { id, mods });
  browserInstances = browserInstances.map((i) => (i.id === id ? browserInstance(i.name, mods) : i));
  return browserInstances.find((i) => i.id === id)!;
}

export interface GameStatus {
  versions: { minecraft: string; fabricLoader: string; fabricApi: string; java: number };
  installed: boolean;
  installing: boolean;
}

export interface InstallProgress {
  filesDone: number;
  filesTotal: number;
  bytesDone: number;
  bytesTotal: number;
}

export async function gameStatus(): Promise<GameStatus> {
  if (inTauri) return invoke<GameStatus>("game_status");
  return { versions: { minecraft: "26.3", fabricLoader: "0.20.1", fabricApi: "0.168.0+26.3", java: 25 }, installed: false, installing: false };
}

/** Installs Minecraft, Java, Fabric Loader and Fabric API; `onProgress` receives updates while it runs. */
export async function installGame(onProgress: (p: InstallProgress) => void): Promise<void> {
  if (!inTauri) {
    for (let i = 1; i <= 10; i++) {
      await new Promise((r) => setTimeout(r, 150));
      onProgress({ filesDone: i * 100, filesTotal: 1000, bytesDone: i * 50e6, bytesTotal: 500e6 });
    }
    return;
  }
  const { listen } = await import("@tauri-apps/api/event");
  const stop = await listen<InstallProgress>("game-install-progress", (event) => onProgress(event.payload));
  try {
    await invoke<void>("install_game");
  } finally {
    stop();
  }
}

export interface BuildInfo {
  version: string;
  offlineTestMode: boolean;
}

export async function buildInfo(): Promise<BuildInfo> {
  return inTauri ? invoke<BuildInfo>("build_info") : { version: "dev", offlineTestMode: true };
}

export interface GameStateEvent {
  id: string;
  state: "installing" | "starting" | "running" | "exited";
  code: number | null;
  crashed: boolean;
  crashReport: string | null;
}

export interface GameLogEvent {
  id: string;
  line: string;
}

export async function launchInstance(id: string): Promise<void> {
  if (inTauri) return invoke<void>("launch_instance", { id });
}

export async function stopInstance(id: string): Promise<void> {
  if (inTauri) return invoke<void>("stop_instance", { id });
}

export async function runningInstances(): Promise<string[]> {
  return inTauri ? invoke<string[]>("running_instances") : [];
}

/** Subscribes to game events; returns a function that unsubscribes. */
export async function onGameEvents(onState: (e: GameStateEvent) => void, onLog: (e: GameLogEvent) => void): Promise<() => void> {
  if (!inTauri) return () => {};
  const { listen } = await import("@tauri-apps/api/event");
  const stopState = await listen<GameStateEvent>("game-state", (e) => onState(e.payload));
  const stopLog = await listen<GameLogEvent>("game-log", (e) => onLog(e.payload));
  return () => {
    stopState();
    stopLog();
  };
}
