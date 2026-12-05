import { useEffect, useState, type FormEvent } from "react";
import {
  createInstance,
  deleteInstance,
  listInstances,
  loadCatalog,
  renameInstance,
  setInstanceMods,
  type CatalogMod,
  type Instance,
} from "./api";
import { useGames } from "./games";
import { LogoIcon } from "./icons";

/** "Meine Modpacks": isolated game folders with their own True mods (package 4.4). */
export function MyPacksView() {
  const [instances, setInstances] = useState<Instance[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [creating, setCreating] = useState(false);
  const [open, setOpen] = useState<Instance | null>(null);
  const games = useGames();

  function refresh() {
    listInstances().then(setInstances).catch((e) => setError(String(e)));
  }
  useEffect(refresh, []);

  return (
    <div className="fade">
      <div className="toolbar">
        <button className="primary" onClick={() => setCreating(true)}>+ Modpack erstellen</button>
        <button className="secondary" disabled title="Kommt später">Importieren</button>
        <div className="spacer" />
        {instances && instances.length > 0 && <span className="muted">{instances.length} Modpack{instances.length === 1 ? "" : "s"}</span>}
      </div>
      {error && <p className="error" role="alert">{error}</p>}
      {instances && (
        <div className="grid packs">
          {instances.map((i) => (
            <div key={i.id} className="card pack">
              <button className="card-open" onClick={() => setOpen(i)} aria-label={`${i.name} öffnen`}>
                <div className="cover">
                  <LogoIcon />
                  <span className="tags"><span className="tag loader">Fabric</span><span className="tag">{i.minecraft}</span></span>
                </div>
                <div className="card-body">
                  <div className="card-title"><span>{i.name}</span></div>
                  <p className="muted small">{i.mods.length === 0 ? "Keine Mods" : `${i.mods.length} Mod${i.mods.length === 1 ? "" : "s"}`}</p>
                </div>
              </button>
              <button className="primary play" onClick={() => games.launch(i.id, i.name)} disabled={games.running.has(i.id)}>
                {games.running.has(i.id) ? "Läuft …" : "▶ Spielen"}
              </button>
            </div>
          ))}
          <button className="card new-card" onClick={() => setCreating(true)}>
            <span className="plus">+</span>
            Neues Modpack
          </button>
        </div>
      )}
      {creating && (
        <PackDialog
          title="Modpack erstellen"
          initialName=""
          initialMods={[]}
          submitLabel="Erstellen"
          onClose={() => setCreating(false)}
          onSubmit={async (name, mods) => {
            await createInstance(name, mods);
            setCreating(false);
            refresh();
          }}
        />
      )}
      {open && (
        <PackDialog
          title={open.name}
          initialName={open.name}
          initialMods={open.mods.filter((m) => m.explicit).map((m) => m.id)}
          installed={open}
          submitLabel="Speichern"
          onClose={() => setOpen(null)}
          onSubmit={async (name, mods) => {
            if (name.trim() !== open.name) await renameInstance(open.id, name);
            await setInstanceMods(open.id, mods);
            setOpen(null);
            refresh();
          }}
          onDelete={async () => {
            await deleteInstance(open.id);
            setOpen(null);
            refresh();
          }}
        />
      )}
    </div>
  );
}

interface PackDialogProps {
  title: string;
  initialName: string;
  initialMods: string[];
  installed?: Instance;
  submitLabel: string;
  onClose: () => void;
  onSubmit: (name: string, mods: string[]) => Promise<void>;
  onDelete?: () => Promise<void>;
}

function PackDialog(props: PackDialogProps) {
  const [name, setName] = useState(props.initialName);
  const [selected, setSelected] = useState<Set<string>>(new Set(props.initialMods));
  const [catalogMods, setCatalogMods] = useState<CatalogMod[] | null>(null);
  const [catalogError, setCatalogError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [confirmDelete, setConfirmDelete] = useState(false);

  useEffect(() => {
    loadCatalog().then((c) => setCatalogMods(c.mods)).catch((e) => setCatalogError(String(e)));
  }, []);

  function toggle(id: string) {
    const next = new Set(selected);
    if (next.has(id)) next.delete(id);
    else next.add(id);
    setSelected(next);
  }

  async function run(action: () => Promise<void>) {
    setBusy(true);
    setError(null);
    try {
      await action();
    } catch (e) {
      setError(String(e));
      setBusy(false);
    }
  }

  function submit(event: FormEvent) {
    event.preventDefault();
    run(() => props.onSubmit(name, [...selected]));
  }

  const dependencies = props.installed?.mods.filter((m) => !m.explicit) ?? [];

  return (
    <div className="overlay" role="dialog" aria-modal="true" aria-label={props.title} onClick={() => !busy && props.onClose()}>
      <form className="detail" onClick={(e) => e.stopPropagation()} onSubmit={submit}>
        <div className="detail-head">
          <div className="detail-icon"><LogoIcon /></div>
          <div>
            <h2>{props.title}</h2>
            <p className="muted">Minecraft 26.3 · Fabric{props.installed ? ` · angelegt am ${new Date(props.installed.createdAt).toLocaleDateString("de-DE")}` : ""}</p>
          </div>
          <button type="button" className="close" aria-label="Schließen" onClick={props.onClose} disabled={busy}>×</button>
        </div>

        <h3><label htmlFor="pack-name">Name</label></h3>
        <input id="pack-name" className="field" value={name} maxLength={40} onChange={(e) => setName(e.target.value)} autoFocus={!props.installed} required />

        <h3>True-Mods</h3>
        {catalogError && <p className="error">{catalogError}</p>}
        {!catalogMods && !catalogError && <p className="muted">Katalog wird geladen und geprüft …</p>}
        {catalogMods && (
          <div className="mod-picks">
            {catalogMods.map((m) => (
              <label key={m.id} className={selected.has(m.id) ? "pick on" : "pick"}>
                <input type="checkbox" checked={selected.has(m.id)} onChange={() => toggle(m.id)} />
                {m.icon ? <img src={m.icon} alt="" /> : <span className="pick-icon"><LogoIcon /></span>}
                <span>
                  <strong>{m.name}</strong>
                  <span className="muted small">{m.description}</span>
                </span>
              </label>
            ))}
          </div>
        )}
        {dependencies.length > 0 && (
          <p className="muted small">Automatisch mitinstalliert (benötigt): {dependencies.map((d) => d.name).join(", ")}</p>
        )}
        {props.installed && props.installed.mods.length > 0 && (
          <p className="muted small">Installiert: {props.installed.mods.map((m) => `${m.name} ${m.version}`).join(" · ")}</p>
        )}

        {error && <p className="error" role="alert">{error}</p>}
        <div className="row actions">
          {props.onDelete && !confirmDelete && (
            <button type="button" className="danger" onClick={() => setConfirmDelete(true)} disabled={busy}>Löschen</button>
          )}
          {props.onDelete && confirmDelete && (
            <span className="confirm">
              Modpack mit allen Welten endgültig löschen?
              <button type="button" className="danger" onClick={() => run(props.onDelete!)} disabled={busy}>Ja, löschen</button>
              <button type="button" className="secondary" onClick={() => setConfirmDelete(false)} disabled={busy}>Abbrechen</button>
            </span>
          )}
          <div className="spacer" />
          {props.installed && <PlayButton id={props.installed.id} name={props.installed.name} onStarted={props.onClose} />}
          <button type="submit" className="primary" disabled={busy || !name.trim()}>{busy ? "Installiere …" : props.submitLabel}</button>
        </div>
      </form>
    </div>
  );
}

function PlayButton({ id, name, onStarted }: { id: string; name: string; onStarted: () => void }) {
  const games = useGames();
  const running = games.running.has(id);
  return (
    <button
      type="button"
      className="secondary"
      disabled={running}
      onClick={() => {
        games.launch(id, name);
        onStarted();
      }}
    >
      {running ? "Läuft …" : "▶ Spielen"}
    </button>
  );
}
