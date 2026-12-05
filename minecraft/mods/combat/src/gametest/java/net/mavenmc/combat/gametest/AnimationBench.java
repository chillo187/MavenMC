package net.mavenmc.combat.gametest;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.mavenmc.combat.client.CombatAnimations;
import net.minecraft.client.CameraType;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Animation test bench (development tool, runs only with {@code -Dtruecombat.bench=<animation ids>}, e.g. via
 * {@code ./gradlew :mods:combat:runClientGameTest -Pbench=true_combat:ef_greatsword_auto1}): plays each animation on
 * the own player, takes screenshots from several angles at fixed ticks and prints one contact sheet per animation
 * as Base64 PNG into the log (lines starting with {@code BENCH}), so it can be checked without a screen.
 */
public final class AnimationBench implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("true_combat/bench");
    private static final int[] TICKS = {0, 2, 4, 6, 8, 11, 14, 18, 24};
    /** Camera angles relative to the player's body: front, front-left, front-right (degrees), back. */
    private static final float[] VIEWS = {0.0F, 45.0F, -45.0F, 180.0F};
    private static final int CELL = 180;
    private static final List<String> LABELS = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        String list = System.getProperty("truecombat.bench", "");
        if (list.isBlank()) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("gamemode creative @a");
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("gamerule doDaylightCycle false");
            world.getServer().runCommand("execute as @a run truecombat testkit");
            context.waitTicks(20);
            for (String entry : list.split(",")) {
                String[] parts = entry.trim().split("@");
                Identifier animation = Identifier.parse(parts[0]);
                int slot = parts.length > 1 ? Integer.parseInt(parts[1]) : 6; // 6 = test greatsword
                bench(context, animation, slot);
            }
        }
    }

    private static void bench(ClientGameTestContext context, Identifier animation, int slot) {
        context.runOnClient(client -> client.player.getInventory().setSelectedSlot(slot));
        List<List<BufferedImage>> rows = new ArrayList<>();
        LABELS.clear();
        for (float view : VIEWS) {
            List<BufferedImage> row = new ArrayList<>();
            context.runOnClient(client -> {
                client.options.setCameraType(view == 180.0F ? CameraType.THIRD_PERSON_BACK : CameraType.THIRD_PERSON_FRONT);
                // The body keeps its direction while the head (and the camera) turns less than 50 degrees.
                client.player.setYRot(0.0F);
                client.player.setXRot(view == 180.0F ? 10.0F : -10.0F);
                client.player.yBodyRot = 0.0F;
                client.player.yBodyRotO = 0.0F;
                client.player.setYHeadRot(view == 180.0F ? 0.0F : view);
                client.player.setYRot(view == 180.0F ? 0.0F : view);
            });
            context.waitTicks(10);
            String holding = context.computeOnClient(client -> client.player.getMainHandItem().toString());
            LOGGER.info("bench holding {}", holding);
            context.runOnClient(client -> CombatAnimations.play(client.player, animation, 0));
            int done = 0;
            int start = context.computeOnClient(client -> client.player.tickCount);
            for (int tick : TICKS) {
                context.waitTicks(tick - done);
                done = tick;
                // Screenshots take game ticks themselves: label each picture with the real time since the start.
                int elapsed = context.computeOnClient(client -> client.player.tickCount) - start;
                if (rows.isEmpty()) {
                    LABELS.add(elapsed + " ticks");
                }
                String state = context.computeOnClient(client -> CombatAnimations.debugState(client.player)
                        + " playerTick=" + client.player.tickCount + " gameTime=" + client.level.getGameTime());
                LOGGER.info("bench {} view {} tick {}: {}", animation, view, tick, state);
                Path shot = context.takeScreenshot("bench-" + animation.getPath() + "-" + (int) view + "-" + tick);
                row.add(crop(shot));
            }
            rows.add(row);
            context.waitTicks(30);
        }
        print(animation, rows);
    }

    private static BufferedImage crop(Path shot) {
        try {
            BufferedImage full = ImageIO.read(shot.toFile());
            int size = Math.min(full.getWidth(), full.getHeight()) * 3 / 5;
            int top = Math.max(0, full.getHeight() / 2 - size * 9 / 20);
            BufferedImage part = full.getSubimage((full.getWidth() - size) / 2, top, size, Math.min(size, full.getHeight() - top));
            BufferedImage cell = new BufferedImage(CELL, CELL, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = cell.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(part, 0, 0, CELL, CELL, null);
            g.dispose();
            return cell;
        } catch (Exception e) {
            throw new AssertionError("cannot read screenshot " + shot, e);
        }
    }

    private static void print(Identifier animation, List<List<BufferedImage>> rows) {
        BufferedImage sheet = new BufferedImage(CELL * TICKS.length, CELL * rows.size(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        for (int r = 0; r < rows.size(); r++) {
            for (int c = 0; c < rows.get(r).size(); c++) {
                g.drawImage(rows.get(r).get(c), c * CELL, r * CELL, null);
                g.setColor(Color.YELLOW);
                g.drawString(LABELS.get(c), c * CELL + 4, r * CELL + 14);
            }
        }
        g.dispose();
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(sheet, "png", out);
            String data = Base64.getEncoder().encodeToString(out.toByteArray());
            LOGGER.info("BENCH-BEGIN {}", animation);
            for (int i = 0; i < data.length(); i += 4000) {
                LOGGER.info("BENCH {}", data.substring(i, Math.min(data.length(), i + 4000)));
            }
            LOGGER.info("BENCH-END {}", animation);
        } catch (Exception e) {
            throw new AssertionError("cannot write the contact sheet", e);
        }
    }
}
