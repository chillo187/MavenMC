package net.mavenmc.healthbar.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Comparator;
import java.util.function.Consumer;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.mavenmc.healthbar.bar.BarType;
import net.mavenmc.healthbar.client.DamageNumbers;
import net.mavenmc.healthbar.client.EntityTracker;
import net.mavenmc.healthbar.client.HealthBarRenderer;
import net.mavenmc.healthbar.client.HealthBarScreen;
import net.mavenmc.healthbar.client.TrueHealthBarClient;
import net.mavenmc.healthbar.config.HealthBarConfig;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client game test: a real client enters a world with a zombie in front of the player. The crosshair finds it, its
 * bar is drawn, every bar type is drawn once (screenshots go to the log), and key H opens the quick settings where a
 * real click on the arrow changes the type.
 */
public final class TrueHealthBarClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("true_healthbar/client_gametest");

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set midnight");
            world.getServer().runCommand("effect give @a minecraft:night_vision infinite 0 true");
            world.getServer().runCommand("execute as @p at @s run summon minecraft:zombie ~ ~ ~4 {NoAI:1b,PersistenceRequired:1b,Silent:1b}");
            context.runOnClient(client -> {
                client.player.setYRot(0.0F);
                client.player.setXRot(8.0F);
            });
            context.waitTicks(20);
            int zombie = context.computeOnClient(client -> {
                for (var entity : client.level.entitiesForRendering()) {
                    if ("minecraft:zombie".equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString())) {
                        return entity.getId();
                    }
                }
                return -1;
            });
            if (zombie < 0) {
                throw new AssertionError("zombie not found on the client");
            }
            int hovered = context.computeOnClient(client -> EntityTracker.hoveredId());
            if (hovered != zombie) {
                throw new AssertionError("crosshair should find the zombie 4 blocks ahead, found " + hovered);
            }
            int before = context.computeOnClient(client -> HealthBarRenderer.barsSubmitted());
            context.waitTicks(5);
            int after = context.computeOnClient(client -> HealthBarRenderer.barsSubmitted());
            if (after <= before) {
                throw new AssertionError("no health bar was drawn for the zombie in the crosshair");
            }
            // A /damage command is not the player's own hit: no number by default (own hits only).
            int numbersBefore = context.computeOnClient(client -> DamageNumbers.spawned());
            world.getServer().runCommand("damage @e[type=minecraft:zombie,limit=1] 3");
            context.waitTicks(4);
            int numbers = context.computeOnClient(client -> DamageNumbers.spawned()) - numbersBefore;
            if (numbers != 0) {
                throw new AssertionError("damage by others should show no number by default, got " + numbers);
            }
            set(context, b -> b.numbersOthers = true);
            numbersBefore = context.computeOnClient(client -> DamageNumbers.spawned());
            world.getServer().runCommand("damage @e[type=minecraft:zombie,limit=1] 4");
            context.waitTicks(4);
            numbers = context.computeOnClient(client -> DamageNumbers.spawned()) - numbersBefore;
            if (numbers != 1) {
                throw new AssertionError("one damage number expected for one hit with 'others' on, got " + numbers);
            }
            dump(context, "numbers", 360, 200);
            // HB6: the two own number fonts.
            for (net.mavenmc.healthbar.bar.NumberFont font : new net.mavenmc.healthbar.bar.NumberFont[]{
                    net.mavenmc.healthbar.bar.NumberFont.BLOCKY, net.mavenmc.healthbar.bar.NumberFont.OUTLINE}) {
                set(context, b -> b.numberFont = font);
                context.waitTicks(12);
                world.getServer().runCommand("damage @e[type=minecraft:zombie,limit=1] 1.5");
                context.waitTicks(4);
                dump(context, "numbers-" + font.name().toLowerCase(java.util.Locale.ROOT), 360, 200);
            }
            set(context, b -> b.numberFont = net.mavenmc.healthbar.bar.NumberFont.VANILLA);
            for (BarType type : BarType.values()) {
                set(context, b -> b.barType = type);
                context.waitTicks(3);
                dump(context, "type-" + type.number(), 360, 200);
            }
            // Types 8 and 9 with the health text "40x" left of the big heart (HB3e).
            set(context, b -> {
                b.barType = BarType.TYPE_9;
                b.healthText = net.mavenmc.healthbar.bar.HealthText.Mode.COUNT;
            });
            context.waitTicks(3);
            dump(context, "type-9-count", 360, 200);
            set(context, b -> b.healthText = net.mavenmc.healthbar.bar.HealthText.Mode.NONE);
            set(context, b -> b.barType = BarType.TYPE_1);

            // Boss bar drawn by True HealthBar with the health text.
            world.getServer().runCommand("bossbar add true_healthbar:test \"Test Boss\"");
            world.getServer().runCommand("bossbar set true_healthbar:test players @a");
            world.getServer().runCommand("bossbar set true_healthbar:test value 70");
            set(context, b -> b.bossText = net.mavenmc.healthbar.bar.HealthText.Mode.PERCENT);
            context.waitTicks(5);
            dumpTop(context, "boss", 400, 60);
            // Every boss bar style once, with the head of a nearby boss of the same name (HB3b).
            world.getServer().runCommand("summon minecraft:zombie ~3 ~ ~3 {NoAI:1b,PersistenceRequired:1b,CustomName:\"Test Boss\"}");
            world.getServer().runCommand("bossbar add true_healthbar:test2 \"Second\"");
            world.getServer().runCommand("bossbar set true_healthbar:test2 players @a");
            world.getServer().runCommand("bossbar set true_healthbar:test2 color red");
            world.getServer().runCommand("bossbar set true_healthbar:test2 value 40");
            set(context, b -> b.bossHead = true);
            for (net.mavenmc.healthbar.bar.BossStyle style : net.mavenmc.healthbar.bar.BossStyle.values()) {
                set(context, b -> b.bossStyle = style);
                context.waitTicks(3);
                dumpTop(context, "boss-" + style.name().toLowerCase(java.util.Locale.ROOT), 420, 130);
            }
            // Fixed bar colour and gold name (HB3e).
            set(context, b -> {
                b.bossStyle = net.mavenmc.healthbar.bar.BossStyle.ABYSS;
                b.bossColor = net.mavenmc.healthbar.bar.BossColor.BLUE;
                b.bossNameColor = net.mavenmc.healthbar.bar.NameColor.GOLD;
            });
            context.waitTicks(3);
            dumpTop(context, "boss-abyss-blue", 420, 130);
            set(context, b -> {
                b.bossColor = net.mavenmc.healthbar.bar.BossColor.AUTO;
                b.bossNameColor = net.mavenmc.healthbar.bar.NameColor.AUTO;
            });
            set(context, b -> b.bossStyle = net.mavenmc.healthbar.bar.BossStyle.ROYAL);
            world.getServer().runCommand("bossbar remove true_healthbar:test2");
            world.getServer().runCommand("bossbar remove true_healthbar:test");
            world.getServer().runCommand("kill @e[type=minecraft:zombie,name=\"Test Boss\"]");
            set(context, b -> b.bossText = net.mavenmc.healthbar.bar.HealthText.Mode.NONE);

            // Looking away: the bar of the hurt zombie stays (recently damaged), with "looked at" only it goes.
            set(context, b -> b.showDamaged = false);
            context.runOnClient(client -> client.player.setYRot(180.0F));
            context.waitTicks(5);
            int hidden0 = context.computeOnClient(client -> HealthBarRenderer.barsSubmitted());
            context.waitTicks(5);
            int hidden1 = context.computeOnClient(client -> HealthBarRenderer.barsSubmitted());
            set(context, b -> b.showDamaged = true);
            context.runOnClient(client -> client.player.setYRot(0.0F));
            context.waitTicks(5);
            boolean zombieHurt = context.computeOnClient(client -> client.level.getEntity(zombie) instanceof LivingEntity z
                    && z.getHealth() < z.getMaxHealth());
            if (!zombieHurt) {
                throw new AssertionError("the /damage command did not hurt the zombie");
            }

            // Key H opens the quick settings; a real click on ">" changes the type.
            context.getInput().pressKey(TrueHealthBarClient.OPEN_KEY);
            context.waitTicks(5);
            boolean open = context.computeOnClient(client -> client.gui.screen() instanceof HealthBarScreen);
            if (!open) {
                throw new AssertionError("key H did not open the health bar settings");
            }
            double[] arrow = context.computeOnClient(client -> {
                HealthBarScreen screen = (HealthBarScreen) client.gui.screen();
                for (var child : screen.children()) {
                    if (child instanceof Button button && button.getMessage().getString().equals(">")) {
                        double scale = client.getWindow().getGuiScale();
                        return new double[]{(button.getX() + button.getWidth() / 2.0) * scale,
                                (button.getY() + button.getHeight() / 2.0) * scale};
                    }
                }
                return null;
            });
            if (arrow == null) {
                throw new AssertionError("no '>' button in the settings");
            }
            context.getInput().setCursorPos(arrow[0], arrow[1]);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(3);
            BarType now = context.computeOnClient(client -> TrueHealthBarClient.config().barType());
            if (now != BarType.TYPE_2) {
                throw new AssertionError("a real click on '>' should select type 2, got " + now);
            }
            dump(context, "screen", 700, 520);
            double[] numbersTab = button(context, "Damage numbers");
            context.getInput().setCursorPos(numbersTab[0], numbersTab[1]);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(3);
            if (context.computeOnClient(client -> HealthBarScreen.openTab()) != HealthBarScreen.Tab.NUMBERS) {
                throw new AssertionError("the damage numbers tab did not open");
            }
            dump(context, "screen-numbers", 700, 520);
            double[] bossTab = button(context, "Boss bars");
            context.getInput().setCursorPos(bossTab[0], bossTab[1]);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(3);
            dump(context, "screen-boss", 700, 520);
            set(context, b -> b.bossStyle = net.mavenmc.healthbar.bar.BossStyle.VANILLA);
            context.waitTicks(2);
            dump(context, "screen-boss-vanilla", 700, 520);
            double[] numbersAgain = button(context, "Damage numbers");
            context.getInput().setCursorPos(numbersAgain[0], numbersAgain[1]);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(3);
            boolean paused = context.computeOnClient(client -> client.isPaused());
            if (!paused) {
                throw new AssertionError("the health bar settings should pause the game");
            }
            double[] reset = button(context, "Reset");
            set(context, b -> {
                b.numberScale = 200;
                b.scale = 200;
            });
            context.getInput().setCursorPos(reset[0], reset[1]);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(3);
            HealthBarConfig afterReset = context.computeOnClient(client -> TrueHealthBarClient.config());
            if (afterReset.numberScale() != 100 || afterReset.numbersOthers() || afterReset.scale() != 200) {
                throw new AssertionError("Reset on the numbers tab should reset only the numbers, got " + afterReset);
            }
            context.runOnClient(client -> {
                var managed = TrueHealthBarClient.managedConfig();
                managed.save(HealthBarConfig.DEFAULTS);
            });
            context.runOnClient(client -> client.gui.screen().onClose());
            set(context, b -> b.barType = BarType.TYPE_1);
            benchmark(context, world);
            miniBoss(context, world);
            LOGGER.info("[client-gametest] True HealthBar: bar drawn for the crosshair target, damage number, 14 types, key H screen OK"
                    + " (bars while looking away without 'hurt': {})", hidden1 - hidden0);
        }
    }

    /** HB5: a hurt Ravager gets a mini-boss bar while the option is on, none while it is off. */
    private static void miniBoss(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("execute as @p at @s run summon minecraft:ravager ~ ~ ~8 {NoAI:1b,"
                + "PersistenceRequired:1b,Silent:1b,Tags:[\"mini\"]}");
        context.waitTicks(10);
        world.getServer().runCommand("damage @e[tag=mini,limit=1] 2");
        context.waitTicks(5);
        int off = context.computeOnClient(client -> net.mavenmc.healthbar.client.MiniBosses.count());
        set(context, b -> {
            b.miniBoss = true;
            b.bossHead = true;
            b.bossStyle = net.mavenmc.healthbar.bar.BossStyle.NETHERITE;
        });
        world.getServer().runCommand("damage @e[tag=mini,limit=1] 2");
        context.waitTicks(5);
        int on = context.computeOnClient(client -> net.mavenmc.healthbar.client.MiniBosses.count());
        dumpTop(context, "boss-mini", 420, 130);
        context.runOnClient(client -> TrueHealthBarClient.managedConfig().save(HealthBarConfig.DEFAULTS));
        world.getServer().runCommand("kill @e[tag=mini]");
        context.waitTicks(3);
        if (off != 0 || on != 1) {
            throw new AssertionError("mini-boss bars: expected 0 while off and 1 while on, got " + off + " / " + on);
        }
    }

    /**
     * HB4 benchmark (docs/benchmarks): time True HealthBar spends per frame – 24 zombies with bars always shown,
     * damage numbers from hits every second, a boss bar in an own frame with the boss head; then the default setup.
     */
    private static void benchmark(ClientGameTestContext context,
                                  TestSingleplayerContext world) {
        for (int x = -6; x <= 6; x += 4) {
            for (int z = 4; z <= 14; z += 2) {
                world.getServer().runCommand("execute as @p at @s run summon minecraft:zombie ~" + x + " ~ ~" + z
                        + " {NoAI:1b,PersistenceRequired:1b,Silent:1b,Tags:[\"bench\"]}");
            }
        }
        world.getServer().runCommand("execute as @p at @s run summon minecraft:zombie ~2 ~ ~3 {NoAI:1b,PersistenceRequired:1b,"
                + "Silent:1b,Tags:[\"bench\"],CustomName:\"Bench Boss\"}");
        world.getServer().runCommand("bossbar add true_healthbar:bench \"Bench Boss\"");
        world.getServer().runCommand("bossbar set true_healthbar:bench players @a");
        set(context, b -> {
            b.showAlways = true;
            b.numbersOthers = true;
            b.bossHead = true;
            b.bossStyle = net.mavenmc.healthbar.bar.BossStyle.ROYAL;
            b.healthText = net.mavenmc.healthbar.bar.HealthText.Mode.VALUE;
        });
        context.waitTicks(20);
        double all = measure(context, world, "24 bars always + numbers + boss bar with head");
        context.runOnClient(client -> TrueHealthBarClient.managedConfig().save(HealthBarConfig.DEFAULTS));
        world.getServer().runCommand("bossbar remove true_healthbar:bench");
        context.waitTicks(5);
        measure(context, world, "default setup (bar of the looked-at mob, own numbers)");
        world.getServer().runCommand("kill @e[tag=bench]");
        context.waitTicks(5);
        if (all > 2.0) {
            throw new AssertionError("True HealthBar takes too long per frame (guard 2 ms on shared CI): median " + all + " ms");
        }
    }

    private static double measure(ClientGameTestContext context,
                                  TestSingleplayerContext world,
                                  String setup) {
        context.runOnClient(client -> net.mavenmc.healthbar.client.FrameTimer.start(2000));
        for (int i = 0; i < 5; i++) {
            world.getServer().runCommand("damage @e[tag=bench,limit=4,sort=random] 1");
            context.waitTicks(20);
        }
        long[] nanos = context.computeOnClient(client -> net.mavenmc.healthbar.client.FrameTimer.stop());
        if (nanos.length < 20) {
            throw new AssertionError("too few frames recorded for the benchmark: " + nanos.length);
        }
        long[] sorted = nanos.clone();
        java.util.Arrays.sort(sorted);
        double median = sorted[sorted.length / 2] / 1_000_000.0;
        double p95 = sorted[(int) (sorted.length * 0.95)] / 1_000_000.0;
        LOGGER.info("[benchmark] True HealthBar per frame, {}: median {} ms, p95 {} ms ({} frames)", setup,
                String.format(java.util.Locale.ROOT, "%.3f", median), String.format(java.util.Locale.ROOT, "%.3f", p95),
                sorted.length);
        return median;
    }

    /** Window-pixel centre of the button with this text in the open screen. */
    private static double[] button(ClientGameTestContext context, String text) {
        double[] pos = context.computeOnClient(client -> {
            for (var child : client.gui.screen().children()) {
                if (child instanceof Button button && button.getMessage().getString().equals(text)) {
                    double scale = client.getWindow().getGuiScale();
                    return new double[]{(button.getX() + button.getWidth() / 2.0) * scale,
                            (button.getY() + button.getHeight() / 2.0) * scale};
                }
            }
            return null;
        });
        if (pos == null) {
            throw new AssertionError("no '" + text + "' button in the settings");
        }
        return pos;
    }

    private static void set(ClientGameTestContext context, Consumer<HealthBarConfig.Builder> change) {
        context.runOnClient(client -> {
            var managed = TrueHealthBarClient.managedConfig();
            managed.save(managed.get().with(change));
        });
    }

    private static void dumpTop(ClientGameTestContext context, String name, int cropWidth, int cropHeight) {
        dump(context, name, cropWidth, cropHeight, true);
    }

    private static void dump(ClientGameTestContext context, String name, int cropWidth, int cropHeight) {
        dump(context, name, cropWidth, cropHeight, false);
    }

    private static void dump(ClientGameTestContext context, String name, int cropWidth, int cropHeight, boolean top) {
        context.takeScreenshot("true_healthbar-" + name);
        try (Stream<Path> files = Files.list(FabricLoader.getInstance().getGameDir().resolve("screenshots"))) {
            Path file = files.filter(p -> p.getFileName().toString().contains(name))
                    .max(Comparator.comparingLong(p -> p.toFile().lastModified())).orElse(null);
            if (file == null) {
                LOGGER.warn("[shot] {} not found", name);
                return;
            }
            BufferedImage image = ImageIO.read(file.toFile());
            int w = Math.min(image.getWidth(), cropWidth);
            int h = Math.min(image.getHeight(), cropHeight);
            int y = top ? 0 : name.startsWith("screen") ? (image.getHeight() - h) / 2 : Math.max(0, image.getHeight() / 2 - h * 2 / 3);
            BufferedImage crop = image.getSubimage((image.getWidth() - w) / 2, y, w, h);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(crop, "png", out);
            String data = Base64.getEncoder().encodeToString(out.toByteArray());
            int parts = (data.length() + 3999) / 4000;
            for (int i = 0; i < parts; i++) {
                LOGGER.info("[shot {} {}/{}] {}", name, i + 1, parts, data.substring(i * 4000, Math.min(data.length(), (i + 1) * 4000)));
            }
        } catch (Exception e) {
            LOGGER.warn("[shot] {} failed: {}", name, e.toString());
        }
    }
}
