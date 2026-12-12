package net.mavenmc.portals.client;

import java.util.List;
import net.mavenmc.portals.label.AimLabelsPayload;
import net.mavenmc.portals.label.PortalLabels;
import net.mavenmc.portals.link.PortalBox;
import net.mavenmc.portals.mixin.DisplayAccessor;
import net.mavenmc.portals.mixin.TextDisplayAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Name tags "only when aimed at" (TP8c, owner feedback 2026-12-12): while the crosshair is on such a portal, its tag is
 * shown at the same place as a floating tag (above the portal's middle, like an entity's name tag) – a text display that
 * exists only on this client. The server sends the tags of the player's dimension ({@link AimLabelsPayload}).
 */
public final class AimLabelHud {
    /** Fixed id far away from the ids the server gives out. */
    private static final int ENTITY_ID = -1_437_000_001;
    private static List<AimLabelsPayload.Entry> labels = List.of();
    private static AimLabelsPayload.Entry shown;
    private static Display.TextDisplay display;

    private AimLabelHud() {
    }

    public static void accept(AimLabelsPayload payload) {
        labels = List.copyOf(payload.labels());
        hide();
    }

    public static void clear() {
        labels = List.of();
        hide();
        display = null;
    }

    /** Every client tick: shows the tag of the aimed portal, hides it otherwise. */
    public static void tick(Minecraft minecraft) {
        AimLabelsPayload.Entry aimed = aimed(minecraft);
        if (aimed == shown) {
            return;
        }
        hide();
        if (aimed == null || minecraft.level == null) {
            return;
        }
        ClientLevel level = minecraft.level;
        Display.TextDisplay text = new Display.TextDisplay(EntityTypes.TEXT_DISPLAY, level);
        text.setId(ENTITY_ID);
        text.setPos(PortalLabels.position(aimed.box(), aimed.lying()));
        ((DisplayAccessor) text).truePortals$setBillboard(Display.BillboardConstraints.CENTER);
        ((TextDisplayAccessor) text).truePortals$setText(aimed.text().component());
        ((TextDisplayAccessor) text).truePortals$setBackgroundColor(0);
        ((TextDisplayAccessor) text).truePortals$setFlags((byte) (Display.TextDisplay.FLAG_SHADOW | Display.TextDisplay.FLAG_SEE_THROUGH));
        level.addEntity(text);
        display = text;
        shown = aimed;
    }

    private static void hide() {
        Minecraft minecraft = Minecraft.getInstance();
        if (display != null && minecraft.level != null && display.level() == minecraft.level) {
            minecraft.level.removeEntity(ENTITY_ID, Entity.RemovalReason.DISCARDED);
        }
        display = null;
        shown = null;
    }

    private static AimLabelsPayload.Entry aimed(Minecraft minecraft) {
        if (labels.isEmpty() || !(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        BlockPos pos = hit.getBlockPos();
        for (AimLabelsPayload.Entry entry : labels) {
            PortalBox b = entry.box();
            if (pos.getX() >= b.minX() && pos.getX() <= b.maxX() && pos.getY() >= b.minY() && pos.getY() <= b.maxY()
                    && pos.getZ() >= b.minZ() && pos.getZ() <= b.maxZ()) {
                return entry;
            }
        }
        return null;
    }
}
