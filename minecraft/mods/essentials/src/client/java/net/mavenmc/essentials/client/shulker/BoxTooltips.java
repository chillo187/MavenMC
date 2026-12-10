package net.mavenmc.essentials.client.shulker;

import java.util.Optional;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.mavenmc.essentials.shulker.BoxContents;
import net.mavenmc.essentials.shulker.BoxKind;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ShulkerBoxBlock;

/** The slot grid in the tooltip of boxes; vanilla's text list of the contents is left out then. */
public final class BoxTooltips {
    /** Undyed shulker box (purple) and ender chest (dark teal). */
    private static final int SHULKER_TINT = 0xFF8C5E8C;
    private static final int ENDER_CHEST_TINT = 0xFF1C5250;
    private static final float FULL_BAR = 1.0F;

    private BoxTooltips() {
    }

    public static void register() {
        ClientTooltipComponentCallback.EVENT.register(data -> data instanceof BoxTooltip box ? new ClientBoxTooltip(box) : null);
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            if (BoxClient.settings().boxPreview() && BoxClient.kind(stack) == BoxKind.SHULKER) {
                lines.removeIf(line -> line.getContents() instanceof TranslatableContents text
                        && (text.getKey().equals("item.container.item_count") || text.getKey().equals("item.container.more_items")));
            }
        });
    }

    /** The tooltip image of a box, or null to keep the item's own. */
    public static Optional<TooltipComponent> image(ItemStack stack) {
        if (!BoxClient.settings().boxPreview()) {
            return null;
        }
        NonNullList<ItemStack> items = BoxClient.contents(stack);
        if (items == null) {
            return null;
        }
        return Optional.of(new BoxTooltip(items, tint(stack), BoxSelection.of(stack)));
    }

    private static int tint(ItemStack stack) {
        if (stack.getItem() instanceof BlockItem block && block.getBlock() instanceof ShulkerBoxBlock shulker) {
            DyeColor color = shulker.getColor();
            return color == null ? SHULKER_TINT : 0xFF000000 | color.getTextureDiffuseColor();
        }
        return ENDER_CHEST_TINT;
    }

    /** Whether a fill bar is shown: shulker boxes with something inside. */
    public static boolean barVisible(ItemStack stack) {
        return BoxClient.settings().boxFillBar() && BoxKind.of(stack) == BoxKind.SHULKER && fullness(stack) > 0;
    }

    public static int barWidth(ItemStack stack) {
        return Math.max(1, Math.min(13, Math.round(13 * fullness(stack))));
    }

    /** Blue like the bundle bar, red when full. */
    public static int barColor(ItemStack stack) {
        return fullness(stack) >= FULL_BAR ? 0xFF5555 : 0x7086FF;
    }

    private static float fullness(ItemStack stack) {
        return BoxContents.fullness(BoxContents.ofShulker(stack));
    }
}
