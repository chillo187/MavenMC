import { useEffect, useState } from "react";
import { gameStatus, installGame, type GameStatus, type InstallProgress } from "./api";

function mb(bytes: number) {
  return (bytes / 1_000_000).toLocaleString("de-DE", { maximumFractionDigits: 0 });
}

/** Downloads view: installation of Minecraft, Java, Fabric Loader and Fabric API (package 4.5). */
export function GameView() {
  const [status, setStatus] = useState<GameStatus | null>(null);
  const [progress, setProgress] = useState<InstallProgress | null>(null);
  const [running, setRunning] = useState(false);
  const [message, setMessage] = useState<{ ok: boolean; text: string } | null>(null);

  function refresh() {
    gameStatus().then((s) => {
      setStatus(s);
      setRunning(s.installing);
    });
  }
  useEffect(refresh, []);

  async function install() {
    setRunning(true);
    setMessage(null);
    setProgress(null);
    try {
      await installGame(setProgress);
      setMessage({ ok: true, text: "Fertig – alle Dateien sind heruntergeladen und geprüft." });
    } catch (e) {
      setMessage({ ok: false, text: String(e) });
    } finally {
      setRunning(false);
      refresh();
    }
  }

  if (!status) return <p className="muted">Lade …</p>;
  const v = status.versions;
  const percent = progress && progress.bytesTotal > 0 ? Math.min(100, (progress.bytesDone / progress.bytesTotal) * 100) : 0;

  return (
    <div className="fade game">
      <h2>Spieldateien</h2>
      <p className="muted">Minecraft, Java und Fabric werden direkt von Mojang und Fabric geladen und jede Datei wird geprüft. Alle Modpacks nutzen diese Dateien gemeinsam.</p>
      <div className="game-card">
        <div className="game-rows">
          <div><span className="muted">Minecraft</span><strong>{v.minecraft}</strong></div>
          <div><span className="muted">Fabric Loader</span><strong>{v.fabricLoader}</strong></div>
          <div><span className="muted">Fabric API</span><strong>{v.fabricApi}</strong></div>
          <div><span className="muted">Java</span><strong>{v.java} (von Mojang)</strong></div>
        </div>
        <div className="game-state">
          {status.installed && !running ? <span className="badge-ok">✓ Installiert</span> : !running && <span className="badge-warn">Nicht installiert</span>}
          <div className="spacer" />
          <button className="primary" onClick={install} disabled={running}>
            {running ? "Lädt …" : status.installed ? "Prüfen und reparieren" : "Installieren (ca. 1 GB)"}
          </button>
        </div>
        {running && (
          <div className="progress-wrap" aria-live="polite">
            <div className="progress"><div className="bar" style={{ width: `${percent}%` }} /></div>
            <span className="muted small">
              {progress ? `${mb(progress.bytesDone)} von ${mb(progress.bytesTotal)} MB · ${progress.filesDone} von ${progress.filesTotal} Dateien` : "Lade Informationen von Mojang und Fabric …"}
            </span>
          </div>
        )}
        {message && <p className={message.ok ? "ok" : "error"} role="status">{message.text}</p>}
      </div>
    </div>
  );
}
