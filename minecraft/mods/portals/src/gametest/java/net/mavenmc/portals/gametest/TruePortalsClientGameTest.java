package net.mavenmc.portals.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.client.FramePickerScreen;
import net.mavenmc.portals.client.LabelSettingsScreen;
import net.mavenmc.portals.client.NewPortalScreen;
import net.mavenmc.portals.client.PortalEditorScreen;
import net.mavenmc.portals.client.TruePortalsClient;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.color.PortalColors;
import net.mavenmc.portals.design.OpenDesignerPayload;
import net.mavenmc.portals.editor.PortalEditor;
import net.mavenmc.portals.editor.PortalInfoPayload;
import net.mavenmc.portals.lying.LyingPortals;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client game test: a real player travels through real nether portals in a singleplayer world.
 *
 * <ol>
 *   <li>Setup: portal A next to the spawn, a prepared nether portal N (12 blocks off A's nether position, so vanilla
 *       links A to N) and a decoy portal B in the overworld exactly where N leads back to (about 96 blocks from A).</li>
 *   <li>Smart Return off: A → N → back = B (proves vanilla really prefers the decoy).</li>
 *   <li>Smart Return on: A → N → back = A.</li>
 *   <li>Fixed links on (Smart Return off): A → N → back = A.</li>
 *   <li>Passengers: a boat with a pig travels together.</li>
 *   <li>Riding: a player on a horse goes through a portal and still rides it in the nether.</li>
 *   <li>Free shapes: an arch-shaped frame lights, survives a frame block swap, carries the player, closes when broken.</li>
 *   <li>Lying portal: fire in an obsidian ring on the ground opens it, stepping in leads to the nether.</li>
 * </ol>
 */
public final class TruePortalsClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("true_portals/client_gametest");
    private static final String NETHER = "minecraft:the_nether";
    private static final String OVERWORLD = "minecraft:overworld";

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("gamemode creative @a");
            world.getServer().runCommand("difficulty peaceful");

            BlockPos spawn = world.getServer().computeOnServer(server -> player(server.getPlayerList().getPlayers()).blockPosition());
            int y = spawn.getY();
            portalView(context, world, spawn);
            // Portal A: frame x+4..x+7, z+4; inner blocks x+5..x+6, y+1..y+3.
            int ax = spawn.getX() + 4;
            int az = spawn.getZ() + 4;
            // Nether portal N: 12 blocks east of A's nether position, inside an obsidian box against lava and rock.
            int nx = Math.floorDiv(ax, 8) + 12;
            int nz = Math.floorDiv(az, 8);
            // The nether has no blocks below y 0 (the test world is superflat at y -60), so N sits at a fixed height.
            int ny = 70;
            // Decoy B: where vanilla looks when walking back through N.
            int bx = (nx + 1) * 8;
            int bz = nz * 8;

            world.getServer().runCommand("execute in " + NETHER + " run forceload add " + nx + " " + nz);
            world.getServer().runCommand("forceload add " + bx + " " + bz);
            context.waitTicks(40);
            world.getServer().runCommand("execute in " + NETHER + " run fill " + (nx - 3) + " " + (ny - 1) + " " + (nz - 3) + " "
                    + (nx + 6) + " " + (ny + 5) + " " + (nz + 3) + " minecraft:obsidian hollow");
            world.getServer().runCommand("execute in " + NETHER + " run " + frame(nx, ny, nz));
            world.getServer().runCommand("execute in " + NETHER + " run " + light(nx, ny, nz));
            world.getServer().runCommand(frame(ax, y, az));
            world.getServer().runCommand(light(ax, y, az));
            world.getServer().runCommand(frame(bx, y, bz));
            world.getServer().runCommand(light(bx, y, bz));
            context.waitTicks(10);
            assertPortal(world, NETHER, nx, ny, nz, "nether portal N");
            assertPortal(world, OVERWORLD, ax, y, az, "portal A");
            assertPortal(world, OVERWORLD, bx, y, bz, "decoy portal B");
            context.takeScreenshot("true_portals-portals-built");

            // Portal colours: A red, B light blue (the colour is part of the block state, so the client shows it as well).
            world.getServer().runOnServer(server -> {
                PortalColors.recolor(server.overworld(), new BlockPos(ax + 1, y + 1, az), PortalColor.RED);
                PortalColors.recolor(server.overworld(), new BlockPos(bx + 1, y + 1, bz), PortalColor.LIGHT_BLUE);
            });
            context.waitTicks(5);
            boolean colored = world.getServer().computeOnServer(server ->
                    PortalColors.colorOf(server.overworld().getBlockState(new BlockPos(ax + 2, y + 3, az))) == PortalColor.RED);
            if (!colored) {
                throw new AssertionError("Portal A was not coloured red");
            }

            // Portal editor (TP8a): the editor for portal A, as the Portal Stick opens it.
            PortalInfoPayload editorInfo = world.getServer().computeOnServer(server ->
                    PortalEditor.info(server.overworld(), new BlockPos(ax + 1, y + 1, az)).orElseThrow());
            context.runOnClient(client -> TruePortalsClient.show(client, editorInfo));
            context.waitTicks(5);
            boolean editorOpen = context.computeOnClient(client -> client.gui.screen() instanceof PortalEditorScreen);
            if (!editorOpen) {
                throw new AssertionError("The portal editor did not open");
            }
            context.takeScreenshot("true_portals-editor");
            context.runOnClient(client -> client.gui.setScreen(new FramePickerScreen((PortalEditorScreen) client.gui.screen())));
            context.waitTicks(2);
            context.takeScreenshot("true_portals-editor-frames");
            int categories = context.computeOnClient(client -> ((FramePickerScreen) client.gui.screen()).categoryCount());
            if (categories < 2) {
                throw new AssertionError("The frame block list shows " + categories + " creative categories, expected several");
            }
            context.runOnClient(client -> ((FramePickerScreen) client.gui.screen()).selectCategory(0));
            context.waitTicks(2);
            context.takeScreenshot("true_portals-editor-frames-building");
            context.runOnClient(client -> client.gui.screen().onClose());
            context.waitTicks(2);
            context.runOnClient(client -> client.gui.setScreen(new LabelSettingsScreen((PortalEditorScreen) client.gui.screen())));
            context.waitTicks(2);
            context.takeScreenshot("true_portals-editor-name-tag");
            context.runOnClient(client -> client.gui.screen().onClose());
            context.waitTicks(2);
            context.runOnClient(client -> client.gui.setScreen(null));
            context.waitTicks(2);
            // Designer for a new portal (TP8f), as the Portal Control Block opens it.
            context.runOnClient(client -> client.gui.setScreen(new NewPortalScreen(
                    new OpenDesignerPayload(new BlockPos(ax, y, az - 6), net.minecraft.core.Direction.NORTH))));
            context.waitTicks(2);
            context.takeScreenshot("true_portals-designer-new");
            context.runOnClient(client -> client.gui.setScreen(null));
            context.waitTicks(2);

            // Back to the original colour: a portal only leads to portals of its own colour, and the travel checks
            // below use purple portals.
            world.getServer().runOnServer(server -> {
                PortalColors.recolor(server.overworld(), new BlockPos(ax + 1, y + 1, az), PortalColor.VANILLA);
                PortalColors.recolor(server.overworld(), new BlockPos(bx + 1, y + 1, bz), PortalColor.VANILLA);
            });
            context.waitTicks(2);

            // 1. Smart Return off: vanilla takes the closer decoy B on the way back.
            setConfig(context, false, false);
            travel(context, world, OVERWORLD, ax, y, az, NETHER);
            leavePortal(context, world, NETHER, nx, ny, nz);
            Vec3 back = travel(context, world, NETHER, nx, ny, nz, OVERWORLD);
            assertNear(back, bx, bz, "Smart Return off: back at the decoy portal B");
            context.takeScreenshot("true_portals-vanilla-decoy");

            // 2. Smart Return on: back at A although B is closer.
            setConfig(context, true, false);
            leavePortal(context, world, OVERWORLD, bx, y, bz);
            travel(context, world, OVERWORLD, ax, y, az, NETHER);
            leavePortal(context, world, NETHER, nx, ny, nz);
            back = travel(context, world, NETHER, nx, ny, nz, OVERWORLD);
            assertNear(back, ax, az, "Smart Return on: back at the origin portal A");
            context.takeScreenshot("true_portals-smart-return");

            // 2b. Fixed links on, Smart Return off: the first trip links A and N, the way back leads to A, not to B.
            setConfig(context, false, true);
            leavePortal(context, world, OVERWORLD, ax, y, az);
            travel(context, world, OVERWORLD, ax, y, az, NETHER);
            leavePortal(context, world, NETHER, nx, ny, nz);
            back = travel(context, world, NETHER, nx, ny, nz, OVERWORLD);
            assertNear(back, ax, az, "Fixed links on: back at the linked portal A");
            setConfig(context, true, false);

            // 3. Passengers (reference: Passengers Portal Fix, MC-67): a boat with a pig goes through a portal and both
            //    arrive in the nether together. Fixed in vanilla since 1.21; this makes sure it stays that way.
            int px = spawn.getX() - 8;
            int pz = spawn.getZ() + 8;
            leavePortal(context, world, OVERWORLD, ax, y, az);
            world.getServer().runCommand(frame(px, y, pz));
            world.getServer().runCommand("summon minecraft:oak_boat " + (px + 2) + " " + (y + 1) + " " + (pz + 0.5)
                    + " {Passengers:[{id:\"minecraft:pig\",PersistenceRequired:1b}]}");
            context.waitTicks(5);
            UUID boat = world.getServer().computeOnServer(server -> server.overworld()
                    .getEntities((Entity) null, new AABB(px, y, pz - 1, px + 4, y + 5, pz + 2), e -> !e.getPassengers().isEmpty())
                    .getFirst().getUUID());
            world.getServer().runCommand(light(px, y, pz));
            boolean together = false;
            for (int i = 0; i < 30 && !together; i++) {
                context.waitTicks(10);
                together = world.getServer().computeOnServer(server -> {
                    Entity arrived = server.getLevel(Level.NETHER).getEntity(boat);
                    return arrived != null && !arrived.getPassengers().isEmpty();
                });
            }
            if (!together) {
                throw new AssertionError("The boat with its passenger did not arrive in the nether together");
            }
            context.takeScreenshot("true_portals-boat-in-nether");

            // 4. Riding: player on a horse in an unlit frame; lighting it sends both to the nether together.
            int hx = spawn.getX() - 8;
            int hz = spawn.getZ() - 8;
            world.getServer().runCommand(frame(hx, y, hz));
            world.getServer().runCommand("execute in " + OVERWORLD + " run tp @a " + (hx + 2) + " " + (y + 1) + " " + (hz + 0.5));
            world.getServer().runCommand("summon minecraft:horse " + (hx + 2) + " " + (y + 1) + " " + (hz + 0.5) + " {Tame:1b,NoAI:1b}");
            context.waitTicks(5);
            world.getServer().runCommand("ride @p mount @e[type=minecraft:horse,limit=1,sort=nearest]");
            context.waitTicks(5);
            world.getServer().runCommand(light(hx, y, hz));
            waitForDimension(context, world, NETHER);
            boolean riding = world.getServer().computeOnServer(server -> {
                Entity vehicle = player(server.getPlayerList().getPlayers()).getVehicle();
                return vehicle instanceof Horse;
            });
            if (!riding) {
                throw new AssertionError("The player no longer rides the horse after the nether portal");
            }
            context.takeScreenshot("true_portals-horse-in-nether");

            // 5. Free shapes: an arch-shaped obsidian frame lights with fire and a player travels through it. Swapping a
            //    frame block for another block (crying obsidian) closes it: only obsidian frames make portals.
            context.runOnClient(client -> TruePortals.managedConfig().save(TruePortals.config().withFreeShapes(true)));
            int fx = spawn.getX() + 8;
            int fz = spawn.getZ() - 8;
            world.getServer().runCommand("execute in " + OVERWORLD + " run forceload add " + fx + " " + fz);
            world.getServer().runCommand("execute in " + OVERWORLD + " run tp @a " + (fx + 2) + " " + (y + 1) + " " + (fz - 3));
            context.waitTicks(80);
            for (String cmd : archFrame(fx, y, fz)) {
                world.getServer().runCommand(cmd);
            }
            world.getServer().runCommand("setblock " + (fx + 1) + " " + (y + 1) + " " + fz + " minecraft:fire");
            context.waitTicks(5);
            assertArch(world, fx, y, fz, true, "free shape lit with fire");
            context.takeScreenshot("true_portals-free-shape");
            travel(context, world, OVERWORLD, fx, y, fz, NETHER);
            world.getServer().runCommand("execute in " + OVERWORLD + " run setblock " + (fx + 4) + " " + (y + 2) + " " + fz + " minecraft:crying_obsidian");
            context.waitTicks(5);
            assertArch(world, fx, y, fz, false, "free shape closed after a frame block was swapped for crying obsidian");
            context.runOnClient(client -> TruePortals.managedConfig().save(TruePortals.config().withFreeShapes(false)));

            // 6. Lying portal: fire inside an obsidian ring on the ground opens a lying portal; stepping in leads to the nether.
            context.runOnClient(client -> TruePortals.managedConfig().save(TruePortals.config().withLyingPortals(true)));
            int lx = spawn.getX() + 12;
            int lz = spawn.getZ() + 12;
            world.getServer().runCommand("execute in " + OVERWORLD + " run forceload add " + lx + " " + lz);
            world.getServer().runCommand("execute in " + OVERWORLD + " run tp @a " + (lx - 3) + " " + y + " " + lz);
            context.waitTicks(80);
            for (int i = 1; i <= 2; i++) {
                world.getServer().runCommand("setblock " + (lx + i) + " " + y + " " + lz + " minecraft:obsidian");
                world.getServer().runCommand("setblock " + (lx + i) + " " + y + " " + (lz + 3) + " minecraft:obsidian");
                world.getServer().runCommand("setblock " + lx + " " + y + " " + (lz + i) + " minecraft:obsidian");
                world.getServer().runCommand("setblock " + (lx + 3) + " " + y + " " + (lz + i) + " minecraft:obsidian");
            }
            world.getServer().runCommand("setblock " + (lx + 1) + " " + y + " " + (lz + 1) + " minecraft:fire");
            context.waitTicks(5);
            boolean lying = world.getServer().computeOnServer(server ->
                    LyingPortals.is(server.overworld().getBlockState(new BlockPos(lx + 2, y, lz + 2))));
            if (!lying) {
                throw new AssertionError("Fire inside the ring did not open a lying portal");
            }
            context.takeScreenshot("true_portals-lying-portal");
            world.getServer().runCommand("execute in " + OVERWORLD + " run tp @a " + (lx + 2.0) + " " + y + " " + (lz + 2.0));
            waitForDimension(context, world, NETHER);
            LOGGER.info("[client-gametest] True Portals: smart return, fixed links, free and lying shapes, vanilla fallback and riding through portals work");
        }
    }

    /**
     * Portal view feasibility test (owner 2026-12-12): two portals with the same frequency 30 blocks apart; behind the
     * second one stands a gold wall with a diamond pillar. Looking at the first portal must show that wall.
     */
    private static void portalView(ClientGameTestContext context, TestSingleplayerContext world, BlockPos spawn) {
        int y = spawn.getY();
        int ax = spawn.getX() - 20;
        // 30 blocks apart: the game test runs with render distance 5, and the view needs the other end inside it.
        int bx = spawn.getX() + 10;
        int z = spawn.getZ() - 30;
        world.getServer().runCommand("forceload add " + ax + " " + z + " " + bx + " " + z);
        context.waitTicks(20);
        world.getServer().runCommand(frame(ax, y, z));
        world.getServer().runCommand(light(ax, y, z));
        world.getServer().runCommand(frame(bx, y, z));
        world.getServer().runCommand(light(bx, y, z));
        world.getServer().runCommand("fill " + (bx - 3) + " " + y + " " + (z - 6) + " " + (bx + 7) + " " + (y + 6) + " " + (z - 6) + " minecraft:gold_block");
        world.getServer().runCommand("fill " + (bx + 1) + " " + y + " " + (z - 4) + " " + (bx + 2) + " " + (y + 4) + " " + (z - 4) + " minecraft:diamond_block");
        world.getServer().runCommand("fill " + (ax - 3) + " " + y + " " + (z - 6) + " " + (ax + 7) + " " + (y + 6) + " " + (z - 6) + " minecraft:redstone_block");
        world.getServer().runOnServer(server -> {
            net.mavenmc.portals.frequency.Frequencies.set(server.overworld(), new BlockPos(ax + 1, y + 1, z), 4242);
            net.mavenmc.portals.frequency.Frequencies.set(server.overworld(), new BlockPos(bx + 1, y + 1, z), 4242);
        });
        world.getServer().runCommand("tp @a " + (ax + 2) + " " + y + " " + (z + 7) + " 180 0");
        context.runOnClient(client -> net.mavenmc.portals.client.view.PortalView.setEnabled(false));
        context.waitTicks(80);
        world.getConnection().waitForChunksRender();
        context.takeScreenshot("true_portals-view-0-off-first");
        context.runOnClient(client -> net.mavenmc.portals.client.view.PortalView.setEnabled(true));
        context.waitTicks(40);
        context.takeScreenshot("true_portals-view-on");
        // The portal's own surface over the picture, in three strengths (setting "Portal surface over the picture").
        for (int veil : new int[] {0, 50, 25}) {
            context.runOnClient(client -> net.mavenmc.portals.client.view.PortalView.setTestVeil(veil));
            context.waitTicks(5);
            context.takeScreenshot("true_portals-view-veil-" + veil);
        }
        // A pig behind the second portal, outside the player's own view: it must be in the picture (the game only
        // collects what the player himself sees), and the settings must take it out and make the picture coarser. The
        // settings are saved the way the mod menu does it; the slider below 100 keeps seeing through portals on.
        world.getServer().runCommand("summon minecraft:pig " + (bx + 1.0) + " " + y + " " + (z - 2.5) + " {NoAI:1b}");
        context.runOnClient(client -> net.mavenmc.portals.client.view.PortalView.setTestVeil(0));
        context.waitTicks(20);
        context.takeScreenshot("true_portals-view-pig");
        context.runOnClient(client -> TruePortals.managedConfig().save(TruePortals.config().withViewVeil(50).withViewMobs(false)
                .withViewResolution(net.mavenmc.portals.config.PortalsConfig.ViewResolution.LOW)));
        context.waitTicks(10);
        context.takeScreenshot("true_portals-view-no-mobs-low");
        context.runOnClient(client -> TruePortals.managedConfig().save(TruePortals.config().withViewMobs(true)
                .withViewResolution(net.mavenmc.portals.config.PortalsConfig.ViewResolution.HIGH)));
        world.getServer().runCommand("kill @e[type=minecraft:pig]");
        context.runOnClient(client -> net.mavenmc.portals.client.view.PortalView.setTestVeil(25));
        context.waitTicks(10);
        // Nausea warps the whole picture through the projection – the same place where view bobbing moves it while
        // walking. The picture in the portal must warp with its frame ("steady"); "plain" shows the old placement for
        // comparison (owner's test 2026-12-13: the picture swayed in the portal while walking).
        world.getServer().runCommand("effect give @a minecraft:nausea 30 0 true");
        context.waitTicks(120);
        context.takeScreenshot("true_portals-view-warp-steady");
        context.runOnClient(client -> net.mavenmc.portals.client.view.PortalView.setTestPlainPlacement(true));
        context.waitTicks(2);
        context.takeScreenshot("true_portals-view-warp-plain");
        context.runOnClient(client -> net.mavenmc.portals.client.view.PortalView.setTestPlainPlacement(false));
        world.getServer().runCommand("effect clear @a");
        context.waitTicks(100);
        // The area behind the second portal lies outside the player's own view here, so vanilla would not rebuild it:
        // the emerald pillar must still show up in the portal (owner's test 2026-12-13, window cut off / stale).
        world.getServer().runCommand("fill " + (bx + 1) + " " + y + " " + (z - 4) + " " + (bx + 2) + " " + (y + 4) + " " + (z - 4) + " minecraft:emerald_block");
        context.waitTicks(40);
        context.takeScreenshot("true_portals-view-update");
        world.getServer().runCommand("tp @a " + (bx + 2) + " " + y + " " + (z + 7) + " 180 0");
        context.runOnClient(client -> net.mavenmc.portals.client.view.PortalView.setEnabled(false));
        context.waitTicks(40);
        world.getConnection().waitForChunksRender();
        context.takeScreenshot("true_portals-view-truth");
        context.runOnClient(client -> net.mavenmc.portals.client.view.PortalView.setEnabled(true));
        world.getServer().runCommand("tp @a " + (ax + 5) + " " + y + " " + (z + 5) + " 150 10");
        context.waitTicks(20);
        context.takeScreenshot("true_portals-view-angle");
        context.runOnClient(client -> net.mavenmc.portals.client.view.PortalView.setEnabled(false));
        context.waitTicks(5);
        context.takeScreenshot("true_portals-view-off");
        context.runOnClient(client -> net.mavenmc.portals.client.view.PortalView.setEnabled(true));
        context.waitTicks(10);
        context.runOnClient(client -> LOGGER.info("[portal_view] last {} ms, average {} ms",
                net.mavenmc.portals.client.view.PortalView.lastMillis(), net.mavenmc.portals.client.view.PortalView.averageMillis()));
        context.runOnClient(client -> net.mavenmc.portals.client.view.PortalView.setEnabled(false));
        portalViewTurned(context, world, spawn);
        world.getServer().runCommand("tp @a " + spawn.getX() + " " + y + " " + spawn.getZ() + " 0 0");
        context.waitTicks(20);
    }

    /**
     * Portal view between portals that face different ways (owner's test 2026-12-13: only half the window showed the
     * other side, and the half switched when stepping left or right). Portal C runs along x, portal D along z; east of
     * D stands a lapis wall with an emerald pillar to its right, west of D an iron wall. Looking north into C must show
     * the lapis wall over the whole window – from the left, the middle and the right.
     */
    private static void portalViewTurned(ClientGameTestContext context, TestSingleplayerContext world, BlockPos spawn) {
        int y = spawn.getY();
        int cx = spawn.getX() - 20;
        int dx = spawn.getX() + 2;
        int z = spawn.getZ() + 30;
        world.getServer().runCommand("forceload add " + cx + " " + z + " " + dx + " " + (z + 3));
        context.waitTicks(20);
        world.getServer().runCommand(frame(cx, y, z));
        world.getServer().runCommand(light(cx, y, z));
        world.getServer().runCommand("fill " + dx + " " + y + " " + z + " " + dx + " " + (y + 4) + " " + (z + 3) + " minecraft:obsidian");
        world.getServer().runCommand("fill " + dx + " " + (y + 1) + " " + (z + 1) + " " + dx + " " + (y + 3) + " " + (z + 2) + " minecraft:nether_portal[axis=z]");
        world.getServer().runCommand("fill " + (dx + 7) + " " + y + " " + (z - 4) + " " + (dx + 7) + " " + (y + 6) + " " + (z + 8) + " minecraft:lapis_block");
        world.getServer().runCommand("fill " + (dx + 5) + " " + y + " " + (z + 3) + " " + (dx + 5) + " " + (y + 4) + " " + (z + 3) + " minecraft:emerald_block");
        world.getServer().runCommand("fill " + (dx - 7) + " " + y + " " + (z - 4) + " " + (dx - 7) + " " + (y + 6) + " " + (z + 8) + " minecraft:iron_block");
        world.getServer().runOnServer(server -> {
            net.mavenmc.portals.frequency.Frequencies.set(server.overworld(), new BlockPos(cx + 1, y + 1, z), 4343);
            net.mavenmc.portals.frequency.Frequencies.set(server.overworld(), new BlockPos(dx, y + 1, z + 1), 4343);
        });
        context.runOnClient(client -> net.mavenmc.portals.client.view.PortalView.setEnabled(true));
        String[] names = {"left", "middle", "right"};
        double[] sides = {-0.9, 0.0, 0.9};
        for (int i = 0; i < sides.length; i++) {
            world.getServer().runCommand("tp @a " + (cx + 2 + sides[i]) + " " + y + " " + (z + 5.5) + " 180 0");
            context.waitTicks(i == 0 ? 60 : 20);
            context.takeScreenshot("true_portals-view-turned-" + names[i]);
            context.runOnClient(client -> {
                net.minecraft.world.phys.Vec3 camera = net.mavenmc.portals.client.view.PortalView.lastCamera();
                if (!net.mavenmc.portals.client.view.PortalView.lastTurned()
                        || Math.abs(camera.x - (dx + 0.5 - 5.0 + net.mavenmc.portals.view.ViewPlace.PUSH)) > 0.01) {
                    throw new AssertionError("Portal view between turned portals: camera at " + camera + ", turned "
                            + net.mavenmc.portals.client.view.PortalView.lastTurned() + " – expected 5 blocks west of the other portal (plus the passage)");
                }
            });
        }
        // Cost with and without picking the sections by the opening, portal small on screen (12 blocks away).
        world.getServer().runCommand("tp @a " + (cx + 2) + " " + y + " " + (z + 12.5) + " 180 0");
        for (boolean narrow : new boolean[] {false, true}) {
            context.runOnClient(client -> net.mavenmc.portals.client.view.PortalView.setNarrow(narrow));
            context.waitTicks(40);
            context.runOnClient(client -> LOGGER.info("[portal_view] pick by opening {}: {} sections, average {} ms", narrow,
                    net.mavenmc.portals.client.view.PortalView.lastSections(), net.mavenmc.portals.client.view.PortalView.averageMillis()));
        }
        context.takeScreenshot("true_portals-view-turned-far");

        // Seamless passage (owner 2026-12-13): walking north into C must go on eastwards out of D without a break. The
        // client moves itself the moment its eye reaches the portal; the server follows without pushing it back.
        // A floor at the height of the opening (the frame's bottom row is one block high).
        world.getServer().runCommand("fill " + cx + " " + y + " " + (z + 1) + " " + (cx + 3) + " " + y + " " + (z + 4) + " minecraft:stone");
        world.getServer().runCommand("tp @a " + (cx + 2.3) + " " + (y + 1) + " " + (z + 2.5) + " 180 0");
        context.waitTicks(20);
        context.getInput().holdKey(options -> options.keyUp);
        context.waitTicks(16);
        context.getInput().releaseKey(options -> options.keyUp);
        context.waitTicks(10);
        context.takeScreenshot("true_portals-view-walked-through");
        net.minecraft.world.phys.Vec3 walked = context.computeOnClient(client -> client.player.position());
        float walkedYaw = context.computeOnClient(client -> net.minecraft.util.Mth.wrapDegrees(client.player.getYRot()));
        net.minecraft.world.phys.Vec3 onServer = world.getServer().computeOnServer(server -> player(server.getPlayerList().getPlayers()).position());
        LOGGER.info("[portal_view] walked through: client {} yaw {}, server {}", walked, walkedYaw, onServer);
        if (walked.x < dx + 0.6 || walked.x > dx + 6 || Math.abs(walked.z - (z + 2.0)) > 0.8 || Math.abs(walkedYaw + 90.0F) > 1.0F) {
            throw new AssertionError("Seamless passage: the player should have walked out of the other portal eastwards, but is at "
                    + walked + " looking " + walkedYaw);
        }
        if (walked.distanceTo(onServer) > 0.5) {
            throw new AssertionError("Seamless passage: the server did not follow – client " + walked + ", server " + onServer);
        }
        world.getServer().runCommand("tp @a " + (cx + 2.6) + " " + y + " " + (z - 4.5) + " 0 0");
        context.waitTicks(30);
        context.takeScreenshot("true_portals-view-turned-back");
        // Back to the default: the slider at 100 switches seeing through portals off.
        context.runOnClient(client -> TruePortals.managedConfig().save(TruePortals.config().withViewVeil(net.mavenmc.portals.config.PortalsConfig.VIEW_OFF)));
        context.waitTicks(2);
        if (context.computeOnClient(client -> net.mavenmc.portals.client.view.PortalView.enabled())) {
            throw new AssertionError("Seeing through portals must be off with the slider at 100");
        }

    }

    private static ServerPlayer player(java.util.List<ServerPlayer> players) {
        return players.getFirst();
    }

    /** Obsidian frame 4 wide, 5 high along x with its lower-left corner at (x, y, z). */
    private static String frame(int x, int y, int z) {
        return "fill " + x + " " + y + " " + z + " " + (x + 3) + " " + (y + 4) + " " + z + " minecraft:obsidian";
    }

    /** Fills the inside of {@link #frame} with portal blocks. */
    private static String light(int x, int y, int z) {
        return "fill " + (x + 1) + " " + (y + 1) + " " + z + " " + (x + 2) + " " + (y + 3) + " " + z + " minecraft:nether_portal[axis=x]";
    }

    private static void setConfig(ClientGameTestContext context, boolean smartReturn, boolean fixedLinks) {
        context.runOnClient(client -> TruePortals.managedConfig().save(
                TruePortals.config().withSmartReturn(smartReturn).withFixedLinks(fixedLinks)));
    }

    /** Steps into the portal whose frame starts at (x, y, z) and waits until the player is in {@code target}. */
    private static Vec3 travel(ClientGameTestContext context, TestSingleplayerContext world, String from, int x, int y, int z, String target) {
        world.getServer().runCommand("execute in " + from + " run tp @a " + (x + 2) + " " + (y + 1) + " " + (z + 0.5));
        waitForDimension(context, world, target);
        context.waitTicks(20);
        return world.getServer().computeOnServer(server -> player(server.getPlayerList().getPlayers()).position());
    }

    /** Moves the player out of the portal and waits until the portal cooldown is over. */
    private static void leavePortal(ClientGameTestContext context, TestSingleplayerContext world, String dimension, int x, int y, int z) {
        world.getServer().runCommand("execute in " + dimension + " run tp @a " + (x + 2) + " " + (y + 1) + " " + (z + 2.5));
        context.waitTicks(80);
    }

    /** Inside blocks (dx, dy) of the arch: two full rows of three and the middle block on top. */
    private static final int[][] ARCH = {{1, 1}, {2, 1}, {3, 1}, {1, 2}, {2, 2}, {3, 2}, {2, 3}};

    /** setblock commands for an obsidian frame around {@link #ARCH} in the x plane at (x, y, z); corners left out. */
    private static java.util.List<String> archFrame(int x, int y, int z) {
        java.util.Set<String> inside = new java.util.HashSet<>();
        for (int[] c : ARCH) {
            inside.add(c[0] + "," + c[1]);
        }
        java.util.List<String> commands = new java.util.ArrayList<>();
        for (int[] c : ARCH) {
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int dx = c[0] + d[0];
                int dy = c[1] + d[1];
                if (!inside.contains(dx + "," + dy)) {
                    commands.add("setblock " + (x + dx) + " " + (y + dy) + " " + z + " minecraft:obsidian");
                }
            }
        }
        return commands;
    }

    private static void assertArch(TestSingleplayerContext world, int x, int y, int z, boolean lit, String what) {
        int portals = world.getServer().computeOnServer(server -> {
            int count = 0;
            for (int[] c : ARCH) {
                if (server.overworld().getBlockState(new BlockPos(x + c[0], y + c[1], z)).is(Blocks.NETHER_PORTAL)) {
                    count++;
                }
            }
            return count;
        });
        if (portals != (lit ? ARCH.length : 0)) {
            throw new AssertionError(what + ": " + portals + " of " + ARCH.length + " portal blocks");
        }
    }

    /** Fails early with a clear message if building a portal did not work (e.g. its chunk was not loaded yet). */
    private static void assertPortal(TestSingleplayerContext world, String dimension, int x, int y, int z, String what) {
        boolean lit = world.getServer().computeOnServer(server -> {
            ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(dimension)));
            return level != null && level.getBlockState(new BlockPos(x + 1, y + 1, z)).is(Blocks.NETHER_PORTAL);
        });
        if (!lit) {
            throw new AssertionError("Test setup: " + what + " was not built at " + x + " " + y + " " + z);
        }
    }

    private static void waitForDimension(ClientGameTestContext context, TestSingleplayerContext world, String target) {
        for (int i = 0; i < 60; i++) {
            context.waitTicks(10);
            String current = world.getServer().computeOnServer(server -> {
                ResourceKey<Level> dimension = player(server.getPlayerList().getPlayers()).level().dimension();
                return dimension.identifier().toString();
            });
            if (current.equals(target)) {
                return;
            }
        }
        throw new AssertionError("The player did not reach " + target + " within 30 seconds");
    }

    private static void assertNear(Vec3 position, int frameX, int frameZ, String what) {
        double dx = position.x - (frameX + 2);
        double dz = position.z - (frameZ + 0.5);
        LOGGER.info("[client-gametest] {}: player at {} (portal at {}, {})", what, position, frameX + 2, frameZ);
        if (dx * dx + dz * dz > 9) {
            throw new AssertionError(what + " – but the player is at " + position);
        }
    }
}
