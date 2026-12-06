# Ruby textures – RUBY! by MoonPlay Team

The ruby gem texture and the ruby pixels of the two ore overlays come from the resource pack **RUBY!** by
**MoonPlay Team** (it retextures emeralds as rubies). The owner decided on 2026-12-06 to use them in True Accessories
– this classic ruby look has been reused by many mods for years – and they are credited here and in
`docs/THIRD_PARTY_NOTICES.md`.

- Only the ruby pixels are kept: the ores are drawn in game as vanilla stone/deepslate (referenced by id, never
  copied) plus our overlay.
- The block of ruby is an own design in the gem's colours (`extract_ruby.py`), not the pack's recoloured emerald block.

Regenerate: `python3 -I tools/accessories/ruby/extract_ruby.py <unpacked pack folder>`.
