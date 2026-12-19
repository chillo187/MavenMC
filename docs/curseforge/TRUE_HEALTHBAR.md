# True HealthBar – CurseForge page

Follows `docs/curseforge/TEMPLATE.md`. Release: **0.1.0** (Beta). Paste only the contents of the blocks.

## Mod Name
```text
True HealthBar
```

## Short Description
```text
Health bars above mobs and players, floating damage numbers and restyled boss bars – all set up on one key.
```

## Full Description
Paste with the editor set to Markdown:
```markdown
True HealthBar shows how much health mobs and players have left, right above their heads, and lets damage and healing rise as numbers from every hit. Boss bars get a choice of framed styles, an optional boss head in the middle and their own colours. Everything is set up on the key `H` with a live preview; the mod runs on the client only and works on vanilla servers.

### Features
#### Health Bars in the World
Bars float above mobs and players, shrink with distance like a name tag and are never visible through walls.

#### 14 Bar Looks
Choose between slim and framed bars, rows of hearts and one big heart that empties sideways or downwards, with adjustable size and position.

#### Health Text and Names
Show the health as `14 / 20`, as a percentage or not at all; the two big-heart looks can also show it as `40x` next to the heart, and the mob's name replaces the vanilla name tag.

#### Health Drain
Lost health stays visible behind the bar for a moment and then drains away, so every hit is easy to read.

#### When and Where Bars Show
Bars appear for the mob you look at and for recently hurt mobs by default, and optionally for mobs that are angry at you or for everything in range (4 to 128 blocks, default 24).

#### Who Gets a Bar
Switch hostile mobs, passive mobs, pets, other players and yourself on or off, and keep single entities out with a block list; armor stands never get a bar.

#### Damage Numbers
Your own hits rise as numbers from the target, coloured by size from small to big hits; the numbers of other players' hits, damage taken by you and healing on you or on others can be turned on.

#### Real Damage
In singleplayer the numbers show the full damage of a hit, even when it is more than the target's remaining health.

#### Number Fonts and Colours
Pick the vanilla font, a blocky font or a bold italic font with outline and shadow, set the size and the colours of small, medium, big hits and healing, and switch decimals off for whole numbers.

#### Boss Bar Styles
Choose between the vanilla bar, two framed styles and nine own frames – Ender, Inferno, Abyss, Netherite, Ancient, Tempest, Royal, Blood Moon and Arcane – with adjustable size and height.

#### Boss Head
Optionally the head of the boss sits in a socket in the middle of its bar, set into the frame.

#### Boss Bar Colours and Text
Keep each boss bar's own colour or give all of them one colour, colour the boss name, hide it, and add the boss health as a value or percentage.

#### Mini-Boss Bars
Off by default: the Warden, the Elder Guardian and the Ravager get a boss bar in your chosen style while you fight them, and the list of mobs can be changed.

#### Settings on One Key
`H` opens the settings with three tabs – health bars, damage numbers and boss bars – and a live preview, and pauses the game while it is open.

### Compatibility
- **True ModMenu** – confirmed: lists the mod and shows all settings in the True settings screen.
- **Other True mods** – confirmed in combined test runs; True Accessories hides the bar of a resting Mimic until it wakes.
- **Sodium and Iris** – confirmed in a release test run, also with an active shader pack.
- **Servers** – client-side only; nothing needs to be installed on the server. On servers, damage numbers are read from the health change, so a finishing hit shows at most the health that was left.
- **Other health bar, damage number or boss bar mods** – not supported at the same time.
- **Forge and NeoForge** – not available; True HealthBar is made for Fabric only.

### Requirements
- **[Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api)** – for Minecraft 26.3, on the client.
- **True Core** – already included in the mod file; no separate download.
```

## Get the file from GitHub
1. Open https://github.com/chillo187/MavenMC/actions/workflows/release-check.yml (signed in).
2. Click **Run workflow**, keep branch `main`, enter the mod name (`healthbar`; several separated by spaces) and click
   **Run workflow**.
3. Wait for the green check mark (about 10 minutes), then click the run.
4. At the bottom under **Artifacts**, download **release-jars**, unzip it and upload `true_healthbar-<version>+mc26.3.jar`.

Never upload a jar from your own build folder – only this file passed the release check.

## Upload form (not part of the page text)
| Field | Value |
|---|---|
| File | `true_healthbar-0.1.0+mc26.3.jar` – workflow "Release check", artifact `release-jars` (SHA-256 see below) |
| Logo | `true_healthbar_logo.png` (400 × 400) |
| Class / main category | Mods / Map and Information (also: Cosmetic, Utility & QoL) |
| License | All Rights Reserved |
| Release type | Beta |
| Game version, loader, Java | 26.3, Fabric, Java 25 |
| Environment | Client |
| Relations | Fabric API – required dependency; True ModMenu – optional dependency |

SHA-256 of the checked jar (release check run 50544046184): `6dbe24dff07ff96676b51ea4d6bb113701704930b7e3f344a2178bd5d727b174`

## File changelog (0.1.0)
```markdown
- First beta release.
- Health bars above mobs and players in 14 looks, with health text, names and health drain; never through walls.
- Damage and healing numbers with three fonts, colours by hit size and the real damage in singleplayer.
- Boss bars in twelve styles with an optional boss head, own colours and name colour.
- Mini-boss bars for the Warden, the Elder Guardian and the Ravager (off by default).
- All settings on the key H with a live preview.
```
