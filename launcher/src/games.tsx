import { createContext, useContext, useEffect, useRef, useState, type ReactNode } from "react";
import { launchInstance, onGameEvents, runningInstances, stopInstance, type GameStateEvent } from "./api";

const MAX_LINES = 1000;

export interface Session {
  id: string;
  name: string;
  state: GameStateEvent["state"] | "error";
  lines: string[];
  code: number | null;
  crashed: boolean;
  crashReport: string | null;
  error: string | null;
}

interface Games {
  sessions: Record<string, Session>;
  running: Set<string>;
  launch: (id: string, name: string) => void;
  stop: (id: string) => void;
  dismiss: (id: string) => void;
}

const GamesContext = createContext<Games | null>(null);

export function useGames(): Games {
  const games = useContext(GamesContext);
  if (!games) throw new Error("GamesProvider missing");
  return games;
}

/** Keeps the state and log of started games for the whole window. */
export function GamesProvider({ children }: { children: ReactNode }) {
  const [sessions, setSessions] = useState<Record<string, Session>>({});
  const [running, setRunning] = useState<Set<string>>(new Set());
  const names = useRef<Record<string, string>>({});

  function update(id: string, change: (s: Session) => Session) {
    setSessions((all) => {
      const current = all[id] ?? { id, name: names.current[id] ?? id, state: "starting", lines: [], code: null, crashed: false, crashReport: null, error: null };
      return { ...all, [id]: change(current) };
    });
  }

  useEffect(() => {
    runningInstances().then((ids) => setRunning(new Set(ids)));
    let unsubscribe = () => {};
    onGameEvents(
      (e) => {
        update(e.id, (s) => ({ ...s, state: e.state, code: e.code, crashed: e.crashed, crashReport: e.crashReport }));
        setRunning((r) => {
          const next = new Set(r);
          if (e.state === "exited") next.delete(e.id);
          else next.add(e.id);
          return next;
        });
      },
      (e) => update(e.id, (s) => ({ ...s, lines: [...s.lines.slice(-(MAX_LINES - 1)), e.line] })),
    ).then((stop) => (unsubscribe = stop));
    return () => unsubscribe();
  }, []);

  const games: Games = {
    sessions,
    running,
    launch(id, name) {
      names.current[id] = name;
      setSessions((all) => ({ ...all, [id]: { id, name, state: "starting", lines: [], code: null, crashed: false, crashReport: null, error: null } }));
      setRunning((r) => new Set(r).add(id));
      launchInstance(id).catch((e) => {
        update(id, (s) => ({ ...s, state: "error", error: String(e) }));
        setRunning((r) => {
          const next = new Set(r);
          next.delete(id);
          return next;
        });
      });
    },
    stop(id) {
      stopInstance(id);
    },
    dismiss(id) {
      setSessions(({ [id]: _removed, ...rest }) => rest);
    },
  };
  return <GamesContext.Provider value={games}>{children}</GamesContext.Provider>;
}

const STATE_TEXT: Record<Session["state"], string> = {
  installing: "Spieldateien werden installiert …",
  starting: "Wird gestartet …",
  running: "Läuft",
  exited: "Beendet",
  error: "Start fehlgeschlagen",
};

/** Panel at the bottom of the window with the log of the most recent game. */
export function GameConsole() {
  const { sessions, stop, dismiss } = useGames();
  const [expanded, setExpanded] = useState(false);
  const logRef = useRef<HTMLPreElement>(null);
  const list = Object.values(sessions);
  const session = list[list.length - 1];

  useEffect(() => {
    if (expanded && logRef.current) logRef.current.scrollTop = logRef.current.scrollHeight;
  }, [session?.lines.length, expanded]);

  if (!session) return null;
  const active = session.state !== "exited" && session.state !== "error";
  const failed = session.state === "error" || session.crashed;

  return (
    <section className={failed ? "console failed" : "console"} aria-label="Spielprotokoll">
      <div className="console-head">
        <strong>{session.name}</strong>
        <span className={failed ? "error" : active ? "ok" : "muted"}>
          {STATE_TEXT[session.state]}
          {session.state === "exited" && (session.crashed ? " – abgestürzt" : " – normal beendet")}
          {session.code !== null && session.state === "exited" && ` (Code ${session.code})`}
        </span>
        <div className="spacer" />
        <button className="secondary" onClick={() => setExpanded(!expanded)}>{expanded ? "Protokoll ausblenden" : `Protokoll (${session.lines.length})`}</button>
        {active ? (
          <button className="danger" onClick={() => stop(session.id)} disabled={session.state !== "running"}>Beenden</button>
        ) : (
          <button className="secondary" onClick={() => dismiss(session.id)}>Schließen</button>
        )}
      </div>
      {session.error && <p className="error">{session.error}</p>}
      {session.crashReport && <p className="error small">Absturzbericht: {session.crashReport}</p>}
      {expanded && <pre className="log" ref={logRef}>{session.lines.join("\n") || "Noch keine Ausgabe."}</pre>}
    </section>
  );
}
