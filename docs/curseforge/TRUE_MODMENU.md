# True ModMenu – CurseForge page

Follows `docs/curseforge/TEMPLATE.md`. Release: **0.2.0** (Beta). Paste only the contents of the blocks.

## Mod Name
```text
True ModMenu
```

## Short Description
```text
A clean overview of all installed mods with search, details and one shared settings screen for every True mod.
```

## Full Description
Paste with the editor set to Markdown:
```markdown
True ModMenu shows every installed mod in a clean list with search, filters and detailed information on each one. It also gives all True mods one shared settings screen, so you can change their options in the same place. It runs on the client only and is not needed on servers.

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

#### True Settings Screen
Every True mod gets the same settings screen with switches, sliders, choices and text fields, a reset button for each option, "Reset all" with confirmation, checks for invalid values and a note when a restart is needed.

#### Your Own Layout
Choose which Mods buttons appear, how wide the list is, the default filter and sorting, and whether libraries are shown.

#### Languages
All texts are available in English and German.

#### Lightweight
The list opens in about 1 ms with 80 mods installed (measured in our automated tests).

### Compatibility
- **Mod Menu** – confirmed by automated tests: when Mod Menu is installed, True ModMenu adds no Mods button of its own and the settings of every True mod open from Mod Menu's list.
- **Sodium and Iris** – confirmed in a test run, also with an active shader pack.
- **True Perspective** – confirmed: its settings open in the True settings screen.
- **Servers** – client-side only; nothing needs to be installed on the server.
- **Forge and NeoForge** – not available; True ModMenu is made for Fabric only.
- **Other mods** – not tested individually.

### Requirements
- **[Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api)** – for Minecraft 26.3, on the client.
```

## Upload form (not part of the page text)
| Field | Value |
|---|---|
| File | `true_modmenu-0.2.0+mc26.3.jar` – workflow "Release check", artifact `release-jars` (run 48773108138), SHA-256 `5906d88df2e428ade204a73299161feb9cf7ae36cb905b4a0d438fdad7410b94` |
| Logo | `true_modmenu_logo.png` (400 × 400) |
| Class / main category | Mods / Utility & QoL (also: Library API) |
| License | All Rights Reserved |
| Release type | Beta |
| Game version, loader, Java | 26.3, Fabric, Java 25 |
| Environment | Client |
| Relations | Fabric API – required dependency |

## File changelog (0.2.0)
```markdown
- Works with Mod Menu: the settings of every True mod open from Mod Menu's list; with Mod Menu installed, True ModMenu adds no Mods button of its own.
- New details layout: header with icon, version and authors, Website and Issues buttons, clickable links, license and credits.
- The details area has the same translucent background as the mod list.
- Requires True Core 0.4.0 (included in the file).
```
