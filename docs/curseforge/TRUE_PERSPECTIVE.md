# True Perspective – CurseForge page

Follows `docs/curseforge/TEMPLATE.md`. Release: **0.2.0** (Beta). Paste only the contents of the blocks.

## Mod Name
```text
True Perspective
```

## Short Description
```text
More camera views on F5, a free and an over-the-shoulder camera, dynamic elytra flight and better riding.
```

## Full Description
Paste with the editor set to Markdown:
```markdown
True Perspective adds a free third-person camera and an over-the-shoulder view to the F5 cycle, while attacks, arrows and blocks still go exactly where the crosshair points. It also makes elytra flight dynamic and lets you steer mounts with the keys while you look around freely. It runs on the client only and works on vanilla servers.

### Features
#### Five Camera Views
F5 cycles through First Person, the two vanilla third-person views, Free Third Person and Shoulder Surfing; every view except first person can be removed from the cycle, and the game starts in the view you used last.

#### Free Third Person
The mouse moves only the camera, 360° around you, while your character turns to where you walk and faces the crosshair when you attack, mine, build or use items.

#### Shoulder Surfing
An over-the-shoulder camera whose side you switch with `U`, with adjustable distance, sideways offset and height.

#### Accurate Aiming
Attacks, arrows and placed blocks go to the point under the crosshair in every view.

#### See-Through Character
When the camera comes close, your character with armor and held items becomes semi-transparent on your screen only; strength and distance are adjustable.

#### View Name
The name of the new view appears briefly above the hotbar when you switch, and can be turned off.

#### Dynamic Elytra Flight
Roll, loop and bank into curves: the mouse rolls and pitches, `A` and `D` yaw, and flight physics stay vanilla without extra thrust; sensitivity, smoothing, banking, inverted pitch and automatic levelling are adjustable, and the feature can be turned off.

#### Mount Steering
`W` rides forward and `A` and `D` turn the mount while you look around freely, for horses and their relatives, camels, pigs, striders and happy ghasts; turning speed is adjustable and the feature can be turned off.

#### Walk and Sprint on Mounts
Optionally, horses, their relatives and camels walk by default and run only while you hold the sprint key.

#### Happy Ghast Flight
In every view the happy ghast keeps its height and stops instantly: jump climbs, sneak descends, sprint doubles the speed and a double-tap on sneak dismounts, with adjustable speeds.

### Compatibility
- **True ModMenu** – confirmed: install it to change all settings in-game in the True settings screen.
- **Sodium and Iris** – confirmed in a test run, also with an active shader pack.
- **Servers** – client-side only; nothing needs to be installed on the server. Some servers may restrict loops or the faster ghast flight; both can be turned off or reduced.
- **Other camera mods** – not supported at the same time.
- **Known limitation** – the enchantment glint on armor is hidden while your character is semi-transparent.
- **Forge and NeoForge** – not available; True Perspective is made for Fabric only.

### Requirements
- **[Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api)** – for Minecraft 26.3, on the client.
- **True Core** – already included in the mod file; no separate download.
```

## Get the file from GitHub
1. Open https://github.com/chillo187/MavenMC/actions/workflows/release-check.yml (signed in).
2. Click **Run workflow**, keep branch `main`, enter the mod name (`perspective`; several separated by spaces) and click
   **Run workflow**.
3. Wait for the green check mark (about 10 minutes), then click the run.
4. At the bottom under **Artifacts**, download **release-jars**, unzip it and upload `true_perspective-<version>+mc26.3.jar`.

Never upload a jar from your own build folder – only this file passed the release check.

## Upload form (not part of the page text)
| Field | Value |
|---|---|
| File | `true_perspective-0.2.0+mc26.3.jar` – workflow "Release check", artifact `release-jars` |
| Logo | `true_perspective_logo.png` (400 × 400) |
| Class / main category | Mods / Cosmetic (also: Utility & QoL) |
| License | All Rights Reserved |
| Release type | Beta |
| Game version, loader, Java | 26.3, Fabric, Java 25 |
| Environment | Client |
| Relations | Fabric API – required dependency; True ModMenu – optional dependency |

## File changelog (0.2.0)
```markdown
- Dynamic elytra flight: roll, loop and bank into curves; vanilla physics, no extra thrust.
- Mount steering with the keys while you look around freely, for horses and their relatives, camels, pigs, striders and happy ghasts.
- Happy ghast flight: keeps its height, stops instantly, jump climbs, sneak descends, sprint doubles the speed.
- Optional walk and sprint for horses, their relatives and camels.
- The camera keeps more distance on big mounts; the view name is shown in the True cyan.
```
