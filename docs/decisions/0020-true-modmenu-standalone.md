# ADR-0020: True ModMenu works for every mod without Mod Menu and takes Mod Menu's place next to it

- **Status:** Accepted
- **Date:** 2026-12-11
- **Deciders:** Owner (behaviour, 2026-12-11: "True ModMenu must work 100 % without Mod Menu for every mod; when
  both are installed, Mod Menu is overridden"); development (technique)

## Context
Most mods publish their settings screen through the Mod Menu API (`"modmenu"` entrypoint implementing
`com.terraformersmc.modmenu.api.ModMenuApi`). Before, True ModMenu read these entrypoints only when Mod Menu was
installed, because the API interfaces come from Mod Menu's jar (ADR-0010). ADR-0019 also made True ModMenu hide its
buttons next to Mod Menu – the opposite of what the owner wanted.

Checked against the Mod Menu 21.0.3 jar with the api-dump workflow: the API is five small types (`ModMenuApi`,
`ConfigScreenFactory`, `UpdateChecker`, `UpdateInfo`, `UpdateChannel`), MIT-licensed. Mod Menu changes the title screen
and pause menu through mixins and a screen event, all guarded by its options `MODIFY_TITLE_SCREEN` and
`MODIFY_GAME_MENU` (in-memory `ConfigOptionStorage`, written to its file only by its own options screen).

## Options
1. Read entrypoints without the interfaces – impossible: the classes implementing `ModMenuApi` cannot load without it.
2. Bundle a copy of the API inside True ModMenu's own jar – duplicate classes next to Mod Menu.
3. Bundle the API copy as its own nested mod `true_modmenuapi` that declares `"breaks": {"modmenu": "*"}` – Fabric Loader
   leaves the nested mod out when Mod Menu is installed, so there is always exactly one copy of the API.
4. Remove Mod Menu's buttons after the screens are built – its mixins also move other buttons; the layout stays broken.
5. Turn Mod Menu's own two screen switches off in memory before the screens are built – Mod Menu changes nothing.

## Decision
- Option 3: `minecraft/mods/modmenuapi` (mod id `true_modmenuapi`, MIT, parent `true_modmenu`) holds the API with the
  same package, names and signatures as Mod Menu 21.0.3 and is bundled jar-in-jar in True ModMenu. Its static
  `ModMenuApi.createModsScreen` opens True ModMenu's list. The release check proves in a production run that the copy is
  loaded without Mod Menu and left out with it.
- Option 5 with option 4 as fallback (`ModMenuOverride`): with Mod Menu installed, True ModMenu adds its buttons as usual,
  turns `MODIFY_TITLE_SCREEN` and `MODIFY_GAME_MENU` off in memory before the title screen and pause menu are built, and
  replaces Mod Menu's list with its own as soon as it opens (key binding, other mods). Mod Menu's own options are not
  offered in True ModMenu, so the in-memory switches are never saved to Mod Menu's file. If Mod Menu's internals change,
  its buttons are removed instead and a warning is logged.
- The True Core `modmenu` entrypoint (ADR-0019) stays: harmless, and Mod Menu's API still finds the True settings.

## Consequences
- Settings of every mod that uses the Mod Menu API open in True ModMenu, with or without Mod Menu.
- The API copy must follow Mod Menu when its API changes (version of `true_modmenuapi` = copied Mod Menu version).
- Mod Menu internals are used by name (no public API for this); the client game test with `-PwithModMenu` and the
  release check with Mod Menu fail if they change.
- Supersedes the "hide True ModMenu's buttons next to Mod Menu" part of ADR-0019.
