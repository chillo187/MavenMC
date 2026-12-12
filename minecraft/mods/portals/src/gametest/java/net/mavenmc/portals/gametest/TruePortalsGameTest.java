package net.mavenmc.portals.gametest;

import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.color.PortalColors;
import net.mavenmc.portals.editor.PortalEditor;
import net.mavenmc.portals.editor.PortalInfoPayload;
import net.mavenmc.portals.design.Blueprints;
import net.mavenmc.portals.design.BuildPortalPayload;
import net.mavenmc.portals.design.Ignition;
import net.mavenmc.portals.destination.DestinationMode;
import net.mavenmc.portals.destination.Destinations;
import net.mavenmc.portals.destination.Target;
import net.mavenmc.portals.design.PortalBuilder;
import net.mavenmc.portals.design.PortalControlBlock;
import net.mavenmc.portals.design.PortalDesigner;
import net.mavenmc.portals.design.PortalForm;
import net.mavenmc.portals.design.PortalOrientation;
import net.mavenmc.portals.frame.PortalFrames;
import net.mavenmc.portals.frequency.Frequencies;
import net.mavenmc.portals.style.PortalParticle;
import net.mavenmc.portals.style.PortalStyles;
import net.mavenmc.portals.style.PortalSurface;
import net.mavenmc.portals.label.LabelText;
import net.mavenmc.portals.label.PortalLabel;
import net.mavenmc.portals.label.PortalLabels;
import net.mavenmc.portals.link.FixedPortalLinks;
import net.mavenmc.portals.link.PortalRouter;
import net.mavenmc.portals.link.ReturnLink;
import net.mavenmc.portals.link.ReturnLinks;
import net.mavenmc.portals.link.SmartReturn;
import net.mavenmc.portals.lying.LyingPortals;
import net.mavenmc.portals.shape.FreeShapes;
import net.mavenmc.portals.type.PortalTypes;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.block.Portal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.BlockUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Server game tests for True Portals (default settings: Smart Return on, piglin spawning on). The portals are real
 * blocks; the decision is made through the same method the nether portal calls ({@link PortalRouter#chooseExit}).
 * Fixed links are tested through {@link FixedPortalLinks} directly, so no test has to switch the global setting.
 */
public final class TruePortalsGameTest {
    /** Builds a nether portal with 2 x 3 inner blocks along x; returns the absolute position of its lower-left inner block. */
    private static BlockPos buildPortal(GameTestHelper helper, int x, int z) {
        for (int dx = 0; dx <= 3; dx++) {
            for (int dy = 0; dy <= 4; dy++) {
                boolean frame = dx == 0 || dx == 3 || dy == 0 || dy == 4;
                if (frame) {
                    helper.setBlock(x + dx, 1 + dy, z, Blocks.OBSIDIAN);
                }
            }
        }
        for (int dx = 1; dx <= 2; dx++) {
            for (int dy = 1; dy <= 3; dy++) {
                helper.setBlock(x + dx, 1 + dy, z, Blocks.NETHER_PORTAL.defaultBlockState().setValue(NetherPortalBlock.AXIS, Direction.Axis.X));
            }
        }
        return helper.absolutePos(new BlockPos(x + 1, 2, z));
    }

    private static ServerPlayer playerIn(GameTestHelper helper, BlockPos absolute) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setPos(absolute.getX() + 0.5, absolute.getY(), absolute.getZ() + 0.5);
        return player;
    }

    /** Link "arrived in portal {@code arrival} (2 x 3) of this level, came from {@code origin}". */
    private static ReturnLink link(ServerLevel level, BlockPos arrival, BlockPos origin) {
        String dim = level.dimension().identifier().toString();
        return new ReturnLink(dim, arrival.getX(), arrival.getY(), arrival.getZ(), arrival.getX() + 1, arrival.getY() + 2, arrival.getZ(),
                dim, origin.asLong());
    }

    @GameTest
    public void walkingBackLeadsToTheOriginPortalNotTheClosestOne(GameTestHelper helper) {
        BlockPos origin = buildPortal(helper, 0, 1);
        BlockPos closer = buildPortal(helper, 4, 1);
        BlockPos arrival = buildPortal(helper, 0, 4);
        ServerPlayer player = playerIn(helper, arrival.above());
        player.setAttached(SmartReturn.LINKS, ReturnLinks.EMPTY.with(link(helper.getLevel(), arrival, origin)));

        Optional<BlockPos> exit = PortalRouter.chooseExit(helper.getLevel(), player, Optional.of(closer));
        helper.assertValueEqual(Optional.of(origin), exit, "exit portal");
        helper.succeed();
    }

    @GameTest
    public void aDestroyedOriginFallsBackToVanillaAndIsForgotten(GameTestHelper helper) {
        BlockPos origin = buildPortal(helper, 0, 1);
        BlockPos closer = buildPortal(helper, 4, 1);
        BlockPos arrival = buildPortal(helper, 0, 4);
        ServerPlayer player = playerIn(helper, arrival);
        player.setAttached(SmartReturn.LINKS, ReturnLinks.EMPTY.with(link(helper.getLevel(), arrival, origin)));
        helper.getLevel().setBlock(origin, Blocks.AIR.defaultBlockState(), 3);

        Optional<BlockPos> exit = PortalRouter.chooseExit(helper.getLevel(), player, Optional.of(closer));
        helper.assertValueEqual(Optional.of(closer), exit, "exit portal");
        helper.assertTrue(player.getAttachedOrElse(SmartReturn.LINKS, ReturnLinks.EMPTY).links().isEmpty(), "broken link removed");
        helper.succeed();
    }

    @GameTest
    public void anotherPortalHasNoWayBack(GameTestHelper helper) {
        BlockPos origin = buildPortal(helper, 0, 1);
        BlockPos closer = buildPortal(helper, 4, 1);
        BlockPos arrival = buildPortal(helper, 0, 4);
        BlockPos other = buildPortal(helper, 4, 4);
        ServerPlayer player = playerIn(helper, other);
        player.setAttached(SmartReturn.LINKS, ReturnLinks.EMPTY.with(link(helper.getLevel(), arrival, origin)));

        Optional<BlockPos> exit = PortalRouter.chooseExit(helper.getLevel(), player, Optional.of(closer));
        helper.assertValueEqual(Optional.of(closer), exit, "exit portal");
        helper.succeed();
    }

    @GameTest
    public void arrivingRemembersTheWholeArrivalPortal(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(new BlockPos(1, 2, 1));
        BlockPos arrival = buildPortal(helper, 0, 4);
        ServerPlayer player = playerIn(helper, arrival);

        SmartReturn.remember(player, helper.getLevel(), arrival.offset(1, 2, 0), Level.NETHER, origin);
        ReturnLinks links = player.getAttachedOrElse(SmartReturn.LINKS, ReturnLinks.EMPTY);
        helper.assertValueEqual(1, links.links().size(), "links");
        ReturnLink link = links.links().getFirst();
        helper.assertValueEqual(arrival.getX(), link.minX(), "minX");
        helper.assertValueEqual(arrival.getY(), link.minY(), "minY");
        helper.assertValueEqual(arrival.getX() + 1, link.maxX(), "maxX");
        helper.assertValueEqual(arrival.getY() + 2, link.maxY(), "maxY");
        helper.assertValueEqual("minecraft:the_nether", link.originDimension(), "origin dimension");
        helper.assertValueEqual(origin.asLong(), link.originPos(), "origin portal");
        helper.succeed();
    }

    @GameTest
    public void aFixedLinkLeadsBothWays(GameTestHelper helper) {
        BlockPos a = buildPortal(helper, 0, 1);
        BlockPos b = buildPortal(helper, 4, 1);
        ServerLevel level = helper.getLevel();
        FixedPortalLinks.linkIfFree(level, a, level, b.above());
        helper.assertValueEqual(Optional.of(b.above()), FixedPortalLinks.target(level.getServer(), level.dimension(), a.east(), level), "a leads to b");
        helper.assertValueEqual(Optional.of(a), FixedPortalLinks.target(level.getServer(), level.dimension(), b, level), "b leads back to a");
        helper.succeed();
    }

    @GameTest
    public void aNewPortalDoesNotStealAnExistingLink(GameTestHelper helper) {
        BlockPos a = buildPortal(helper, 0, 1);
        BlockPos b = buildPortal(helper, 4, 1);
        BlockPos c = buildPortal(helper, 0, 4);
        ServerLevel level = helper.getLevel();
        FixedPortalLinks.linkIfFree(level, a, level, b);
        FixedPortalLinks.linkIfFree(level, c, level, b);
        helper.assertValueEqual(Optional.of(b), FixedPortalLinks.target(level.getServer(), level.dimension(), c, level), "c leads to b");
        helper.assertValueEqual(Optional.of(a), FixedPortalLinks.target(level.getServer(), level.dimension(), b, level), "b still leads to a");
        helper.succeed();
    }

    @GameTest
    public void aBrokenLinkIsDroppedAndTheNextTripLinksAgain(GameTestHelper helper) {
        BlockPos a = buildPortal(helper, 0, 1);
        BlockPos b = buildPortal(helper, 4, 1);
        BlockPos c = buildPortal(helper, 0, 4);
        ServerLevel level = helper.getLevel();
        FixedPortalLinks.linkIfFree(level, a, level, b);
        level.setBlock(b, Blocks.AIR.defaultBlockState(), 3);
        helper.assertValueEqual(Optional.empty(), FixedPortalLinks.target(level.getServer(), level.dimension(), a, level), "b is gone");
        helper.assertTrue(FixedPortalLinks.linkOf(level, a).isEmpty(), "broken link removed");
        FixedPortalLinks.linkIfFree(level, a, level, c);
        helper.assertValueEqual(Optional.of(c), FixedPortalLinks.target(level.getServer(), level.dimension(), a, level), "a now leads to c");
        helper.succeed();
    }

    @GameTest
    public void unlinkRemovesBothDirections(GameTestHelper helper) {
        BlockPos a = buildPortal(helper, 0, 1);
        BlockPos b = buildPortal(helper, 4, 1);
        ServerLevel level = helper.getLevel();
        FixedPortalLinks.linkIfFree(level, a, level, b);
        helper.assertValueEqual(2, FixedPortalLinks.unlink(level, a), "removed links");
        helper.assertTrue(FixedPortalLinks.linkOf(level, a).isEmpty(), "a unlinked");
        helper.assertTrue(FixedPortalLinks.linkOf(level, b).isEmpty(), "b unlinked");
        helper.succeed();
    }

    /** Inside blocks (x, y) of an arch-like free shape in the x plane at z = 2: three rows, the top one only in the middle. */
    private static final int[][] ARCH = {{1, 1}, {2, 1}, {3, 1}, {1, 2}, {2, 2}, {3, 2}, {2, 3}};

    /** Builds an obsidian frame around the given inside blocks in the x plane (z fixed); corners are left out. */
    private static void buildFrame(GameTestHelper helper, int[][] inside, int z) {
        java.util.Set<Long> cells = new java.util.HashSet<>();
        for (int[] c : inside) {
            cells.add(BlockPos.asLong(c[0], c[1], z));
        }
        for (int[] c : inside) {
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = c[0] + d[0];
                int y = c[1] + d[1];
                if (!cells.contains(BlockPos.asLong(x, y, z))) {
                    helper.setBlock(x, y, z, Blocks.OBSIDIAN);
                }
            }
        }
    }

    @GameTest
    public void aClosedFrameOfAnyFormOpensAPortal(GameTestHelper helper) {
        buildFrame(helper, ARCH, 2);
        helper.assertTrue(FreeShapes.open(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 2)), 441), "portal opened");
        for (int[] c : ARCH) {
            helper.assertBlockPresent(Blocks.NETHER_PORTAL, c[0], c[1], 2);
        }
        helper.assertBlockNotPresent(Blocks.NETHER_PORTAL, 1, 3, 2);
        helper.assertBlockNotPresent(Blocks.NETHER_PORTAL, 3, 3, 2);
        helper.succeed();
    }

    @GameTest
    public void anOpenFrameOpensNothing(GameTestHelper helper) {
        buildFrame(helper, ARCH, 2);
        helper.setBlock(4, 2, 2, Blocks.AIR);
        helper.assertTrue(!FreeShapes.open(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 2)), 441), "no portal in an open frame");
        helper.assertBlockNotPresent(Blocks.NETHER_PORTAL, 1, 1, 2);
        helper.succeed();
    }

    @GameTest
    public void theSizeLimitIsRespected(GameTestHelper helper) {
        buildFrame(helper, ARCH, 2);
        helper.assertTrue(!FreeShapes.open(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 2)), 6), "7 blocks inside, limit 6");
        helper.succeed();
    }

    @GameTest
    public void aFreeShapeIsClosedUntilItsFrameBreaks(GameTestHelper helper) {
        buildFrame(helper, ARCH, 2);
        BlockPos inside = helper.absolutePos(new BlockPos(2, 3, 2));
        FreeShapes.open(helper.getLevel(), inside, 441);
        var portal = helper.getLevel().getBlockState(inside);
        helper.assertTrue(FreeShapes.closedFrame(helper.getLevel(), inside, portal, 441), "frame closed");
        helper.getLevel().setBlock(helper.absolutePos(new BlockPos(2, 4, 2)), Blocks.AIR.defaultBlockState(), 2);
        helper.assertTrue(!FreeShapes.closedFrame(helper.getLevel(), inside, portal, 441), "frame broken");
        helper.succeed();
    }

    /** Obsidian ring at relative y 1 around the 2 x 2 inside (x 2..3, z 2..3), no corners. */
    private static void buildRing(GameTestHelper helper) {
        for (int i = 2; i <= 3; i++) {
            helper.setBlock(i, 1, 1, Blocks.OBSIDIAN);
            helper.setBlock(i, 1, 4, Blocks.OBSIDIAN);
            helper.setBlock(1, 1, i, Blocks.OBSIDIAN);
            helper.setBlock(4, 1, i, Blocks.OBSIDIAN);
        }
    }

    @GameTest
    public void aLyingFrameOpensALyingPortal(GameTestHelper helper) {
        buildRing(helper);
        BlockPos inside = helper.absolutePos(new BlockPos(2, 1, 2));
        helper.assertTrue(FreeShapes.open(helper.getLevel(), inside, 441, false, true), "lying portal opened");
        for (int x = 2; x <= 3; x++) {
            for (int z = 2; z <= 3; z++) {
                helper.assertBlockPresent(LyingPortals.block(), x, 1, z);
            }
        }
        var state = helper.getLevel().getBlockState(inside);
        helper.assertTrue(FreeShapes.closedLying(helper.getLevel(), inside, state), "ring closed");
        helper.getLevel().setBlock(helper.absolutePos(new BlockPos(1, 1, 2)), Blocks.AIR.defaultBlockState(), 2);
        helper.assertTrue(!FreeShapes.closedLying(helper.getLevel(), inside, state), "ring broken");
        helper.succeed();
    }

    @GameTest(maxTicks = 200)
    public void aLyingPortalLeadsIntoTheNether(GameTestHelper helper) {
        buildRing(helper);
        BlockPos inside = helper.absolutePos(new BlockPos(2, 1, 2));
        FreeShapes.open(helper.getLevel(), inside, 441, false, true);
        ServerPlayer player = playerIn(helper, inside);
        TeleportTransition transition = ((Portal) LyingPortals.block()).getPortalDestination(helper.getLevel(), player, inside);
        helper.assertTrue(transition != null, "a destination was found or built");
        helper.assertValueEqual(Level.NETHER, transition.newLevel().dimension(), "destination dimension");
        helper.succeed();
    }

    @GameTest
    public void datapackPortalTypesAreLoadedAndChecked(GameTestHelper helper) {
        var ids = PortalTypes.usable().stream().map(type -> type.id().toString()).toList();
        helper.assertTrue(ids.contains("true_portals_gametest:glowstone_end"), "valid type loaded: " + ids);
        helper.assertTrue(!ids.contains("true_portals_gametest:missing_dimension"), "type with a missing dimension skipped");
        PortalTypes.Usable type = PortalTypes.usable().stream()
                .filter(t -> t.id().toString().equals("true_portals_gametest:glowstone_end")).findFirst().orElseThrow();
        helper.assertTrue(type.frames().contains(Blocks.GLOWSTONE), "frame block resolved");
        helper.assertValueEqual(Level.END, type.to(), "target dimension");
        helper.succeed();
    }

    private static void assertPortalColor(GameTestHelper helper, BlockPos lowerLeft, int width, int height, PortalColor expected) {
        for (int dx = 0; dx < width; dx++) {
            for (int dy = 0; dy < height; dy++) {
                PortalColor actual = PortalColors.colorOf(helper.getLevel().getBlockState(lowerLeft.offset(dx, dy, 0)));
                helper.assertValueEqual(expected, actual, "colour at " + dx + "/" + dy);
            }
        }
    }

    /** Item by id (the dye constants are looked up through the registry). */
    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(id));
    }

    private static InteractionResult useDye(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        return PortalColors.useDye(player, helper.getLevel(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
    }

    @GameTest
    public void aDyeColorsTheWholePortalAndIsUsedUp(GameTestHelper helper) {
        BlockPos portal = buildPortal(helper, 0, 1);
        helper.assertValueEqual(PortalColor.VANILLA, PortalColors.colorOf(helper.getLevel().getBlockState(portal)), "new portal is purple");
        ServerPlayer player = playerIn(helper, portal);
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("red_dye"), 2));

        helper.assertTrue(useDye(helper, player, portal.offset(1, 2, 0)).consumesAction(), "dye used on the portal");
        assertPortalColor(helper, portal, 2, 3, PortalColor.RED);
        helper.assertValueEqual(1, player.getMainHandItem().getCount(), "one dye used up");

        helper.assertValueEqual(InteractionResult.PASS, useDye(helper, player, portal), "same colour again does nothing");
        helper.assertValueEqual(1, player.getMainHandItem().getCount(), "no dye used for the same colour");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("purple_dye")));
        useDye(helper, player, portal);
        assertPortalColor(helper, portal, 2, 3, PortalColor.VANILLA);
        helper.succeed();
    }

    @GameTest
    public void aLyingPortalCanBeColoredToo(GameTestHelper helper) {
        buildRing(helper);
        BlockPos inside = helper.absolutePos(new BlockPos(2, 1, 2));
        FreeShapes.open(helper.getLevel(), inside, 441, false, true);
        helper.assertValueEqual(4, PortalColors.recolor(helper.getLevel(), inside, PortalColor.CYAN), "blocks recoloured");
        for (int x = 2; x <= 3; x++) {
            for (int z = 2; z <= 3; z++) {
                helper.assertValueEqual(PortalColor.CYAN, PortalColors.colorOf(helper.getBlockState(new BlockPos(x, 1, z))), "lying colour");
            }
        }
        helper.succeed();
    }

    @GameTest
    public void aPortalBuiltAtTheDestinationTakesTheEntryColor(GameTestHelper helper) {
        BlockPos entry = buildPortal(helper, 0, 1);
        BlockPos built = buildPortal(helper, 0, 4);
        PortalColors.recolor(helper.getLevel(), entry, PortalColor.LIME);
        PortalColors.startJourney(helper.getLevel().getBlockState(entry));
        try {
            PortalColors.colorCreatedPortal(helper.getLevel(), Optional.of(new BlockUtil.FoundRectangle(built, 2, 3)));
        } finally {
            PortalColors.endJourney();
        }
        assertPortalColor(helper, built, 2, 3, PortalColor.LIME);
        helper.assertValueEqual(PortalColor.VANILLA, PortalColors.travelling(), "journey colour reset");
        helper.succeed();
    }

    @GameTest
    public void theEditorDescribesThePortal(GameTestHelper helper) {
        BlockPos portal = buildPortal(helper, 0, 1);
        PortalInfoPayload info = PortalEditor.info(helper.getLevel(), portal.above()).orElseThrow();
        helper.assertFalse(info.lying(), "upright");
        helper.assertValueEqual(2, info.width(), "width");
        helper.assertValueEqual(3, info.height(), "height");
        helper.assertValueEqual(6, info.blocks(), "portal blocks");
        helper.assertValueEqual(PortalColor.VANILLA.ordinal(), info.color(), "colour");
        helper.assertFalse(info.hasFixedLink(), "no fixed link");
        helper.assertTrue(PortalEditor.info(helper.getLevel(), portal.below()).isEmpty(), "frame block is no portal");
        helper.succeed();
    }

    @GameTest
    public void theEditorRecolorsOnlyWithTheStickInReach(GameTestHelper helper) {
        BlockPos portal = buildPortal(helper, 0, 1);
        ServerPlayer player = playerIn(helper, portal.offset(0, 0, -2));
        helper.assertFalse(PortalEditor.setColor(player, portal, PortalColor.BLUE.ordinal()), "no stick in hand");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PortalEditor.stick()));
        helper.assertFalse(PortalEditor.setColor(player, portal, 99), "unknown colour");
        helper.assertFalse(PortalEditor.setColor(player, portal.below(), PortalColor.BLUE.ordinal()), "frame block");
        helper.assertTrue(PortalEditor.setColor(player, portal, PortalColor.BLUE.ordinal()), "recoloured");
        assertPortalColor(helper, portal, 2, 3, PortalColor.BLUE);
        helper.assertValueEqual(1, player.getMainHandItem().getCount(), "the editor costs nothing");
        player.setPos(player.getX(), player.getY() + 40, player.getZ());
        helper.assertFalse(PortalEditor.setColor(player, portal, PortalColor.RED.ordinal()), "out of reach");
        assertPortalColor(helper, portal, 2, 3, PortalColor.BLUE);
        helper.succeed();
    }

    @GameTest
    public void theEditorChangesSurfaceAndParticlesOfTheWholePortal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos portal = buildPortal(helper, 0, 1);
        ServerPlayer player = playerIn(helper, portal.offset(0, 0, -2));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PortalEditor.stick()));
        helper.assertTrue(PortalStyles.particlesOf(level, portal).isEmpty(), "no own particles by default");
        helper.assertFalse(PortalEditor.setStyle(player, portal, 99, 0, PortalStyles.ORIGINAL), "unknown surface");
        helper.assertFalse(PortalEditor.setStyle(player, portal, 0, 0, 99), "unknown particle colour");
        helper.assertTrue(PortalEditor.setStyle(player, portal, PortalSurface.LAVA.ordinal(), PortalParticle.FLAME.ordinal(),
                PortalStyles.ORIGINAL), "lava with its preset");
        helper.assertValueEqual(PortalSurface.LAVA, PortalStyles.surfaceOf(level.getBlockState(portal.above(2))), "every block of the portal");
        helper.assertTrue(PortalStyles.particlesOf(level, portal).isEmpty(), "the preset in its original colour needs no entry");
        helper.assertTrue(PortalEditor.setStyle(player, portal, PortalSurface.LAVA.ordinal(), PortalParticle.SNOWFLAKE.ordinal(),
                PortalColor.BLUE.ordinal()), "own particles in blue");
        helper.assertValueEqual(PortalParticle.SNOWFLAKE, PortalStyles.particlesOf(level, portal.above()).orElseThrow().particleType(), "particle");
        helper.assertValueEqual(PortalColor.BLUE.ordinal(), PortalStyles.particlesOf(level, portal).orElseThrow().color(), "particle colour");
        helper.assertTrue(PortalEditor.setColor(player, portal, PortalColor.RED.ordinal()), "portal recoloured");
        helper.assertValueEqual(PortalColor.BLUE.ordinal(), PortalStyles.particlesOf(level, portal).orElseThrow().color(),
                "the particle colour stays when the portal colour changes");
        helper.assertTrue(level.getBlockState(portal).getBlock() instanceof NetherPortalBlock, "still a working portal");
        helper.succeed();
    }

    @GameTest
    public void travellingBetweenPortalsFacingDifferentWaysTurnsTheView(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos portal = buildPortal(helper, 0, 1);
        // Second portal along z (2 x 3 inner blocks).
        for (int dz = 0; dz <= 3; dz++) {
            for (int dy = 0; dy <= 4; dy++) {
                if (dz == 0 || dz == 3 || dy == 0 || dy == 4) {
                    helper.setBlock(6, 1 + dy, 1 + dz, Blocks.OBSIDIAN);
                }
            }
        }
        for (int dz = 1; dz <= 2; dz++) {
            for (int dy = 1; dy <= 3; dy++) {
                helper.setBlock(6, 1 + dy, 1 + dz, Blocks.NETHER_PORTAL.defaultBlockState().setValue(NetherPortalBlock.AXIS, Direction.Axis.Z));
            }
        }
        BlockPos other = helper.absolutePos(new BlockPos(6, 2, 2));
        Frequencies.set(level, portal, 77);
        Frequencies.set(level, other, 77);
        ServerPlayer player = playerIn(helper, portal);
        player.setYRot(180.0F);
        player.setDeltaMovement(0, 0, -0.2);
        TeleportTransition transition = Frequencies.travel(level, player, portal).orElseThrow().transition();
        helper.assertTrue(transition != null, "partner found");
        helper.assertValueEqual(-90.0F, transition.yRot(), "facing east, out of the opening");
        helper.assertTrue(transition.deltaMovement().x > 0.1 && Math.abs(transition.deltaMovement().z) < 1.0E-6, "moving east");
        helper.succeed();
    }

    @GameTest
    public void theSearchOnlyFindsPortalsOfTheSameColor(GameTestHelper helper) {
        BlockPos purple = buildPortal(helper, 0, 1);
        BlockPos red = buildPortal(helper, 0, 6);
        PortalColors.recolor(helper.getLevel(), red, PortalColor.RED);
        BlockPos center = purple.offset(1, 1, 0);
        ServerLevel level = helper.getLevel();
        PortalColors.startJourney(level.getBlockState(red));
        Optional<BlockPos> found;
        try {
            found = level.getPortalForcer().findClosestPortalPosition(center, false, level.getWorldBorder());
        } finally {
            PortalColors.endJourney();
        }
        helper.assertTrue(found.isPresent(), "a red portal was found");
        helper.assertValueEqual(PortalColor.RED, PortalColors.colorOf(level.getBlockState(found.get())), "found portal is red");
        Optional<BlockPos> vanilla = level.getPortalForcer().findClosestPortalPosition(center, false, level.getWorldBorder());
        helper.assertValueEqual(PortalColor.VANILLA, PortalColors.colorOf(level.getBlockState(vanilla.orElseThrow())),
                "a purple journey finds the purple portal");
        helper.succeed();
    }

    @GameTest
    public void dyeingALinkedPortalNeedsASecondClickAndRemovesTheLink(GameTestHelper helper) {
        BlockPos a = buildPortal(helper, 0, 1);
        BlockPos b = buildPortal(helper, 0, 6);
        ServerLevel level = helper.getLevel();
        FixedPortalLinks.linkIfFree(level, a, level, b);
        helper.assertTrue(FixedPortalLinks.isLinked(level, a), "linked");
        ServerPlayer player = playerIn(helper, a);
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("red_dye"), 4));
        useDye(helper, player, a);
        assertPortalColor(helper, a, 2, 3, PortalColor.VANILLA);
        helper.assertValueEqual(4, player.getMainHandItem().getCount(), "first click only warns");
        useDye(helper, player, a);
        assertPortalColor(helper, a, 2, 3, PortalColor.RED);
        helper.assertValueEqual(3, player.getMainHandItem().getCount(), "second click dyes");
        helper.assertFalse(FixedPortalLinks.isLinked(level, a), "link removed");
        helper.assertFalse(FixedPortalLinks.isLinked(level, b), "link into the partner removed too");
        helper.succeed();
    }

    @GameTest
    public void aFrequencyLinksTwoPortalsAndAllowsNoThird(GameTestHelper helper) {
        BlockPos a = buildPortal(helper, 0, 1);
        BlockPos b = buildPortal(helper, 0, 6);
        BlockPos c = buildPortal(helper, 0, 11);
        ServerLevel level = helper.getLevel();
        ServerPlayer player = playerIn(helper, a);
        helper.assertValueEqual(Frequencies.Result.SET, Frequencies.set(level, a, 4711), "first portal");
        TeleportTransition waiting = ((Portal) Blocks.NETHER_PORTAL).getPortalDestination(level, player, a);
        helper.assertTrue(waiting == null, "no counterpart: no teleport");
        helper.assertValueEqual(Frequencies.Result.SET, Frequencies.set(level, b.above(), 4711), "second portal");
        helper.assertValueEqual(Frequencies.Result.IN_USE, Frequencies.set(level, c, 4711), "no third portal");

        TeleportTransition toB = ((Portal) Blocks.NETHER_PORTAL).getPortalDestination(level, player, a);
        helper.assertTrue(toB != null && toB.newLevel() == level, "teleport within the same dimension");
        helper.assertTrue(Math.abs(toB.position().z() - (b.getZ() + 0.5)) < 1.0 && Math.abs(toB.position().y() - b.getY()) < 0.01,
                "arrives in portal B, not at the nether position: " + toB.position());

        helper.assertValueEqual(Frequencies.Result.CLEARED, Frequencies.set(level, a, -1), "code removed");
        helper.assertValueEqual(Frequencies.Result.SET, Frequencies.set(level, c, 4711), "now the third portal may use it");
        helper.succeed();
    }

    @GameTest
    public void aDestroyedPortalLosesItsFrequency(GameTestHelper helper) {
        BlockPos a = buildPortal(helper, 0, 1);
        BlockPos b = buildPortal(helper, 0, 6);
        ServerLevel level = helper.getLevel();
        Frequencies.set(level, a, 4712);
        Frequencies.set(level, b, 4712);
        helper.getLevel().setBlock(b.below(), Blocks.AIR.defaultBlockState(), 3);
        helper.assertTrue(Frequencies.of(level, a).flatMap(f -> Frequencies.partner(level, f)).isEmpty(), "partner gone with its portal");
        helper.succeed();
    }

    private static java.util.List<net.minecraft.world.entity.Display.TextDisplay> labelsNear(GameTestHelper helper, BlockPos portal) {
        return helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Display.TextDisplay.class,
                new net.minecraft.world.phys.AABB(portal).inflate(4), d -> d.entityTags().contains(PortalLabels.ENTITY_TAG));
    }

    @GameTest
    public void aNameTagFloatsInThePortalAndGoesWithIt(GameTestHelper helper) {
        BlockPos portal = buildPortal(helper, 0, 1);
        ServerLevel level = helper.getLevel();
        helper.assertFalse(PortalLabels.set(level, portal, "   ", PortalLabel.WHITE, 16, false) && PortalLabels.of(level, portal).isPresent(),
                "an empty name makes no tag");
        helper.assertTrue(PortalLabels.set(level, portal, "Village", PortalLabel.PORTAL, 16, false), "tag set");
        helper.assertValueEqual(1, labelsNear(helper, portal).size(), "one floating text");
        double y = labelsNear(helper, portal).get(0).getY();
        helper.assertTrue(y > portal.getY() && y < portal.getY() + 3, "in the middle of the portal");
        helper.assertTrue(PortalLabels.set(level, portal, "Village", PortalLabel.WHITE, 0, false), "only when aimed at");
        helper.assertValueEqual(0, labelsNear(helper, portal).size(), "no floating text when only aimed at");
        helper.assertTrue(PortalLabels.set(level, portal, "Village", PortalLabel.WHITE, 32, false), "visible again");
        helper.assertValueEqual(1, labelsNear(helper, portal).size(), "floating text again, still only one");
        level.setBlock(portal.below(), Blocks.AIR.defaultBlockState(), 3);
        PortalLabels.refresh(level.getServer());
        helper.assertTrue(PortalLabels.of(level, portal.above()).isEmpty(), "tag gone with the portal");
        helper.assertValueEqual(0, labelsNear(helper, portal).size(), "floating text gone with the portal");
        helper.succeed();
    }

    @GameTest
    public void aNameTagCanShowTheDestination(GameTestHelper helper) {
        BlockPos a = buildPortal(helper, 0, 1);
        BlockPos b = buildPortal(helper, 0, 6);
        ServerLevel level = helper.getLevel();
        PortalLabels.set(level, a, "", PortalLabel.WHITE, 16, true);
        LabelText toNether = PortalLabels.text(level, PortalLabels.of(level, a).orElseThrow());
        helper.assertTrue(toNether.arrow() && toNether.text().isEmpty(), "without frequency: the other dimension");
        helper.assertValueEqual("true_portals.editor.dimension.nether", toNether.dimension(), "overworld portal leads to the nether");
        Frequencies.set(level, a, 4713);
        Frequencies.set(level, b, 4713);
        PortalLabels.set(level, b, "Village", "red", 16, false);
        LabelText toB = PortalLabels.text(level, PortalLabels.of(level, a).orElseThrow());
        helper.assertValueEqual("Village", toB.text(), "with frequency: the counterpart's name");
        helper.assertValueEqual(0xFF0000, PortalLabels.text(level, PortalLabels.of(level, b).orElseThrow()).rgb(), "red text");
        helper.succeed();
    }

    @GameTest
    public void theEditorChangesTheFrameAndThePortalStaysOpen(GameTestHelper helper) {
        BlockPos portal = buildPortal(helper, 0, 1);
        ServerLevel level = helper.getLevel();
        ServerPlayer player = playerIn(helper, portal.offset(0, 0, -2));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PortalEditor.stick()));
        player.setGameMode(GameType.SURVIVAL);
        helper.assertValueEqual(PortalFrames.Result.NOT_ALLOWED, PortalEditor.setFrame(player, portal, "minecraft:glowstone"),
                "survival may not change the frame");
        player.setGameMode(GameType.CREATIVE);
        helper.assertValueEqual(PortalFrames.Result.NOT_ALLOWED, PortalEditor.setFrame(player, portal, "minecraft:sand"), "falling block");
        helper.assertValueEqual(PortalFrames.Result.NOT_ALLOWED, PortalEditor.setFrame(player, portal, "minecraft:chest"), "block entity");
        helper.assertValueEqual(PortalFrames.Result.CHANGED, PortalEditor.setFrame(player, portal, "minecraft:glowstone"), "glowstone frame");
        helper.assertTrue(level.getBlockState(portal.below()).is(Blocks.GLOWSTONE), "bottom frame is glowstone");
        helper.assertTrue(level.getBlockState(portal.offset(-1, 0, 0)).is(Blocks.GLOWSTONE), "side frame is glowstone");
        // A shape update from the glowstone frame must not close the portal (vanilla would: it is no obsidian).
        BlockState after = level.getBlockState(portal).updateShape(level, level, portal, Direction.DOWN, portal.below(),
                level.getBlockState(portal.below()), level.getRandom());
        helper.assertTrue(after.getBlock() instanceof NetherPortalBlock, "still open after a shape update");
        helper.assertValueEqual("minecraft:glowstone", PortalEditor.info(level, portal).orElseThrow().frameBlock(), "editor shows the frame");
        // Frame broken = portal gone (owner rule).
        level.setBlock(portal.below(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertFalse(level.getBlockState(portal.above()).getBlock() instanceof NetherPortalBlock, "closed after the frame broke");
        helper.succeed();
    }

    private static BlockPos placeControl(GameTestHelper helper, int x, int z) {
        BlockPos control = helper.absolutePos(new BlockPos(x, 1, z));
        helper.getLevel().setBlock(control, PortalDesigner.block().defaultBlockState().setValue(PortalControlBlock.FACING, Direction.NORTH),
                Block.UPDATE_ALL);
        return control;
    }

    private static BuildPortalPayload design(BlockPos control, PortalForm form, int w, int h, PortalOrientation orientation, PortalColor color,
                                             String frame) {
        return new BuildPortalPayload(control, BuildPortalPayload.BUILD, form.ordinal(), w, h, orientation.ordinal(), color.ordinal(), frame,
                "Gate", -1, 0, "minecraft:ender_eye", control, Direction.NORTH.get2DDataValue(), 0);
    }

    @GameTest
    public void theDesignerBuildsAPortalAtTheControlBlock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos control = placeControl(helper, 3, 2);
        ServerPlayer player = playerIn(helper, control.offset(0, 0, 3));
        player.setGameMode(GameType.SURVIVAL);
        helper.assertValueEqual(PortalBuilder.Result.INVALID, PortalDesigner.build(player,
                design(control, PortalForm.RECTANGLE, 2, 3, PortalOrientation.NORTH_SOUTH, PortalColor.RED, "minecraft:glowstone")),
                "survival cannot build directly");
        player.setGameMode(GameType.CREATIVE);
        helper.assertValueEqual(PortalBuilder.Result.BUILT, PortalDesigner.build(player,
                design(control, PortalForm.RECTANGLE, 2, 3, PortalOrientation.NORTH_SOUTH, PortalColor.RED, "minecraft:glowstone")),
                "built");
        helper.assertTrue(level.getBlockState(control).is(Blocks.GLOWSTONE), "the control block became the bottom frame");
        BlockState surface = level.getBlockState(control.above());
        helper.assertTrue(surface.getBlock() instanceof NetherPortalBlock, "portal above the control block");
        helper.assertValueEqual(Direction.Axis.X, surface.getValue(NetherPortalBlock.AXIS), "across the view direction");
        helper.assertValueEqual(PortalColor.RED, PortalColors.colorOf(surface), "red");
        helper.assertTrue(level.getBlockState(control.offset(1, 3, 0)).getBlock() instanceof NetherPortalBlock, "2 x 3");
        helper.assertTrue(level.getBlockState(control.offset(0, 4, 0)).is(Blocks.GLOWSTONE), "top frame");
        helper.assertValueEqual("Gate", PortalLabels.of(level, control.above()).orElseThrow().name(), "named");
        BlockState after = surface.updateShape(level, level, control.above(), Direction.DOWN, control, level.getBlockState(control), level.getRandom());
        helper.assertTrue(after.getBlock() instanceof NetherPortalBlock, "stays open after a shape update");
        helper.succeed();
    }

    @GameTest
    public void theDesignerOverwritesNothing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos control = placeControl(helper, 3, 2);
        level.setBlock(control.offset(0, 2, 0), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        ServerPlayer player = playerIn(helper, control.offset(0, 0, 3));
        player.setGameMode(GameType.CREATIVE);
        helper.assertValueEqual(PortalBuilder.Result.BLOCKED, PortalDesigner.build(player,
                design(control, PortalForm.RECTANGLE, 2, 3, PortalOrientation.NORTH_SOUTH, PortalColor.VANILLA, "minecraft:obsidian")),
                "space taken");
        helper.assertTrue(level.getBlockState(control).is(PortalDesigner.block()), "nothing changed");
        helper.assertTrue(level.getBlockState(control.offset(0, 2, 0)).is(Blocks.STONE), "stone untouched");
        helper.succeed();
    }

    @GameTest
    public void anObsidianArchFromTheDesignerStaysOpen(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos control = placeControl(helper, 4, 2);
        ServerPlayer player = playerIn(helper, control.offset(0, 0, 3));
        player.setGameMode(GameType.CREATIVE);
        helper.assertValueEqual(PortalBuilder.Result.BUILT, PortalDesigner.build(player,
                design(control, PortalForm.ARCH, 3, 4, PortalOrientation.NORTH_SOUTH, PortalColor.VANILLA, "minecraft:obsidian")),
                "arch built");
        BlockPos inside = control.above();
        BlockState surface = level.getBlockState(inside);
        BlockState after = surface.updateShape(level, level, inside, Direction.DOWN, control, level.getBlockState(control), level.getRandom());
        helper.assertTrue(after.getBlock() instanceof NetherPortalBlock, "a designed obsidian arch stays open (free shapes are off)");
        helper.succeed();
    }

    @GameTest
    public void theDesignerBuildsALyingPortal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos control = placeControl(helper, 3, 5);
        ServerPlayer player = playerIn(helper, control.offset(0, 0, 2));
        player.setGameMode(GameType.CREATIVE);
        helper.assertValueEqual(PortalBuilder.Result.BUILT, PortalDesigner.build(player,
                design(control, PortalForm.RECTANGLE, 2, 2, PortalOrientation.LYING, PortalColor.CYAN, "minecraft:obsidian")),
                "lying built");
        helper.assertTrue(net.mavenmc.portals.lying.LyingPortals.is(level.getBlockState(control.north())), "lying portal north of the block");
        helper.assertTrue(net.mavenmc.portals.lying.LyingPortals.is(level.getBlockState(control.north(2).east())), "2 x 2");
        helper.succeed();
    }

    private static BuildPortalPayload blueprint(BlockPos control) {
        return blueprint(control, Ignition.FIRE, "minecraft:flint_and_steel");
    }

    /** A 2 x 3 blueprint placed one block north of the control block (the preview spot the player confirmed). */
    private static BuildPortalPayload blueprint(BlockPos control, Ignition ignition, String item) {
        return new BuildPortalPayload(control, BuildPortalPayload.BLUEPRINT, PortalForm.RECTANGLE.ordinal(), 2, 3,
                PortalOrientation.NORTH_SOUTH.ordinal(), PortalColor.BLUE.ordinal(), "minecraft:glowstone", "Camp", -1,
                ignition.ordinal(), item, control.north(), Direction.NORTH.get2DDataValue(),
                PortalStyles.pack(PortalSurface.WATER, PortalParticle.SPLASH, PortalStyles.ORIGINAL));
    }

    private static void buildFrame(ServerLevel level, BlockPos control) {
        for (BlockPos pos : Blueprints.at(level, control).orElseThrow().plan().frame()) {
            level.setBlock(pos, Blocks.GLOWSTONE.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    @GameTest
    public void aBlueprintIsBuiltBlockByBlockAndLit(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos control = placeControl(helper, 3, 2);
        BlockPos inside = control.north().above();
        ServerPlayer player = playerIn(helper, control.offset(0, 0, 3));
        player.setGameMode(GameType.SURVIVAL);
        helper.assertValueEqual(Blueprints.Result.PLACED, PortalDesigner.blueprint(player, blueprint(control)), "survival places a blueprint");
        // 2 x 3 rectangle: 4 x 5 frame ring = 14 frame blocks to set (the control block stays outside).
        helper.assertValueEqual(14, Blueprints.progress(level, Blueprints.at(level, control).orElseThrow())[1], "frame blocks to set");
        helper.assertValueEqual(0, Blueprints.progress(level, Blueprints.at(level, control).orElseThrow())[0], "none set yet");
        level.setBlock(inside, Blocks.FIRE.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertFalse(level.getBlockState(inside).getBlock() instanceof NetherPortalBlock, "an unfinished frame does not open");
        level.setBlock(inside, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        buildFrame(level, control);
        helper.assertValueEqual(14, Blueprints.progress(level, Blueprints.at(level, control).orElseThrow())[0], "all set");
        level.setBlock(inside, Blocks.FIRE.defaultBlockState(), Block.UPDATE_ALL);
        BlockState surface = level.getBlockState(inside);
        helper.assertTrue(surface.getBlock() instanceof NetherPortalBlock, "lit: the portal opened");
        helper.assertValueEqual(PortalColor.BLUE, PortalColors.colorOf(surface), "blueprint colour");
        helper.assertTrue(level.getBlockState(control).isAir(), "the control block disappears with the finished portal");
        helper.assertTrue(Blueprints.at(level, control).isEmpty(), "blueprint done");
        helper.assertValueEqual("Camp", PortalLabels.of(level, inside).orElseThrow().name(), "named");
        helper.succeed();
    }

    @GameTest
    public void aBlueprintIsNotPlacedOnTheControlBlockOrFarAway(GameTestHelper helper) {
        BlockPos control = placeControl(helper, 3, 2);
        ServerPlayer player = playerIn(helper, control.offset(0, 0, 3));
        BuildPortalPayload onControl = new BuildPortalPayload(control, BuildPortalPayload.BLUEPRINT, PortalForm.RECTANGLE.ordinal(), 2, 3,
                PortalOrientation.NORTH_SOUTH.ordinal(), 0, "minecraft:glowstone", "", -1, 0, "minecraft:flint_and_steel", control,
                Direction.NORTH.get2DDataValue(), 0);
        helper.assertValueEqual(Blueprints.Result.BLOCKED, PortalDesigner.blueprint(player, onControl), "not over the control block");
        helper.succeed();
    }

    @GameTest
    public void rightClickingABlueprintBlockSetsItExactlyThere(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos control = placeControl(helper, 3, 2);
        ServerPlayer player = playerIn(helper, control.offset(0, 0, 3));
        player.setGameMode(GameType.SURVIVAL);
        PortalDesigner.blueprint(player, blueprint(control));
        BlockPos right = control.north().offset(-1, 1, 0);
        BlockPos wrong = control.north().offset(-1, 2, 0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLOWSTONE, 2));
        helper.assertValueEqual(Blueprints.GhostResult.PLACED, Blueprints.placeGhost(player, right, InteractionHand.MAIN_HAND), "right block");
        helper.assertTrue(level.getBlockState(right).is(Blocks.GLOWSTONE), "set in its cell");
        helper.assertValueEqual(1, player.getMainHandItem().getCount(), "one used up");
        helper.assertValueEqual(Blueprints.GhostResult.INVALID, Blueprints.placeGhost(player, right, InteractionHand.MAIN_HAND), "cell taken");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT));
        helper.assertValueEqual(Blueprints.GhostResult.WRONG_BLOCK_PLACED, Blueprints.placeGhost(player, wrong, InteractionHand.MAIN_HAND),
                "a wrong block can be set anyway");
        helper.assertTrue(level.getBlockState(wrong).is(Blocks.DIRT), "dirt set");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLOWSTONE));
        helper.assertValueEqual(Blueprints.GhostResult.INVALID, Blueprints.placeGhost(player, control.above(5), InteractionHand.MAIN_HAND),
                "not a blueprint block");
        helper.succeed();
    }

    @GameTest
    public void aBlueprintCanBeFinishedInCreativeOrCancelled(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos control = placeControl(helper, 3, 2);
        ServerPlayer player = playerIn(helper, control.offset(0, 0, 3));
        player.setGameMode(GameType.SURVIVAL);
        PortalDesigner.blueprint(player, blueprint(control));
        helper.assertValueEqual(Blueprints.Result.INVALID, PortalDesigner.blueprintAction(player, control, BuildPortalPayload.FINISH),
                "survival cannot finish now");
        helper.assertValueEqual(Blueprints.Result.CANCELLED, PortalDesigner.blueprintAction(player, control, BuildPortalPayload.CANCEL),
                "cancelled");
        helper.assertTrue(Blueprints.at(level, control).isEmpty(), "gone after cancelling");
        PortalDesigner.blueprint(player, blueprint(control));
        player.setGameMode(GameType.CREATIVE);
        helper.assertValueEqual(Blueprints.Result.FINISHED, PortalDesigner.blueprintAction(player, control, BuildPortalPayload.FINISH),
                "finished now");
        helper.assertTrue(level.getBlockState(control.north().above()).getBlock() instanceof NetherPortalBlock, "portal open");
        helper.assertTrue(level.getBlockState(control.north().offset(-1, 1, 0)).is(Blocks.GLOWSTONE), "frame set");
        helper.assertValueEqual(PortalSurface.WATER, PortalStyles.surfaceOf(level.getBlockState(control.north().above())), "water surface");
        helper.assertTrue(level.getBlockState(control).isAir(), "control block gone after the portal is finished");
        helper.succeed();
    }

    @GameTest
    public void anItemBlueprintOpensWithItsItemAndUsesItUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos control = placeControl(helper, 3, 2);
        BlockPos inside = control.north().above();
        ServerPlayer player = playerIn(helper, control.offset(0, 0, 3));
        player.setGameMode(GameType.SURVIVAL);
        PortalDesigner.blueprint(player, blueprint(control, Ignition.ITEM, "minecraft:ender_eye"));
        buildFrame(level, control);
        level.setBlock(inside, Blocks.FIRE.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertFalse(level.getBlockState(inside).getBlock() instanceof NetherPortalBlock, "fire does not open an item blueprint");
        level.setBlock(inside, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        BlockPos frameBlock = control.north();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(frameBlock), Direction.UP, frameBlock, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("diamond"), 1));
        helper.assertValueEqual(InteractionResult.PASS, Blueprints.useItem(player, level, InteractionHand.MAIN_HAND, hit), "wrong item");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("ender_eye"), 2));
        helper.assertTrue(Blueprints.useItem(player, level, InteractionHand.MAIN_HAND, hit).consumesAction(), "ender eye opens it");
        helper.assertTrue(level.getBlockState(inside).getBlock() instanceof NetherPortalBlock, "open");
        helper.assertValueEqual(1, player.getMainHandItem().getCount(), "one ender eye used up");
        helper.succeed();
    }

    @GameTest
    public void aLiquidBlueprintEmptiesTheBucket(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos control = placeControl(helper, 3, 2);
        ServerPlayer player = playerIn(helper, control.offset(0, 0, 3));
        player.setGameMode(GameType.SURVIVAL);
        helper.assertValueEqual(Blueprints.Result.INVALID, PortalDesigner.blueprint(player,
                blueprint(control, Ignition.ITEM, "minecraft:dirt")), "only the agreed ignition items");
        PortalDesigner.blueprint(player, blueprint(control, Ignition.LIQUID, "minecraft:water_bucket"));
        buildFrame(level, control);
        BlockPos frameBlock = control.north();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(frameBlock), Direction.UP, frameBlock, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("lava_bucket")));
        helper.assertValueEqual(InteractionResult.PASS, Blueprints.useItem(player, level, InteractionHand.MAIN_HAND, hit), "wrong liquid");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("water_bucket")));
        helper.assertTrue(Blueprints.useItem(player, level, InteractionHand.MAIN_HAND, hit).consumesAction(), "water opens it");
        helper.assertTrue(level.getBlockState(control.north().above()).getBlock() instanceof NetherPortalBlock, "open");
        helper.assertTrue(player.getMainHandItem().is(item("bucket")), "empty bucket");
        helper.succeed();
    }

    @GameTest
    public void anAutomaticBlueprintOpensWithTheLastFrameBlock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos control = placeControl(helper, 3, 2);
        ServerPlayer player = playerIn(helper, control.offset(0, 0, 3));
        player.setGameMode(GameType.SURVIVAL);
        PortalDesigner.blueprint(player, blueprint(control, Ignition.AUTOMATIC, "minecraft:flint_and_steel"));
        Blueprints.sync(level.getServer());
        helper.assertFalse(level.getBlockState(control.north().above()).getBlock() instanceof NetherPortalBlock, "not yet");
        buildFrame(level, control);
        Blueprints.sync(level.getServer());
        helper.assertTrue(level.getBlockState(control.north().above()).getBlock() instanceof NetherPortalBlock, "opened by itself");
        helper.succeed();
    }

    @GameTest
    public void aPlacePortalTakesYouToItsCoordinates(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos portal = buildPortal(helper, 0, 1);
        ServerPlayer player = playerIn(helper, portal.offset(0, 0, -2));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PortalEditor.stick()));
        Target place = new Target("", "minecraft:the_nether", 10, 80, -20, 90.0F, false);
        player.setGameMode(GameType.SURVIVAL);
        helper.assertFalse(PortalEditor.setDestination(player, portal, DestinationMode.POSITION.ordinal(), List.of(place)),
                "survival cannot set coordinates");
        player.setGameMode(GameType.CREATIVE);
        Frequencies.set(level, portal, 4714);
        helper.assertTrue(PortalEditor.setDestination(player, portal, DestinationMode.POSITION.ordinal(), List.of(place)), "place set");
        helper.assertTrue(Frequencies.of(level, portal).isEmpty(), "a place replaces the frequency");
        helper.assertValueEqual(DestinationMode.POSITION, Destinations.mode(level, portal), "mode");
        TeleportTransition travel = ((Portal) Blocks.NETHER_PORTAL).getPortalDestination(level, player, portal);
        helper.assertTrue(travel != null && travel.newLevel().dimension() == Level.NETHER, "to the nether");
        helper.assertTrue(Math.abs(travel.position().x() - 10.5) < 0.01 && Math.abs(travel.position().y() - 80) < 0.01, "to the coordinates");
        helper.assertTrue(PortalEditor.setDestination(player, portal, DestinationMode.STANDARD.ordinal(), List.of()), "back to standard");
        helper.assertValueEqual(DestinationMode.STANDARD, Destinations.mode(level, portal), "standard again");
        helper.succeed();
    }

    @GameTest
    public void aHubOffersItsTargetsAndTakesYouToThePickedOne(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos hub = buildPortal(helper, 0, 1);
        BlockPos target = buildPortal(helper, 0, 6);
        PortalLabels.set(level, target, "Market", PortalLabel.WHITE, 16, false);
        ServerPlayer player = playerIn(helper, hub);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PortalEditor.stick()));
        player.setGameMode(GameType.SURVIVAL);
        Target market = Destinations.namedPortals(level.getServer()).stream().filter(t -> t.name().equals("Market")).findFirst().orElseThrow();
        helper.assertTrue(PortalEditor.setDestination(player, hub, DestinationMode.NETWORK.ordinal(), List.of(market)),
                "survival may build a hub with portals");
        TeleportTransition none = ((Portal) Blocks.NETHER_PORTAL).getPortalDestination(level, player, hub);
        helper.assertTrue(none == null, "a hub takes nobody by itself");
        helper.assertFalse(Destinations.select(player, hub, 5), "unknown target");
        helper.assertTrue(Destinations.select(player, hub, 0), "picked");
        helper.assertTrue(Math.abs(player.getZ() - (target.getZ() + 0.5)) < 1.0 && Math.abs(player.getY() - target.getY()) < 0.01,
                "arrived in the Market portal: " + player.position());
        helper.succeed();
    }
}
