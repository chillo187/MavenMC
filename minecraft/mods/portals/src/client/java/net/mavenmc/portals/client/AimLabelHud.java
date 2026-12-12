package net.mavenmc.portals.client;

import java.util.List;
import net.mavenmc.portals.label.AimLabelsPayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Name tags "only when aimed at" (TP8c): while the crosshair is on such a portal, its tag is drawn under the crosshair.
 * The server sends the tags of the player's dimension ({@link AimLabelsPayload}).
 */
public final class AimLabelHud {
    private static List<AimLabelsPayload.Entry> labels = List.of();

    private AimLabelHud() {
    }

    public static void accept(AimLabelsPayload payload) {
        labels = List.copyOf(payload.labels());
    }

    public static void clear() {
        labels = List.of();
    }

    public static void extract(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (labels.isEmpty() || !(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockPos pos = hit.getBlockPos();
        for (AimLabelsPayload.Entry entry : labels) {
            var b = entry.box();
            if (pos.getX() >= b.minX() && pos.getX() <= b.maxX() && pos.getY() >= b.minY() && pos.getY() <= b.maxY()
                    && pos.getZ() >= b.minZ() && pos.getZ() <= b.maxZ()) {
                graphics.centeredText(minecraft.font, entry.text().component(), graphics.guiWidth() / 2, graphics.guiHeight() / 2 + 10,
                        0xFFFFFFFF);
                return;
            }
        }
    }
}
