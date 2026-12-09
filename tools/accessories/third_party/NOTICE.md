# Third-party accessory icons

Owner decision 2026-12-07: icons may be taken from other mods. Only permissively licensed sources are used;
`import_icons.py` copies them (some recoloured with a gradient map, marked "recoloured").

| Our item | Source icon | Mod | Licence |
|----------|-------------|-----|---------|
| diving_goggles | snorkel | Artifacts (Wouter Pauwels / ochotonida) | MIT |
| miners_goggles | night_vision_goggles | Artifacts | MIT |
| copper_monocle (shown as copper goggles) | night_vision_goggles, recoloured | Artifacts | MIT |
| leather_gloves | vampiric_glove | Artifacts | MIT |
| iron_gauntlets | power_glove, recoloured | Artifacts | MIT |
| digging_claws | digging_claws | Artifacts | MIT |
| rabbit_foot_shoes | bunny_hoppers | Artifacts | MIT |
| flippers | flippers | Artifacts | MIT |
| running_shoes | running_shoes | Artifacts | MIT |
| steadfast_spikes | steadfast_spikes | Artifacts | MIT |
| shrinking_charm | charm_of_shrinking | Artifacts | MIT |
| anglers_hat (shown as feather hat) | anglers_hat | Artifacts | MIT |
| everlasting_beef, eternal_steak (S3) | same names | Artifacts | MIT |
| golden_circlet | hallowed_crown | Mythic Metals Decorations (Noaaan) | MIT |
| diamond_crown | hydrargym_crown | Mythic Metals Decorations | MIT |

Licence texts: MIT – Copyright (c) 2019 Wouter Pauwels (Artifacts); Copyright (c) 2021 Noaaan (Mythic Metals
Decorations). Full texts in the source repositories
(github.com/ochotonida/artifacts, github.com/Noaaan/MythicMetalsDecorations) and in
`docs/THIRD_PARTY_NOTICES.md`.

Checked and **not** used: Botania (copyleft clause), Spectrum (LGPL + Commons Clause), Relics, Iron's Spells,
Mythic Metals main assets (All Rights Reserved).

## Sidebar GUI sprites (Accessories by Wisp Forest, MIT)
`assets/true_accessories/textures/gui/sprites/sidebar/`: `panel.png` (+ `.mcmeta`) = `sprites/background_patch.png`,
`slot.png` = `theme/light/slot.png`, `visibility_shown/hidden/highlighted.png` = `sprites/widget/8x8/button`,
`button_disabled`, `button_highlighted`. (`ring_button*.png` is our own drawing, `tools/accessories/gen_ring_button.py`.)
Copyright (c) 2024 Wisp Forest – github.com/wisp-forest/accessories.

## Worn models (owner decision 2026-12-07: "take the Artifacts models")

`import_models.py` copies the model textures to `textures/entity/accessory/`; the geometry is ported from Artifacts
(`artifacts.client.item.mesh.*`, MIT) in `client/render/AccessoryMeshes.java`.

| Our item | Model and texture | Mod | Licence |
|----------|-------------------|-----|---------|
| golden_heart, iron_shield, prismarine, blaze, netherite necklaces | panic_necklace, heart recoloured to the icon gem | Artifacts | MIT |
| shrinking_charm | charm_of_shrinking | Artifacts | MIT |
| anglers_hat | anglers_hat | Artifacts | MIT |
| golden_circlet | hallowed_crown (armour texture, head box lifted) | Mythic Metals Decorations | MIT |
| diamond_crown | runite_crown, recoloured to the icon | Mythic Metals Decorations | MIT |
| diving_goggles | snorkel | Artifacts | MIT |
| miners_goggles | night_vision_goggles (+ glowing overlay) | Artifacts | MIT |
| copper_monocle | night_vision_goggles, lenses recoloured copper | Artifacts | MIT |
| leather_gloves | vampiric_glove (wide/slim) | Artifacts | MIT |
| iron_gauntlets | power_glove, gold parts recoloured iron | Artifacts | MIT |
| digging_claws | digging_claws | Artifacts | MIT |
| rabbit_foot_shoes, flippers, running_shoes, steadfast_spikes | bunny_hoppers, flippers, running_shoes, steadfast_spikes | Artifacts | MIT |

Belts are our own drawings (`tools/accessories/gen_belts.py`), not copied.

## S2 pieces (2026-12-09)

Icons, worn textures and model geometry of the 15 S2 pieces (drinking hats, cowboy hat, thorn pendant, charm of
sinking, obsidian skull, antidote vessel, universal attractor, fire gauntlet, golden hook, pickaxe heater, withered
bracelet, kitty slippers, rooted boots, strider shoes) are copied unchanged from Artifacts (MIT); their ability
logic is ported from Artifacts' code.

## S4 Mimic and campsites (2026-12-09)
Ported from Artifacts (MIT, Copyright (c) 2019 Wouter Pauwels): `mimic/Mimic.java` (MimicEntity), `CampsiteFeature`
(+ AbstractCampsiteFeature), `CampsiteFeatureConfiguration`, `CampsiteChestConfiguration`, `CeilingHeightFilter`,
`SurfaceFlatnessFilter`, client `MimicModel`, `MimicRenderer`, `MimicRenderState`, `MimicChestLayer`,
`MimicChestMaterials`; data and assets via `import_campsite.py`: campsite chest/barrel loot tables, configured feature,
`textures/entity/mimic.png`, `sounds/mimic/*.ogg`, `sounds.json` entries. The spawn egg texture is our own
drawing (`tools/accessories/gen_mimic_spawn_egg.py`, owner request 2026-12-09).

## S5 (2026-12-09)
Snowshoes icon and worn texture and the snowshoes geometry from Artifacts (MIT). Crystal Heart and Lucky Charm are
recoloured / redrawn from Artifacts' panic necklace textures (MIT) by `tools/accessories/gen_s5_textures.py`; the
Vampire Fangs (icon, texture, geometry) and the clover are our own drawings.
