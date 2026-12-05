import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { App } from "./App";
import { GamesProvider } from "./games";
import "@fontsource-variable/inter";
import "@fontsource/space-grotesk/600.css";
import "@fontsource/space-grotesk/700.css";
import "./styles.css";

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    <GamesProvider>
      <App />
    </GamesProvider>
  </StrictMode>,
);
