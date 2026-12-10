package net.mavenmc.hud.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Optional;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.mavenmc.hud.client.HudEditorScreen;
import net.mavenmc.hud.client.TrueHudClient;
import net.mavenmc.hud.config.HudConfig;
import net.mavenmc.hud.layout.LayoutMath;
import net.mavenmc.hud.layout.ModuleLayout;
import net.minecraft.client.MouseHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client game test: a real client enters a singleplayer world. With armor, a bow and arrows, the item modules
 * must be drawn; with all modules off, nothing is drawn. Guards against
 * client crashes in the HUD path.
 */
public final class TrueHudClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("true_hud/client_gametest");
    private static final String[] MODULES = {HudConfig.INVENTORY, HudConfig.ARMOR, HudConfig.POTION, HudConfig.INSPECTOR, HudConfig.PICKUPS};

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("gamemode survival @a");
            world.getServer().runCommand("item replace entity @a armor.head with minecraft:diamond_helmet[damage=300]");
            world.getServer().runCommand("item replace entity @a armor.chest with minecraft:iron_chestplate[damage=235]");
            world.getServer().runCommand("item replace entity @a weapon.mainhand with minecraft:bow[damage=100]");
            world.getServer().runCommand("item replace entity @a inventory.0 with minecraft:arrow 40");
            world.getServer().runCommand("item replace entity @a inventory.1 with minecraft:spectral_arrow 5");
            world.getServer().runCommand("item replace entity @a inventory.2 with minecraft:cobblestone 64");
            world.getServer().runCommand("item replace entity @a weapon.offhand with minecraft:totem_of_undying");
            world.getServer().runCommand("item replace entity @a inventory.3 with minecraft:totem_of_undying");
            world.getServer().runCommand("item replace entity @a inventory.4 with minecraft:totem_of_undying");
            world.getServer().runCommand("effect give @a minecraft:speed 120 1");
            world.getServer().runCommand("effect give @a minecraft:night_vision infinite");

            // Inspector (I1): look straight down at a stone block under the player.
            world.getServer().runCommand("execute as @a at @s run setblock ~ ~-1 ~ minecraft:stone");
            world.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ 0 90");
            setVisible(context, true);
            context.waitTicks(10);
            context.takeScreenshot("true_hud-all-modules");
            // Potion style like Status Effect Bars (2026-12-10): a harmful effect for the second row, then back.
            world.getServer().runCommand("effect give @a minecraft:weakness 60 0");
            setPotionStyle(context, HudConfig.PotionStyle.BARS);
            context.waitTicks(3);
            context.takeScreenshot("true_hud-potion-bars");
            setPotionStyle(context, HudConfig.PotionStyle.ICON_TIME);
            world.getServer().runCommand("effect clear @a minecraft:weakness");
            expectDrawn(context, 5, "inventory, armor, potion, inspector and the example module from another mod");
            if (context.computeOnClient(client -> net.mavenmc.hud.client.HudModules.find("someone_else:example").isPresent())) {
                throw new AssertionError("a module with a foreign id must be rejected");
            }
            int arrows = context.computeOnClient(client -> net.mavenmc.hud.client.modules.AmmoCounter.countArrows(client));
            if (arrows != 40 + 5 + ExampleHudPlugin.EXTRA_ARROW_COUNT) {
                throw new AssertionError("the quiver should count 40 arrows + 5 spectral arrows from the inventory plus 7 from the ammo source, got " + arrows);
            }
            int totems = context.computeOnClient(client -> TrueHudClient.totemCounter().shownTotems());
            if (totems != 3) {
                throw new AssertionError("expected 3 totems on the off-hand slot, got " + totems);
            }
            if (!context.computeOnClient(client -> TrueHudClient.hidesVanillaEffects())) {
                throw new AssertionError("vanilla effect icons should be hidden while the Potion HUD is shown");
            }

            String target = context.computeOnClient(client -> ((net.mavenmc.hud.client.modules.InspectorModule)
                    net.mavenmc.hud.client.HudModules.find(HudConfig.INSPECTOR).orElseThrow()).currentName());
            if (target.isEmpty()) {
                throw new AssertionError("the inspector should show the block below the player");
            }
            LOGGER.info("[client-gametest] Inspector shows '{}'", target);
            // I2: details of a note block (note 5 = B, harp).
            world.getServer().runCommand("execute as @a at @s run setblock ~ ~-1 ~ minecraft:note_block[note=5]");
            context.waitTicks(5);
            String details = context.computeOnClient(client -> ((net.mavenmc.hud.client.modules.InspectorModule)
                    net.mavenmc.hud.client.HudModules.find(HudConfig.INSPECTOR).orElseThrow()).detailLines());
            if (!details.contains(ExampleHudPlugin.INSPECTOR_LINE)) {
                throw new AssertionError("the inspector should show the line of the example provider (API), got: " + details);
            }
            if (!details.contains("B (5)")) {
                throw new AssertionError("the inspector should show the note of the note block, got: " + details);
            }
            context.takeScreenshot("true_hud-inspector");
            // I3: contents of a chest from the server part (3 + 2 apples combine into one entry, plus a stick).
            world.getServer().runCommand("execute as @a at @s run setblock ~ ~-1 ~ minecraft:chest{Items:[{Slot:0b,id:\"minecraft:apple\",count:3},{Slot:5b,id:\"minecraft:apple\",count:2},{Slot:9b,id:\"minecraft:stick\",count:1}]}");
            context.waitTicks(15);
            int chestEntries = context.computeOnClient(client -> ((net.mavenmc.hud.client.modules.InspectorModule)
                    net.mavenmc.hud.client.HudModules.find(HudConfig.INSPECTOR).orElseThrow()).contentCount());
            if (chestEntries != 2) {
                throw new AssertionError("the inspector should show 2 combined chest entries from the server, got " + chestEntries);
            }
            context.takeScreenshot("true_hud-inspector-chest");
            // I3b: a baby chicken with speed right in front of the player – server data (effect, growth time).
            world.getServer().runCommand("execute as @a at @s run setblock ~ ~-1 ~ minecraft:stone");
            // Floating at eye height 1.5 blocks south, the player looks straight south (yaw 0, pitch 0).
            world.getServer().runCommand("execute as @a at @s run summon minecraft:chicken ~ ~1.45 ~1.5 {Age:-24000,NoAI:1b,NoGravity:1b,Tags:[\"true_hud_test\"]}");
            world.getServer().runCommand("effect give @e[tag=true_hud_test] minecraft:speed 60 1");
            context.waitTicks(2);
            world.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ 0 0");
            context.waitTicks(15);
            String entityTarget = context.computeOnClient(client -> ((net.mavenmc.hud.client.modules.InspectorModule)
                    net.mavenmc.hud.client.HudModules.find(HudConfig.INSPECTOR).orElseThrow()).currentName());
            LOGGER.info("[client-gametest] Inspector target for entity data: {}", entityTarget);
            String entityLines = context.computeOnClient(client -> ((net.mavenmc.hud.client.modules.InspectorModule)
                    net.mavenmc.hud.client.HudModules.find(HudConfig.INSPECTOR).orElseThrow()).serverLines());
            LOGGER.info("[client-gametest] Inspector entity data: {}", entityLines.replace('\n', '|'));
            if (!entityLines.contains("Speed") || !entityLines.contains("Grows up")) {
                throw new AssertionError("the inspector should show the effect and growth time from the server, got: " + entityLines);
            }
            context.takeScreenshot("true_hud-inspector-entity");
            world.getServer().runCommand("kill @e[tag=true_hud_test]");
            world.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ 0 90");

            // Pick-up Notifier (P1): two pick-ups of diamonds become one entry, experience gets its own entry.
            world.getServer().runCommand("execute as @a at @s run summon item ~ ~ ~ {Item:{id:\"minecraft:diamond\",count:3},PickupDelay:0}");
            context.waitTicks(10);
            world.getServer().runCommand("execute as @a at @s run summon item ~ ~ ~ {Item:{id:\"minecraft:diamond\",count:2},PickupDelay:0}");
            world.getServer().runCommand("execute as @a at @s run summon experience_orb ~ ~ ~ {Value:7}");
            context.waitTicks(10);
            String pickups = context.computeOnClient(client -> ((net.mavenmc.hud.client.modules.PickupModule)
                    net.mavenmc.hud.client.HudModules.find(HudConfig.PICKUPS).orElseThrow()).entriesText());
            LOGGER.info("[client-gametest] Pick-ups: {}", pickups.replace('\n', '|'));
            if (!pickups.contains("x5") || !pickups.contains("+7")) {
                throw new AssertionError("the pick-up list should show 5 diamonds in one entry and +7 experience, got: " + pickups);
            }
            context.takeScreenshot("true_hud-pickups");
            // I3c: inventory full except room for 4 dirt; a stack of 10 dirt is only partly picked up.
            for (int slot = 0; slot < 9; slot++) {
                world.getServer().runCommand("item replace entity @a hotbar." + slot + " with minecraft:stone 64");
            }
            for (int slot = 0; slot < 26; slot++) {
                world.getServer().runCommand("item replace entity @a inventory." + slot + " with minecraft:stone 64");
            }
            world.getServer().runCommand("item replace entity @a inventory.26 with minecraft:dirt 60");
            world.getServer().runCommand("execute as @a at @s run summon item ~ ~ ~ {Item:{id:\"minecraft:dirt\",count:10},PickupDelay:0,Tags:[\"true_hud_test\"]}");
            context.waitTicks(10);
            int partial = context.computeOnClient(client -> ((net.mavenmc.hud.client.modules.PickupModule)
                    net.mavenmc.hud.client.HudModules.find(HudConfig.PICKUPS).orElseThrow()).newestCount());
            if (partial != 4) {
                throw new AssertionError("a partial pick-up should be listed with the amount 4 from the server, got " + partial);
            }
            world.getServer().runCommand("kill @e[type=item,tag=true_hud_test]");
            world.getServer().runCommand("clear @a minecraft:stone");
            world.getServer().runCommand("clear @a minecraft:dirt");
            // P2 (Loot Journal): ten different items at once – after six, the rest become one "Various items" entry.
            String[] many = {"apple", "bread", "carrot", "potato", "beetroot", "melon_slice", "cookie", "pumpkin_pie", "baked_potato", "dried_kelp"};
            for (String item : many) {
                world.getServer().runCommand("execute as @a at @s run summon item ~ ~ ~ {Item:{id:\"minecraft:" + item + "\",count:1},PickupDelay:5}");
            }
            context.waitTicks(15);
            String journal = context.computeOnClient(client -> ((net.mavenmc.hud.client.modules.PickupModule)
                    net.mavenmc.hud.client.HudModules.find(HudConfig.PICKUPS).orElseThrow()).entriesText());
            LOGGER.info("[client-gametest] Pick-ups after ten items: {}", journal.replace('\n', '|'));
            if (!journal.contains("Various items")) {
                throw new AssertionError("ten items at once should end in a \"Various items\" entry, got: " + journal);
            }

            benchmark(context);

            // HUD editor opens over the world, shows the modules and closes without changing anything.
            HudConfig before = context.computeOnClient(client -> TrueHudClient.config());
            context.runOnClient(client -> TrueHudClient.openEditor());
            context.waitTicks(5);
            if (!context.computeOnClient(client -> client.gui.screen() instanceof HudEditorScreen)) {
                throw new AssertionError("the HUD editor did not open");
            }
            context.takeScreenshot("true_hud-editor");
            context.runOnClient(client -> client.gui.screen().onClose());
            context.waitTicks(2);
            if (!before.equals(context.computeOnClient(client -> TrueHudClient.config()))) {
                throw new AssertionError("closing the editor without edits must not change the config");
            }
            editWithRealMouse(context);

            setVisible(context, false);
            context.waitTicks(5);
            context.takeScreenshot("true_hud-all-off");
            expectDrawn(context, 0, "nothing with all modules off");
            LOGGER.info("[client-gametest] True HUD: world entered, modules drawn, editor opened and closed, modules hidden, client alive");
        }
    }

    private static void expectDrawn(ClientGameTestContext context, int expected, String what) {
        int drawn = context.computeOnClient(client -> TrueHudClient.renderer().modulesDrawnLastFrame());
        if (drawn != expected) {
            throw new AssertionError("expected " + expected + " drawn HUD modules (" + what + "), got " + drawn);
        }
    }

    private static void setPotionStyle(ClientGameTestContext context, HudConfig.PotionStyle style) {
        Optional<String> error = context.computeOnClient(client -> {
            var managed = TrueHudClient.managedConfig();
            return managed.save(managed.get().withPotionStyle(style));
        });
        error.ifPresent(message -> {
            throw new AssertionError("could not save the True HUD config: " + message);
        });
    }

    private static void setVisible(ClientGameTestContext context, boolean visible) {
        Optional<String> error = context.computeOnClient(client -> {
            var managed = TrueHudClient.managedConfig();
            HudConfig config = managed.get();
            for (String module : MODULES) {
                config = config.withVisible(module, visible);
            }
            // Module from another mod (API, spec E7): stored in the same config under its own id.
            config = config.withLayout(ExampleHudPlugin.MODULE_ID,
                    config.layout(ExampleHudPlugin.MODULE_ID, ModuleLayout.at(false, net.mavenmc.hud.layout.Anchor.MIDDLE_RIGHT, 4, 0))
                            .withVisible(visible));
            return managed.save(config);
        });
        error.ifPresent(message -> {
            throw new AssertionError("could not save the True HUD config: " + message);
        });
    }

    /**
     * Drives the editor with real (simulated) mouse input, like a player: drag the Armor HUD with the left
     * button, toggle it with the eye, reset it with the right button. Guards against wrong mouse button numbers
     * (26.3 uses SDL numbers) and wrong coordinates.
     */
    private static void editWithRealMouse(ClientGameTestContext context) {
        context.runOnClient(client -> TrueHudClient.openEditor());
        context.waitTicks(5);
        // Window pixels per GUI pixel (the test input works in window pixels).
        double factor = context.computeOnClient(client -> 1000.0 / MouseHandler.getScaledXPos(client.getWindow(), 1000.0));
        LayoutMath.Rect start = context.computeOnClient(client -> editor(client).boundsOf(HudConfig.ARMOR));

        context.getInput().setCursorPos((start.x() + 20) * factor, (start.y() + 8) * factor);
        context.waitTicks(1);
        context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(2);
        for (int step = 0; step < 10; step++) {
            context.getInput().moveCursor(-4 * factor, -12 * factor);
            context.waitTicks(1);
        }
        context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(2);
        LayoutMath.Rect moved = context.computeOnClient(client -> editor(client).boundsOf(HudConfig.ARMOR));
        if (Math.abs(moved.x() - (start.x() - 40)) > 6 || Math.abs(moved.y() - (start.y() - 120)) > 6) {
            throw new AssertionError("dragging should move the Armor HUD by about (-40, -120): " + start + " -> " + moved);
        }

        LayoutMath.Rect eye = context.computeOnClient(client -> editor(client).eyeOf(HudConfig.ARMOR));
        context.getInput().setCursorPos((eye.x() + 4) * factor, (eye.y() + 2) * factor);
        context.waitTicks(1);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(2);
        if (context.computeOnClient(client -> editor(client).draftLayout(HudConfig.ARMOR).visible())) {
            throw new AssertionError("clicking the eye should hide the Armor HUD");
        }
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(2);

        context.getInput().setCursorPos((moved.x() + 20) * factor, (moved.y() + 10) * factor);
        context.waitTicks(1);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        context.waitTicks(2);
        ModuleLayout reset = context.computeOnClient(client -> editor(client).draftLayout(HudConfig.ARMOR));
        if (!reset.equals(HudConfig.BUILT_IN_DEFAULTS.get(HudConfig.ARMOR).withVisible(true))) {
            throw new AssertionError("right click should reset the Armor HUD, got " + reset);
        }
        context.takeScreenshot("true_hud-editor-after-input");
        context.runOnClient(client -> client.gui.screen().onClose());
        context.waitTicks(2);
    }

    private static HudEditorScreen editor(net.minecraft.client.Minecraft client) {
        if (client.gui.screen() instanceof HudEditorScreen editor) {
            return editor;
        }
        throw new AssertionError("the HUD editor is not open: " + client.gui.screen());
    }

    /**
     * Spec section 4: time True HUD spends per frame with all built-in modules visible (and the example module).
     * Measures the HUD element (layout + draw calls); the GPU work is done later by the game for the whole frame.
     */
    private static void benchmark(ClientGameTestContext context) {
        double all = measure(context, "all modules");
        // Default setup: only Armor and Potion HUD visible.
        HudConfig full = context.computeOnClient(client -> TrueHudClient.config());
        context.computeOnClient(client -> TrueHudClient.managedConfig().save(full
                .withVisible(HudConfig.INVENTORY, false)
                .withLayout(ExampleHudPlugin.MODULE_ID, full.layout(ExampleHudPlugin.MODULE_ID,
                        ModuleLayout.at(false, net.mavenmc.hud.layout.Anchor.MIDDLE_RIGHT, 4, 0)).withVisible(false))));
        measure(context, "default modules (armor, potion)");
        context.computeOnClient(client -> TrueHudClient.managedConfig().save(full));
        if (all > 2.0) {
            throw new AssertionError("True HUD takes too long per frame (guard 2 ms on shared CI): median " + all + " ms");
        }
    }

    private static double measure(ClientGameTestContext context, String setup) {
        int frames = 600;
        context.runOnClient(client -> TrueHudClient.renderer().startRecording(frames));
        context.waitTicks(100);
        long[] nanos = context.computeOnClient(client -> TrueHudClient.renderer().stopRecording());
        if (nanos.length < 20) {
            throw new AssertionError("too few frames recorded for the benchmark: " + nanos.length);
        }
        long[] sorted = nanos.clone();
        java.util.Arrays.sort(sorted);
        double median = sorted[sorted.length / 2] / 1_000_000.0;
        double p95 = sorted[(int) (sorted.length * 0.95)] / 1_000_000.0;
        LOGGER.info("[benchmark] True HUD per frame, {}: median {} ms, p95 {} ms ({} frames)", setup,
                String.format(java.util.Locale.ROOT, "%.3f", median), String.format(java.util.Locale.ROOT, "%.3f", p95), sorted.length);
        return median;
    }
}
