# Changelog – True Timber

Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), versions: SemVer + `+mc<minecraft>`.

## [0.1.0+mc26.3] – 2026-12-02 (internal)
### Added
- Chop one log of a natural tree and the whole tree comes down; neighbouring trees stay; 2x2 giant trees,
  all vanilla trees incl. nether fungi, modded trees using the standard log/leaves tags.
- Three felling styles: instant (default), shift down, fall (animated with vanilla display entities).
- Axe required (setting); durability per log with Unbreaking; an axe too weak for the tree is blunted to
  1 durability and never breaks, the tree stays.
- Bigger trees take longer to chop (trunk cross-section, e.g. 2x2 = 4 logs); tool tier and Efficiency apply.
- Sneaking chops a single log (can be inverted); per-player `/truetimber on|off`; global "True Timber active"
  setting; operator command `/truetimber mode instant|shift_down|fall`.
- Placed-log protection (player-built wooden structures are never felled), maximum tree size.
- Optional leaf breaking, optional replanting (off by default), drops at the logs or at the player.
- Warning when another tree-felling mod is installed.
- Settings in the unified True settings screen (True ModMenu); English and German translations.
