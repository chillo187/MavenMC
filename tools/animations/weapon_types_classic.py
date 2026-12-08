#!/usr/bin/env python3
"""Writes True Combat's weapon type files from the classic set's attack data (timings, colliders, max strikes).

the classic set values come from ``gameasset/Animations.java`` (attack phases), ``ColliderPreset.java`` (hit boxes),
the movesets class (which attacks a weapon has) and the weapon capability JSONs (max strikes). They are
transcribed below; values that are True Combat's own (reach, stances, combo damage) are kept from the current files.

Usage: weapon_types_classic.py <weapon_type dir> <swings.json> [<True Weapons weapon_type dir>]

With the third argument it also writes the weapon types that True Weapons adds (battle axe, hammer – both with
the classic set's axe moveset for now, owner decision 2026-12-05).
"""
import json
import os
import sys

# the classic set attack phases: (antic, pre_delay, contact, recovery) in seconds. pre_delay..contact is the hit window,
# recovery the moment the next attack may start. Optional: basis attack speed (None: 1 / animation length, as in
# the classic set), hand of the phase (whose item deals the hit) and joints that carry the collider.
A = {
    "sword_auto1": (0.0, 0.0, 0.1, 0.4, 1.6), "sword_auto2": (0.05, 0.05, 0.15, 0.4, 1.6),
    "sword_auto3": (0.05, 0.05, 0.15, 0.6, 1.6),
    "sword_dash": (0.1, 0.15, 0.25, 0.65, 1.6), "sword_airslash": (0.15, 0.15, 0.26, 0.5, None),
    "fist_auto1": (0.05, 0.05, 0.15, 0.15, 3.2, ["tool_l"]), "fist_auto2": (0.05, 0.05, 0.15, 0.15, 3.2),
    "fist_auto3": (0.05, 0.05, 0.15, 0.5, 3.2, ["tool_l"]),
    "fist_dash": (0.05, 0.15, 0.3, 0.7, None, ["shoulder_r"]), "fist_airslash": (0.15, 0.15, 0.26, 0.4, 4.0),
    "greatsword_auto1": (0.15, 0.15, 0.25, 0.65, 1.0), "greatsword_auto2": (0.5, 0.5, 0.65, 1.5, 1.0),
    "greatsword_dash": (0.2, 0.35, 0.6, 1.2, 1.0), "greatsword_airslash": (0.5, 0.55, 0.71, 0.75, None),
    "longsword_auto1": (0.25, 0.25, 0.35, 0.5, 1.2), "longsword_auto2": (0.2, 0.2, 0.3, 0.45, 1.2),
    "longsword_auto3": (0.2, 0.2, 0.3, 1.0, 1.2),
    "longsword_dash": (0.1, 0.25, 0.4, 0.75, 1.2), "longsword_airslash": (0.3, 0.3, 0.41, 0.5, None),
    "dagger_auto1": (0.05, 0.05, 0.15, 0.25, 2.4), "dagger_auto2": (0.0, 0.0, 0.1, 0.25, 2.4),
    "dagger_auto3": (0.2, 0.2, 0.25, 0.4, 2.4),
    "dagger_dash": (0.1, 0.2, 0.25, 0.6, 2.4), "dagger_airslash": (0.15, 0.15, 0.26, 0.45, 2.4),
    "uchigatana_auto1": (0.15, 0.15, 0.25, 0.3, 2.0), "uchigatana_auto2": (0.2, 0.2, 0.3, 0.3, 2.0),
    "uchigatana_auto3": (0.15, 0.15, 0.25, 0.5, 2.0),
    "uchigatana_dash": (0.05, 0.05, 0.15, 0.6, 2.0), "uchigatana_airslash": (0.05, 0.05, 0.16, 0.3, None),
    "tachi_auto1": (0.35, 0.35, 0.4, 0.55, 1.2), "tachi_auto2": (0.2, 0.2, 0.3, 0.5, 1.2),
    "tachi_auto3": (0.2, 0.2, 0.3, 0.85, 1.2), "tachi_dash": (0.3, 0.3, 0.4, 1.0, 1.2),
    "spear_twohand_auto1": (0.2, 0.2, 0.3, 0.45, 1.2), "spear_twohand_auto2": (0.2, 0.2, 0.3, 0.7, 1.2),
    "spear_dash": (0.25, 0.3, 0.4, 0.8, 1.2), "spear_twohand_airslash": (0.25, 0.25, 0.36, 0.6, None),
    "spear_onehand_airslash": (0.15, 0.15, 0.26, 0.4, None),
    "trident_auto1": (0.05, 0.05, 0.16, 0.45, None), "trident_auto2": (0.25, 0.25, 0.36, 0.55, None),
    "trident_auto3": (0.3, 0.3, 0.46, 0.9, None),
    # Dual wielding (sword + sword, dagger + dagger).
    "dagger_dual_auto1": (0.1, 0.1, 0.2, 0.25, 2.4), "dagger_dual_auto2": (0.0, 0.0, 0.1, 0.16, 2.4, ["tool_l"], "off"),
    "dagger_dual_auto3": (0.0, 0.0, 0.1, 0.2, 2.4),
    "dagger_dual_dash": (0.1, 0.2, 0.3, 0.65, 2.4, ["tool_r", "tool_l"]),
    "sword_dual_auto1": (0.1, 0.1, 0.2, 0.3, 1.6), "sword_dual_auto2": (0.1, 0.1, 0.2, 0.3, 1.6, ["tool_l"], "off"),
    "sword_dual_auto3": (0.25, 0.25, 0.35, 0.6, 1.6, ["tool_r", "tool_l"]),
    "sword_dual_dash": (0.05, 0.05, 0.3, 0.75, 1.6, ["tool_r", "tool_l"]),
    "sword_dual_airslash": (0.15, 0.15, 0.26, 0.5, None),
    # Axe (moveset AXE_1H): no basis attack speed in the classic set (1 / animation length).
    "axe_auto1": (0.05, 0.05, 0.15, 0.7, None), "axe_auto2": (0.05, 0.05, 0.15, 0.85, None),
    "axe_dash": (0.08, 0.4, 0.46, 0.9, None), "axe_airslash": (0.3, 0.3, 0.4, 0.65, None),
}
# Attacks with more than one phase (each phase hits its own targets).
MULTI = {
    "dagger_dual_auto4": [(0.1, 0.1, 0.2, 0.2, ["tool_l"], "off"), (0.2, 0.2, 0.3, 0.6, ["tool_r"], "main")],
}
BASIS_MULTI = {"dagger_dual_auto4": 2.4}
TRANSITION = {
    "sword_auto1": 0.1, "sword_auto2": 0.1, "sword_auto3": 0.1, "sword_dash": 0.1, "sword_airslash": 0.1,
    "fist_auto1": 0.08, "fist_auto2": 0.08, "fist_auto3": 0.08, "fist_dash": 0.06, "fist_airslash": 0.1,
    "greatsword_auto1": 0.25, "greatsword_auto2": 0.1, "greatsword_dash": 0.2, "greatsword_airslash": 0.1,
    "longsword_auto1": 0.1, "longsword_auto2": 0.15, "longsword_auto3": 0.05, "longsword_dash": 0.1,
    "longsword_airslash": 0.1, "dagger_auto1": 0.05, "dagger_auto2": 0.05, "dagger_auto3": 0.05, "dagger_dash": 0.05,
    "dagger_airslash": 0.1, "uchigatana_auto1": 0.05, "uchigatana_auto2": 0.05, "uchigatana_auto3": 0.1,
    "uchigatana_dash": 0.1, "uchigatana_airslash": 0.1, "tachi_auto1": 0.1, "tachi_auto2": 0.15, "tachi_auto3": 0.15,
    "tachi_dash": 0.1, "spear_twohand_auto1": 0.1, "spear_twohand_auto2": 0.1, "spear_dash": 0.1,
    "spear_twohand_airslash": 0.1, "spear_onehand_airslash": 0.1, "trident_auto1": 0.3, "trident_auto2": 0.05,
    "trident_auto3": 0.2, "dagger_dual_auto1": 0.05, "dagger_dual_auto2": 0.05, "dagger_dual_auto3": 0.05,
    "dagger_dual_auto4": 0.15, "dagger_dual_dash": 0.1, "sword_dual_auto1": 0.08, "sword_dual_auto2": 0.1,
    "sword_dual_auto3": 0.1, "sword_dual_dash": 0.16, "sword_dual_airslash": 0.1,
    "axe_auto1": 0.15, "axe_auto2": 0.15, "axe_dash": 0.25, "axe_airslash": 0.1,
}
# ColliderPreset: (count, half size x/y/z, centre x/y/z) in the joint's space (blocks).
COLLIDERS = {
    "sword": (3, [0.4, 0.4, 0.7], [0, 0, -0.35]), "fist": (3, [0.4, 0.4, 0.4], [0, 0, 0]),
    "greatsword": (3, [0.3, 0.5, 1.0], [0, 0, -1.2]), "longsword": (3, [0.2, 0.4, 0.85], [0, 0, -0.85]),
    "dagger": (3, [0.4, 0.4, 0.6], [0, 0, -0.1]), "uchigatana": (5, [0.4, 0.4, 0.7], [0, 0, -0.7]),
    "tachi": (3, [0.2, 0.4, 1.05], [0, 0, -1.05]), "spear": (3, [0.6, 0.6, 1.0], [0, 0, -1.0]),
    "tools": (3, [0.4, 0.4, 0.55], [0, 0, -0.25]),
    "dual_sword_air_slash": (1, [0.8, 0.4, 1.0], [0, 0.5, -0.5]),
    "dual_dagger_air_slash": (1, [0.8, 0.4, 0.75], [0, 0.5, -0.5]),
}
# True Combat weapon type -> the classic set moveset (combo, dash, air), collider and max strikes (1 + weapon value).
TYPES = {
    "sword": (["sword_auto1", "sword_auto2", "sword_auto3"], "sword_dash", "sword_airslash", "sword", 2),
    "fists": (["fist_auto1", "fist_auto2", "fist_auto3"], "fist_dash", "fist_airslash", "fist", 1),
    "greatsword": (["greatsword_auto1", "greatsword_auto2"], "greatsword_dash", "greatsword_airslash",
                   "greatsword", 5),
    "longsword": (["longsword_auto1", "longsword_auto2", "longsword_auto3"], "longsword_dash", "longsword_airslash",
                  "longsword", 3),
    "dagger": (["dagger_auto1", "dagger_auto2", "dagger_auto3"], "dagger_dash", "dagger_airslash", "dagger", 1),
    "katana": (["uchigatana_auto1", "uchigatana_auto2", "uchigatana_auto3"], "uchigatana_dash",
               "uchigatana_airslash", "uchigatana", 1),
    "tachi": (["tachi_auto1", "tachi_auto2", "tachi_auto3"], "tachi_dash", "longsword_airslash", "tachi", 3),
    "spear": (["spear_twohand_auto1", "spear_twohand_auto2"], "spear_dash", "spear_twohand_airslash", "spear", 4),
    "trident": (["trident_auto1", "trident_auto2", "trident_auto3"], "spear_dash", "spear_onehand_airslash",
                "spear", 4),
}
DUAL = {
    "sword": (["sword_dual_auto1", "sword_dual_auto2", "sword_dual_auto3"], "sword_dual_dash",
              ("sword_dual_airslash", "dual_sword_air_slash", None, None), 2),
    # the classic set plays the dual sword air slash for daggers too (with its own collider and speed).
    "dagger": (["dagger_dual_auto1", "dagger_dual_auto2", "dagger_dual_auto3", "dagger_dual_auto4"],
               "dagger_dual_dash", ("sword_dual_airslash", "dual_dagger_air_slash", 2.0, 0.4), 2),
}
DUAL_STANCE = {"idle": "true_combat:classic_hold_dual", "walk": "true_combat:classic_hold_dual_arms",
               "run": "true_combat:classic_run_dual", "sneak": "true_combat:classic_hold_dual_arms"}
# GuardSkill: hold pose (upper body over the legs), reaction to a blocked hit, guard break (stuns for its length).
# the classic set's guard works with these weapon categories only (no dagger, spear, fists or trident).
GUARDS = {
    "sword": ("guard_sword", "guard_sword_hit", "guard_break1"),
    "greatsword": ("guard_greatsword", "guard_greatsword_hit", "guard_break2"),
    "longsword": ("guard_longsword", "guard_longsword_hit", "guard_break1"),
    "tachi": ("guard_longsword", "guard_longsword_hit", "guard_break1"),
    "katana": ("guard_uchigatana", "guard_uchigatana_hit", "guard_break1"),
}
DUAL_GUARDS = {"sword": ("guard_dualsword", "guard_dualsword_hit", "guard_break1")}
GUARD_BREAK_SECONDS = 2.0
# Travel mode (owner decision 2026-12-05): big weapons on the back, the rest at the belt.
SHEATHS = {"greatsword": "back", "longsword": "back", "tachi": "back", "spear": "back", "trident": "back"}  # length of guard_break1/2
# Weapon trails: the classic set's item skins (iron variants; sword = vanilla iron sword, katana = uchigatana, trident =
# vanilla trident). Fists have none.
TRAILS = {
    "sword": ([0.0, 0.1, -0.1], [0.0, -0.05, -0.95], [216, 216, 216], 4, 5),
    "dagger": ([0.0, 0.0, -0.2], [0.0, 0.1, -1.0], [216, 216, 216], 4, 4),
    "greatsword": ([0.0, 0.0, -0.2], [0.0, -0.24, -2.2], [216, 216, 216], 6, 4),
    "longsword": ([0.0, 0.0, -0.2], [0.0, 0.2, -1.8], [216, 216, 216], 4, 4),
    "tachi": ([0.0, 0.0, -0.2], [0.0, 0.4, -1.85], [216, 216, 216], 6, 4),
    "katana": ([0.0, 0.0, -0.2], [0.0, -0.22, -1.25], [132, 139, 154], 3, 6),
    "spear": ([0.0, 0.2, -0.9], [0.0, 0.25, -2.0], [216, 216, 216], 6, 4),
    "trident": ([0.0, 0.0, -0.2], [0.0, -0.22, -1.25], [132, 139, 154], 3, 6),
}
# True Weapons' types (namespace true_weapons): the classic set's axe moveset (collider TOOLS, max strikes 1, sword
# guard, default stances). Owner decision 2026-12-05: battle axe and hammer are one-handed and use it for now (the club was removed
# 2026-12-07);
# each keeps its own id so it can get its own moveset later. Values: (reach, sheath, trail begin, trail end).
WEAPONS_TYPES = {
    "battle_axe": (3.0, "hip", [0.0, 0.0, -0.3], [0.0, 0.0, -0.85]),
    "hammer": (3.0, "hip", [0.0, 0.0, -0.3], [0.0, 0.0, -0.85]),
}
AXE_MOVESET = (["axe_auto1", "axe_auto2"], "axe_dash", "axe_airslash")
DASH_DAMAGE = 1.1  # DashAttackAnimation damage modifier
AIR_DAMAGE = 1.5  # AirSlashAnimation damage modifier


def collider(name):
    count, size, center = COLLIDERS[name]
    return {"count": count, "size": size, "center": center}


def attack(name, swings, kind, damage=1.0, air_collider=None, basis_override=None, recovery_override=None, old=None):
    length = swings["classic_" + name]["length"]
    out = {"animation": "true_combat:classic_" + name, "transition": TRANSITION[name]}
    if name in MULTI:
        phases = [{"from": pre, "to": contact, "joints": joints, "hand": hand}
                  for _, pre, contact, _, joints, hand in MULTI[name]]
        recovery = MULTI[name][-1][3]
        basis = BASIS_MULTI[name]
    else:
        entry = A[name]
        _, pre, contact, recovery, basis = entry[:5]
        joints = entry[5] if len(entry) > 5 else ["tool_r"]
        hand = entry[6] if len(entry) > 6 else "main"
        phase = {"from": pre, "to": contact, "joints": joints}
        if hand != "main":
            phase["hand"] = hand
        if air_collider:
            phase["joints"] = ["torso"]
            phase["collider"] = collider(air_collider)
        phases = [phase]
    if basis_override is not None:
        basis = basis_override
    if recovery_override is not None:
        recovery = recovery_override
    out["recovery"] = recovery
    out["attack_speed"] = round(basis if basis is not None else 1.0 / length, 4)
    if name == "fist_dash":
        out["speed_factor"] = 0.0  # the classic set plays it at a constant speed
    elif kind != "combo":
        out["speed_factor"] = 0.5  # dash and air attacks scale only half with the attack speed
    out["damage"] = damage
    out["phases"] = phases
    if old:
        # Fallback hit area for servers without swing data (kept from the previous files).
        out["shape"] = old.get("shape", "horizontal")
        out["angle"] = old.get("angle", 60)
    return out


def guard(entry):
    hold, hit, broken = entry
    return {"animation": f"true_combat:classic_{hold}_upper", "hit": f"true_combat:classic_{hit}",
            "break": f"true_combat:classic_{broken}", "break_time": GUARD_BREAK_SECONDS}


def write(path, out):
    with open(path, "w") as f:
        json.dump(out, f, indent=2)
        f.write("\n")
    print("wrote", path)


def write_weapons_types(directory, swings):
    combo, dash, air = AXE_MOVESET
    for type_name, (reach, sheath, begin, end) in WEAPONS_TYPES.items():
        attacks = [attack(n, swings, "combo", 1.25 if i == len(combo) - 1 else 1.0) for i, n in enumerate(combo)]
        out = {
            "attack_speed": attacks[0]["attack_speed"], "two_handed": False, "reach": reach, "combo_window": 8,
            "max_targets": 1, "collider": collider("tools"), "combo": attacks,
            "dash": attack(dash, swings, "dash", DASH_DAMAGE), "air": attack(air, swings, "air", AIR_DAMAGE),
            "stance": {"idle": "true_combat:classic_idle", "walk": "true_combat:classic_walk", "run": "true_combat:classic_run"},
            "guard": guard(GUARDS["sword"]), "sheath": sheath,
            "trail": {"begin": begin, "end": end, "color": [216, 216, 216], "lifetime": 4, "interpolations": 5},
        }
        write(os.path.join(directory, type_name + ".json"), out)


def main():
    directory, swings_path = sys.argv[1:3]
    swings = json.load(open(swings_path))
    if len(sys.argv) > 3:
        write_weapons_types(sys.argv[3], swings)
    for type_name, (combo, dash, air, collider_name, max_targets) in TYPES.items():
        path = os.path.join(directory, type_name + ".json")
        current = json.load(open(path))
        old = current["combo"][0]
        damages = [c.get("damage", 1.0) for c in current["combo"]]
        out = {
            "attack_speed": current["attack_speed"], "two_handed": current["two_handed"], "reach": current["reach"],
            "combo_window": current["combo_window"], "max_targets": max_targets,
            "collider": collider(collider_name),
            # The finisher keeps the old finisher's damage when a combo got shorter.
            "combo": [attack(n, swings, "combo", damages[-1] if i == len(combo) - 1 else damages[i], old=old)
                      for i, n in enumerate(combo)],
            "dash": attack(dash, swings, "dash", DASH_DAMAGE, old=old),
            "air": attack(air, swings, "air", AIR_DAMAGE, old=old),
        }
        if "stance" in current:
            out["stance"] = current["stance"]
        if type_name in GUARDS:
            out["guard"] = guard(GUARDS[type_name])
        out["sheath"] = SHEATHS.get(type_name, "hip")
        if type_name in TRAILS:
            begin, end, color, lifetime, interpolations = TRAILS[type_name]
            out["trail"] = {"begin": begin, "end": end, "color": color, "lifetime": lifetime,
                            "interpolations": interpolations}
        if type_name in DUAL:
            d_combo, d_dash, (d_air, d_air_collider, d_air_basis, d_air_recovery), d_max = DUAL[type_name]
            out["dual"] = {
                "max_targets": d_max,
                "combo": [attack(n, swings, "combo", 1.25 if i == len(d_combo) - 1 else 1.0, old=old)
                          for i, n in enumerate(d_combo)],
                "dash": attack(d_dash, swings, "dash", DASH_DAMAGE, old=old),
                "air": attack(d_air, swings, "air", AIR_DAMAGE, air_collider=d_air_collider,
                              basis_override=d_air_basis, recovery_override=d_air_recovery, old=old),
                "stance": DUAL_STANCE,
            }
            if type_name in DUAL_GUARDS:
                out["dual"]["guard"] = guard(DUAL_GUARDS[type_name])
        with open(path, "w") as f:
            json.dump(out, f, indent=2)
            f.write("\n")
        print("wrote", path)


if __name__ == "__main__":
    main()
