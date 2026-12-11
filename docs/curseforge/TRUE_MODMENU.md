# True ModMenu – CurseForge page

Owner upload as **Beta** (owner decision 2026-12-10). Current file: `true_modmenu-0.2.0+mc26.3.jar` from the workflow
"Release check" (artifact `release-jars`). Logo: `true_modmenu_logo.png` (400 × 400). The file changelog for the upload is at the end of this page.

| Field | Value |
|---|---|
| Name | True ModMenu |
| Summary | A clean mod list with details, dependencies and one settings screen for all True mods. |
| Class / main category | Mods / Utility & QoL (also: Library API) |
| License | All Rights Reserved |
| File: release type | Beta |
| File: game version, loader, Java | 26.3, Fabric, Java 25 |
| File: environment | Client |
| Relations | Fabric API – required dependency |

## Description

**See every installed mod and change the settings of all True mods in one place. Client-side only.**

### Features
- **Mods button:** on the title screen and in the pause menu. Each button can be turned off, one always stays.
- **Mod list:** every installed mod with icon, name and short description. Minecraft, Java and Fabric Loader are shown
  as system entries.
- **Search:** instant search by name, mod id, description or author.
- **Filters and sorting:** all mods, True mods or other mods; A–Z or Z–A. Libraries are hidden by default and can be
  shown.
- **Badges:** True, Client, Library, System and Deprecated.
- **Grouping:** modules (for example the parts of Fabric API) are listed under their parent mod.
- **Details:** icon, name, version and authors on top; Website and Issues buttons; description, clickable links,
  license and credits (authors and contributors, with an envelope when they published an e-mail address).
- **Dependencies:** what each mod requires, recommends or conflicts with, and whether it is installed in the right
  version.
- **Settings:** one settings screen for every True mod, with switches, sliders, choices and text fields, a reset button
  per setting, "reset all" with confirmation, checks for invalid values and a note when a restart is needed.
- **Settings of other mods:** opens the settings of other mods that offer them for Mod Menu.
- **Own settings:** buttons, list width, default filter and sorting, libraries, other mods' settings.
- **Languages:** English and German.
- **Fast:** the list opens in about 1 ms with 80 mods.

### Compatibility
- Minecraft: Java Edition 26.3, Fabric. No Forge or NeoForge version.
- Client-side only: not needed on the server.
- Works with Mod Menu: when Mod Menu is installed, True ModMenu steps back and adds no Mods button of its own;
  the settings of every True mod then open from Mod Menu's list.
- Tested with Sodium and Iris, also with an active shader pack.
- Works together with all True mods.

### Requirements
| Requirement | Version | Note |
|---|---|---|
| Minecraft: Java Edition | 26.3 | required |
| Java | 25 or newer | required |
| Fabric Loader | 0.20.1 or newer | required |
| Fabric API | for 26.3 | required, separate download |
| True Core | 0.4.0 or newer | required, **already included** in the mod file |

## File changelog (paste into the upload form of 0.2.0)
- Works with Mod Menu: the settings of every True mod open from Mod Menu's list; with Mod Menu installed, True ModMenu
  adds no Mods button of its own.
- New details layout: header with icon, version and authors, Website and Issues buttons, clickable links, license
  and credits.
- The details area has the same translucent background as the mod list.
- Requires True Core 0.4.0 (included in the file).
