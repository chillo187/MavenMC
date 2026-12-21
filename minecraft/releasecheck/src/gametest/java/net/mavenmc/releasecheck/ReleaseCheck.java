package net.mavenmc.releasecheck;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Starts the finished jars like a player would: title screen, mods screen, a world, every view, the character close to
 * the camera. Knows the mods only from the outside (ids, keys, vanilla state), because they are not on the compile path.
 */
public final class ReleaseCheck implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("release-check");

    @Override
    public void runTest(ClientGameTestContext context) {
        FabricLoader loader = FabricLoader.getInstance();
        if (loader.isDevelopmentEnvironment()) {
            throw new AssertionError("the release check must run outside the development environment");
        }
        String mods = loader.getAllMods().stream().map(mod -> mod.getMetadata())
                .filter(mod -> mod.getId().startsWith("true_") || mod.getId().equals("sodium") || mod.getId().equals("iris")
                        || mod.getId().equals("modmenu"))
                .map(mod -> mod.getId() + " " + mod.getVersion().getFriendlyString()).sorted().collect(Collectors.joining(", "));
        LOGGER.info("[release-check] loaded: {}", mods);
        context.waitForScreen(TitleScreen.class);
        shot(context, "title");
        if (loader.isModLoaded("true_modmenu")) {
            modMenuApi(context, loader);
            context.clickScreenButton("true_modmenu.button.mods");
            context.waitTicks(10);
            shot(context, "mods");
            context.runOnClient(client -> client.gui.setScreen(new TitleScreen()));
            context.waitForScreen(TitleScreen.class);
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("item replace entity @p armor.chest with minecraft:diamond_chestplate");
            world.getServer().runCommand("item replace entity @p weapon.mainhand with minecraft:iron_sword");
            world.getServer().runCommand("execute as @p at @s run tp @s ~ ~ ~ 0 0");
            context.waitTicks(40);
            shot(context, "first-person");
            if (loader.isModLoaded("true_modmenu")) {
                context.runOnClient(client -> client.gui.setScreen(new PauseScreen(true)));
                context.waitForScreen(PauseScreen.class);
                check(context.computeOnClient(client -> hasModsButton(client.gui.screen())), "the pause menu has no True ModMenu button");
                check(context.computeOnClient(client -> modMenuWidgets(client.gui.screen())).isEmpty(), "Mod Menu's button is in the pause menu");
                shot(context, "pause");
                context.runOnClient(client -> client.gui.setScreen(null));
                context.waitTicks(5);
            }
            if (loader.isModLoaded("true_perspective")) {
                views(context, world);
            }
            if (loader.isModLoaded("true_combat")) {
                combat(context, world, loader);
            }
        }
        LOGGER.info("[release-check] OK: {}", mods);
    }

    /**
     * True ModMenu bundles the Mod Menu API (true_modmenuapi) for when Mod Menu is missing; next to Mod Menu the bundled copy
     * must be left out, Mod Menu's buttons must be gone and True ModMenu's must be there (ADR-0020).
     */
    private static void modMenuApi(ClientGameTestContext context, FabricLoader loader) {
        boolean modMenu = loader.isModLoaded("modmenu");
        boolean bundled = loader.isModLoaded("true_modmenuapi");
        check(bundled != modMenu, modMenu ? "the bundled Mod Menu API must step back for Mod Menu" : "the bundled Mod Menu API is not loaded");
        check(context.computeOnClient(client -> hasModsButton(client.gui.screen())), "the title screen has no True ModMenu button");
        List<String> foreign = context.computeOnClient(client -> modMenuWidgets(client.gui.screen()));
        check(foreign.isEmpty(), "Mod Menu's buttons are on the title screen: " + foreign);
        LOGGER.info("[release-check] Mod Menu API: {}", modMenu ? "Mod Menu's own (bundled copy left out)" : "bundled copy");
    }

    private static boolean hasModsButton(Screen screen) {
        return Screens.getWidgets(screen).stream().anyMatch(w -> w.getMessage().getContents() instanceof TranslatableContents t
                && "true_modmenu.button.mods".equals(t.getKey()));
    }

    private static List<String> modMenuWidgets(Screen screen) {
        return Screens.getWidgets(screen).stream().map(w -> w.getClass().getName()).filter(n -> n.startsWith("com.terraformersmc.")).toList();
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void views(ClientGameTestContext context, TestSingleplayerContext world) {
        CameraType[] expected = {CameraType.THIRD_PERSON_BACK, CameraType.THIRD_PERSON_FRONT, CameraType.THIRD_PERSON_BACK,
                CameraType.THIRD_PERSON_BACK};
        String[] names = {"third-person", "front", "free", "shoulder"};
        for (int i = 0; i < names.length; i++) {
            context.getInput().pressKey(options -> options.keyTogglePerspective);
            context.waitTicks(15);
            CameraType type = context.computeOnClient(client -> client.options.getCameraType());
            if (type != expected[i]) {
                throw new AssertionError("view " + names[i] + " should use " + expected[i] + ", is " + type);
            }
            shot(context, names[i]);
        }
        // A wall behind the player brings the camera close: the character becomes semi-transparent.
        world.getServer().runCommand("execute as @p at @s run fill ~-3 ~ ~-2 ~3 ~3 ~-2 minecraft:stone");
        context.waitTicks(30);
        shot(context, "fading");
        context.getInput().pressKey(options -> options.keyTogglePerspective);
        context.waitTicks(5);
        CameraType type = context.computeOnClient(client -> client.options.getCameraType());
        if (type != CameraType.FIRST_PERSON) {
            throw new AssertionError("the fifth press should lead back to first person, is " + type);
        }
    }

    /**
     * True Combat from the outside: the bundled animation library is there, a real attack click hits a husk in front
     * (server-checked combo), and the stance is shown in third person.
     */
    private static void combat(ClientGameTestContext context, TestSingleplayerContext world, FabricLoader loader) {
        check(loader.isModLoaded("player_animation_library"), "the bundled Player Animation Library is not loaded");
        LOGGER.info("[release-check] True Combat: Bendable Cuboids {}", loader.isModLoaded("bendable_cuboids") ? "loaded" : "not installed");
        world.getServer().runCommand("item replace entity @a weapon.mainhand with minecraft:iron_sword");
        world.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ 0 0");
        world.getServer().runCommand("execute at @a run summon minecraft:husk ~ ~ ~2.5 {NoAI:1b,PersistenceRequired:1b,Tags:[\"rc_target\"]}");
        context.waitTicks(20);
        context.getInput().pressKey(options -> options.keyAttack);
        context.waitTicks(6);
        shot(context, "combat-attack");
        context.waitTicks(20);
        float health = world.getServer().computeOnServer(server -> {
            for (var level : server.getAllLevels()) {
                for (var entity : level.getAllEntities()) {
                    if (entity.entityTags().contains("rc_target") && entity instanceof net.minecraft.world.entity.LivingEntity living) {
                        return living.getHealth();
                    }
                }
            }
            return -1.0F;
        });
        LOGGER.info("[release-check] True Combat: husk health after one sword attack {}", health);
        check(health >= 0 && health < 20, "the sword attack did not hit the husk (health " + health + ")");
        world.getServer().runCommand("kill @e[tag=rc_target]");
        context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        context.waitTicks(20);
        shot(context, "combat-stance");
        context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
        context.waitTicks(5);
    }

    /** Screenshot, also written to the log in small pieces so that it can be read from there. */
    private static void shot(ClientGameTestContext context, String name) {
        context.takeScreenshot("release-check-" + name);
        try (Stream<Path> files = Files.list(FabricLoader.getInstance().getGameDir().resolve("screenshots"))) {
            Path file = files.filter(p -> p.getFileName().toString().contains("release-check-" + name))
                    .max(Comparator.comparingLong(p -> p.toFile().lastModified())).orElseThrow();
            BufferedImage image = ImageIO.read(file.toFile());
            BufferedImage rgb = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
            rgb.getGraphics().drawImage(image, 0, 0, null);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(rgb, "jpg", out);
            String data = Base64.getEncoder().encodeToString(out.toByteArray());
            String prefix = FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize().getFileName() + "-" + name;
            int parts = (data.length() + 3999) / 4000;
            for (int i = 0; i < parts; i++) {
                LOGGER.info("[shot {} {}/{}] {}", prefix, i + 1, parts, data.substring(i * 4000, Math.min(data.length(), (i + 1) * 4000)));
            }
        } catch (Exception e) {
            LOGGER.warn("[shot] {} failed: {}", name, e.toString());
        }
    }
}
