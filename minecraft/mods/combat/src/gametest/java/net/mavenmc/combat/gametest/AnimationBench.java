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
 * {@code ./gradlew :mods:combat:runClientGameTest -Pbench=true_combat:classic_greatsword_auto1}): plays each animation on
 * the own player, takes screenshots from several angles at fixed ticks and prints one contact sheet per animation
 * as Base64 PNG into the log (lines starting with {@code BENCH}), so it can be checked without a screen.
 */
public final class AnimationBench implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("true_combat/bench");
    private static final int SAMPLES = 9;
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
                if (entry.trim().startsWith("cmd:")) {
                    // A server command before the next entry (e.g. put a bow into a hotbar slot).
                    world.getServer().runCommand("execute as @a run " + entry.trim().substring(4));
                    context.waitTicks(2);
                    continue;
                }
                if (entry.trim().startsWith("one:")) {
                    // n clicks (one per attack, as soon as allowed), then every tick until the pose is back:
                    // transitions and the fade at the end. one:slot@clicks@yaw
                    String[] one = entry.trim().substring(4).split("@");
                    single(context, Integer.parseInt(one[0]), one.length > 1 ? Integer.parseInt(one[1]) : 1,
                            one.length > 2 ? Float.parseFloat(one[2]) : 30.0F);
                    continue;
                }
                if (entry.trim().startsWith("spam:")) {
                    spam(context, Integer.parseInt(entry.trim().substring(5)));
                    continue;
                }
                if (entry.trim().startsWith("close:")) {
                    // Close-up of the first frame from four sides (narrow field of view): held items in detail.
                    String[] close = entry.trim().substring(6).split("@");
                    world.getServer().runCommand(close.length > 2
                            ? "execute as @a run item replace entity @s weapon.offhand from entity @s " + close[2]
                            : "execute as @a run item replace entity @s weapon.offhand with air");
                    context.waitTicks(2);
                    closeUp(context, Identifier.parse(close[0]), Integer.parseInt(close[1]));
                    continue;
                }
                if (entry.trim().startsWith("sheath:")) {
                    // Travel mode: the weapon in the slot (and an optional off-hand item) shown sheathed.
                    String[] sheath = entry.trim().substring(7).split("@");
                    world.getServer().runCommand(sheath.length > 1
                            ? "execute as @a run item replace entity @s weapon.offhand from entity @s " + sheath[1]
                            : "execute as @a run item replace entity @s weapon.offhand with air");
                    context.runOnClient(client -> client.player.getInventory().setSelectedSlot(Integer.parseInt(sheath[0])));
                    context.waitTicks(2);
                    world.getServer().runCommand("execute as @a run truecombat sheathe");
                    context.waitTicks(2);
                    bench(context, Identifier.fromNamespaceAndPath("true_combat", "classic_idle"), Integer.parseInt(sheath[0]));
                    world.getServer().runCommand("execute as @a run truecombat sheathe"); // draw again
                    continue;
                }
                if (entry.trim().startsWith("ranged:")) {
                    String[] ranged = entry.trim().substring(7).split("@");
                    ranged(context, Integer.parseInt(ranged[0]), ranged.length > 1 ? Float.parseFloat(ranged[1]) : -10.0F,
                            ranged.length > 2 ? Float.parseFloat(ranged[2]) : 30.0F);
                    continue;
                }
                if (entry.trim().equals("hud")) {
                    hud(context);
                    continue;
                }
                if (entry.trim().startsWith("seq:")) {
                    sequence(context, Integer.parseInt(entry.trim().substring(4)));
                    continue;
                }
                String[] parts = entry.trim().split("@");
                Identifier animation = Identifier.parse(parts[0]);
                int slot = parts.length > 1 ? Integer.parseInt(parts[1]) : 5; // 5 = test greatsword
                // Optional third part: inventory slot whose item goes into the off hand (dual wielding, e.g. hotbar.8).
                world.getServer().runCommand(parts.length > 2
                        ? "execute as @a run item replace entity @s weapon.offhand from entity @s " + parts[2]
                        : "execute as @a run item replace entity @s weapon.offhand with air");
                context.waitTicks(2);
                bench(context, animation, slot);
            }
        }
    }

    private static void bench(ClientGameTestContext context, Identifier animation, int slot) {
        context.runOnClient(client -> client.player.getInventory().setSelectedSlot(slot));
        List<List<BufferedImage>> rows = new ArrayList<>();
        LABELS.clear();
        float length = context.computeOnClient(client ->
                com.zigythebird.playeranim.animation.PlayerAnimResources.getAnimation(animation).length());
        int[] ticks = new int[SAMPLES];
        for (int i = 0; i < SAMPLES; i++) {
            ticks[i] = Math.round(length * i / (SAMPLES - 1));
        }
        LOGGER.info("BENCH-TICKS {} {}", animation, java.util.Arrays.toString(ticks));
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
            for (int tick : ticks) {
                // Exact frame: the animation is held at this tick, so the picture matches the reference.
                context.runOnClient(client -> CombatAnimations.showFrame(client.player, animation, tick));
                context.waitTicks(2);
                if (rows.isEmpty()) {
                    LABELS.add(tick + " ticks");
                }
                Path shot = context.takeScreenshot("bench-" + animation.getPath() + "-" + (int) view + "-" + tick);
                row.add(crop(shot));
            }
            rows.add(row);
            context.waitTicks(30);
        }
        print(animation, rows);
    }

    /**
     * Real play with the test weapon in {@code slot}: stand, walk (W), stop, a full combo and the way back into the
     * stance, a picture every 2 ticks – shows transitions (stance changes, combo links, end of the combo).
     */
    private static void sequence(ClientGameTestContext context, int slot) {
        context.runOnClient(client -> {
            client.player.getInventory().setSelectedSlot(slot);
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            client.player.setYRot(30.0F);
            client.player.setYHeadRot(30.0F);
            client.player.setXRot(-10.0F);
        });
        context.waitTicks(20);
        List<BufferedImage> shots = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int[] step = {0};
        Runnable shoot = () -> {
            String state = context.computeOnClient(client -> "pos=" + client.player.position() + " screen=" + client.gui.screen()
                    + " attacks=" + net.mavenmc.combat.client.AttackClient.attacksStarted() + " layer="
                    + CombatAnimations.debugState(client.player) + " stance="
                    + net.mavenmc.combat.client.StanceAnimations.current(client.player));
            LOGGER.info("bench seq {} {}", step[0], state);
            Path shot = context.takeScreenshot("bench-seq-" + slot + "-" + step[0]);
            shots.add(crop(shot));
            labels.add(String.valueOf(step[0]));
            step[0] += 2;
        };
        for (int i = 0; i < 3; i++) {
            shoot.run();
            context.waitTicks(2);
        }
        context.getInput().holdKey(options -> options.keyUp);
        for (int i = 0; i < 6; i++) {
            shoot.run();
            context.waitTicks(2);
        }
        context.getInput().releaseKey(options -> options.keyUp);
        for (int i = 0; i < 3; i++) {
            shoot.run();
            context.waitTicks(2);
        }
        for (int attack = 0; attack < 4; attack++) {
            context.getInput().pressKey(options -> options.keyAttack);
            for (int i = 0; i < 5; i++) {
                shoot.run();
                context.waitTicks(2);
            }
        }
        for (int i = 0; i < 10; i++) {
            shoot.run();
            context.waitTicks(2);
        }
        int columns = 12;
        int rowsCount = (shots.size() + columns - 1) / columns;
        BufferedImage sheet = new BufferedImage(CELL * columns, CELL * rowsCount, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        for (int i = 0; i < shots.size(); i++) {
            g.drawImage(shots.get(i), (i % columns) * CELL, (i / columns) * CELL, null);
            g.setColor(Color.YELLOW);
            g.drawString(labels.get(i), (i % columns) * CELL + 4, (i / columns) * CELL + 14);
        }
        g.dispose();
        printSheet("sequence_slot" + slot, sheet);
    }

    /**
     * Real bow/crossbow use with the item in {@code slot}, looking {@code pitch} degrees: holds use for 30 ticks
     * (draw / load) facing {@code yaw} degrees from the front camera, lets go, then clicks use once (fires a loaded crossbow) – a picture every 2 ticks with the state.
     */
    private static void ranged(ClientGameTestContext context, int slot, float pitch, float yaw) {
        context.runOnClient(client -> {
            client.player.getInventory().setSelectedSlot(slot);
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            client.player.setYRot(yaw);
            client.player.setYHeadRot(yaw);
            client.player.setYBodyRot(yaw);
            client.player.setXRot(pitch);
        });
        context.waitTicks(20);
        List<BufferedImage> shots = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int[] step = {0};
        Runnable shoot = () -> {
            String state = context.computeOnClient(client -> net.mavenmc.combat.client.RangedAnimations.current(client.player)
                    + " using=" + client.player.isUsingItem());
            LOGGER.info("bench ranged {} {}", step[0], state);
            shots.add(crop(context.takeScreenshot("bench-ranged-" + slot + "-" + step[0])));
            labels.add(step[0] + " " + state.charAt(0) + state.substring(1, Math.min(state.length(), 12)).toLowerCase(java.util.Locale.ROOT));
            step[0] += 2;
        };
        context.getInput().holdKey(options -> options.keyUse);
        for (int i = 0; i < 15; i++) {
            shoot.run();
            context.waitTicks(2);
        }
        context.getInput().releaseKey(options -> options.keyUse);
        for (int i = 0; i < 6; i++) {
            shoot.run();
            context.waitTicks(2);
        }
        context.getInput().pressKey(options -> options.keyUse);
        for (int i = 0; i < 9; i++) {
            shoot.run();
            context.waitTicks(2);
        }
        int columns = 10;
        BufferedImage sheet = new BufferedImage(CELL * columns, CELL * ((shots.size() + columns - 1) / columns), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        for (int i = 0; i < shots.size(); i++) {
            g.drawImage(shots.get(i), (i % columns) * CELL, (i / columns) * CELL, null);
            g.setColor(Color.YELLOW);
            g.drawString(labels.get(i), (i % columns) * CELL + 4, (i / columns) * CELL + 14);
        }
        g.dispose();
        printSheet("ranged_slot" + slot + "_pitch" + (int) pitch + "_yaw" + (int) yaw, sheet);
    }

    /** Clicks attack every tick for 3 seconds (spamming), then waits; a picture and the layer state every tick. */
    private static void single(ClientGameTestContext context, int slot, int clicks, float yaw) {
        context.runOnClient(client -> {
            client.player.getInventory().setSelectedSlot(slot);
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            client.player.setYRot(yaw);
            client.player.setYHeadRot(yaw);
            client.player.setYBodyRot(yaw);
            client.player.setXRot(-10.0F);
        });
        context.waitTicks(20);
        List<BufferedImage> shots = new ArrayList<>();
        int started = context.computeOnClient(client -> net.mavenmc.combat.client.AttackClient.attacksStarted());
        int total = 28 + 22 * clicks;
        for (int tick = 0; tick < total; tick++) {
            int done = context.computeOnClient(client -> net.mavenmc.combat.client.AttackClient.attacksStarted()) - started;
            if (done < clicks) {
                context.getInput().pressKey(options -> options.keyAttack);
            }
            shots.add(crop(context.takeScreenshot("bench-one-" + slot + "-" + tick)));
        }
        int columns = 14;
        BufferedImage sheet = new BufferedImage(CELL * columns, CELL * ((shots.size() + columns - 1) / columns), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        for (int i = 0; i < shots.size(); i++) {
            g.drawImage(shots.get(i), (i % columns) * CELL, (i / columns) * CELL, null);
            g.setColor(Color.YELLOW);
            g.drawString(String.valueOf(i), (i % columns) * CELL + 4, (i / columns) * CELL + 14);
        }
        g.dispose();
        printSheet("one_slot" + slot + "_x" + clicks, sheet);
    }

    private static void spam(ClientGameTestContext context, int slot) {
        context.runOnClient(client -> {
            client.player.getInventory().setSelectedSlot(slot);
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            client.player.setYRot(30.0F);
            client.player.setYHeadRot(30.0F);
            client.player.setXRot(-10.0F);
        });
        context.waitTicks(20);
        List<BufferedImage> shots = new ArrayList<>();
        for (int tick = 0; tick < 84; tick++) {
            if (tick < 60) {
                context.getInput().pressKey(options -> options.keyAttack);
            }
            String state = context.computeOnClient(client -> "combo=" + net.mavenmc.combat.client.AttackClient.comboIndex()
                    + " attacks=" + net.mavenmc.combat.client.AttackClient.attacksStarted() + " gameTime="
                    + client.level.getGameTime() + " layer=" + CombatAnimations.debugState(client.player));
            LOGGER.info("bench spam {} {} {}", slot, tick, state);
            if (tick % 2 == 0) {
                shots.add(crop(context.takeScreenshot("bench-spam-" + slot + "-" + tick)));
            } else {
                context.waitTicks(1);
            }
        }
        int columns = 14;
        BufferedImage sheet = new BufferedImage(CELL * columns, CELL * ((shots.size() + columns - 1) / columns), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        for (int i = 0; i < shots.size(); i++) {
            g.drawImage(shots.get(i), (i % columns) * CELL, (i / columns) * CELL, null);
            g.setColor(Color.YELLOW);
            g.drawString(String.valueOf(i * 2), (i % columns) * CELL + 4, (i / columns) * CELL + 14);
        }
        g.dispose();
        printSheet("spam_slot" + slot, sheet);
    }

    /** One frame from four sides with a narrow field of view and no HUD, so the hands fill the picture. */
    private static void closeUp(ClientGameTestContext context, Identifier animation, int slot) {
        context.runOnClient(client -> {
            client.player.getInventory().setSelectedSlot(slot);
            client.options.fov().set(50);
        });
        // F1 (GLFW key 290) hides the HUD (hotbar and chat would cover the hands).
        context.getInput().pressKey(290);
        List<List<BufferedImage>> rows = new ArrayList<>();
        List<BufferedImage> row = new ArrayList<>();
        LABELS.clear();
        for (float view : VIEWS) {
            context.runOnClient(client -> {
                client.options.setCameraType(view == 180.0F ? CameraType.THIRD_PERSON_BACK : CameraType.THIRD_PERSON_FRONT);
                client.player.setXRot(view == 180.0F ? 10.0F : -10.0F);
                client.player.yBodyRot = 0.0F;
                client.player.yBodyRotO = 0.0F;
                client.player.setYHeadRot(view == 180.0F ? 0.0F : view);
                client.player.setYRot(view == 180.0F ? 0.0F : view);
            });
            context.waitTicks(10);
            context.runOnClient(client -> CombatAnimations.showFrame(client.player, animation, 0));
            context.waitTicks(3);
            LABELS.add((int) view + " deg");
            row.add(cropLower(context.takeScreenshot("bench-close-" + animation.getPath() + "-" + (int) view)));
        }
        rows.add(row);
        context.runOnClient(client -> {
            client.options.fov().set(70);
        });
        context.getInput().pressKey(290);
        print(Identifier.fromNamespaceAndPath(animation.getNamespace(), animation.getPath() + "_close"), rows);
    }

    /** The lower middle of the picture: with a narrow field of view the hands sit below the centre (the eyes). */
    /** The status bars at the bottom of the screen, 3x enlarged (stamina arrows, roll key). */
    private static void hud(ClientGameTestContext context) {
        context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
        context.waitTicks(10);
        Path shot = context.takeScreenshot("bench-hud");
        try {
            BufferedImage full = ImageIO.read(shot.toFile());
            int width = full.getWidth() / 2;
            int height = full.getHeight() / 4;
            BufferedImage part = full.getSubimage((full.getWidth() - width) / 2, full.getHeight() - height, width, height);
            printSheet("hud", part);
        } catch (Exception e) {
            throw new AssertionError("cannot read screenshot " + shot, e);
        }
    }

    private static BufferedImage cropLower(Path shot) {
        try {
            BufferedImage full = ImageIO.read(shot.toFile());
            int size = full.getHeight() * 11 / 20;
            int bottom = full.getHeight();
            BufferedImage part = full.getSubimage((full.getWidth() - size) / 2, bottom - size, size, size);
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
        BufferedImage sheet = new BufferedImage(CELL * rows.get(0).size(), CELL * rows.size(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        for (int r = 0; r < rows.size(); r++) {
            for (int c = 0; c < rows.get(r).size(); c++) {
                g.drawImage(rows.get(r).get(c), c * CELL, r * CELL, null);
                g.setColor(Color.YELLOW);
                g.drawString(LABELS.get(c), c * CELL + 4, r * CELL + 14);
            }
        }
        g.dispose();
        printSheet(animation.toString(), sheet);
    }

    private static void printSheet(String animation, BufferedImage sheet) {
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
