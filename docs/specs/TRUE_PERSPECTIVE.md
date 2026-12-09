# True Perspective – specification

_Status: approved by the owner 2026-12-09 ("alles wie empfohlen"; answers in section 9)._
_Owned by the True Perspective chat (handover name: "True Third Person"; renamed by the owner 2026-12-09 because a
foreign mod "True Third Person" already exists on CurseForge)._

## 1. Goal
F5 cycles through five views instead of three. The three vanilla views stay unchanged; a free third-person camera and
an over-the-shoulder camera are added. A short text shows the active view, and the own character becomes
semi-transparent when the camera comes close.

Mod id `true_perspective`, Java package `net.mavenmc.perspective`, folder `minecraft/mods/perspective`.
Client-only: no server part, so it also works on servers without the mod.

## 2. References (checked 2026-12-09 on their public project pages)
| Mod | Licence | Used for |
|-----|---------|----------|
| Better Third Person (Socolio) | All Rights Reserved, no source link on its page | behaviour of view 4; public information only |
| Shoulder Surfing Reloaded (Exopandora) | MIT, has a 26.3 Fabric build | behaviour of view 5, crosshair rules, default offsets |
| Leawind's Third Person | MIT | character becomes semi-transparent when the camera is near |

All code is written by us; no code or assets are copied. If MIT code is ever taken over, its licence notice must ship
with the mod.

Not verified yet: the references' exact in-game feel, and Leawind's fade distances (not documented publicly). Our
values are tuned in the owner's visual check.

## 3. Owner decisions (2026-12-09)
1. Name: True Perspective.
2. F5 order: first person, vanilla back, vanilla front, free, shoulder.
3. Shoulder view is one F5 step; a key switches the side, and the text shows the new side.
4. In the shoulder view the character always faces where the player aims.
5. The character becomes semi-transparent when the camera is near.
6. Every view change shows the view's name briefly on the HUD.

## 4. Features

### 4.1 Views (key F5, the vanilla key mapping)
| Step | View | Text |
|------|------|------|
| 1 | First person (vanilla) | First-Person |
| 2 | Third person back (vanilla) | Third Person Vanilla |
| 3 | Third person front (vanilla) | Third Person Frontal Vanilla |
| 4 | Free camera | Free Third Person |
| 5 | Shoulder camera | Shoulder Surfing Left / Shoulder Surfing Right |

The texts are the owner's wording and the same in every game language.

### 4.2 View 4 – Free Third Person (reference: Better Third Person)
- The mouse turns only the camera, 360° around the character.
- W/A/S/D move relative to the camera in 8 directions; the character turns smoothly into the walking direction.
- Attacking, mining, placing, using an item, guarding: the character first turns to the point under the crosshair.
  While the button is held (bow, mining, guard) it keeps facing that point.
- Riding (horse, pig), swimming and elytra flight are supported, like the reference.
- The crosshair is visible.

### 4.3 View 5 – Shoulder Surfing (reference: Shoulder Surfing Reloaded)
- Camera beside and behind the character; default offset as in the reference (0.75 blocks sideways, 4 blocks back).
- Mouse, camera and character turn together.
- Key **U** switches left/right with a smooth move. The draft had O, but 26.3 uses O for the friends screen (checked in
  the 26.3 defaults); U is free in vanilla and in all True mods.
- The crosshair stays in the centre, and hits land where it points (section 5.2).
- A wall behind the player moves the camera closer (it stays beside the head); a wall beside him moves it to the centre.

### 4.4 Semi-transparent character (reference: Leawind's Third Person)
- All third-person views (2–5): below a camera distance the own character fades smoothly, at most to 50 %.
- Only on the own screen; other players see nothing of it.
- Armor, held items and the parts of other True mods (backpack, sheathed weapon, accessories) fade as well, without
  changes in those mods: in 26.3 the whole character with all layers is submitted through one
  `SubmitNodeCollector` (`LivingEntityRenderer.submit`). P4 wraps that collector for the own player and gives every
  part a translucent render type and the alpha. Built and checked with screenshots (armor, shield,
  sword, sheathed sword, backpack). While faded, the enchantment shimmer of armor is missing. Health bars, names and
  flames stay solid; the character in the inventory screen stays solid too.

### 4.5 View name on the HUD
- Appears on every F5 press and on every side switch, stays about 1.5 s and fades out. Pressing again replaces it.
- Hidden with F1. One line above the place of vanilla's short messages (so both stay readable),
  white text with shadow, no box.

### 4.6 Settings (True settings screen)
| Setting | Default |
|---------|---------|
| Views 2, 3, 4 and 5 in the F5 cycle, each on/off | on (first person always stays) |
| Remember the last view after a restart | on |
| Show the view name | on |
| Free view: camera distance, turning speed of the character | 4 blocks, 100 % |
| Shoulder view: distance, sideways offset, height, start side | 4 / 0.75 / 0 blocks, right |
| Transparency: on/off, strength, distance | on, 50 %, begins at 2 blocks, full from 1 block on |

### 4.7 Not included
Features of the references that the owner did not ask for: free-look key, camera keys (arrows, page up/down), zoom by
mouse wheel, dynamic crosshair, obstacle marker, own field of view, camera sway.

## 5. Technical outline
### 5.1 View state
Vanilla's `CameraType` is an enum and stays untouched. Views 4 and 5 set `THIRD_PERSON_BACK` plus an own view state.
Code of other mods that asks `getCameraType().isFirstPerson()` (True Combat `FirstPersonLift`, True HealthBar
`HealthBarRenderer`) therefore keeps working. If other code sets the camera type directly, the own state is reset.

### 5.2 Aiming (must hold for True Combat)
True Combat reads `minecraft.hitResult`, and as a fallback the ray along `player.getViewVector(1)`; its attack packet
sends the player's yaw. Rule for views 4 and 5:
- Our camera keeps its own yaw and pitch (`OwnCamera`); turns of the player from outside (teleport, boat) move it.
- The aim point is the first block or entity on the camera's line of sight, starting beside the player: what stands
  between the camera and the player is ignored.
- Vanilla's pick runs with the player looking exactly at the aim point. Reach and blocks in the way stay vanilla's
  decision, the reach never grows.
- The player turns towards the aim point: smoothly while nothing is used, at once while a button is held. Before an
  attack or use he faces it exactly and the server gets the rotation first.
- Walking input is turned by the difference between camera and player, so W goes straight along the camera.

### 5.3 Movement in view 4
The character turns smoothly into the walking direction while the walking direction itself follows the keys at once
(`OwnCamera.walkingInput`). True Combat's roll takes its direction from input and yaw (`DodgeClient`) and goes where the
player walks (tested). Our `KeyboardInput` mixin runs after True Combat's: its stop during attacks also stops turning.
On land the character looks straight ahead while walking, under water he follows the camera up and down, while gliding
he looks where the camera looks. Only living mounts turn with the keys; boats and minecarts keep vanilla steering.

### 5.4 Mixins and 26.3 API
Mixins (all client): `Camera` (direction, position), `Minecraft` (F5 order, pick, face the target; priority
500 so it runs before True Combat's attack and use hooks), `MouseHandler` (turning), `Hud` (crosshair), `KeyboardInput`
and `ClientInput` (walking, sprinting), `LevelExtractor` and `LivingEntityRenderer.submit` (fading; the latter shared
with True HealthBar), accessors for `RenderType`/`RenderSetup`, and the optional hook into True HealthBar's `EntityTracker.pick`. Shared with True Combat: `Minecraft.startAttack`,
`Minecraft.startUseItem`, `KeyboardInput.tick`.

## 6. Interaction with other mods
- **True HealthBar:** its "looked at" target uses a ray from the player's eye (`EntityTracker.pick`). View 5: the
  player looks at the crosshair point, so it fits without any change. View 4: while walking the player looks elsewhere;
  solved here with an optional mixin (active only when True HealthBar is installed) that runs that pick in
  crosshair direction (tested). No change in True HealthBar needed (owner wish 2026-12-09).
- **True Combat:** attack target, step, roll, guard, bow and crossbow are tested in views 4 and 5.
- **True HUD:** no dependency.
- Keys used by True mods: left Alt, R (True Combat), B (True Backpacks), H (True HealthBar).
- Other camera mods installed at the same time are not supported.

## 7. Packages
| # | Content | Owner check |
|---|---------|-------------|
| P1 | Mod skeleton, five-step F5 cycle, view name, settings | together with P2 |
| P2 | Shoulder view with side switch and aiming | F5 order, text, aiming with sword, bow, blocks |
| P3 | Free view incl. riding, swimming, elytra | walking, fighting, rolling, riding |
| P4 | Semi-transparent character | narrow rooms, with armor, backpack and weapons |
| P5 | Fine tuning, icon, benchmark, changelog, 0.1.0 | final check |

## 8. Tests
- Unit: view cycle with disabled views, input conversion in 8 directions, angle smoothing, aim point, fade curve.
- Client game test with real simulated input: F5 through all views, side switch, walking in view 4, hitting a mob and
  placing a block at the crosshair in views 4 and 5.
- Combined run with all True mods. Dedicated server check. Frame time measured before and after.

## 9. Owner answers (2026-12-09, all as recommended)
1. View name above the hotbar where vanilla shows short messages, white text with shadow, no box.
2. Views can be removed from the F5 cycle in the settings; first person always stays.
3. The game starts in the view used last.
4. The risks (transparency of other mods' parts, True HealthBar target) are solved inside this mod.
