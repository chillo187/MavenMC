# Changelog – True ModMenu

Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), versions: SemVer + `+mc<minecraft>`.

## [0.1.1+mc26.3] – 2026-12-04 (internal); beta on CurseForge from 2026-12-10 (uploaded by the owner)
### Added
- Action buttons in the True settings screen (`Setting.Action` from True Core 0.2.0), e.g. "Open HUD editor"
  of True HUD.

### Changed
- Closing the True settings screen writes back only the settings changed there, so changes made meanwhile
  elsewhere (e.g. in the True HUD editor or by a command) are kept.
- Requires True Core 0.2.0 (bundled).

## [0.1.0+mc26.3] – 2026-12-02 (internal)
### Added
- "Mods" button on the title screen (right half of the Realms button) and as an icon in the pause menu.
- Mod list with icons, search, filters (all / True / other mods), sorting, libraries toggle, badges,
  Fabric API modules and bundled libraries grouped under their parent.
- Details panel: version, authors, contributors, license, description, links, dependency status.
- Unified True settings screen generated from a mod's config: toggles, sliders, choices, text fields,
  per-setting and global reset, validation, "restart required" markers.
- Own settings: Mods buttons (at least one stays on), list width, default filter/sorting, libraries,
  Mod Menu API support.
- Opens settings of other mods that support Mod Menu (when Mod Menu is installed, ADR-0010).
- English and German translations.
