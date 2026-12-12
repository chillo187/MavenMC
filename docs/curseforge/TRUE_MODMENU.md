# True ModMenu – CurseForge page

Follows `docs/curseforge/TEMPLATE.md`. Release: **0.3.0** (Beta). Paste only the contents of the blocks.

## Mod Name
```text
True ModMenu
```

## Short Description
```text
Browse, search and inspect every installed mod and open its settings in one clean list.
```

## Full Description
Paste with the editor set to Markdown:
```markdown
True ModMenu shows every installed mod in a clean list with search, filters and detailed information on each one, and opens the settings of every mod that offers them – no other mod needed. It runs on the client only and is not needed on servers.

### Features
#### Mods Button
A Mods button on the title screen and in the pause menu opens the list; either button can be turned off, but one always stays.

#### Mod List
Every installed mod is shown with its icon, name and short description, and Minecraft, Java and Fabric Loader appear as system entries.

#### Search, Filters and Sorting
Search instantly by name, mod ID, description or author, show all mods, only True mods or only other mods, and sort from A to Z or Z to A.

#### Badges and Grouping
Badges mark True, client-side, library, system and deprecated mods, modules such as the parts of Fabric API are listed under their parent mod, and libraries are hidden until you choose to show them.

#### Mod Details
Each mod shows its icon, version and authors, Website and Issues buttons, its description, clickable links, license and credits, with an envelope next to people who published an e-mail address.

#### Dependency Check
See what each mod requires, recommends or conflicts with, and whether the right version is installed.

#### Settings of Every Mod
Mods that offer a settings screen for mod lists open it with one click, without any other mod needed, and the Minecraft entry opens the game's options.

#### Built-in Settings Screen
Mods of the True series have no settings screen of their own; True ModMenu shows theirs, with switches, sliders, choices and text fields, a reset button for each option, "Reset all" with confirmation, checks for invalid values and a note when a restart is needed.

#### Your Own Layout
Choose which Mods buttons appear, how wide the list is, the default filter and sorting, and whether libraries are shown.

#### Languages
All texts are available in English and German.

#### Lightweight
The list opens in about 1 ms with 80 mods installed (measured in our automated tests).

### Compatibility
- **Mod Menu** – not needed. Confirmed by automated tests: when Mod Menu is installed too, True ModMenu takes its place – only True ModMenu's Mods buttons are shown and Mod Menu's list opens as True ModMenu's list. Mod Menu's own settings file is not changed.
- **Sodium and Iris** – confirmed in a test run, also with an active shader pack; Iris's settings open from the list.
- **True Perspective** – confirmed: its settings open in the True settings screen.
- **Servers** – client-side only; nothing needs to be installed on the server.
- **Forge and NeoForge** – not available; True ModMenu is made for Fabric only.
- **Other mods** – not tested individually.

### Requirements
- **[Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api)** – for Minecraft 26.3, on the client.
- **True Core** – already included in the mod file; no separate download.
```

## Get the file from GitHub
1. Open https://github.com/chillo187/MavenMC/actions/workflows/release-check.yml (signed in).
2. Click **Run workflow**, keep branch `main`, enter the mod name (`modmenu`; several separated by spaces) and click
   **Run workflow**.
3. Wait for the green check mark (about 10 minutes), then click the run.
4. At the bottom under **Artifacts**, download **release-jars**, unzip it and upload `true_modmenu-<version>+mc26.3.jar`.

Never upload a jar from your own build folder – only this file passed the release check.

## Upload form (not part of the page text)
| Field | Value |
|---|---|
| File | `true_modmenu-0.3.0+mc26.3.jar` – workflow "Release check", artifact `release-jars` (run 48789629802: https://github.com/chillo187/MavenMC/actions/runs/48789629802), SHA-256 `bd9bda36a2821f1efbc98acfbe4b4be821a8608506182616adf3eb781542270a` |
| Logo | `true_modmenu_logo.png` (400 × 400) |
| Class / main category | Mods / Utility & QoL (also: Library API) |
| License | All Rights Reserved |
| Release type | Beta |
| Game version, loader, Java | 26.3, Fabric, Java 25 |
| Environment | Client |
| Relations | Fabric API – required dependency |

## Second file: Minecraft 26.4 (owner exception 2026-12-12)
Same page text. Upload as an additional file of True ModMenu:
- File: `true_modmenu-0.3.0+mc26.4.jar` – built on branch `port/26.4-modmenu`, workflow "Release check", artifact
  `release-jars` (run https://github.com/chillo187/MavenMC/actions/runs/49005051706), SHA-256
  `8914c7b0156b9698ba1f80fff2afea0741f2798e56c639deeeca54a275bb30d7`.
- Game version 26.4, Fabric, Java 25, Beta, Client; Fabric API (for 26.4) as required dependency.
- Release check passed on 26.4: alone, with Sodium and Iris, with a shader pack, and with Mod Menu 22.0.0-rc.1.
- File changelog: same as below, plus the line `- Available for Minecraft 26.4.`

## File changelog (0.3.0)
```markdown
- Opens the settings of every mod that offers them for mod lists – no other mod needed; the Minecraft entry opens the game's options.
- When Mod Menu is installed too, True ModMenu takes its place: only True ModMenu's Mods buttons are shown and Mod Menu's list opens as True ModMenu's list.
- New details layout: header with icon, version and authors, Website and Issues buttons, clickable links, license and credits; the details area has the same translucent background as the mod list.
- Requires True Core 0.4.0 (included in the file).
```
