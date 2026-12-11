# Changelog – True ModMenu

Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), versions: SemVer + `+mc<minecraft>`.

## [0.3.0+mc26.3] – 2026-12-11 (owner check passed; CurseForge beta prepared)
### Added
- Settings of other mods open without Mod Menu installed: True ModMenu bundles the Mod Menu API (MIT, as the small
  library "True ModMenu API compatibility"), so every mod that registers its settings through it works (ADR-0020).
- The "Minecraft" entry opens Minecraft's own options, like in Mod Menu.
### Changed
- With Mod Menu installed, True ModMenu takes its place: True ModMenu's Mods buttons stay, Mod Menu's buttons are no
  longer added to the title screen and pause menu, and Mod Menu's list opens as True ModMenu's list. Mod Menu's own
  options are not offered. Nothing in Mod Menu's config file is changed. Replaces the 0.2.0 behaviour.

## [0.2.0+mc26.3] – 2026-12-11 (not uploaded; replaced by 0.3.0)
### Added
- Compatibility with the original Mod Menu: when it is installed, its list opens the settings of every True mod
  (provided by True Core 0.4.0), and True ModMenu adds no Mods buttons of its own (owner decision, variant b).
- Details laid out like in Mod Menu: icon, name, version and authors on top, "Website" and "Issues" below, then the
  description, dependencies, "Links:" (blue, underlined, clickable – Source and all further links), "License:" and
  "Credits:" (authors and contributors; clickable with an envelope when they published an e-mail address).

### Changed
- The details area has the same faint list background and separators as the mod list instead of a black box, so
  the blurred world or panorama shows through. The "Source" button moved into the "Links:" list.

- The True settings screen moved to True Core 0.4.0 (bundled); it looks and works as before. Requires True Core 0.4.0.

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
