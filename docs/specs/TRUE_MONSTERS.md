# True Monsters – specification

_Owned by the True Monsters chat. Status: `docs/status/TRUE_MONSTERS.md`._

## 1. Goal
Own monsters (and later bosses) for the MavenMC modpack, later also released as a mod of its own. The owner designs the
look with an image generator (concept sheet per monster); development builds everything else: model, textures,
animations, attacks, effects, particles, attributes. Vanilla-friendly: looks and behaves like it belongs in Minecraft.

## 2. Technology (development decision)
- Vanilla systems only, no extra library: cuboid entity model (`EntityModel` + `LayerDefinition`), vanilla keyframe
  animations (`AnimationDefinition` / `KeyframeAnimation`, like the warden and the camel), glow via the vanilla emissive
  layer (`LivingEntityEmissiveLayer` + `entityTranslucentEmissive`, like the warden's spots), vanilla particles and
  sounds. Shader packs therefore style the glow and the particles on their own.
- Model geometry and textures come from one generator per monster (`tools/monsters/`): the same file defines the
  cuboids, paints the 16 px-per-block texture after the concept's palette and generates `createBodyLayer`. A software
  preview (`preview_*.py`) checks model and texture before a game test; the client game test writes screenshots into
  the CI log.

## 3. Monster 1: Magma Monitor (working name; concept "Feuerwaran", owner 2026-12-12)
Owner decision 2026-12-12: build the finished monster first (spawn egg, model, textures, animations) so he can judge it
in game; size as recommended (~3.5 blocks instead of the concept's 6); names and spawning are decided later.

| Topic | Value |
|-------|-------|
| Look | blocky basalt lizard: basalt grey/charcoal scales, network of glowing lava cracks (orange, ember red edges), bone horns, dorsal spikes and claws, glowing yellow eyes, ash-beige/orange belly and throat, black mouth with teeth |
| Size | about 3.6 blocks long incl. tail, 1.5 blocks wide (splayed legs), hitbox 1.5 x 1.3 |
| Animations | idle (breathing, tail sway), walk (diagonal lizard gait, body sway, tail wave), bite, fire breath (wind-up, fire, back) |
| Behaviour | neutral: wanders and looks at players; fights back only when hurt |
| Bite | 7 damage, ember particles |
| Fire breath | target 2.2–4.5 blocks away and in sight: 0.5 s wind-up, 2.5 s fire, cone 5 blocks / 60°, 2 fire damage every 0.5 s, burning 5 s; every ~8 s; never sets blocks on fire; own damage type `true_monsters:fire_breath` (counts as fire: fire resistance protects; no knockback) |
| Values | 40 health, armour 6, speed 0.25, knockback resistance 0.5, follow range 20, step height 1, immune to fire and lava |
| Effects | glowing cracks/eyes/throat that pulse slowly, full glow while breathing fire; smoke from the nostrils, rare lava pops, flames + smoke + lava sparks from the mouth |
| Sounds | vanilla ravager voice (higher pitch), blaze shot and fire sounds for the breath |
| Spawn egg | own 16 x 16 egg in the vanilla spawn egg tab |
| Names | working names: "Magma Monitor" (en_us), "Feuerwaran" (de_de) – owner decides later |

Not yet decided (owner, later): final name, natural spawning (biomes, frequency), drops/XP, warning before attacking
when a player comes close (concept: "hostile when players get too close").

## 4. Packages
- **M1** (2026-12-12): mod skeleton + Magma Monitor complete for the owner's look in game (everything in section 3).
- Later: owner feedback on M1, then spawning, drops, the "too close" warning, settings; next monsters and bosses.
