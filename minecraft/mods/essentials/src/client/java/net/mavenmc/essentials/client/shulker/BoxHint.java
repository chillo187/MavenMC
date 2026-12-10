package net.mavenmc.essentials.client.shulker;

import net.mavenmc.essentials.TrueEssentials;
import net.mavenmc.essentials.shulker.BoxContents;
import net.mavenmc.essentials.shulker.BoxKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** A small plus on boxes the held item fits into: gold if the box already has that item, white otherwise. */
public final class BoxHint {
    private static final Identifier PLUS = TrueEssentials.id("shulker/plus");
    private static final int SIZE = 7;

    private BoxHint() {
    }

    public static void draw(GuiGraphicsExtractor graphics, Slot slot) {
        var player = Minecraft.getInstance().player;
        if (player == null || !BoxClient.settings().boxInsertHint() || !BoxClient.settings().boxClicks()) {
            return;
        }
        ItemStack carried = player.containerMenu.getCarried();
        ItemStack box = slot.getItem();
        BoxKind kind = carried.isEmpty() ? BoxKind.NONE : BoxClient.kind(box);
        if (kind == BoxKind.NONE || ItemStack.isSameItemSameComponents(carried, box) || !kind.accepts(carried)
                || !BoxClient.serverSupports()) {
            return;
        }
        NonNullList<ItemStack> items = BoxClient.contents(box);
        if (items == null || BoxContents.room(items, carried) <= 0) {
            return;
        }
        boolean already = items.stream().anyMatch(stack -> ItemStack.isSameItemSameComponents(stack, carried));
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, PLUS, slot.x + 17 - SIZE, slot.y - 1, SIZE, SIZE,
                already ? 0xFFFFCC33 : 0xFFFFFFFF);
    }
}
