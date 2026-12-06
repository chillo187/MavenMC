#!/usr/bin/env python3
"""Writes True Combat's weapon type attacks from Epic Fight Extra (phase E1, owner decision 2026-12-06).

Combos (5 hits), dash and air attacks of each weapon type come from Epic Fight Extra's movesets
(WeaponCapabilityPresetsX); their timings, hit windows, hands, damage and speeds from efx_attacks.json (read from Epic
Fight Extra's bytecode by efx_attacks.py). Everything else in the weapon type files (reach, collider, max targets,
guard, sheath, trail) is kept. Stances (E2): Epic Fight Extra's living motions of the same moveset (the attacks end
in these poses, so the blend back is short); sneak and the dual walk keep Epic Fight's arm poses.

Usage: efx_weapon_types.py <weapon_type dir> <efx swings.json> [<True Weapons weapon_type dir>]

Rolling back to Epic Fight's attacks: run weapon_types.py again (it rewrites combo, dash, air and dual from Epic
Fight's tables).
"""
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
EFX = json.load(open(os.path.join(HERE, "efx_attacks.json")))

# Epic Fight Extra movesets: True Combat weapon type -> (combo, dash, air); dual: same for two weapons of the type.
MOVESETS = {
    "sword": (["sword_auto%d" % i for i in range(1, 6)], "sword_dash", "sword_airslash"),
    "fists": (["fist_auto%d" % i for i in range(1, 6)], "fist_dash", "fist_airslash"),
    "greatsword": (["greatsword_auto%d" % i for i in range(1, 6)], "greatsword_dash", "greatsword_airslash"),
    # Two-handed longsword style.
    "longsword": (["longsword_auto%d" % i for i in range(1, 6)], "longsword_twohand_dash", "longsword_twohand_airslash"),
    "dagger": (["dagger_auto%d" % i for i in range(1, 6)], "dagger_dash", "dagger_airslash"),
    "katana": (["uchigatana_auto%d" % i for i in range(1, 6)], "uchigatana_dash", "uchigatana_airslash"),
    "tachi": (["tachi_auto%d" % i for i in range(1, 6)], "tachi_dash", "tachi_airslash"),
    "spear": (["spear_twohand_auto%d" % i for i in range(1, 6)], "spear_twohand_dash", "spear_twohand_airslash"),
    # Trident with a free off hand (TridentCapabilityX two-hand style).
    "trident": (["trident_twohand_auto%d" % i for i in range(1, 6)], "spear_dash", "spear_twohand_airslash"),
}
DUAL = {
    "sword": (["sword_dual_auto%d" % i for i in range(1, 6)], "sword_dual_dash", "sword_dual_airslash"),
    "dagger": (["dagger_dual_auto%d" % i for i in range(1, 6)], "dagger_dual_dash", "dagger_dual_airslash"),
}
ONE_LIGHT = {"idle": "true_combat:efx_hold_onehand_light", "walk": "true_combat:efx_walk_onehand_light",
             "run": "true_combat:efx_run_onehand_light"}
ONE_MEDIUM = {"idle": "true_combat:efx_hold_onehand_medium", "walk": "true_combat:efx_walk_onehand_medium",
              "run": "true_combat:efx_run_onehand_medium", "sneak": "true_combat:efx_hold_onehand_medium_arms"}
POLEARM = {"idle": "true_combat:efx_hold_onehand_polearm", "walk": "true_combat:efx_walk_onehand_polearm",
           "run": "true_combat:efx_run_onehand_polearm", "sneak": "true_combat:efx_hold_onehand_polearm_arms"}
# WeaponCapabilityPresetsX: IDLE/WALK/RUN (SNEAK) living motion modifiers per style.
STANCES = {
    "sword": ONE_LIGHT,
    "dagger": ONE_LIGHT,
    "greatsword": {"idle": "true_combat:efx_hold_twohand_heavy", "walk": "true_combat:efx_walk_twohand_heavy",
                   "run": "true_combat:efx_run_twohand_heavy", "sneak": "true_combat:ef_hold_greatsword_arms"},
    "longsword": ONE_MEDIUM,
    "tachi": ONE_MEDIUM,
    "katana": {"idle": "true_combat:efx_hold_uchigatana", "walk": "true_combat:efx_walk_onehand_medium",
               "run": "true_combat:efx_run_uchigatana_arms", "sneak": "true_combat:efx_hold_uchigatana_arms"},
    "spear": POLEARM,
    "trident": POLEARM,
}
DUAL_STANCE = {"idle": "true_combat:efx_hold_dual_light", "walk": "true_combat:ef_hold_dual_arms",
               "run": "true_combat:efx_run_dual_light", "sneak": "true_combat:ef_hold_dual_arms"}
# True Weapons (namespace true_weapons): battle axe and club with the axe moveset, hammer with the one-handed hammer.
WEAPONS = {
    "battle_axe": (["axe_auto%d" % i for i in range(1, 6)], "axe_dash", "axe_airslash"),
    "club": (["axe_auto%d" % i for i in range(1, 6)], "axe_dash", "axe_airslash"),
    "hammer": (["hammer_onehand_auto%d" % i for i in range(1, 6)], "hammer_onehand_dash", "hammer_onehand_airslash"),
}
JOINTS = {"toolR": "tool_r", "toolL": "tool_l"}
# Epic Fight's defaults for attacks without their own damage modifier (DashAttackAnimation, AirSlashAnimation).
DEFAULT_DAMAGE = {"combo": 1.0, "dash": 1.1, "air": 1.5}
# Epic Fight's default speed factor (attacks without Epic Fight Extra's speed modifier): dash and air scale half.
DEFAULT_FACTOR = {"combo": 1.0, "dash": 0.5, "air": 0.5}


def multiplier(value):
    return value.get("multiplier") if isinstance(value, dict) else None


def attack(name, swings, kind, fists=False, old=None):
    e = EFX["attacks"][name]
    length = swings["efx_" + name]["length"]
    out = {"animation": "true_combat:efx_" + name, "transition": round(e["transition"], 4)}
    base_damage = multiplier(e.get("DAMAGE_MODIFIER")) or DEFAULT_DAMAGE[kind]
    phases, damages = [], []
    for p in e["phases"]:
        start = max(p["pre"], p["start"])
        end = p["contact"]
        phase = {"from": round(start, 4), "to": round(max(end, start), 4), "joints": [JOINTS[p["joint"]]]}
        # Fists: the empty hands punch; the off-hand item (a torch, a shield) must not deal the hit.
        if p["hand"] == "off" and not fists:
            phase["hand"] = "off"
        phases.append(phase)
        damages.append(multiplier(p.get("DAMAGE_MODIFIER")) or base_damage)
    if len(set(damages)) == 1:
        damage = damages[0]
    else:
        damage = 1.0
        for phase, d in zip(phases, damages):
            phase["damage"] = d
    out["recovery"] = round(e["phases"][-1]["recovery"], 4)
    modifier = e.get("PLAY_SPEED_MODIFIER")
    if modifier:
        basis = EFX["speed_modifiers"][modifier]["basis"]
        factor = e.get("ATTACK_SPEED_FACTOR", 1.0)
    else:
        basis = e.get("BASIS_ATTACK_SPEED") or 1.0 / length
        factor = e.get("ATTACK_SPEED_FACTOR", DEFAULT_FACTOR[kind])
    out["attack_speed"] = round(basis, 4)
    if factor != 1.0:
        out["speed_factor"] = factor
    out["damage"] = round(damage, 4)
    out["phases"] = phases
    if old:
        out["shape"] = old.get("shape", "horizontal")
        out["angle"] = old.get("angle", 60)
    return out


def moveset(names, swings, fists=False, old=None):
    combo, dash, air = names
    return ([attack(n, swings, "combo", fists, old) for n in combo], attack(dash, swings, "dash", fists, old),
            attack(air, swings, "air", fists, old))


def write(path, out):
    with open(path, "w") as f:
        json.dump(out, f, indent=2)
        f.write("\n")
    print("wrote", path)


def update(path, names, swings, dual=None, fists=False, stance=None):
    current = json.load(open(path))
    if stance:
        current["stance"] = stance
        if dual:
            current["dual"]["stance"] = DUAL_STANCE
    old = current["combo"][0]
    combo, dash, air = moveset(names, swings, fists, old)
    current["attack_speed"] = combo[0]["attack_speed"]
    current["combo"], current["dash"], current["air"] = combo, dash, air
    if dual:
        d_combo, d_dash, d_air = moveset(dual, swings, old=old)
        current["dual"]["combo"], current["dual"]["dash"], current["dual"]["air"] = d_combo, d_dash, d_air
    write(path, current)


def main():
    directory, swings_path = sys.argv[1:3]
    swings = json.load(open(swings_path))
    for type_name, names in MOVESETS.items():
        update(os.path.join(directory, type_name + ".json"), names, swings, DUAL.get(type_name), type_name == "fists",
               STANCES.get(type_name))
    if len(sys.argv) > 3:
        for type_name, names in WEAPONS.items():
            update(os.path.join(sys.argv[3], type_name + ".json"), names, swings)


if __name__ == "__main__":
    main()
