#!/usr/bin/env python3
"""Reads Epic Fight Extra's attack definitions (timings, phases, colliders, hands, speeds, damage) from the bytecode of
its animation registries and writes them as a plain table (efx_attacks.json) for weapon_types.py.

Epic Fight Extra (epicfightx, All Rights Reserved) is used with the Epic Fight team's written permission, which the
owner keeps privately. The jar is never committed: pass the folder it was unpacked into.

Usage: efx_attacks.py <unpacked epicfightx jar> <out.json>

Needs ``javap`` (JDK). The classes are not loaded or run: ``javap -c`` prints their bytecode as text, and a small
stack interpreter below evaluates the constructor calls of each animation's builder lambda.
"""
import json
import re
import subprocess
import sys

CLASSES = ["com.asanginxst.epicfightx.gameassets.animations.AnimationsX",
           "com.asanginxst.epicfightx.gameassets.animations.ExtraAnimations"]
UTILS = "com.asanginxst.epicfightx.utils.AnimationUtils"


def javap(root, cls, verbose=False):
    args = ["javap", "-c", "-p"] + (["-v"] if verbose else []) + ["-cp", root, cls]
    out = subprocess.run(args, capture_output=True, text=True, check=True).stdout
    return out


def methods(text):
    """Method name -> list of instruction lines."""
    result, name, body = {}, None, []
    for line in text.splitlines():
        m = re.match(r"^  (?:[\w$<>\[\]., ?]+ )?([\w$<>]+)\(.*\);$", line)
        if line == "  static {};":
            m = re.match(r"(.*)", "<clinit>")
        if m and not line.startswith("    "):
            if name:
                result[name] = body
            name, body = m.group(1), []
        elif name and re.match(r"^\s+\d+: ", line):
            body.append(line.strip())
    if name:
        result[name] = body
    return result


def arg_count(desc):
    params = desc[desc.index("(") + 1:desc.index(")")]
    return len(re.findall(r"\[*(?:[ZBCSIFJD]|L[^;]+;)", params)), desc.endswith(")V")


class Obj(dict):
    pass


def evaluate(body, lambdas_of_init=None):
    """Evaluates one builder lambda; returns the animation object it returns."""
    stack, local = [], {}
    for line in body:
        m = re.match(r"(\d+): (\S+)\s*(.*)$", line)
        op, rest = m.group(2), m.group(3)
        comment = rest.split("//", 1)[1].strip() if "//" in rest else ""
        if op == "new":
            stack.append(Obj(cls=comment.split()[-1].split("/")[-1]))
        elif op == "dup":
            stack.append(stack[-1])
        elif op in ("ldc", "ldc_w", "ldc2_w"):
            kind, _, value = comment.partition(" ")
            if kind in ("float", "double"):
                stack.append(float(value.rstrip("fd")))
            elif kind in ("int", "long"):
                stack.append(int(value.rstrip("l")))
            else:
                stack.append(value)
        elif re.match(r"[fdil]const_", op):
            v = op.split("_")[1]
            stack.append(-1 if v == "m1" else (float(v) if op[0] in "fd" else int(v)))
        elif op in ("bipush", "sipush"):
            stack.append(int(rest.split()[0]))
        elif op == "aconst_null":
            stack.append(None)
        elif op == "getstatic":
            stack.append(("static", comment.split()[1].split(":")[0].split(".")[-1]))
        elif op == "getfield":
            stack.pop()
            stack.append(("field", comment.split()[1].split(":")[0].split(".")[-1]))
        elif op.startswith("aload"):
            idx = int(op.split("_")[1]) if "_" in op else int(rest.split()[0])
            stack.append(local.get(idx, "accessor" if idx == 0 else None))
        elif op.startswith("astore"):
            idx = int(op.split("_")[1]) if "_" in op else int(rest.split()[0])
            local[idx] = stack.pop()
        elif op == "anewarray":
            n = stack.pop()
            stack.append([None] * n)
        elif op == "aastore":
            value, idx, arr = stack.pop(), stack.pop(), stack.pop()
            arr[idx] = value
        elif op in ("checkcast", "nop"):
            pass
        elif op == "pop":
            stack.pop()
        elif op == "invokedynamic":
            stack.append(("lambda",))
        elif op.startswith("invoke"):
            desc = comment.split(" ", 1)[1]
            owner_method, sig = desc.split(":", 1)
            method = owner_method.split(".")[-1].strip('"')
            count, void = arg_count(sig)
            args = [stack.pop() for _ in range(count)][::-1]
            receiver = None if op == "invokestatic" else stack.pop()
            if method == "<init>":
                receiver["args"] = args
                receiver["sig"] = sig
                continue
            if isinstance(receiver, Obj) and method in ("addProperty", "addStateRemoveOld", "newTimePair",
                                                        "addEvents", "setResourceLocation", "addState",
                                                        "newConditionalTimePair"):
                receiver.setdefault("calls", []).append((method, args))
                stack.append(receiver)
                continue
            if method == "valueOf":
                stack.append(args[0])
            elif owner_method.endswith("ValueModifier.multiplier"):
                stack.append(("multiplier", args[0]))
            elif owner_method.endswith("ValueModifier.setter"):
                stack.append(("setter", args[0]))
            elif owner_method.endswith("ValueModifier.adder"):
                stack.append(("adder", args[0]))
            elif method == "get" and args == [] and isinstance(receiver, tuple) and receiver[0] == "static":
                stack.append(receiver)  # Armatures.BIPED.get()
            elif not void:
                stack.append(("call", method, receiver, args))
        elif op == "areturn":
            return stack.pop()
        elif op in ("return", "freturn", "ireturn"):
            return None
        else:
            # Branches and arithmetic do not occur in attack builders; anything else marks the result unknown.
            return ("unsupported", op)
    return None


def collider(value):
    if value is None:
        return None
    if isinstance(value, tuple) and value[0] == "static":
        return value[1]
    if isinstance(value, Obj) and value.get("cls") == "OBBCollider":
        a = value["args"]
        return {"count": 1, "size": a[0:3], "center": a[3:6]}
    if isinstance(value, Obj) and value.get("cls") == "MultiOBBCollider":
        a = value["args"]
        return {"count": a[0], "size": a[1:4], "center": a[4:7]}
    return str(value)


def joint(value):
    return value[1] if isinstance(value, tuple) else str(value)


def hand(value):
    return "off" if value == ("static", "OFF_HAND") else "main"


def phase(obj):
    a, sig = obj["args"], obj["sig"]
    floats = [x for x in a if isinstance(x, (int, float)) and not isinstance(x, bool)]
    if len(floats) == 6:
        start, antic, pre, contact, recovery, end = floats
    else:
        start, antic, contact, recovery, end = floats
        pre = antic
    h = next((x for x in a if isinstance(x, tuple) and x[1] in ("MAIN_HAND", "OFF_HAND")), ("static", "MAIN_HAND"))
    j = [x for x in a if isinstance(x, tuple) and x[0] == "field"]
    out = {"start": start, "antic": antic, "pre": pre, "contact": contact, "recovery": recovery, "end": end,
           "hand": hand(h), "joint": joint(j[0]) if j else None, "collider": collider(a[-1])}
    out.update(properties(obj))
    return out


def properties(obj):
    props = {}
    for method, args in obj.get("calls", []):
        if method == "addProperty" and isinstance(args[0], tuple):
            key, value = args[0][1], args[1]
            if isinstance(value, tuple) and value[0] in ("multiplier", "setter", "adder"):
                props[key] = {value[0]: value[1]}
            elif isinstance(value, (int, float, bool, str)):
                props[key] = value
            elif isinstance(value, tuple) and value[0] == "static":
                props[key] = value[1]
    return props


def describe(obj):
    a = obj["args"]
    cls = obj["cls"]
    phases = next((x for x in a if isinstance(x, list)), None)
    out = {"type": cls}
    if phases is not None:
        out["transition"] = a[0]
        out["phases"] = [phase(p) for p in phases]
    else:
        floats = [x for x in a if isinstance(x, (int, float)) and not isinstance(x, bool)]
        transition = floats[0]
        rest = floats[1:]
        if len(rest) == 4:
            antic, pre, contact, recovery = rest
        else:
            antic, contact, recovery = rest[:3]
            pre = antic
        hands = [x for x in a if isinstance(x, tuple) and x[1] in ("MAIN_HAND", "OFF_HAND")]
        objs = [x for x in a if x is None or isinstance(x, Obj)
                or (isinstance(x, tuple) and x[0] == "static" and x[1] not in ("BIPED", "MAIN_HAND", "OFF_HAND"))]
        coll = collider(objs[0]) if objs else None
        j = [x for x in a if isinstance(x, tuple) and x[0] == "field"]
        out["transition"] = transition
        out["phases"] = [{"start": 0.0, "antic": antic, "pre": pre, "contact": contact, "recovery": recovery,
                          "end": None, "hand": hand(hands[0]) if hands else "main",
                          "joint": joint(j[0]) if j else None, "collider": coll}]
    out.update(properties(obj))
    return out


def bootstraps(verbose):
    """Bootstrap method index -> implementation method name (lambdas only)."""
    section = verbose.split("BootstrapMethods:")[1]
    result = {}
    for m in re.finditer(r"^  (\d+): #\d+ [^\n]*\n((?:    [^\n]*\n)*)", section, re.M):
        impl = re.search(r"REF_invoke\w+ [\w/$]+\.([\w$]+):", m.group(2))
        if impl:
            result[int(m.group(1))] = impl.group(1)
    return result


def speed_modifiers(root):
    """AnimationUtils.ATTACK_SPEED_<WEAPON> -> (cap, basis) of calculateWeaponSpeedWithCap."""
    text = javap(root, UTILS)
    ms = methods(text)
    floats = {}
    for name, body in ms.items():
        if name.startswith("lambda$static$"):
            # After the link-animation shortcut (fconst_1, freturn): the cap and the basis, as ldc or fconst_n.
            tail = body[body.index(next(l for l in body if l.split()[1] == "freturn")) + 1:]
            values = [float(l.split("// float ")[1].rstrip("f")) if "// float " in l else float(l.split()[1][-1])
                      for l in tail if "// float " in l or re.match(r"\d+: fconst_\d", l)]
            if len(values) == 2:
                floats[name] = values
    verbose = javap(root, UTILS, verbose=True)
    # Order of the lambdas in <clinit> = order of the fields they are stored into.
    clinit = ms["<clinit>"]
    result, pending = {}, None
    boot = bootstraps(verbose)
    for line in clinit:
        if "invokedynamic" in line:
            pending = boot.get(int(re.search(r"InvokeDynamic #(\d+):", line).group(1)))
        elif "putstatic" in line and pending:
            field = line.split("Field ")[1].split(":")[0]
            if pending in floats:
                cap, basis = floats[pending]
                result[field] = {"cap": cap, "basis": basis}
            pending = None
    return result


def main():
    root, out_path = sys.argv[1:3]
    attacks = {}
    for cls in CLASSES:
        text = javap(root, cls)
        verbose = javap(root, cls, verbose=True)
        ms = methods(text)
        boot_by_index = bootstraps(verbose)
        build = ms.get("build", []) + ms.get("buildAdditional", [])
        path = None
        for line in build:
            if "// String biped/" in line:
                path = line.split("// String ")[1]
            elif "invokedynamic" in line and path:
                n = int(re.search(r"InvokeDynamic #(\d+):", line).group(1))
                lam = boot_by_index.get(n)
                if lam and lam in ms and "/combat/" in path:
                    obj = evaluate(ms[lam])
                    name = path.split("/")[-1]
                    if isinstance(obj, Obj) and "args" in obj and "Attack" in obj["cls"] or (
                            isinstance(obj, Obj) and obj.get("cls", "").endswith("AirSlashAnimation")):
                        if name in attacks:
                            path = None
                            continue  # registered again under another name space: the first one counts
                        try:
                            attacks[name] = describe(obj)
                        except Exception as e:  # keep going, report
                            attacks[name] = {"error": repr(e)}
                path = None
    data = {"source": "Epic Fight Extra 1.2.2 (epicfightx), read from its bytecode by tools/epicfight/efx_attacks.py",
            "speed_modifiers": speed_modifiers(root), "attacks": dict(sorted(attacks.items()))}
    with open(out_path, "w") as f:
        json.dump(data, f, indent=1)
        f.write("\n")
    print("attacks:", len(attacks), "speed modifiers:", len(data["speed_modifiers"]))


if __name__ == "__main__":
    main()
