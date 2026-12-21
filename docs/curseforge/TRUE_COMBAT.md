# True Combat – CurseForge page

Follows `docs/curseforge/TEMPLATE.md`. Release: **0.9.0** (Beta). Paste only the contents of the blocks.

## Mod Name
```text
True Combat
```

## Short Description
```text
Animated weapon combos, guard, dodge roll and stamina for Minecraft, with server-checked hits and every system switchable.
```

## Full Description
Paste with the editor set to Markdown:
```markdown
True Combat turns Minecraft's click-to-hit fighting into animated melee combat: every weapon type has its own combos, sprint and jump attacks, and the server checks each hit against the real swing of the blade. A guard, a dodge roll and a shared stamina pool add timing and positioning to every fight. Each system can be switched off on its own, and gameplay settings are decided by the server.

### Features
#### Weapon Combos
Attacks play animated multi-hit combos of the weapon's type – sword, greatsword, longsword, tachi, katana, dagger, spear, trident and bare fists – and one swing can hit several enemies; looking at a block still mines it.

#### Sprint and Jump Attacks
Attacking while sprinting starts a dash attack that carries you forward, and attacking in the air starts a jump attack with its own animation.

#### Dual Wielding
A sword or a dagger in each hand attacks with dedicated dual-wield combos.

#### Hit Stun
Mobs hit by a combo stop for a short moment and cannot attack; heavier weapons stun longer, and knockback resistance shortens it.

#### Guard
Hold right click with a sword, greatsword, longsword, tachi, katana or spear to block melee hits from the front; each blocked hit costs stamina, and without stamina the guard breaks and you stagger.

#### Dodge Roll
Press left Alt to roll in the direction you are moving; distance is adjustable, and short invulnerability after the roll start is available as an option (off by default).

#### Stamina
Rolls and blocked hits use stamina: every player starts with two rolls' worth, bonuses raise it to five, and it refills on its own; spending it all leaves you exhausted until one roll is back.

#### Stamina Display
Stamina is shown as arrows above the hunger bar with your roll key next to them, or as a bar or a wheel near the crosshair; color, visibility, a ready sound and a ready flash can be changed.

#### Enchantments
Three new enchantments from the enchanting table, villagers and loot: Acrobat (chest and leg armor) refills stamina faster, Longfooted (boots) makes rolls longer, and Stamina (chest armor) adds more stamina.

#### Combat Stances
Players hold their weapon in the stance of its weapon type while standing, walking and running.

#### Bow and Crossbow Animations
Bows and crossbows get stances, aiming that follows your view up and down, shooting and reloading animations in third person; first person stays vanilla.

#### Sheathed Weapons
Press `R` to put the weapon in your hand onto your back or hip, where everyone can see it, and press again to draw it; sheathed weapons drop with your inventory on death.

#### Swing Through Grass
Weapons swing through grass, flowers and cobwebs when an enemy stands behind them; otherwise these blocks are mined as usual.

#### Weapon Trails and Swing Sounds
A light streak follows the blade in third person (switchable), and every swing makes a sound that fits the weapon.

#### First Person View
Choose whether attacks in first person move only the weapon, the arms and the weapon, or nothing at all.

#### Weapons from Other Mods
Weapons from other mods get a weapon type from their item name (for example a ruby katana becomes a katana), and data packs can assign weapon types with item tags.

#### Server Control
Combos, guard, dodge roll and stamina are configured on the server in `config/true_combat.json`, and operators apply changes with `/truecombat reload`.

### Compatibility
- **True ModMenu** – confirmed: install it to change all settings in-game.
- **True HUD** – confirmed: the stamina display can be moved in the HUD editor.
- **True Weapons** – confirmed: its weapons use the True Combat weapon types and combos.
- **True Enchanting** – confirmed: it shows descriptions for the three True Combat enchantments.
- **Bendable Cuboids** – recommended: it bends arms and legs during the animations; without it the animations play with straight limbs. Confirmed in a test run.
- **Sodium and Iris** – confirmed in a test run, also with an active shader pack.
- **Other combat mods** – when Better Combat or Epic Fight is installed, the True Combat weapon combos switch off on their own; guard, dodge roll and stamina keep working. Playing them together has not been tested.
- **Servers** – install True Combat on the server and on every client. Playing on servers without the mod has not been tested.
- **Forge and NeoForge** – not available; True Combat is made for Fabric only.

### Requirements
- **[Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api)** – required on the client and the server.
- **Player Animation Library** – already included in the mod file; no separate download.
- **True Core** – already included in the mod file; no separate download.
```

## Get the file from GitHub
1. Open https://github.com/chillo187/MavenMC/actions/workflows/release-check.yml (signed in).
2. Click **Run workflow**, keep branch `main`, enter the mod name (`combat`; several separated by spaces) and click
   **Run workflow**.
3. Wait for the green check mark (about 15 minutes), then click the run.
4. At the bottom under **Artifacts**, download **release-jars**, unzip it and upload `true_combat-<version>+mc26.3.jar`.

Never upload a jar from your own build folder – only this file passed the release check.

## Upload form (not part of the page text)
| Field | Value |
|---|---|
| File | `true_combat-0.9.0+mc26.3.jar` – workflow "Release check", artifact `release-jars` (run 50857142104: https://github.com/chillo187/MavenMC/actions/runs/50857142104), SHA-256 `a0e910e300d5499521c0617c682e9429bf5a45ae0474e2905cca969245c1b824` |
| Logo | `true_combat_logo.png` (400 × 400) |
| Class / main category | Mods / Combat (also: Adventure and RPG) |
| License | GNU General Public License v3.0 (GPL-3.0-or-later); source: https://github.com/chillo187/MavenMC |
| Release type | Beta |
| Game version, loader, Java | 26.3, Fabric, Java 25 |
| Environment | Client and Server |
| Relations | Fabric API – required dependency; Bendable Cuboids – optional dependency; True ModMenu – optional dependency; True HUD – optional dependency |

## Credits (owner maintains; append at the end of the description if wanted)
```markdown
### Credits
- Combat animations and the biped armature: Epic Fight by the Epic Fight Team, used and converted with written permission. True Combat is not official and not affiliated with Epic Fight.
- Attack animations (combos, dash and air attacks): Epic Fight Extra by Asanginxst, P1nero and Super-Awesome-Baby, used and converted with written permission.
- Parts of the code are ported from Epic Fight (GPL-3.0); True Combat is licensed under GPL-3.0-or-later. Source code: https://github.com/chillo187/MavenMC
- Player Animation Library by ZigyTheBird (MIT).
```

## File changelog (0.9.0)
```markdown
- First beta release.
- Weapon combos for nine weapon types with sprint and jump attacks, dual wielding and hit stun; the server checks every hit.
- Guard, dodge roll and stamina with arrows, bar or wheel display; enchantments Acrobat, Longfooted and Stamina.
- Combat stances, bow and crossbow animations, sheathed weapons, weapon trails and swing sounds.
```
