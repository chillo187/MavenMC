import { useEffect, useState, type FormEvent } from "react";
import { buildInfo, getSettings, saveSettings, type BuildInfo, type Settings } from "./api";

export function SettingsView() {
  const [settings, setSettings] = useState<Settings | null>(null);
  const [info, setInfo] = useState<BuildInfo | null>(null);
  const [status, setStatus] = useState<{ ok: boolean; text: string } | null>(null);

  useEffect(() => {
    getSettings().then(setSettings);
    buildInfo().then(setInfo);
  }, []);

  async function save(event: FormEvent) {
    event.preventDefault();
    if (!settings) return;
    try {
      setSettings(await saveSettings(settings));
      setStatus({ ok: true, text: "Gespeichert." });
    } catch (error) {
      setStatus({ ok: false, text: String(error) });
    }
  }

  if (!settings) return null;
  const set = (change: Partial<Settings>) => setSettings({ ...settings, ...change });

  return (
    <form className="settings" onSubmit={save}>
      <h2>Einstellungen</h2>

      <label htmlFor="catalog-url">Katalog-Adresse</label>
      <input id="catalog-url" value={settings.catalogUrl} onChange={(e) => set({ catalogUrl: e.target.value })} spellCheck={false} autoComplete="off" />
      <p className="hint">Woher der Launcher die Liste der True-Mods lädt. Zum Testen auf diesem Computer: http://127.0.0.1:8080 – später die Adresse unseres Servers (https://…).</p>

      <label htmlFor="memory">Arbeitsspeicher für das Spiel (MB)</label>
      <input id="memory" type="number" min={1024} max={32768} step={512} value={settings.maxMemoryMb} onChange={(e) => set({ maxMemoryMb: Number(e.target.value) })} />
      <p className="hint">Standard 4096 MB. Mehr hilft nur bei großen Modpacks.</p>

      {info?.offlineTestMode && (
        <>
          <label htmlFor="offline-name">Spielername im Testmodus</label>
          <input id="offline-name" value={settings.offlineName} maxLength={16} onChange={(e) => set({ offlineName: e.target.value })} spellCheck={false} autoComplete="off" />
          <p className="hint">Solange die Microsoft-Anmeldung fehlt, startet das Spiel im Testmodus: offline, nur Einzelspieler, mit diesem Namen (3–16 Zeichen: Buchstaben, Ziffern, _).</p>
        </>
      )}

      <div className="row">
        <button type="submit" className="primary">Speichern</button>
        {status && <span className={status.ok ? "ok" : "error"} role="status">{status.text}</span>}
      </div>
      <p className="version">MavenMC Launcher {info?.version}{info?.offlineTestMode ? " · interne Testversion" : ""}</p>
    </form>
  );
}
