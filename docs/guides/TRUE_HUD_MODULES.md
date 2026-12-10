# Guide: adding a HUD module to True HUD from another mod

True HUD (spec `docs/specs/TRUE_HUD.md`, E7) lets other mods show their own information (e.g. True Dodge:
"dodge ready", True Backpacks: free backpack slots) without building their own overlay. The module then
appears in the HUD editor like the built-in ones: the player can move it, resize it and show/hide it with the eye.

The integration is **optional**: the other mod must work without True HUD.

## 1. Dependency (build)

In the other mod's `build.gradle.kts`, compile against True HUD without bundling it:

```kotlin
dependencies {
    compileOnly(project(":mods:hud"))
    // Optional: load True HUD in the dev run of this mod.
    localRuntime(project(":mods:hud"))
}
```

## 2. fabric.mod.json

```json
"entrypoints": {
  "true_hud": ["net.mavenmc.dodge.client.DodgeHudPlugin"]
},
"suggests": {
  "true_hud": "*"
}
```

Fabric only creates the entrypoint class when True HUD is installed and asks for it, so the other mod's
classes that touch the True HUD API are never loaded without True HUD. Keep all True HUD references inside the
plugin and module classes.

## 3. Plugin and module

```java
public final class DodgeHudPlugin implements TrueHudPlugin {
    @Override
    public void registerModules(HudModuleRegistrar registrar) {
        registrar.register(new DodgeModule());
    }
}

final class DodgeModule implements HudModule {
    private String text = "";

    @Override public String id() { return "true_dodge:dodge"; }          // "<own mod id>:<name>", never change it
    @Override public Component name() { return Component.translatable("true_dodge.hud.dodge"); }
    @Override public ModuleLayout defaultLayout() { return ModuleLayout.at(true, Anchor.BOTTOM_CENTER, 0, 60); }

    @Override public void tick(Minecraft minecraft) { text = /* compute once per tick */ ""; }
    @Override public boolean hasContent(Minecraft minecraft) { return !text.isEmpty(); }
    @Override public int width(Minecraft minecraft) { return minecraft.font.width(text); }
    @Override public int height(Minecraft minecraft) { return minecraft.font.lineHeight - 1; }
    @Override public void render(GuiGraphicsExtractor graphics, Minecraft minecraft, int textColor) {
        graphics.text(minecraft.font, text, 0, 0, textColor, true);
    }
}
```

## Rules

- **Id:** `"<your mod id>:<name>"`. A module whose id does not start with the providing mod's id, or whose id is
  already used, is rejected with a log message (the game does not crash). The id is the key in
  `config/true_hud.json` – never change it after release.
- **Performance:** compute values in `tick` (20 times per second); `render` runs every frame and must only draw
  (no inventory scans, no new objects).
- **Drawing:** draw inside your box from (0, 0) to (`width`, `height`) in unscaled GUI pixels. True HUD places,
  scales and (if the player wants) puts a background behind the box.
- **Visibility:** the player shows/hides the module in the HUD editor (eye). `defaultLayout().visible()` decides
  whether it is shown on first start. Return `false` from `hasContent` when there is nothing to show.
- **Data from the server:** True HUD is client-only. If the module needs server data (e.g. a cooldown), the
  other mod syncs it with its own networking and the module reads the client-side copy in `tick`.

## Extra ammo for the Ammo HUD (since True HUD 0.2.0)

If your mod lets bows and crossbows shoot from somewhere other than the inventory (e.g. a worn backpack),
register an `AmmoSource` in the same plugin. True HUD calls it once per tick and counts the arrows and rockets
in the stacks you pass on, together with the inventory and the off hand:

```java
@Override
public void registerModules(HudModuleRegistrar registrar) {
    registrar.register(new BackpackModule());
    registrar.registerAmmoSource((minecraft, sink) -> {
        ItemStack backpack = /* worn backpack */ ItemStack.EMPTY;
        ItemContainerContents contents = backpack.get(DataComponents.CONTAINER);
        if (contents != null) {
            contents.nonEmptyItems().forEach(sink);   // or a loop without allocations
        }
    });
}
```

`registerAmmoSource` exists from True HUD 0.2.0 on. Add `"breaks": { "true_hud": "<0.2.0" }` to your
`fabric.mod.json` (or check the version first); with an older True HUD the call fails and the whole plugin is
skipped. A source that throws is logged and switched off; the game keeps running. Do not create item stacks in
static fields of the plugin class – they cannot be built while mods are initialised.

Working example: `minecraft/mods/hud/src/gametest/java/net/mavenmc/hud/gametest/ExampleHudPlugin.java`
(checked by the client game test).

## Own lines in the Inspector (since True HUD 0.2.0)
The Inspector (like Jade) shows the block or entity under the crosshair. A mod can add its own lines for its own
blocks or entities with an `InspectorProvider`, registered in the same plugin:

```java
@Override
public void registerModules(HudModuleRegistrar registrar) {
    registrar.registerInspectorProvider(new InspectorProvider() {
        @Override
        public void appendBlock(Level level, BlockPos pos, BlockState state, InspectorLines lines) {
            if (state.is(MyBlocks.BACKPACK) && level.getBlockEntity(pos) instanceof BackpackBlockEntity backpack) {
                lines.add(Component.translatable("my_mod.inspector.slots", backpack.usedSlots()));
            }
        }

        @Override
        public void appendEntity(Entity entity, InspectorLines lines) {
            // lines for own entities
        }
    });
}
```

Rules:
- Called on the client thread when the target changes and then once per second – never per frame.
- Only client-side data: what the client world knows. Server data needs your own packet.
- Add lines only for your own blocks/entities. At most 8 detail lines are shown in total.
- `lines.add(text)` is grey like the Inspector's own lines; `lines.add(text, 0xFF55FF55)` sets a colour.
- A provider that throws is switched off with a log message; the game keeps running.
- Requires True HUD 0.2.0 – declare `"breaks": {"true_hud": "<0.2.0"}` (see the ammo section).
