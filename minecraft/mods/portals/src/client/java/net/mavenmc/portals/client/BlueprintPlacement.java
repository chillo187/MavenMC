package net.mavenmc.portals.client;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.color.PortalColors;
import net.mavenmc.portals.design.BuildPortalPayload;
import net.mavenmc.portals.design.PortalBuilder;
import net.mavenmc.portals.design.PortalForm;
import net.mavenmc.portals.design.PortalOrientation;
import net.mavenmc.portals.lying.LyingPortals;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Placement preview of a blueprint (TP8g, owner feedback 2026-12-12): after "Place blueprint" the designed portal – frame
 * and surface – follows the cursor as a see-through preview; right-click confirms the spot, left-click cancels. Only
 * then the server places the blueprint (and checks the spot again).
 */
final class BlueprintPlacement {
    private static BuildPortalPayload design;

    private BlueprintPlacement() {
    }

    static void start(BuildPortalPayload payload) {
        design = payload;
    }

    static boolean active() {
        return design != null;
    }

    static void cancel() {
        design = null;
    }

    /** Where the preview stands now (middle of the bottom frame) and which way it faces; null without a target block. */
    private static BlockPos anchor(Minecraft minecraft) {
        if (!(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        return hit.getBlockPos().relative(hit.getDirection());
    }

    private static Direction facing(Minecraft minecraft) {
        return minecraft.player == null ? Direction.NORTH : minecraft.player.getDirection();
    }

    /** Called every client tick: right-click confirms, left-click cancels. */
    static void tick(Minecraft minecraft) {
        if (design == null) {
            return;
        }
        if (minecraft.player == null || minecraft.gui.screen() != null) {
            return;
        }
        while (minecraft.options.keyAttack.consumeClick()) {
            cancel();
            return;
        }
        while (minecraft.options.keyUse.consumeClick()) {
            BlockPos anchor = anchor(minecraft);
            if (anchor != null) {
                BuildPortalPayload d = design;
                ClientPlayNetworking.send(new BuildPortalPayload(d.control(), BuildPortalPayload.BLUEPRINT, d.form(), d.width(), d.height(),
                        d.orientation(), d.color(), d.frame(), d.name(), d.frequency(), d.ignition(), d.item(), anchor,
                        facing(minecraft).get2DDataValue()));
                cancel();
                return;
            }
        }
    }

    /** The preview ghosts: frame blocks and portal surface of the design at the cursor. */
    static List<GhostRenderer.Ghost> preview(Minecraft minecraft) {
        BuildPortalPayload d = design;
        BlockPos anchor = d == null ? null : anchor(minecraft);
        if (anchor == null) {
            return List.of();
        }
        PortalOrientation orientation = PortalOrientation.values()[Math.floorMod(d.orientation(), PortalOrientation.values().length)];
        PortalBuilder.Plan plan = PortalBuilder.plan(anchor, facing(minecraft), PortalForm.values()[Math.floorMod(d.form(), PortalForm.values().length)], d.width(), d.height(), orientation);
        Identifier id = Identifier.tryParse(d.frame());
        Block frame = id == null ? Blocks.OBSIDIAN : BuiltInRegistries.BLOCK.getValue(id);
        BlockState surface = orientation == PortalOrientation.LYING
                ? LyingPortals.block().defaultBlockState()
                : Blocks.NETHER_PORTAL.defaultBlockState().setValue(NetherPortalBlock.AXIS,
                        orientation == PortalOrientation.NORTH_SOUTH ? Direction.Axis.X : Direction.Axis.Z);
        surface = surface.setValue(PortalColors.COLOR, PortalColor.values()[Math.floorMod(d.color(), PortalColor.values().length)]);
        List<GhostRenderer.Ghost> ghosts = new ArrayList<>();
        for (BlockPos pos : plan.frame()) {
            ghosts.add(new GhostRenderer.Ghost(pos, frame.defaultBlockState(), 0xFFFFFF, 0.6F));
        }
        for (BlockPos pos : plan.portal()) {
            ghosts.add(new GhostRenderer.Ghost(pos, surface, 0xFFFFFF, 0.45F));
        }
        return ghosts;
    }

    /** Hint while placing. */
    static void hud(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        if (design == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Component hint = Component.translatable("true_portals.designer.placing");
        graphics.centeredText(minecraft.font, hint, graphics.guiWidth() / 2, graphics.guiHeight() - 72, 0xFFFFFFFF);
    }
}
