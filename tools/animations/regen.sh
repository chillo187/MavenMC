#!/usr/bin/env bash
# Converts the combat set's attack animations (phase E1, owner decision 2026-12-06) and writes the weapon types.
# SOURCE_ROOT: the unpacked epicfightx jar (kept by the owner, never committed).
set -euo pipefail
cd "$(dirname "$0")/../.."
: "${SOURCE_ROOT:?set SOURCE_ROOT to the unpacked jar of the combat set}"
A=$SOURCE_ROOT/assets/epicfightx/animmodels/animations/biped/combat
# the combat set replaces the classic set's biped armature; its animations are made for that one.
ARM=$SOURCE_ROOT/assets/epicfight/animmodels/entity/biped.json
OUT=minecraft/mods/combat/src/main/resources/assets/true_combat/player_animations/combat_moves.json
SW=minecraft/mods/combat/src/main/resources/true_combat/swings/combat.json
NAMES=""
for w in sword sword_dual fist dagger dagger_dual greatsword longsword tachi uchigatana spear_twohand trident_twohand axe hammer_onehand; do
  for i in 1 2 3 4 5; do NAMES="$NAMES ${w}_auto$i"; done
done
NAMES="$NAMES sword_dash sword_airslash sword_dual_dash sword_dual_airslash fist_dash fist_airslash dagger_dash dagger_airslash
  dagger_dual_dash dagger_dual_airslash greatsword_dash greatsword_airslash longsword_twohand_dash longsword_twohand_airslash
  tachi_dash tachi_airslash uchigatana_dash uchigatana_airslash spear_twohand_dash spear_twohand_airslash spear_dash
  axe_dash axe_airslash hammer_onehand_dash hammer_onehand_airslash"
python3 tools/animations/convert.py "$ARM" "$OUT" combat_ --swings=$SW $(for n in $NAMES; do echo "$A/$n.json"; done)
# the combat set's living motions (hold, walk, run) for the weapon types (phase E2): the attacks end in these poses.
L=$SOURCE_ROOT/assets/epicfightx/animmodels/animations/biped/living
STANCES=minecraft/mods/combat/src/main/resources/assets/true_combat/player_animations/combat_stances.json
python3 tools/animations/convert.py "$ARM" "$STANCES" combat_ $L/hold_onehand_light.json $L/walk_onehand_light.json \
  $L/run_onehand_light.json $L/hold_dual_light.json $L/run_dual_light.json $L/hold_twohand_heavy.json \
  $L/walk_twohand_heavy.json $L/run_twohand_heavy.json $L/hold_onehand_medium.json:arms $L/walk_onehand_medium.json \
  $L/run_onehand_medium.json $L/hold_uchigatana.json:arms $L/run_uchigatana.json:arms $L/hold_onehand_polearm.json:arms \
  $L/walk_onehand_polearm.json $L/run_onehand_polearm.json $L/run_onehand_light_alt.json
# Guard (phase E2): the combat set's guard poses (upper body over the legs), blocked-hit reactions and guard breaks.
K=$SOURCE_ROOT/assets/epicfightx/animmodels/animations/biped/skill
GUARD=minecraft/mods/combat/src/main/resources/assets/true_combat/player_animations/combat_guard.json
python3 tools/animations/convert.py "$ARM" "$GUARD" combat_ \
  $(for g in sword dualsword greatsword longsword uchigatana spear; do echo "$K/guard_$g.json:upper $K/guard_${g}_hit.json"; done) \
  $K/guard_break1.json $K/guard_break2.json
# Bow and crossbow (phase E3): living motions, aim and shot (upper body; blended by pitch in the game), crossbow reload
# (arms). Aim and reload hold their last frame.
C=$A
RANGED=minecraft/mods/combat/src/main/resources/assets/true_combat/player_animations/combat_ranged.json
python3 tools/animations/convert.py "$ARM" "$RANGED" combat_ $L/hold_bow.json $L/walk_bow.json $L/run_bow.json \
  $L/hold_crossbow.json $L/walk_crossbow.json $L/run_crossbow.json \
  $(for a in bow_aim bow_shot crossbow_aim crossbow_shot; do for d in mid up down; do echo "$C/${a}_$d.json:upper"; done; done) \
  $C/crossbow_reload.json:arms --only-masked
python3 - "$RANGED" <<'PY'
import json, sys
path = sys.argv[1]
data = json.load(open(path))
for name, anim in data["animations"].items():
    if "_aim_" in name or "reload" in name:
        anim["loop"] = "hold_on_last_frame"
    elif "_shot_" in name:
        anim.pop("loop", None)
json.dump(data, open(path, "w"), separators=(",", ":"))
PY
python3 tools/animations/extract_attacks.py "$SOURCE_ROOT" tools/animations/attacks.json
python3 tools/animations/weapon_types.py minecraft/mods/combat/src/main/resources/data/true_combat/true_combat/weapon_type $SW
