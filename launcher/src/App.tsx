import { useState, type ReactNode } from "react";
import { DownloadIcon, LibraryIcon, LogoIcon, SearchIcon, SettingsIcon } from "./icons";
import { GameView } from "./GameView";
import { GameConsole } from "./games";
import { ModsView } from "./ModsView";
import { MyPacksView } from "./MyPacksView";
import { SettingsView } from "./SettingsView";

type Tab = "myPacks" | "mods" | "modpacks" | "servers" | "community";
type View = "library" | "downloads" | "settings";

const TABS: { id: Tab; label: string; soon?: boolean }[] = [
  { id: "myPacks", label: "Meine Modpacks" },
  { id: "mods", label: "Mods" },
  { id: "modpacks", label: "Modpacks", soon: true },
  { id: "servers", label: "Server", soon: true },
  { id: "community", label: "Community", soon: true },
];

export function App() {
  const [view, setView] = useState<View>("library");
  const [tab, setTab] = useState<Tab>("myPacks");
  const [query, setQuery] = useState("");

  return (
    <div className="shell">
      <nav className="rail" aria-label="Hauptnavigation">
        <div className="logo" role="img" aria-label="MavenMC"><LogoIcon /></div>
        <RailButton label="Bibliothek" active={view === "library"} onClick={() => setView("library")}><LibraryIcon /></RailButton>
        <RailButton label="Downloads" active={view === "downloads"} onClick={() => setView("downloads")}><DownloadIcon /></RailButton>
        <div className="spacer" />
        <RailButton label="Einstellungen" active={view === "settings"} onClick={() => setView("settings")}><SettingsIcon /></RailButton>
        <button className="account" disabled title="Microsoft-Anmeldung folgt in Paket 4.7" aria-label="Microsoft-Konto (folgt)">?</button>
      </nav>

      <main className="main">
        <header className="header">
          <div className="topline">
            <div className="brand">Maven<span>MC</span></div>
            <label className="search">
              <SearchIcon />
              <input
                aria-label="Suche"
                placeholder="Mods durchsuchen …"
                value={query}
                onChange={(e) => {
                  setQuery(e.target.value);
                  setView("library");
                  setTab("mods");
                }}
              />
            </label>
          </div>
          {view === "library" && (
            <div className="tabs" role="tablist">
              {TABS.map((t) => (
                <button key={t.id} role="tab" aria-selected={tab === t.id} className={tab === t.id ? "tab active" : "tab"} onClick={() => setTab(t.id)}>
                  {t.label}
                  {t.soon && <span className="soon">bald</span>}
                </button>
              ))}
            </div>
          )}
        </header>
        <section className="content">
          {view === "settings" && <SettingsView />}
          {view === "downloads" && <GameView />}
          {view === "library" && <LibraryTab tab={tab} query={query} />}
        </section>
        <GameConsole />
        <footer className="statusbar">
          <span>Minecraft 26.3 · Fabric</span>
          <span>Nicht angemeldet · Testmodus (offline, nur Einzelspieler)</span>
        </footer>
      </main>
    </div>
  );
}

function RailButton(props: { label: string; active: boolean; onClick: () => void; children: ReactNode }) {
  return (
    <button className={props.active ? "rail-btn active" : "rail-btn"} aria-label={props.label} title={props.label} onClick={props.onClick}>
      {props.children}
    </button>
  );
}

function LibraryTab({ tab, query }: { tab: Tab; query: string }) {
  switch (tab) {
    case "myPacks":
      return <MyPacksView />;
    case "mods":
      return <ModsView query={query} />;
    case "modpacks":
      return <Empty title="Modpacks" text="Fertige und Community-Modpacks kommen in Phase 5." />;
    case "servers":
      return <Empty title="Server" text="Unsere eigenen Server kommen ab Phase 6." />;
    case "community":
      return <Empty title="Community" text="Kommt später." />;
  }
}

function Empty({ title, text }: { title: string; text: string }) {
  return (
    <div className="empty">
      <h2>{title}</h2>
      <p>{text}</p>
    </div>
  );
}
