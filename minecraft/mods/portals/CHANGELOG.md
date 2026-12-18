# True Portals – changelog

## 0.1.0 (in development)
- Portal view (experiment): the view no longer gets cut off; it draws and builds the area around the other portal
  itself, also where the player never looked.
- Portal view (experiment): only shown while the other portal lies inside the player's render distance (minus 2
  chunks); farther portals stay normal instead of showing a half picture.
- Portal view (experiment): between portals that face different ways only half the window showed the other side
  (the half switched when stepping left or right); the view now turns with the portals like the player does.
- Portal view (experiment): draws only the part of the world that can be seen through the portal's opening.
- Portal view (experiment): the picture no longer sways in the portal while walking (view bobbing, hurt tilt and
  nausea now move it together with its frame).
- Portal view: off by default and without a hotkey – it is switched on in the mod settings (slider below 100).
- Portal view: one slider for it (0–99 = how strongly the portal surface lies over the picture, 100 = off like
  vanilla), sharpness of the picture (low/mid/high), and switches for players, mobs, other entities and
  effects in the picture. Mobs and players behind the other portal are now visible through it.
- Portal view (experiment): seamless passage – walking into a portal that shows the other end goes straight on
  there, without a break, warp or waiting time (upright portals in the same dimension).
- Portal view (experiment): settings for it – on/off (also key J), the portal's own surface thinly over the picture
  (0–100 %), view distance through portals.
- Smart Return: walking back through a nether portal leads to the portal you came from, even if another portal is
  closer (TP1).
- Setting to switch off piglins spawning from nether portals (TP1).
- Fixed links (setting, off by default): once something travels between two nether portals, they stay linked for
  players, mobs and items, even if another portal is built closer (TP2).
- Free portal shapes (setting, off by default): nether portals in closed obsidian frames of any form, largest size in
  the settings (TP3a).
- Lying portals (setting, off by default): the nether portal block lying flat, opened in closed frames on the floor
  (TP3b).
- Portal types from datapacks are loaded and checked as templates for the later editor (TP4a; no visible effect).
- Portal colours: right-click a nether portal (standing or lying) with a dye to colour the whole portal, purple dye
  gives the original look back; one dye is used up in survival. Particles, the portal screen effect and the loading
  screen take the portal's colour; a portal built at the destination gets the colour of the portal you came from
  (TP4b).
- Portal Stick (creative inventory only): right-click a portal to open the portal editor – shows form, size and place,
  changes the colour for free and shows how the portal is linked (TP8a).
- A portal only leads to portals of its own colour; without one a new portal in that colour is built. Recolouring a
  linked portal removes the link after a warning (editor: confirmation, dye: second click).
- Frequencies in the portal editor: two portals with the same 4-digit code are linked anywhere, in any dimension; a code
  without counterpart takes nobody away (TP8b).
- Name tags in the portal editor: name, text colour (also following the portal colour), visible up to 8–64 blocks or only
  when aimed at, and optionally the destination instead of the name; the editor now has three tabs (TP8c).
- Portal designer replaces the editor tabs: live preview of the portal, rows for colour, frame, name, frequency and
  destination; the frame block can be changed in creative mode (full solid blocks). Portal Stick recipe: stick +
  obsidian + ender pearl (TP8d).
- Frame block list with the creative inventory's categories as tabs, search inside a tab, current block marked (TP8e).
- Portal Control Block (creative inventory): right-click opens the designer for a new portal – form (rectangle, arch,
  circle), orientation, size, colour, frame block, name and frequency – and "Build directly" in creative mode (TP8f).
- Blueprints: "Place blueprint" shows the designed portal as a hologram; build the frame block by block and light it.
  Creative: "Finish now". Portal Control Block recipe: obsidian corners, amethyst shard sides, ender pearl middle (TP8g).
- Ignition per blueprint: fire, a chosen item (used up in survival), water or lava (bucket emptied) or automatic (TP8h).
- Destination row in the designer: standard, frequency, coordinates (creative) or network hub; a hub shows "Where to?"
  with its hand-picked targets (named portals, coordinates) when a player stands in it (TP5a/TP6a).
- Designer rework: readable texts, heart form, blinking control block in the preview, block buttons with icons, frame
  list limited to building/coloured/natural blocks, ignition from tools/liquids/items. Blueprints follow the cursor
  until confirmed and then show only the missing blocks as see-through ghosts. Name tags without background box;
  "only when aimed at" shows the tag above the portal. New control block texture.
- Blueprint control: choose only standing or lying; the blueprint floats in front of you with a small control window
  (right-click place, left-click turn, look up/down for the height, mouse wheel click cancel); other keys are paused.
- The Portal Control Block disappears when its portal is finished; its texture works again.
- Name tags hang in the middle of the portal.
- Lighting a blueprint with a bucket only empties the bucket, nothing is poured out.
- Portal look: nether (colourable), water, lava or end portal, standing and lying; particles automatic per look or one
  of 16 vanilla particles, tinted in the portal colour.
- Blueprint blocks in full size; with a block in hand the aimed blueprint lights up (right block) or turns red (wrong
  block); right-click sets the block exactly into the blueprint, also in the air.
- The designer previews show the colour, the portal look and the particles.
- New designer look: settings in sections with buttons, sliders and colour grids, a turning 3D preview with zoom on the
  right; particles get their own colour; only the aimed blueprint block lights up or turns red.
- Compact designers with one stepping button each; water, lava and end portals can be coloured; the particle colour is
  independent of the portal colour; particles show in the 3D preview.
- Experiment: two portals with the same frequency in the same dimension show live what is behind the other (key O on/off).
- Fix: travelling between two portals facing different ways turns the view, so you walk out of the opening.
