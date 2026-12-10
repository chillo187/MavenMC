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
  cyan text (`#22D3EE` as in the True mod icons; owner 2026-12-10, before: white) with shadow, no box.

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

## 10. Extension 0.2.0 – dynamic elytra flight and mount steering
_Status: approved by the owner 2026-12-10 (answers in 10.6); F1 accepted 2026-12-10; F2 (10.3) accepted except for the turning speed in view 4; faster there and extended to happy ghasts (10.8), waiting for his check._

Owner decisions 2026-12-10: elytra flight after "Do a Barrel Roll", switchable, **without thrust – not even as a
setting**; used in first person and in views 4 and 5. Order: finish 0.1.0, then flight, then mounts. The first version
of the mount steering (own turning speed only) did not meet the expectation, because looking around still turned the
horse; the owner chose the steering in 10.3 instead.

### 10.1 References (checked 2026-12-10 on their public project pages)
| Mod | Licence | Used for |
|-----|---------|----------|
| Do a Barrel Roll (enjarai) | GPL-3.0 | controls, banking, smoothing, rolling character in third person |
| Better Mount Steering (Seramicx) | MIT | own turning speed for mounts (its default: 0.25 of the way per tick) |

Own code only; GPL code must not be copied, because True Perspective is not GPL. The pages do not list the default
values of Do a Barrel Roll; ours are tuned in the owner's check.

### 10.2 Elytra flight
- Only while gliding, in first person and in views 4 and 5. The vanilla views 2 and 3 keep vanilla controls.
- Mouse left/right rolls, mouse up/down pitches, A and D yaw. Pitch does not stop at straight up or down, so loops and
  barrel rolls are possible.
- Banking: a tilted character also turns a little into the curve. Smoothing softens all three movements.
- Camera and character tilt together. On landing or when gliding ends the view levels out smoothly.
- Flight physics and fireworks stay vanilla. There is no thrust.
- Client-only: other players do not see the roll.

### 10.3 Mount steering
Reference: the Better Horse mods. In first person and in views 4 and 5; the vanilla views 2 and 3 keep vanilla steering.

- W rides forward, S backward, A and D turn the mount, also on the spot. The mount keeps its direction while the rider
  looks around. The view turns along with the mount.
- View 4: looking around is unlimited and the rider looks ahead. First person and view 5: at most 90° to each side.
- Attacking or using something turns the rider to the crosshair, not the mount.
- Horses and their relatives, camels, pigs and striders (these two run by themselves while the rod is held, as in vanilla).
- Setting "Walk and sprint" (off by default): horses, relatives and camels walk at 33 %, full speed with the sprint key.
- Client-only. The server turns a mount to the look it receives from the rider; therefore it receives the direction of the
  mount unless the rider attacks or uses something. Other players then see the rider looking ahead.
- Not included: boats, nautilus.

Places: `KeyboardInput.tick` (keys), `LivingEntity.travelRidden` (the rider looks ahead while the mount moves, so every
mount keeps its own vanilla rules), `LocalPlayer.sendChanges` (look for the server), `Camera.alignWithEntity` (view).

### 10.4 New settings
| Setting | Default |
|---------|---------|
| Dynamic elytra flight | on |
| Sensitivity of roll, pitch and yaw | 100 % each |
| Smoothing, banking strength | 50 %, 50 % |
| Invert pitch; swap roll and yaw | off |
| Level out automatically | off |
| Steer mounts with the keys | on |
| Turning speed of mounts | 100 % (5° per tick, 10° in view 4) |
| Walk and sprint | off |

### 10.5 Technical outline and risks
- The flight keeps its own orientation (three axes, `Orientation`, steered in `Flight`). The player's yaw and pitch are derived from its forward direction,
  so vanilla's flight physics, `hitResult` and the server see a normal look direction; the roll exists only on screen.
- Places: `MouseHandler.turnPlayer` (already ours), `Camera.setRotation` (roll). The character needs no own mixin:
  `LevelExtractor.extractEntity` (already ours) puts the attitude into the render state, where vanilla keeps its tilt.
- **Flying through straight up or down** flips yaw by 180° in one step. The server accepts it, but the reference warns that
  loops and fast camera movement can look like cheating to a server's anti-cheat. The settings text mentions it.
- A tilting picture can cause motion sickness; hence the switch and the banking strength.
- Tests: unit tests for the orientation (loop, full roll, no drift, levelling), client game test with a real glide in
  first person and views 4 and 5, including landing.

### 10.6 Owner answers (2026-12-10, all as recommended)
1. Views 4 and 5: the camera tilts with the character.
2. The mouse rolls, A/D yaw; a setting swaps them.
3. Automatic levelling is a setting, off by default.

### 10.7 Packages
| # | Content |
|---|---------|
| F1 | Elytra flight: orientation, controls, tilt, settings, tests |
| F2 | Mount steering with the keys (10.3) |
| F3 | Happy ghast (10.8), fine tuning, benchmark, changelog, 0.2.0 |

### 10.8 Happy ghast (owner, 2026-12-10: "the same for ghasts")
- Same keys, limits, turning speed and settings as in 10.3. "Walk and sprint" does not apply.
- A and D no longer fly sideways; the setting "Steer mounts with the keys" brings vanilla steering back.
- Vanilla turns a ghast only slowly after the look (a share per tick); with our steering it turns at once.
- Views 4 and 5 keep the camera further away on big mounts, with vanilla's attribute `camera_distance`.
- Flight like the reference Better Happy Ghast Controls (public project page, checked 2026-12-10; All Rights Reserved, own code
  only; owner request 2026-12-10). In **every** view, so that sneak never means "get off" in one view and "sink" in another:
  - The ghast keeps its height, also when the rider looks up or down.
  - Jump climbs, sneak sinks (both at half the forward speed, vanilla's rule for jump).
  - Pressing sneak twice gets off (short first press, at most 5 ticks between). The keys are shown once after mounting.
  - The sprint key or pressing W twice (vanilla's "sprint window" option) doubles the speed.
  - The ghast starts and stops at once instead of gliding.

| Setting | Default |
|---------|---------|
| Ghast: speed | 100 % (50–300) |
| Ghast: sprint speed | 200 % (100–300) |
| Ghast: height with the look | off |
| Ghast: smooth glide | off |

- Client-only: the server never hears of the sneak key while it only sinks. Places: `KeyboardInput.tick` (keys),
  `HappyGhast.getRiddenInput` (movement). Foreign servers may limit the higher speed or have rules against it.
- Not taken over from the reference: flying sideways (A and D turn), profiles, separate speeds per direction, and everything
  that needs the mod on the server (size, reach, mining penalty, roaming, sounds).
