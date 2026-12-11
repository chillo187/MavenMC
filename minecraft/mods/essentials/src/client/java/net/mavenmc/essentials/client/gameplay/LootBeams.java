package net.mavenmc.essentials.client.gameplay;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.config.GameplaySettings;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Loot beams (package G3, as Loot Beams): a thin beacon beam above dropped items in the colour of their name (or
 * rarity). Client only. Ordinary items get none unless set so; named items always do.
 */
public final class LootBeams {
    private static final float SOLID_RADIUS = 0.04F;
    private static final float GLOW_RADIUS = 0.07F;

    private LootBeams() {
    }

    /** The beam colour of a dropped item, or 0 for none. */
    public static int color(ItemEntity entity) {
        GameplaySettings settings = TrueEssentialsClient.CONFIG.get().gameplay();
        ItemStack stack = entity.getItem();
        if (!settings.lootBeams() || stack.isEmpty()) {
            return 0;
        }
        TextColor named = stack.getStyledHoverName().getStyle().getColor();
        boolean hasName = stack.getCustomName() != null;
        if (!hasName && stack.getRarity().ordinal() < settings.lootBeamRarity().ordinal()) {
            return 0;
        }
        if (named != null) {
            return 0xFF000000 | named.getValue();
        }
        TextColor rarity = Style.EMPTY.applyFormat(stack.getRarity().color()).getColor();
        return 0xFF000000 | (rarity == null ? 0xFFFFFF : rarity.getValue());
    }

    /** Draws the beam; the pose stack stands at the item. */
    public static void submit(int color, float age, PoseStack poseStack, SubmitNodeCollector collector) {
        int height = TrueEssentialsClient.CONFIG.get().gameplay().lootBeamHeight();
        poseStack.pushPose();
        // Vanilla's beam is drawn around the middle of a block (0.5, 0.5).
        poseStack.translate(-0.5F, 0.0F, -0.5F);
        BeaconRenderer.submitBeaconBeam(poseStack, collector, BeaconRenderer.BEAM_LOCATION, 1.0F, age, 0, height, color,
                SOLID_RADIUS, GLOW_RADIUS);
        poseStack.popPose();
    }
}
