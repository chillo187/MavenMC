# True Perspective – CurseForge page

Owner upload as **Beta** (owner decision 2026-12-10). File: `true_perspective-0.2.0+mc26.3.jar` from the workflow
"Release check" (artifact `release-jars`). Logo: `true_perspective_logo.png` (400 × 400).

| Field | Value |
|---|---|
| Name | True Perspective |
| Summary | More views on F5, a free and an over-the-shoulder camera, dynamic elytra flight and better riding. |
| Class / main category | Mods / Cosmetic (also: Utility & QoL) |
| License | All Rights Reserved |
| File: release type | Beta |
| File: game version, loader, Java | 26.3, Fabric, Java 25 |
| File: environment | Client |
| Relations | Fabric API – required dependency; True ModMenu – optional dependency |

## Description

**More views, better flying and riding. Client-side only.**

### Views (F5)
- **Five views:** First-Person, Third Person Vanilla, Third Person Frontal Vanilla, Free Third Person and Shoulder
  Surfing. Every view except first person can be removed from the cycle.
- **Free Third Person:** the mouse moves only the camera, 360° around you. Your character turns to where you walk and
  faces the crosshair when you attack, mine, build or use items.
- **Shoulder Surfing:** an over-the-shoulder camera. Press `U` to switch between left and right. Distance, offset and
  height are adjustable.
- **Accurate aiming:** attacks, arrows and blocks go where the crosshair points.
- **See-through character:** your character, including armor and held items, becomes semi-transparent when the camera
  is close. Only you see this.
- **View name:** appears briefly above the hotbar when you switch views.
- **Remembers your view:** the game starts in the view you used last.

### Elytra flight
- **Dynamic flight:** roll, loop and bank into curves. The mouse rolls and pitches, `A`/`D` yaw.
- **Vanilla physics:** no added thrust.

### Riding
- **Mount steering:** `W` rides forward and `A`/`D` turn the mount, while you look around freely. Works with horses
  and their relatives, camels, pigs, striders and happy ghasts.
- **Walk and sprint (optional):** horses, their relatives and camels walk by default and run only while you hold the
  sprint key.
- **Happy ghast flight:** the ghast keeps its height and stops instantly. Jump climbs, sneak descends, sprint doubles
  the speed, and a double-tap on sneak dismounts.

Elytra flight and mount steering work in First-Person, Free Third Person and Shoulder Surfing. The ghast's height and
speed controls work in all five views. Elytra flight, mount steering, transparency and the view name can each be
turned off. To change settings in-game, install **True ModMenu**.

### Compatibility
- Minecraft: Java Edition 26.3, Fabric. No Forge or NeoForge version.
- Client-side only: not needed on the server, works on vanilla and modded servers.
- Tested with Sodium and Iris, also with an active shader pack.
- Works together with all True mods.
- Other camera mods are not supported at the same time.
- Some servers may restrict loops or the faster ghast flight. Both can be turned off or reduced.
- Known limitation: the enchantment glint on armor is hidden while the character is transparent.

### Requirements
| Requirement | Version | Note |
|---|---|---|
| Minecraft: Java Edition | 26.3 | required |
| Java | 25 or newer | required |
| Fabric Loader | 0.20.1 or newer | required |
| Fabric API | for 26.3 | required, separate download |
| True Core | 0.3.0 or newer | required, **already included** in the mod file |
| True ModMenu | 0.1.1 | optional; needed to change settings in-game |
