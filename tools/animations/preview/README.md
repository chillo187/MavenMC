# the classic set preview tools (development only)

Check converted animations without starting Minecraft. Needs Python 3 with numpy, scipy and matplotlib, and the
the classic set assets (`CLASSIC_ANIMMODELS` = path of `assets/epicfight/animmodels` of an the classic set checkout).

- `compare.py <converted.json> <animation name> <source animation.json> <frames> <out.png>` – the classic set's
  skinned biped mesh with the held sword (reference, like the classic set's renderer) next to our PAL result (vanilla boxes,
  Bendable Cuboids bends, item bone), front and side view.
- `sheet.py <converted.json> <name> <source animation.json> <source hold animation.json> <bench png> <ticks> <out.png>` –
  reference next to the in-game pictures of the animation bench (`AnimationBench`, workflow `bench.yml`).
- `render2.py` – our PAL result alone, optionally with the the classic set skeleton (`DEBUG_JOINTS=1` converter output).

The in-game pictures come from the animation bench: push a `bench/**` branch with the animation ids in
`.github/bench-animations.txt`; the job log contains the contact sheets (lines starting with `BENCH`).
