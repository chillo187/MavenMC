package net.mavenmc.releasecheck;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Comparator;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.TitleScreen;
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
                .filter(mod -> mod.getId().startsWith("true_") || mod.getId().equals("sodium") || mod.getId().equals("iris"))
                .map(mod -> mod.getId() + " " + mod.getVersion().getFriendlyString()).sorted().collect(Collectors.joining(", "));
        LOGGER.info("[release-check] loaded: {}", mods);
        context.waitForScreen(TitleScreen.class);
        shot(context, "title");
        if (loader.isModLoaded("true_modmenu")) {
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
            if (loader.isModLoaded("true_perspective")) {
                views(context, world);
            }
        }
        LOGGER.info("[release-check] OK: {}", mods);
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
