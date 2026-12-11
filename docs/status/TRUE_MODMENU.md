# True ModMenu – status

_No active chat; changes come from the main chat or a mod chat that needs one (then note it here)._

**Current:** True ModMenu 0.1.1 released internally 2026-12-04; prepared as a CurseForge beta 2026-12-10 (built
with True Core 0.3.0, page in `docs/curseforge/TRUE_MODMENU.md`). Its combined run loads Sodium, Iris and a shader pack.

**0.3.0 (done 2026-12-11, owner check passed, CurseForge beta prepared – owner uploads; jar from "Release check"; ADR-0020):** works for every mod without Mod Menu (bundled Mod Menu API
`true_modmenuapi`); with Mod Menu installed, True ModMenu takes its place (own buttons, Mod Menu's buttons off, Mod
Menu's list replaced). Checked by the client game test with and without Mod Menu and by the release check with Mod Menu.

**0.2.0 (2026-12-11, not uploaded – replaced by 0.3.0):** compatibility with the original Mod Menu (ADR-0019) – the True
settings screen moved to True Core 0.4.0, True Core provides Mod Menu's config buttons for every True mod, True
ModMenu hides its own Mods buttons when Mod Menu is installed (owner: variant b). CI checks it with `-PwithModMenu`.
Also in 0.2.0 (owner request 2026-12-11, A+B+C): transparent details area, Mod Menu-style header with Website/Issues,
clickable blue "Links:", "License:" and "Credits:" with e-mail envelope.

## Requests to other chats
- True HealthBar: `HealthBarScreen` opens the True settings via reflection on
  `net.mavenmc.modmenu.client.settings.TrueSettingsScreen` (still works, kept as a facade). Recommended: call
  `net.mavenmc.core.client.settings.TrueSettingsScreen.create(parent, config)` directly (True Core 0.4.0) – then the
  button also works without True ModMenu.

## History
- 2026-12-02: spec `docs/specs/TRUE_MODMENU.md` approved; 2.1–2.6 done and checked in game; 2.7 done in CI (client
  game tests on every push, performance check `docs/benchmarks/2026-12-02-true-modmenu.md`, release workflow).
- 0.1.0 released internally (pre-release, owner-checked); 0.1.1 released internally 2026-12-04 (renders
  `Setting.Action`).
- New mods are added to the `localRuntime` dev dependencies so all settings can be tried in one run.
- 2026-12-10 (True Perspective chat, owner request): CurseForge beta prepared; Sodium, Iris and shader pack added to the combined run; release check green.
