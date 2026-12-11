# Specification: True ModMenu (`true_modmenu`)

- **Status:** Approved by the owner on 2026-12-02 (decisions in section 8)
- **Phase:** 2 (first real mod)
- **Functional reference:** Mod Menu by TerraformersMC (MIT license). We may read its public source and
  documentation; any adapted code must keep the MIT notice (see "Licensing"). True ModMenu is an
  independent implementation with its own architecture and design.

## 1. Goal
One central in-game management screen for the MavenMC ecosystem: list all installed mods (ours and
third-party), show their details and dependencies, and open their settings in a unified True design.

## 2. Scope

### 2.1 MVP (version 0.1.0)
| # | Feature | Notes |
|---|---------|-------|
| F1 | "Mods" button on the title screen | placed without overlapping vanilla buttons |
| F2 | "Mods" button in the pause menu | singleplayer and multiplayer |
| F3 | Mod list of all installed mods | Fabric Loader metadata; Minecraft, Java, Fabric Loader shown as system entries |
| F4 | Icons, name, summary | icon from `fabric.mod.json` `icon`; generated placeholder if missing |
| F5 | Details panel | version, description, authors/contributors, license, links (homepage, sources, issues, `custom.modmenu.links`) |
| F6 | Search | name, mod id, description, author; instant, case-insensitive |
| F7 | Filters and sorting | All / True mods / Other mods; hide libraries (default on); sort A–Z, Z–A |
| F8 | Badges | True, Client-only, Library, Deprecated (from `custom.modmenu.badges` and own metadata) |
| F9 | Dependencies | `depends`/`recommends`/`suggests`/`breaks` with status: installed (version), missing, incompatible |
| F10 | Settings button | opens the mod's config screen if one is available, disabled otherwise |
| F11 | Unified True settings screen | generated from the mod's `ConfigSpec` in True Core (see 3.2) |
| F12 | Reset single setting / reset all | per-field reset button, "reset all" with confirmation |
| F13 | Restart-required marker | fields flagged `requiresRestart`; banner "restart required" after saving such a change |
| F14 | Third-party config screens | mods implementing the Mod Menu API (`"modmenu"` entrypoint, `getModConfigScreenFactory`, `getProvidedConfigScreenFactories`) |
| F15 | Parent/child grouping | `custom.modmenu.parent` (e.g. Fabric API modules grouped under Fabric API) |

### 2.2 Later (not in 0.1.0)
- Update checker (needs the distribution backend, Phase 3).
- Translations of mod names/descriptions via `modmenu.*Translation.*` keys.
- Server-authoritative settings editable by operators in multiplayer (needs permissions + sync).
- Modpack badge, mod enabling/disabling, opening the mods folder.

### 2.3 Non-goals
- Downloading or installing mods (launcher's job, Phase 4).
- Editing config files of third-party mods that offer no config screen.

## 3. Architecture

### 3.1 Modules
- **`true_modmenu`** (client-only mod, `environment: client`): buttons, mod list screen, details,
  dependency view, third-party config integration.
- **`true_core`** gains a **client-side config UI** (`net.mavenmc.core.client.config`), because every True
  mod uses it (core rule "≥ 2 mods need it": all True mods + True ModMenu).
  True ModMenu finds True mods' settings through True Core, not through a second API.

### 3.2 Unified settings (True Core)
- `ConfigField` gets UI metadata: translation key, tooltip key, kind (toggle, integer/decimal with range,
  text, choice/enum), default value, `requiresRestart`, optional category.
- A mod registers its `ConfigSpec` once; True Core renders a settings screen from it:
  categories → fields; per-field reset; reset all; Save/Cancel; validation messages from the codec.
- Values are written with the existing `ConfigLoader` (atomic write, schema version, migrations).
- Server-side values stay server-authoritative: in multiplayer they are shown read-only (MVP).

### 3.3 Mod discovery and metadata
- Source: `FabricLoader.getAllMods()` → `ModMetadata` (id, name, version, description, authors,
  contributors, contact, license, icon, dependencies, custom values).
- Snapshot built once when the screen opens (cheap, no per-frame work); icons loaded lazily and cached
  as textures, released when the screen closes.

### 3.4 Compatibility with Mod Menu
- **Without Mod Menu**, True ModMenu works for every mod (owner decision 2026-12-11, ADR-0020): it bundles the Mod
  Menu API (MIT) as the nested library `true_modmenuapi`, so third-party settings (F14) open without Mod Menu.
- If the original **Mod Menu is installed**, True ModMenu takes its place (owner decision 2026-12-11, ADR-0020): its own
  buttons stay, Mod Menu's buttons are not added, Mod Menu's list opens as True ModMenu's list; the bundled API copy is
  left out and Mod Menu's own API is used.
- Third-party Mod Menu API support (F14) is a reflection bridge (ADR-0010) and can be switched off in True ModMenu's
  settings.

## 4. Design
- **Vanilla Minecraft look** (owner decision): only standard Minecraft widgets and sprites (buttons, lists,
  text fields), so resource packs restyle True ModMenu automatically. A MavenMC look can later ship as a
  separate resource pack. Readable at GUI scale 1–4, keyboard navigable (Tab/Enter/Esc).
- Layout: list (left, ~40 %) + details (right); search field on top; filter/sort buttons; "Done".
- All texts translatable (`assets/true_modmenu/lang/en_us.json`, `de_de.json`).

## 5. Performance requirements
- Opening the mods screen with 200 installed mods: < 100 ms on a mid-range PC (measured).
- No work while the screen is closed; zero server-side cost (client-only mod).
- Icon textures cached per screen session and freed on close (no leak across re-openings).

## 6. Testing
- Unit tests: search/filter/sort logic, dependency status resolution, metadata parsing of
  `custom.modmenu`, config field metadata and reset logic.
- Client game tests (to be set up in this phase): open title screen → Mods button → list visible;
  open settings of `true_testmod`; change and reset a value.
- Manual owner checks: listed in each package's message.

## 7. Licensing
- Mod Menu is MIT-licensed. If code is adapted, the copyright and permission notice are kept in
  `THIRD_PARTY_NOTICES.md` and in the affected files. Default: own implementation, no copied code.
- No other third-party code or assets.

## 8. Owner decisions (2026-12-02)
1. Original Mod Menu installed as well: True ModMenu takes its place (changed 2026-12-11, ADR-0020; before: side by side).
2. Visual style: vanilla Minecraft look; custom looks come via resource packs.
3. Reference: Mod Menu's public MIT-licensed source and docs may be read directly; no jar is needed.
