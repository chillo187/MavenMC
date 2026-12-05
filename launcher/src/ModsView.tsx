import { useEffect, useState } from "react";
import { loadCatalog, type CatalogMod, type CatalogView } from "./api";
import { LogoIcon } from "./icons";

const KIND_LABEL: Record<string, string> = {
  depends: "benötigt",
  recommends: "empfohlen",
  suggests: "vorgeschlagen",
  conflicts: "verträgt sich nicht mit",
  breaks: "funktioniert nicht mit",
};

function formatDate(iso: string) {
  const date = new Date(iso);
  return Number.isNaN(date.getTime()) ? iso : date.toLocaleDateString("de-DE", { day: "2-digit", month: "2-digit", year: "numeric" });
}

export function ModsView({ query }: { query: string }) {
  const [catalog, setCatalog] = useState<CatalogView | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [selected, setSelected] = useState<CatalogMod | null>(null);

  function reload() {
    setLoading(true);
    setError(null);
    loadCatalog()
      .then(setCatalog)
      .catch((e) => setError(String(e)))
      .finally(() => setLoading(false));
  }

  useEffect(reload, []);

  if (loading && !catalog) return <p className="muted">Katalog wird geladen und geprüft …</p>;
  if (error && !catalog)
    return (
      <div className="notice error-box" role="alert">
        <strong>Katalog nicht verfügbar</strong>
        <p>{error}</p>
        <p className="muted">Prüfe die Katalog-Adresse in den Einstellungen. Zum Testen auf diesem PC muss der lokale Katalog-Server laufen.</p>
        <button className="secondary" onClick={reload}>Erneut versuchen</button>
      </div>
    );
  if (!catalog) return null;

  const q = query.trim().toLowerCase();
  const mods = catalog.mods.filter((m) => !q || m.name.toLowerCase().includes(q) || m.description.toLowerCase().includes(q));

  return (
    <div className="mods fade">
      <div className="toolbar">
        <span className="badge-ok" title={`Katalog Nr. ${catalog.sequence}`}>✓ Katalog geprüft · gültig bis {formatDate(catalog.expiresAt)}</span>
        {catalog.source === "offline" && <span className="badge-warn" title={catalog.offlineReason ?? ""}>Offline – gespeicherte Kopie</span>}
        <div className="spacer" />
        <button className="secondary" onClick={reload} disabled={loading}>{loading ? "Prüfe …" : "Aktualisieren"}</button>
      </div>
      {mods.length === 0 ? (
        <p className="muted">{q ? "Keine Mod passt zur Suche." : "Der Katalog enthält noch keine Mods."}</p>
      ) : (
        <div className="grid">
          {mods.map((m) => (
            <button key={m.id} className="card" onClick={() => setSelected(m)}>
              <div className="cover">{m.icon ? <img src={m.icon} alt="" /> : <LogoIcon />}</div>
              <div className="card-body">
                <div className="card-title">
                  <span>{m.name}</span>
                  <span className="muted small">MC {m.versions[0]?.minecraft}</span>
                </div>
                <p className="muted small">{m.description}</p>
              </div>
            </button>
          ))}
        </div>
      )}
      {selected && <ModDetail mod={selected} onClose={() => setSelected(null)} />}
    </div>
  );
}

function ModDetail({ mod, onClose }: { mod: CatalogMod; onClose: () => void }) {
  const latest = mod.versions.find((v) => !v.yanked) ?? mod.versions[0];
  return (
    <div className="overlay" role="dialog" aria-modal="true" aria-label={mod.name} onClick={onClose}>
      <div className="detail" onClick={(e) => e.stopPropagation()}>
        <div className="detail-head">
          <div className="detail-icon">{mod.icon ? <img src={mod.icon} alt="" /> : <LogoIcon />}</div>
          <div>
            <h2>{mod.name}</h2>
            <p className="muted">{mod.description}</p>
          </div>
          <button className="close" aria-label="Schließen" onClick={onClose}>×</button>
        </div>
        {latest && latest.dependencies.length > 0 && (
          <>
            <h3>Abhängigkeiten (neueste Version)</h3>
            <ul className="deps">
              {latest.dependencies.map((d) => (
                <li key={`${d.kind}-${d.id}`}><span className="muted">{KIND_LABEL[d.kind] ?? d.kind}</span> {d.id} <span className="muted small">{d.range}</span></li>
              ))}
            </ul>
          </>
        )}
        <h3>Versionen</h3>
        <table className="versions">
          <thead>
            <tr><th>Version</th><th>Minecraft</th><th>Kanal</th><th>Veröffentlicht</th><th>Größe</th></tr>
          </thead>
          <tbody>
            {mod.versions.map((v) => (
              <tr key={v.version} className={v.yanked ? "yanked" : ""}>
                <td>{v.version}{v.yanked && <span className="badge-warn">zurückgezogen</span>}</td>
                <td>{v.minecraft}</td>
                <td>{v.channel === "internal" ? "intern" : v.channel}</td>
                <td>{formatDate(v.releasedAt)}</td>
                <td>{(v.size / 1024).toFixed(0)} KB</td>
              </tr>
            ))}
          </tbody>
        </table>
        <p className="muted small">Installieren kommt mit den Modpacks (Paket 4.4).</p>
      </div>
    </div>
  );
}
