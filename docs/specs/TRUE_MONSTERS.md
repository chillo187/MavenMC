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
- **The concept sheet is copied, not re-imagined** (owner 2026-12-13). Since M2 the kit does this for every monster
  (`monsterkit.py`, section "concept sheet -> texture"): the model is built from measurements of the sheet (`Rig`:
  x, height above the ground, z), an overlay of the model's cuboids on the sheet checks the fit, a `View` per sheet
  view (front, back, side; posed parts with their own four-point fit) says where the model lies in it, and
  `python3 tools/monsters/<monster>.py read <sheet>` reads one colour per texel that a view shows (hidden surfaces
  excluded, the sheet's outlines and white background ignored, colours clustered into a palette). The result is stored
  as `tools/monsters/<monster>_concept.json`; the sheet itself stays with the owner and the generator runs without it.
  What no view shows is completed after the sheet: a lava line that reaches an edge runs on around it, the rest is rock
  in the sheet's own main tones. Details that carry the look (eyes, crystals, feet, mandibles) are painted as pixel maps
  after the sheet. The texel size follows the sheet: one sheet pixel is 2 model pixels for the Ash Guardian, about 1.4
  for the Flame Ghost and 1 for the Magma Beetle - that sets each monster's size.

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

## 3b. Monsters 2-4 (owner concept sheets 2026-12-13)
Owner: build all three at once; Flame Ghost and Magma Beetle only with the sheet's normal attack, no special attack.
All three are hostile like the Magma Monitor (players on sight, and whoever hurts them), immune to fire and lava, have a
glow layer (vanilla emissive layer) and a spawn egg in the vanilla spawn egg tab. Names: English from the owner's list,
German only in de_de. Spawning and drops: later (owner).

| Topic | Ash Guardian (Aschewächter) | Flame Ghost (Flammengeist) | Magma Beetle (Magmakäfer) |
|---|---|---|---|
| Owner note | slow and sluggish, very high damage, tanky | hovers, does not fly | a bit smaller, very nimble and annoying, can climb |
| Look | broad basalt golem: stepped torso with a lava "Y", heavy brow and chin around glowing eyes, big shoulders, huge forearms and fists, glowing soles, lava crystals on hump and spine | horned head with big glowing eyes, slanted shoulder plates, burning arms, body ends in a flame of four segments | stepped dome of rock with broad lava cracks, plated head with nose plate and glowing eyes, two orange mandibles, six legs with glowing feet |
| Size | about 2.5 blocks tall with crystals, 2.2 wide with arms; hitbox 1.6 x 2.4 | 2.4 blocks tall with horns, floats 3 px above the ground; hitbox 0.7 x 2.2 | 1 block wide, 1.1 tall, 1.3 long; hitbox 0.95 x 0.95 |
| Values | 100 health, armour 12, speed 0.17, takes no knockback, follow range 24, step height 1 | 24 health, armour 2, speed 0.23, follow range 28 | 14 health, armour 4, speed 0.36 (spider 0.3), follow range 20 |
| Attack | heavy strike: the fist goes up and lands 0.45 s later - 16 damage plus knockback, only if the target is still within 2 blocks (slow enough to dodge); every 2 s | vanilla small fireball from the right hand (like the blaze's: 5 damage, sets on fire; fire on blocks follows the mob griefing rule), one every 2.5 s, up to 14 blocks | bite with the mandibles, 4 damage |
| Special | ash shockwave: target within 3.5 blocks -> both fists hit the ground after 0.75 s; 10 damage, 4 s burning and a throw-back for everything within 4.5 blocks, ring of flames, smoke and ash; never sets blocks on fire; every 10 s | none (owner) | none (owner) |
| Movement | walks | walks over the ground (its model floats), sinks slowly over edges, no fall damage (tag `fall_damage_immune`), no footsteps | climbs walls like the vanilla spider (`WallClimberNavigation`, climbs while it runs into a wall) |
| Animations | heavy walk with bending knees, breathing, strike, shockwave (crouch with both fists on the ground) | hover (bob, swaying flame, arms away from the body), glide (leans into the movement), fireball throw | scuttle in alternating tripods, standing with clicking mandibles, bite |
| Effects | glow pulses, full during the shockwave; drifting ash, embers from the crystals | glow flickers; small flames from the flame below, a little smoke | glow pulses; a small flame from the dome now and then |
| Sounds | vanilla iron golem (deeper), ravager roar for the shockwave | vanilla blaze (higher, quieter) | vanilla spider (higher) |

## 3c. Monsters 5-6 (owner reference pictures 2026-12-13)
Names are working names (owner decides later). Spawning and drops: later (owner).

| Topic | Mud Blaze (Schlamm-Blaze) | Lantern Slime (Laternenschleim) |
|---|---|---|
| Owner note | use the original blaze model and change only the texture; earth/mud attack instead of fire; a vanilla poppy on its head | small, green, half see-through, flying, glowing lantern plant slimes; neutral, give light, swarms of up to 3 when several spawn, slow, atmospheric |
| Model | the original blaze model (vanilla `BlazeModel` and model layer) plus a vanilla flower on its head (owner 2026-12-13): the game's own block model, drawn like the iron golem's flower, turning with the head. Variety without another monster: each Mud Blaze gets a red poppy (left of the middle) or a yellow dandelion (further right) at random when it is created, saved with it (like the mooshroom's variants) | translucent shell 8 x 10 x 8 with four glowing seed cubes inside, a crown of eight flat leaves, a curled stem on top, two lobes underneath |
| Texture | read from the picture per texel (head front, four rods; `mud_blaze_concept.json`): grass-topped dirt, white eyes | painted after the picture in its colours (a night shot with a shader, no turnaround); shell half transparent |
| Rendering | normal light (no blaze glow) | inner parts, glow layer for seeds and lobes, glowing translucent shell (like the vanilla slime's outer layer) |
| Values | the vanilla blaze's: 20 health, 6 melee, speed 0.23, follow range 48; not immune to fire, does not mind water | 8 health, bump 2, flying speed 0.12 (slow), category ambient |
| Behaviour | hostile; like the vanilla blaze it hovers, sinks slowly and rises to its target | neutral: whoever hurts one is bumped by it and the Lantern Slimes around it (like bees) for 20 s |
| Attack | the blaze's timing: 3 s charge (mud crumbles), three mud balls 0.3 s apart, 5 s rest; close up a body hit. Mud ball: thrown in an arc like the snowball, 4 damage and Slowness II for 3 s, breaks into mud crumbs, never changes blocks | bump (squash and lunge) |
| Movement | like the vanilla blaze | flies like the allay (`FlyingMoveControl`, `FlyingPathNavigation`), drifts 2-5 blocks above the ground, no fall damage |
| Light | - | real light level 12: an invisible, replaceable light block without collision or drops (`true_monsters:lantern_light`) where it floats, only placed into air, moved with it, removed when it dies; every block checks each second that a slime still claims it and removes itself otherwise |
| Swarm | - | slimes within 12 blocks join an existing swarm first, else pair up; a leader with at most two followers that float around it; not saved, re-formed after loading |
| Effects | falling dust of mud and dirt, more while charging; mud crumbs where a ball breaks | glow breathes slowly, fireflies drift around it |
| Sounds | vanilla blaze voice (deeper), mud sounds for throws, hits and impacts | firefly bush hum (ambient), small slime sounds |

## 3d. Monsters 7-9 (owner concept sheets 2026-12-13)
Owner: three more mobs, attacks and behaviour from the Steckbrief (overview sheet), the look from the detailed
turnaround sheets. Names are working names (English; German from the Steckbrief in de_de). Spawning and drops: later
(owner). The Root Biter's overview thumbnail shows a daisy on top, its detailed sheet a tuft of tall grass: built after
the detailed sheet.

| Topic | Forest Stag (Waldhirsch) | Root Biter (Wurzelbeißer) | Blossom Moth (Blütenmotte) |
|---|---|---|---|
| Steckbrief | neutral, small groups, grazes on meadows; ram with the antlers when provoked; stomps the ground and knocks back nearby enemies; grass and leaf particles when moving and stomping | buries itself and camouflages as a plant (starts buried); bites at the player's feet; dives under the earth and reappears elsewhere; dirt particles digging in and out | peaceful, flies between flowers and over meadows, aggressive when threatened; dive at the target; pollen cloud with brief blindness; yellow pollen particles |
| Look | brown stag, beige chest, moss cape with drips, moss crosses on shoulder and hip, branching antlers with moss pads and hanging moss, white tail, dark hooves (31 cuboids) | grass-block body with dripping grass, pale eyes, dark mouth with two tusks, tuft of grass blades, four short splayed legs with grass tops (26 cuboids) | fuzzy beige body and head, big dark eyes, bent antennae, six legs, two pairs of flower wings: pink rim, rose petals, yellow centre, green leaf tips, cut-out petal corners (19 cuboids) |
| Size | 2.0 blocks with antlers; hitbox 1.1 x 1.6; the female (half of them, random) 90 % with very short antlers | 0.8 high, 1.1 long; hitbox 0.9 x 0.8 (buried 0.9 x 0.48) | wingspan 1.3; hitbox 0.8 x 0.6 |
| Texture | read from the sheet's front, side and back views; eyes and nose painted (the reader skips black outlines) | body read from the sheet; tuft, legs, mouth and tusks painted in the sheet's tones | body read from the sheet and snapped to the sheet's palette; wings painted in the palette |
| Values | 24 health, ram 6, stomp 3, knockback resistance 0.4, speed 0.25, category creature | 12 health, bite 3, speed 0.28, category monster | 8 health, dive 3, flying speed 0.4, category ambient |
| Behaviour | neutral: whoever hurts one is fought by it and the stags around it, 30 s; keeps within 10 blocks of the nearest stag; grazes on grass now and then (head down 3 s, like the sheep, the grass stays) | hostile (players on sight, and whoever hurts it); with no target it digs in on dirt-like ground (`#minecraft:dirt`) after 5 s and waits as a tuft; comes up when hit or a player steps within 2.5 blocks | neutral like the bee: whoever hurts one is attacked by it and the moths around it, 20 s; visits flowers (`#minecraft:flowers`) within 10 blocks and hovers above them, else flies 1.5-4 blocks over the ground |
| Attack | ram like the goat: 4-14 blocks away it stamps for 1 s, lowers the antlers and charges; the touch hurts and throws back; every 3 s | bite (melee) | dive: climbs 3 blocks above the target, circles 1-2 s, dives; the touch hurts |
| Special | stomp: target within 2.6 blocks -> rears up and stomps after 0.5 s, 3 damage and a throw-back within 3.5 blocks (never other stags); every 4 s | tunnel: in a fight every 8-13 s (or sometimes when hurt below 60 %) it digs in, nothing reaches it under the earth for 1.5 s, and it comes up 2-4 blocks from its target | pollen cloud: target within 3 blocks -> claps its wings, yellow dust, Blindness 2.5 s for everything within 3 blocks (never moths); every 8 s |
| Animations | walk, idle (tail flick, moss sways), graze, stomp, ram; held charge pose | waddle, idle (tuft sways), bite, hidden (legs tucked, tuft sways); the renderer sinks the body into the ground while digging, buried and tunnelling | flutter (always), dive, pollen |
| Effects | grass and leaf block particles at the hooves while walking, more while charging; a burst on stomps and ram hits; grass bits while grazing | dirt particles of the ground below while digging in and coming out | yellow pollen dust drifting from it; a big cloud for the special |
| Sounds | vanilla horse (deeper), ravager steps while stamping, iron golem hit for the ram, mace ground smash for the stomp | rooted dirt sounds, fox bite; silent while buried | bat hurt and death, phantom bite, bee pollinate for the cloud |

## 3e. Monsters 10-11 (owner concept sheets 2026-12-13)
Names are working names (English; German from the sheets in de_de). Spawning and drops: later (owner).

| Topic | Forest Spider (Waldspinne) | Ghost Stump (Geisterbaumstumpf) |
|---|---|---|
| Owner note | like the vanilla spider; abdomen about 20 % bigger and covered with grass; texture from the sheet; legs bent at a knee; eyes where the vanilla spider has them, yellow and glowing at night; movable fangs; melee like the vanilla spider plus a spider thread every 10 s, skeleton reach, only when the player is at least 4 blocks away | look from the sheet; attributes and behaviour of development's choosing, vanilla-friendly and fitting the others |
| Look | head 8 x 8 x 8, neck, abdomen 12 x 10 x 14 with sprouts, two fangs, eight legs of an upper leg and a shin (31 cuboids); dirt with grass top and drips, grass bands at knees and feet | square trunk 12 x 15 x 12 under a wider moss cap, grass blades, two branch arms with twig fingers, stubby legs (28 cuboids); no flower (owner) |
| Size | hitbox 1.5 x 1.0 (vanilla spider 1.4 x 0.9) | 1.7 blocks with grass; hitbox 0.9 x 1.3 |
| Texture | head, neck and abdomen read from the sheet's front, side and back views; legs, fangs and sprouts painted in its palette; eyes painted (vanilla layout), glow layer | trunk and cap read from the sheet; arms, legs, grass painted in its palette; eyes on the front only, glow layer |
| Behaviour | it is a vanilla spider (subclass): neutral in daylight, bites, 16 health, vanilla sounds; it runs after its target instead of leaping (owner); climbs drawn upright on the wall - wandering only now and then part of the way up a trunk or wall (about 20 % of its time), hunting like the vanilla spider; abseils on a thread when it falls (no fall damage) | **own proposal:** asleep by day (sits down to rest (owner), eyes glimmer, only fights back when hurt), awake at night (eyes glow, wanders, hostile to players) |
| Attack | vanilla spider melee | slow, heavy branch swing: 5 damage, knockback |
| Special | spider thread: target 4-15 blocks away and in sight -> the abdomen tips up, a thread (flies as the vanilla string item) is shot; 2 damage and Slowness II for 3 s; every 10 s; never places cobwebs | none (owner: only the branch swing); **own proposal:** fire hurts it twice as much |
| Values | vanilla spider's | 30 health, armour 4, speed 0.2, knockback resistance 0.6 |
| Animations | walk (legs in alternating groups, knees lift), idle (fangs click), bite (fangs spread and snap), shoot | walk, idle (only when awake), branch swing, sitting (eyes closed) |
| Sounds | vanilla spider; llama spit for the thread | creaking (ambient when awake, attack), wood hit/break/step |

## 3f. Monsters 12-13 (owner concept sheets 2026-12-13)
Names are working names (English; German from the sheets in de_de). Spawning and drops: later (owner). Owner:
attributes are development's choice; both are hostile, not neutral.

| Topic | Dryad (Dryade) | Carnivorous Plant (Fleischfressende Pflanze) |
|---|---|---|
| Owner note | a human / skeleton figure with a body and bones of branches, red hair of petals, some plants, vines and moss on the body; two kinds: archer with a bow acting like a skeleton, swordswoman with a wooden sword acting like a wither skeleton | stationary and poisonous; rears back to snap and has a little reach with its long flexible stem - realistic, like a carnivorous plant |
| Look | vanilla humanoid parts (head, body, arms, legs): wooden face, petal hair of strands (tufted crown, fringe of uneven strands leaving the eyes free, locks of different lengths past the face, a back of strand clumps at different depths with loose ends), sprouts, branch limbs with twig knots, chest, spine, pelvis, moss and leaves (57 cuboids) | flower head: a round bulb with rounded petal lobes around the mouth (three on top, two on each side) and four on the back, a green calyx (a star of sepals) on the back; upper jaw, lower jaw on its own hinge, teeth, tongue, throat, poison drool; three stem segments, broad and small leaves, dirt clump (71 cuboids) |
| Size | 2 blocks with the hair; hitbox and eye height of the vanilla skeleton (0.6 x 1.99) | 2 blocks; hitbox 0.9 x 1.9 |
| Texture | face and body read from the sheet's front, side and back views; hair painted as strands (one tone per strand, darker tips, single light petals); eyes painted on the face's front only, glow layer | mouth, teeth, tongue, stem, leaves and dirt read from the sheet; petals, bulb and calyx painted (lit petals with dark seams, poison-green specks and crosses as on the sheet) |
| Behaviour | the vanilla skeleton's (subclass of the vanilla abstract skeleton): it attacks players; half spawn with a bow (keeps its distance and shoots arrows), half with a wooden sword (runs at you and strikes) - the vanilla base class picks the attack by the held item; never burns in the sun and does not keep out of daylight; never wears armour, picks nothing up | rooted: never walks, cannot be pushed or knocked back, turns to face its prey; notices players 12 blocks away, attacks them within 3.5 blocks (centre to centre, feet at most 2 blocks higher or lower, in sight); poison does not harm it; poison drool drips from its mouth |
| Attack | bow: vanilla skeleton arrows; sword: 5 (2 + the wooden sword's 3) | snap: rears back and opens wide (0.5 s), whips forward on its stretching stem (3.5 times its length, about 3 blocks out) and bites at 0.65 s if the prey is still within reach: 4 damage plus Poison like the vanilla cave spider (7 s normal, 15 s hard, none easy); again after 2.4 s |
| Values | 22 health, armour 2, speed 0.25 (skeleton) | 24 health, armour 2, speed 0, knockback resistance 1 |
| Animations | the vanilla skeleton model's (walk, bow drawn while aiming, arms raised while attacking, sword swing) | idle (the stem sways like a plant in the wind, the head bobs, the jaw works), snap |
| Sounds | cherry leaves (ambient), wood hit / break, azalea step | big dripleaf (ambient), azalea leaves hit, azalea break, evoker fangs (bite) |

## 3g. Monster 14: Frill Lizard (owner concept sheet and description 2026-12-13)
Working name (English; German "Kragenechse" in de_de). Spawning and drops: later (owner). The sheet shows it with
saddle and harness; it spawns without them.

| Topic | Frill Lizard (Kragenechse) |
|---|---|
| Owner note | a bigger mob that can be tamed and ridden; neutral, runs very fast; runs away unless you sneak up on it; attacked, it spits (poison and blindness for 20 s), flees very fast, buries itself in the ground or a wall and despawns; tamed with golden carrots, 10 % per carrot; then it can be ridden but needs a saddle - without one the rider is thrown off after 3 s; tamed, it no longer flees; running it stretches head and neck flat forward and runs low over the ground, standing or passive the neck is up as on the sheet; the tail swings from side to side; the blue-green "hair" fans open and closed with its movement |
| Look | long low body, sprawling legs (upper leg, lower leg, foot, pale claws), four-part tail, dorsal spines on back and tail, long neck, tan head (skull, snout, jaw, teeth: two in front and three along each side of the upper jaw, two small ones in the lower jaw), a fan of 25 blue-green spikes around the back of the head (outer ring long on top and short below, inner ring shorter); saddle (seat, pommel, cantle, flaps with buckles, girth) with chest and side straps and a bridle, drawn only while saddled (95 cuboids) |
| Size | drawn 15 % larger than the model, which grew longer as well (M7b): about 1.15 blocks to its back, 2.3 blocks to the top of its fan, about 5 blocks long with the tail; hitbox 1.5 x 1.5 (head, fan and tail reach beyond, like the vanilla camel's neck); the rider sits 1.2 blocks up |
| Texture | painted in the sheet's palette (body teals, greenish-beige belly, dark spines, crest dark blue-green to teal to accent green along each spike, tan face, saddle browns, grey buckles); eyes on the sides of the skull only: yellow iris, orange below, black slit pupil, dark front lid, shadowed brow; a dark mouth line along the snout |
| Behaviour | neutral animal (vanilla tameable animal); untamed it runs from every player within 10 blocks who does not sneak (sprinting when they are within 5), not from players in creative mode (owner); attacked it spits at the attacker, flees at double speed for 2.5 s - or until it runs into a wall - and then buries itself (2 s, into the wall or the ground, block particles, invulnerable meanwhile) and is gone; golden carrot: 10 % chance to tame (hearts / smoke as vanilla), other food does nothing, no breeding; tamed it does not flee or bury itself, it still spits at others who attack it but never at its owner |
| Riding | tamed: right-click with an empty hand (not sneaking) to get on; a saddle (right-click with a saddle) lets the rider steer it like a horse (sideways at half speed, backwards at a quarter); without a saddle it goes its own way and throws the rider off after 3 s; shears take the saddle off again (as on vanilla mounts); it drops its saddle when it dies; climbs full blocks like a horse |
| Values | 24 health, speed 0.3 (a fast horse; strolling at 0.4 times that, fleeing at 1.4-2 times) |
| Animations | walk/run (diagonal legs, body sway, tail swing), idle (tail swings slowly, head looks about), spit (head draws back and thrusts, jaw opens); in code: neck lean from 38 degrees (standing, strolling) to 82 degrees (running, flat forward) with the head held level and the body 3 px lower (saddle and rider go down with it), the fan breathing slowly when standing, opening and folding with its steps when walking, folded back and closed up when running |
| Sounds | armadillo (ambient, hurt, death, step, eating), llama spit, gravel while it digs, horse saddle / saddle unequip |

## 3h. Bosses: Elder Ent and Naga Queen (owner concept sheets 2026-12-13)
Names from the owner (English; German "Elder-Ent" and "Naga-Queen" in de_de). Owner: models first, further details
are discussed when the models are done; boss mechanics included, attributes are development's choice. Spawning,
arenas and drops: later (owner).

| Topic | Elder Ent (Elder-Ent) | Naga Queen (Naga-Queen) |
|---|---|---|
| Owner note | a stationary giant tree with an evil face whose eyes and mouth work; it moves its roots and strikes at the player with them, also comes at the player under the ground with an effect on the ground and breaks out next to them, binding them with roots; its weak spot is its face | a giant snake like the Twilight Forest mod's Naga |
| Look | thick trunk with a face (angry brows in a V, glowing eyes with pupils, nose, upper lip, dark mouth, a lower lip that drops), eight buttress roots with moss, a big crown of red-orange leaves with clumps, six hanging vines (84 cuboids with three texels per design pixel, drawn at 3.2/3: about 9.6 blocks tall, 10 wide - M8b) | olive cobra: coil on the ground, neck rising in an S-curve, wide hood, head with five golden horns, glowing yellow eyes, fangs, long red forked tongue (22 cuboids, drawn twice the size: about 3.5 blocks tall, hood 2.75 wide); her body follows as up to 12 segments (each about 0.9 blocks thick, tapering to the tail) |
| Texture | painted in the sheet's palette at about vanilla texel size (1024 x 512): bark ridges and furrows, moss patches on the roots, leaf clusters with light edges, vines; eyes glow (glow layer) | painted in the sheet's palette (mottled olive scales, cream belly plates, golden horns), eyes glow |
| Behaviour | never moves or turns; the eyes follow the target, it blinks every 5 s; roars with its mouth wide open when it first notices a player | as the Twilight Forest Naga: circles her target (3-5 s, 7 blocks out), rears up and hisses (1 s), charges (up to 2 s; a wall ends it); bites a target within 3.5 blocks; gets shorter and slower as she loses health (segments: 12 at full health, at least 3; speed down to 75 %) |
| Attacks | root strike: target within 9 blocks - the nearest root rises and slams down, the ground cracks along its direction; whoever stands there within 9 blocks (40-degree cone) takes 10 damage and is thrown back (every 2.5 s). Roots under the ground: target 6-28 blocks away - a trail of breaking ground runs to them (0.45 blocks a tick), roots break out at their feet: 4 damage, held fast 3 s, 2 damage a second (every 6 s, one at a time) | bite 8; charge hit 8 and a strong throw back; her body hurts whoever touches it while she fights (4) |
| Weak spot / damage | hits on the face (a blow aimed at it, an arrow in it) do 1.5 times the damage, hits on the bark a tenth | a hit on any body segment hurts her |
| Values | 300 health, armour 8, cannot be pushed or knocked back; hitbox 4 x 9.6; boss bar (yellow); never despawns | 200 health, armour 6, speed 0.3, knockback resistance 0.8; boss bar (green); never despawns |
| Animations | idle (crown sways, vines swing), roar (mouth opens, crown shakes); in code: pupils follow, blinking, root strike (rise, slam, settle) | idle (fore-body sways, tongue flicks), slither (while moving), hiss, bite; in code: the neck's S-curve, the head follows the target |
| Sounds | creaking (ambient, strike, death), creaking heart (hurt), ravager roar, warden impact, roots and rooted dirt, wood hit on the bark | ender dragon growl (hiss, ambient), hurt and death; evoker fangs (bite) |

## 4. Packages
- **M1** (2026-12-12): mod skeleton + Magma Monitor complete for the owner's look in game (everything in section 3).
- **M1b** (2026-12-13, owner feedback): always aggressive, texture closer to the concept (chunky pixels, open cracks,
  dark face, orange jaw and flank), sprawling three-part legs with a new walk cycle and big claws.
- **M1c** (2026-12-13, owner feedback "too blocky, claws one line, eyes/nose/mouth/belly"): model rebuilt from 26 to
  91 cuboids, new texture and animations from the new one-source tooling (section 2).
- **M1d** (2026-12-13, owner feedback "model is good, rework the textures, copy the concept"): lava veins of flanks,
  tail and legs read from the concept sheet, eye with slit pupil and glint, calm basalt plates, plain block claws
  (79 cuboids).
- **M2** (2026-12-13, owner: three more monsters at once, "work thoroughly from the start"): Ash Guardian, Flame Ghost
  and Magma Beetle (section 3b); the kit learns to read a model's texture from the concept sheet's views (section 2).
- **M3** (2026-12-13, owner: two more monsters after reference pictures): Mud Blaze and Lantern Slime (section 3c);
  the kit learns translucent texels, scale keyframes and a translucent pass in the preview.
- **M4** (2026-12-13, owner: three more mobs after the Steckbrief): Forest Stag, Root Biter and Blossom Moth
  (section 3d).
- **M4b** (2026-12-13, owner feedback): two eyes only (the stag's on the sides of the head, the Root Biter's on its
  front); a female Forest Stag variant (half of them, random, saved: very short antlers, 90 % size); the Blossom Moth
  flies slowly and calmly like a butterfly (flying speed 0.12, short flights 1-2.5 blocks over the ground with rests,
  comes down when high up), its wings are flat plates beating up and down, and at a flower it hangs still for 6-12 s;
  Root Biters start buried on diggable ground, dig in after 5-8 s without a target and give up a target that stays
  more than 10 blocks away.
- **M5** (2026-12-13, owner): Blossom Moth - petal-shaped wings one pixel thick instead of flat plates, abdomen
  tapering to a point, rests on tree trunks (else walls) upright with slowly moving wings, leaves its attacker alone
  after 1-3 dives (each hit blinds with pollen); new: Forest Spider and Ghost Stump (section 3e).
- **M5b** (2026-12-13, owner feedback): moth - sits 0.46 blocks off the wall (outside its hitbox) and takes no
  suffocation damage while it clings, leaf tips painted into the wings as accents; Forest Spider - 1.5 px lower
  (about 12 %) with lower knees, no leaping (runs after its target), drawn upright while it climbs a wall with its
  legs walking, shoots only if the target is still 4+ blocks away; Ghost Stump - no flower, sits down while it is
  peaceful (by day), texture with the sheet's dark contours (eye sockets, furrows, shadows under the moss).
- **M5c** (2026-12-13, owner feedback): Ghost Stump - bigger, visible steps (legs swing 50 degrees and lift), eyes
  closed while it sits and rests by day (second texture, no glow); Forest Spider - no sprouts on its head.
- **M5d** (2026-12-13, owner): Ghost Stump - woken by day it stays awake and after whoever woke it until they are
  dead, gone or 24+ blocks away (it no longer falls asleep sitting while it chases); Forest Spider - abseils on a
  silk thread whenever it falls (slow descent, no fall damage, the thread drawn up to where it hangs from); wandering
  it no longer climbs every wall it touches, but now and then climbs a trunk or wall 1.5-4 blocks (never over the
  top), waits 4-10 s and climbs down (about 20 % of its time); hunting it climbs like the vanilla spider.
- **M5e** (2026-12-13, owner): Ghost Stump - no root grip (only the branch swing), the tops of its legs as dark as
  their sides, gives up on whoever woke it after 10 s more than 12 blocks away or out of sight (then it sits down and
  sleeps again by day).
- **M6** (2026-12-13, owner): Dryad (archer and swordswoman) and Carnivorous Plant (section 3f).
- **M6b** (2026-12-13, owner feedback): Dryad - hair of strands instead of three flat walls (it looked like a
  helmet); Carnivorous Plant - head rebuilt as a flower (round bulb, rounded petal lobes, calyx on the back) instead of
  a cap, reach 3.5 blocks (+1) and aggro range 12 blocks (+2).
- **M7** (2026-12-13, owner): Frill Lizard - tameable, rideable mount (section 3g).
- **M7b** (2026-12-13, owner feedback): Frill Lizard about 20 % bigger, above all longer (longer body and tail, drawn
  15 % larger); more detail in the face: bigger eye with lid and brow, teeth, mouth line.
- **M7c** (2026-12-13, owner feedback): it no longer runs from players in creative mode; the rider goes down with the
  saddle when it runs low.
- **M8** (2026-12-13, owner): bosses Elder Ent and Naga Queen - models and boss mechanics (section 3h).
- **M8b** (2026-12-14, owner feedback "too small, too pixelated"): Elder Ent 1.6 times bigger (about 9.6 blocks) with
  three times finer textures (about vanilla texel size).
- Later: spawning, drops, settings; next monsters and bosses.
