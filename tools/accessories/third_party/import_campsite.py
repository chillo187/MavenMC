"""Imports the data and assets of Artifacts' campsites and Mimic (S4, owner list 2026-12-08; Artifacts is MIT – see
NOTICE.md): campsite chest and barrel loot tables, the configured campsite feature, Mimic texture and sounds.
Artifacts' own pools ("artifacts:artifact" with its rarity condition) are removed – our accessory pool is added in code
(CampsiteLoot). Namespaces are rewritten to true_accessories.

Usage (repository root), with a clone of github.com/ochotonida/artifacts:
  python3 -I tools/accessories/third_party/import_campsite.py <artifacts>
"""
import json
import subprocess
import sys
from pathlib import Path

MOD = Path("minecraft/mods/accessories/src/main/resources")
GEN = "common/src/generated/resources"
MAIN = "common/src/main/resources"


def git_show(repo, path, binary=False):
    return subprocess.run(["git", "-C", repo, "show", f"HEAD:{path}"], check=True, capture_output=True,
                          text=not binary).stdout


def rename(text):
    return text.replace("artifacts:", "true_accessories:")


def to_26_3(value):
    """26.3 block state providers: a block state is {"id", "properties"}, "simple_state_provider" is just the state,
    "weighted_state_provider" is "weighted" (read from the vanilla 26.3 worldgen files)."""
    if isinstance(value, list):
        return [to_26_3(v) for v in value]
    if not isinstance(value, dict):
        return value
    if "Name" in value:
        state = {"id": value["Name"]}
        if value.get("Properties"):
            state["properties"] = value["Properties"]
        return state
    if value.get("type") == "minecraft:simple_state_provider":
        return to_26_3(value["state"])
    if value.get("type") == "minecraft:weighted_state_provider":
        return {"type": "minecraft:weighted", "entries": to_26_3(value["entries"])}
    return {k: to_26_3(v) for k, v in value.items()}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    if isinstance(data, bytes):
        path.write_bytes(data)
    else:
        path.write_text(data if data.endswith("\n") else data + "\n")


def main():
    repo = sys.argv[1]
    files = subprocess.run(["git", "-C", repo, "ls-tree", "-r", "--name-only", "HEAD",
                            f"{GEN}/data/artifacts/loot_table/chests"], check=True, capture_output=True,
                           text=True).stdout.split()
    for file in files:
        if "/campsite" not in file:
            continue
        table = json.loads(rename(git_show(repo, file)))
        table["pools"] = [pool for pool in table["pools"]
                          if not any("artifact_rarity" in json.dumps(c) for c in pool.get("conditions", []))]
        name = file.split("loot_table/")[1]
        write(MOD / "data/true_accessories/loot_table" / name, json.dumps(table, indent=2))
    # 26.3: a feature file holds its fields next to "type" (no "config" object), in worldgen/feature.
    configured = json.loads(rename(git_show(repo, f"{GEN}/data/artifacts/worldgen/configured_feature/campsite.json")))
    feature = {"type": configured["type"], **to_26_3(configured["config"])}
    write(MOD / "data/true_accessories/worldgen/feature/campsite.json", json.dumps(feature, indent=2))
    write(MOD / "assets/true_accessories/textures/entity/mimic.png",
          git_show(repo, f"{MAIN}/assets/artifacts/textures/entity/mimic.png", binary=True))
    for sound in ("death1", "death2", "hurt1", "hurt2", "hurt3"):
        write(MOD / f"assets/true_accessories/sounds/mimic/{sound}.ogg",
              git_show(repo, f"{MAIN}/assets/artifacts/sounds/mimic/{sound}.ogg", binary=True))
    write(MOD / "assets/true_accessories/models/item/mimic_spawn_egg.json",
          rename(git_show(repo, f"{MAIN}/assets/artifacts/models/item/mimic_spawn_egg.json")))
    write(MOD / "assets/true_accessories/items/mimic_spawn_egg.json",
          rename(git_show(repo, f"{GEN}/assets/artifacts/items/mimic_spawn_egg.json")))
    sounds = json.loads(git_show(repo, f"{GEN}/assets/artifacts/sounds.json"))
    ours = {}
    for key, value in sounds.items():
        if "mimic" in key:
            value = json.loads(rename(json.dumps(value)).replace("artifacts.subtitles", "true_accessories.subtitles"))
            ours[key] = value
    write(MOD / "assets/true_accessories/sounds.json", json.dumps(ours, indent=2))
    print("imported campsite and mimic files")


if __name__ == "__main__":
    main()
