package net.mavenmc.portals.editor;

import java.util.Optional;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.color.PortalColors;
import net.mavenmc.portals.config.PortalsConfig;
import net.mavenmc.portals.link.FixedLink;
import net.mavenmc.portals.link.FixedPortalLinks;
import net.mavenmc.portals.link.PortalBox;
import net.mavenmc.portals.lying.LyingPortals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Portal editor, server side (TP8a): the Portal Stick item, the editor's network messages and their checks. Everyone
 * may edit every portal for now; a new colour removes the portal's fixed links after a warning in the editor (owner decision 2026-12-11; owners and permissions come with the editor's
 * "Permissions" category); changes in the editor are free.
 */
public final class PortalEditor {
    public static final ResourceKey<Item> STICK_KEY = ResourceKey.create(Registries.ITEM, TruePortals.id("portal_stick"));
    private static Item stick;

    private PortalEditor() {
    }

    public static void register() {
        stick = Registry.register(BuiltInRegistries.ITEM, STICK_KEY,
                new PortalStickItem(new Item.Properties().stacksTo(1).setId(STICK_KEY)));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> output.accept(stick));
        PayloadTypeRegistry.clientboundPlay().register(PortalInfoPayload.TYPE, PortalInfoPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SetPortalColorPayload.TYPE, SetPortalColorPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SetPortalColorPayload.TYPE,
                (payload, context) -> setColor(context.player(), payload.pos(), payload.color()));
    }

    public static Item stick() {
        return stick;
    }

    /** Sends the portal's data to the player, whose client then opens (or refreshes) the editor. */
    public static void open(ServerPlayer player, BlockPos pos) {
        Optional<PortalInfoPayload> info = info(player.level(), pos);
        if (info.isPresent() && ServerPlayNetworking.canSend(player, PortalInfoPayload.TYPE)) {
            ServerPlayNetworking.send(player, info.get());
        }
    }

    /**
     * The editor picked a colour. Checked like a block interaction: the player holds the Portal Stick, the block is in
     * reach and loaded and is a portal. Returns whether the portal was recoloured.
     */
    public static boolean setColor(ServerPlayer player, BlockPos pos, int colorIndex) {
        ServerLevel level = player.level();
        if (colorIndex < 0 || colorIndex >= PortalColor.values().length || !holdsStick(player) || !level.isLoaded(pos)
                || !player.isWithinBlockInteractionRange(pos, 1.0)
                || !(level.getBlockState(pos).getBlock() instanceof NetherPortalBlock)) {
            return false;
        }
        PortalColors.recolorAndUnlink(level, pos, PortalColor.values()[colorIndex]);
        open(player, pos);
        return true;
    }

    private static boolean holdsStick(ServerPlayer player) {
        return player.getItemInHand(InteractionHand.MAIN_HAND).is(stick) || player.getItemInHand(InteractionHand.OFF_HAND).is(stick);
    }

    /** What the editor shows about the portal at {@code pos}; empty if there is no portal. */
    public static Optional<PortalInfoPayload> info(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof NetherPortalBlock)) {
            return Optional.empty();
        }
        Block block = state.getBlock();
        Optional<PortalBox> found = PortalBox.find((x, y, z) -> level.getBlockState(new BlockPos(x, y, z)).is(block),
                pos.getX(), pos.getY(), pos.getZ());
        if (found.isEmpty()) {
            return Optional.empty();
        }
        PortalBox box = found.get();
        boolean lying = LyingPortals.is(state);
        int sizeX = box.maxX() - box.minX() + 1;
        int sizeY = box.maxY() - box.minY() + 1;
        int sizeZ = box.maxZ() - box.minZ() + 1;
        int width = lying ? sizeX : Math.max(sizeX, sizeZ);
        int height = lying ? sizeZ : sizeY;
        int blocks = 0;
        for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            if (level.getBlockState(p).is(block)) {
                blocks++;
            }
        }
        PortalsConfig config = TruePortals.config();
        Optional<FixedLink> link = lying ? Optional.empty() : FixedPortalLinks.linkOf(level, pos);
        String targetDimension = link.map(FixedLink::targetDimension).orElse("");
        BlockPos target = link.map(l -> BlockPos.of(l.targetPos())).orElse(BlockPos.ZERO);
        boolean works = link.map(l -> FixedPortalLinks.works(level.getServer(), l)).orElse(false);
        boolean linked = !lying && FixedPortalLinks.isLinked(level, pos);
        return Optional.of(new PortalInfoPayload(pos.immutable(), level.dimension().identifier().toString(), lying, width, height,
                blocks, PortalColors.colorOf(state).ordinal(), config.smartReturn(), config.fixedLinks(), targetDimension, target,
                works, linked));
    }
}
