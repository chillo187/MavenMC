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
- **One source per monster** (`tools/monsters/<monster>.py` on top of `tools/monsters/monsterkit.py`): the file defines
  the cuboids, paints the 16 px-per-block texture after the concept's palette and defines the keyframe animations. The
  kit packs the texture layout and generates `createBodyLayer` and the Java animation class, and renders previews of the
  model and of any animation frame with the game's own matrices, UV mapping and interpolation - model, texture and
  animations are compared with the concept sheet before a game test. The client game test then writes real in-game
  screenshots into the CI log.
- Quality bar (owner 2026-12-13, "less blocky, high quality"): many small cuboids instead of a few big ones (the
  Magma Monitor has 79), stepped and rotated shapes, jointed limbs, separate claws/teeth/spikes, recessed eyes; lava
  veins are 1 pixel wide lines.
- **The concept sheet is copied, not re-imagined** (owner 2026-12-13): the monster file marks the sheet's side, front
  and back views as quads; `python3 tools/monsters/<monster>.py extract <sheet>` reads them per texel and stores the
  result as `tools/monsters/<monster>_concept.json` (the sheet itself stays with the owner, the generator runs without
  it). Details the sheet shows large (eye with pupil and glint, nostrils, mouth, claws) are painted as pixel maps
  after it.

## 3. Monster 1: Magma Monitor (working name; concept "Feuerwaran", owner 2026-12-12)
Owner decision 2026-12-12: build the finished monster first (spawn egg, model, textures, animations) so he can judge it
in game; size as recommended (~3.5 blocks instead of the concept's 6); names and spawning are decided later.

| Topic | Value |
|-------|-------|
| Look | basalt lizard after the concept's turnaround: mottled charcoal/basalt plates, an open network of thin glowing lava veins (orange, yellow where veins meet, ember red edges), orange band along the belly edge, orange belly scutes, dewlap and lower jaw, bone horns, spikes, claws and teeth |
| Head | skull with a sloped brow plate over recessed yellow eyes (angry: shadowed inner top), cheek glow, nose bridge, snout with nose pad and two nostrils, dark red mouth line, glowing lower lip, jaw with teeth and tongue, two-step horns, crest |
| Size | about 4 blocks long incl. tail, 1.2 blocks wide, 1.1 high at the back (1.5 with horns), hitbox 1.5 x 1.3 |
| Legs | sturdy upright legs outside the body like the concept: thigh, shin and flat paw (jointed), three separate block claws per paw |
| Animations | idle (breathing, nod, tail sway), walk (diagonal pairs; a leg folds, lifts its paw 2 px and travels forward, paws stay level; shoulders and hips swing against each other; tail wave), bite (rear up with open jaw, lunge, snap), fire breath (wind-up, braced legs, jaw wide open, raised tail, sweeping head) |
| Behaviour | always aggressive (owner decision 2026-12-13, differs from the concept's "neutral"): hunts every player it sees and whoever hurts it |
| Bite | 7 damage, ember particles |
| Fire breath | target 2.2–4.5 blocks away and in sight: 0.5 s wind-up, 2.5 s fire, cone 5 blocks / 60°, 2 fire damage every 0.5 s, burning 5 s; every ~8 s; never sets blocks on fire; own damage type `true_monsters:fire_breath` (counts as fire: fire resistance protects; no knockback) |
| Values | 40 health, armour 6, speed 0.25, knockback resistance 0.5, follow range 20, step height 1, immune to fire and lava |
| Effects | glowing cracks/eyes/throat that pulse slowly, full glow while breathing fire; smoke from the nostrils, rare lava pops, flames + smoke + lava sparks from the mouth |
| Sounds | vanilla ravager voice (higher pitch), blaze shot and fire sounds for the breath |
| Spawn egg | own 16 x 16 egg in the vanilla spawn egg tab |
| Names | working names: "Magma Monitor" (en_us), "Feuerwaran" (de_de) – owner decides later |

Not yet decided (owner, later): final name, natural spawning (biomes, frequency), drops/XP.

## 4. Packages
- **M1** (2026-12-12): mod skeleton + Magma Monitor complete for the owner's look in game (everything in section 3).
- **M1b** (2026-12-13, owner feedback): always aggressive, texture closer to the concept (chunky pixels, open cracks,
  dark face, orange jaw and flank), sprawling three-part legs with a new walk cycle and big claws.
- **M1c** (2026-12-13, owner feedback "too blocky, claws one line, eyes/nose/mouth/belly"): model rebuilt from 26 to
  91 cuboids, new texture and animations from the new one-source tooling (section 2).
- **M1d** (2026-12-13, owner feedback "model is good, rework the textures, copy the concept"): lava veins of flanks,
  tail and legs read from the concept sheet, eye with slit pupil and glint, calm basalt plates, plain block claws
  (79 cuboids).
- Later: spawning, drops, settings; next monsters and bosses.
