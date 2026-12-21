# Changelog – True Monsters

Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), versions: SemVer + `+mc<minecraft>`.

## [Unreleased]
### Added
- M1: the Magma Monitor (working name) – vanilla-style basalt lizard with glowing lava cracks: model, textures, glow
  layer, idle/walk/bite/fire breath animations, neutral behaviour, bite with embers, fire breath (cone, burning, never
  sets blocks on fire), smoke and lava particles, spawn egg (spawn egg tab), English and German names.
- M2: three more monsters after the owner's concept sheets, each with model, texture read from its sheet, glow layer,
  animations, sounds, particles and spawn egg (English and German names):
  the Ash Guardian - a slow, very tough basalt golem with a heavy strike (the fist goes up first, slow enough to
  dodge) and an ash shockwave (both fists hit the ground: damage, burning and a throw-back all around, no block fire);
  the Flame Ghost - hovers over the ground, sinks slowly over edges, takes no fall damage and shoots vanilla small
  fireballs from its hand; the Magma Beetle - small, fast, climbs walls like a spider and bites.
- M3: two more monsters after the owner's reference pictures (working names, English and German): the Mud Blaze - the
  original blaze model with a texture of grass-topped dirt and a vanilla poppy or dandelion on its head (random), hovering like a blaze and
  throwing bursts of three mud balls that hurt and slow; the Lantern Slime - a small, half see-through, glowing plant
  slime that flies slowly, lights up its surroundings for real, forms swarms of up to three and only defends itself.
- M4: three more creatures after the owner's Steckbrief and concept sheets (working names, English and German): the
  Forest Stag - a mossy stag that keeps to its group, grazes, rams with its antlers when provoked and stomps enemies
  back; the Root Biter - a living grass block that buries itself as a tuft of grass, ambushes whoever comes close,
  bites at the feet and tunnels under the earth to come up next to its target; the Blossom Moth - a moth with flower
  wings that visits flowers, dives at whoever threatens it and blinds briefly with a pollen cloud. Half of the stags
  are females with very short antlers, a little smaller.
- M5: two more monsters after the owner's concept sheets (working names, English and German): the Forest Spider - a
  vanilla spider of dirt and grass with a bigger abdomen, bent legs, glowing yellow eyes and movable fangs that also
  shoots a slowing spider thread from a distance; the Ghost Stump - a walking tree stump that sleeps by day, wakes at
  night, swings its branches at whoever comes too close. The Blossom Moth now rests on tree trunks and leaves its
  attacker alone after a few dives.
- M6: two more monsters after the owner's concept sheets (working names, English and German): the Dryad - a
  skeleton of branches with hair of red petals that comes as an archer with a bow (acts like a skeleton) or as a
  swordswoman with a wooden sword (acts like a wither skeleton) and does not burn in the sun; the Carnivorous Plant -
  a rooted purple flower with jaws on a long stem that rears back and snaps at whoever comes within reach and
  poisons them.
- M7: the Frill Lizard (working name, English and German) after the owner's concept sheet - a big, long lizard with a
  fan of blue-green spikes around its head: it runs away from players who do not sneak up on it, spits poison and
  blindness at whoever attacks it and then buries itself and is gone; golden carrots tame it (10 % each); tamed it
  can be ridden - with a saddle it is steered like a horse, without one it throws its rider off after 3 s. Running,
  it stretches its neck flat forward and folds its fan back.
- M8: two bosses after the owner's concept sheets, each with a boss bar: the Elder Ent - a giant stationary tree
  with an evil face whose eyes follow you and blink and whose mouth opens; it strikes with its roots, sends roots
  under the ground that break out at your feet and hold you, and its face is its weak spot; the Naga Queen - a giant
  cobra with a hood and golden horns whose body follows her as a chain of segments: she circles, hisses, charges and
  bites, her body hurts on touch and she gets shorter as she loses health.
### Changed
- M8b (owner feedback): the Elder Ent is 1.6 times bigger (about 9.6 blocks tall) with much finer textures (bark,
  moss, leaves at about the size of vanilla pixels).
- M7c (owner feedback): the Frill Lizard no longer runs from players in creative mode; its rider goes down with the
  saddle when it runs low over the ground.
- M7b (owner feedback): the Frill Lizard is about 20 % bigger and above all longer; its face has a detailed eye
  (iris, slit pupil, lid, brow), teeth and a mouth line.
- M6b (owner feedback): the Dryad's hair is made of strands of different lengths (tufted crown, uneven fringe, locks,
  a full back of hair) instead of three flat walls; the Carnivorous Plant's head is a flower with rounded petals and a
  green calyx on the back instead of a cap, it reaches one block further (3.5 blocks) and notices players two blocks
  further away (12 blocks).
- M1b (owner feedback): the Magma Monitor is always aggressive; texture closer to the concept (chunky pixels, open
  lava cracks, dark face with big glowing eyes, orange jaw and lower flank, big claws); sprawling lizard legs (upper
  leg, shin, foot) with a new walk cycle.
- M1c (owner feedback): the Magma Monitor's model rebuilt with 91 cuboids - brow plate over recessed eyes, nose
  bridge, nose pad, jaw with teeth, two-step horns, dewlap, spine ridge, belly scutes, stepped spikes, jointed legs with
  three separate claws, four-part tail; new texture with thin lava veins; new walk, idle, bite and fire breath
  animations.
- M1d (owner feedback): the Magma Monitor's texture now follows the concept sheet - the lava veins of flanks, tail and
  legs are read from the sheet's side, front and back views, the eyes have a slit pupil and a glint, calmer basalt
  plates; the claws are three plain bone blocks per paw (79 cuboids).
### Fixed
- Elder Ent: the grasping roots no longer knock their target out of reach with the break-out hit; they hold it
  for the full 3 s.
