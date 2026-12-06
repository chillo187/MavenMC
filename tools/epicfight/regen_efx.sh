#!/usr/bin/env bash
# Converts Epic Fight Extra's attack animations (phase E1, owner decision 2026-12-06) and writes the weapon types.
# EFX_ROOT: the unpacked epicfightx jar (kept by the owner, never committed).
set -euo pipefail
cd "$(dirname "$0")/../.."
: "${EFX_ROOT:?set EFX_ROOT to the unpacked Epic Fight Extra jar}"
A=$EFX_ROOT/assets/epicfightx/animmodels/animations/biped/combat
# Epic Fight Extra replaces Epic Fight's biped armature; its animations are made for that one.
ARM=$EFX_ROOT/assets/epicfight/animmodels/entity/biped.json
OUT=minecraft/mods/combat/src/main/resources/assets/true_combat/player_animations/epicfightx_combat.json
SW=minecraft/mods/combat/src/main/resources/true_combat/swings/epicfightx.json
NAMES=""
for w in sword sword_dual fist dagger dagger_dual greatsword longsword tachi uchigatana spear_twohand trident_twohand axe hammer_onehand; do
  for i in 1 2 3 4 5; do NAMES="$NAMES ${w}_auto$i"; done
done
NAMES="$NAMES sword_dash sword_airslash sword_dual_dash sword_dual_airslash fist_dash fist_airslash dagger_dash dagger_airslash
  dagger_dual_dash dagger_dual_airslash greatsword_dash greatsword_airslash longsword_twohand_dash longsword_twohand_airslash
  tachi_dash tachi_airslash uchigatana_dash uchigatana_airslash spear_twohand_dash spear_twohand_airslash spear_dash
  axe_dash axe_airslash hammer_onehand_dash hammer_onehand_airslash"
python3 tools/epicfight/ef_to_pal.py "$ARM" "$OUT" efx_ --swings=$SW $(for n in $NAMES; do echo "$A/$n.json"; done)
# Epic Fight Extra's living motions (hold, walk, run) for the weapon types (phase E2): the attacks end in these poses.
L=$EFX_ROOT/assets/epicfightx/animmodels/animations/biped/living
STANCES=minecraft/mods/combat/src/main/resources/assets/true_combat/player_animations/epicfightx_stances.json
python3 tools/epicfight/ef_to_pal.py "$ARM" "$STANCES" efx_ $L/hold_onehand_light.json $L/walk_onehand_light.json \
  $L/run_onehand_light.json $L/hold_dual_light.json $L/run_dual_light.json $L/hold_twohand_heavy.json \
  $L/walk_twohand_heavy.json $L/run_twohand_heavy.json $L/hold_onehand_medium.json:arms $L/walk_onehand_medium.json \
  $L/run_onehand_medium.json $L/hold_uchigatana.json:arms $L/run_uchigatana.json:arms $L/hold_onehand_polearm.json:arms \
  $L/walk_onehand_polearm.json $L/run_onehand_polearm.json
python3 tools/epicfight/efx_attacks.py "$EFX_ROOT" tools/epicfight/efx_attacks.json
python3 tools/epicfight/efx_weapon_types.py minecraft/mods/combat/src/main/resources/data/true_combat/true_combat/weapon_type $SW
