# True Monsters – status
_Owned by the True Monsters chat. Only that chat edits this file._

**Current:** 0.1.0 in development. M1: mod skeleton and the Magma Monitor (working name, concept "Feuerwaran");
M2 (2026-12-13): Ash Guardian, Flame Ghost and Magma Beetle after the owner's concept sheets (owner: "check");
M3 (2026-12-13): Mud Blaze (vanilla blaze model, mud balls) and Lantern Slime (glowing, real light, neutral, swarms of
up to 3) after the owner's reference pictures (owner: "Perfekt");
M4 (2026-12-13): Forest Stag, Root Biter and Blossom Moth after the owner's Steckbrief and concept sheets; M4b after
the owner's first look (two eyes, female stag, calm butterfly flight, burying fixed); M5 (2026-12-13): moth wings,
rest on trunks and short pursuit; Forest Spider and Ghost Stump (owner: "check" after M5e); M6 (2026-12-13): Dryad
(archer / swordswoman) and Carnivorous Plant (owner: "Optimal!" after M6b); M7 (2026-12-13): Frill Lizard, a tameable,
rideable mount (owner feedback M7b/M7c done); M8 (2026-12-13): bosses Elder Ent and Naga Queen - models first, owner
check pending.
Not released.

## Requests to other chats
- (none)

## Notes for other chats
- No mixins. Shared files: one `include`, one modmenu `localRuntime` line, one client game test matrix line.

## History
- 2026-12-12: chat started; spec `docs/specs/TRUE_MONSTERS.md`; M1 built (generator `tools/monsters/`), merged.
- 2026-12-13: M1b after the owner's first look: aggressive, concept-like texture, new legs and walk cycle.
- 2026-12-13: M1c after the owner's second look ("too blocky"): model, texture and animations rebuilt; monsterkit.
- 2026-12-13: M1d after the owner's third look ("model good, textures not"): lava veins read from the concept sheet's
  side, front and back views (`magma_monitor_concept.json`), eye with slit pupil and glint, plain block claws.
- 2026-12-13: M2 - three monsters at once (Ash Guardian, Flame Ghost, Magma Beetle); monsterkit reads textures from
  the concept sheets' views (`Rig`, `View`, `read_concept`, `fill`).
- 2026-12-13: M3 - Mud Blaze and Lantern Slime (working names); own invisible light block for the slime's light.
- 2026-12-13: Mud Blaze flower variants (poppy or dandelion at random, saved with the mob).
- 2026-12-13: M4 - Forest Stag, Root Biter, Blossom Moth (working names) after the Steckbrief: grazing herds, ram and
  stomp; burying, ambush and tunnelling; flower visits, dive and pollen blindness.
- 2026-12-13: M4b - owner feedback: two eyes only, female Forest Stag, calm moth flight with up-and-down wings,
  Root Biters start buried and dig in reliably.
- 2026-12-13: M5 - moth: petal wings, pointed abdomen, rests on trunks, gives up after 1-3 dives; new Forest Spider
  (vanilla spider subclass with bent legs and a spider thread) and Ghost Stump (asleep by day, root grip).
- 2026-12-13: M5b - owner feedback: moth off the wall and no suffocation, leaf accents in the wings; spider lower,
  no leaping, upright when climbing; Ghost Stump without flower, sits by day, dark contours in the texture.
- 2026-12-13: M5c - Ghost Stump walks with visible steps and closes its eyes while resting; spider without head
  sprouts.
- 2026-12-13: M5d - Ghost Stump stays awake while it fights; Forest Spider abseils on a thread (owner choice 1)
  and climbs walls only now and then, part of the way.
- 2026-12-13: M5e - Ghost Stump without root grip, darker leg tops, loses interest in a far-away attacker.
- 2026-12-13: M6 - Dryad (vanilla skeleton subclass: bow or wooden sword at random, no sun burning) and Carnivorous
  Plant (rooted, snap on a stretching stem, poison like the cave spider).
- 2026-12-13: M6b - owner feedback: Dryad hair of strands (no helmet look); plant head rebuilt as a flower, reach 3.5,
  aggro 12.
- 2026-12-13: M7 - Frill Lizard: tameable (golden carrot, 10 %), rideable with a saddle (thrown off after 3 s
  without), flees from players who do not sneak, spits, flees and buries itself when attacked.
- 2026-12-13: M7b - Frill Lizard bigger and longer, face with eye details, teeth and mouth line.
- 2026-12-13: M7c - Frill Lizard ignores creative players; rider sinks with the saddle while it runs.
- 2026-12-14: M8 - bosses Elder Ent (stationary tree, working eyes and mouth, root strikes, roots from under the
  ground, face as weak spot) and Naga Queen (Twilight-Forest-like segmented snake: circle, hiss, charge, bite).
- 2026-12-14: M8b - Elder Ent bigger (about 9.6 blocks) with finer textures.
- 2026-12-21: fix - Elder Ent grasping roots cancel the knockback of their break-out hit, so they really hold the
  target (the game test elderEntGripsFromUnderground failed now and then).
