package net.mavenmc.essentials.client.shelf;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.mavenmc.essentials.TrueEssentials;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The book under the crosshair in a chiseled bookshelf, named just below the crosshair (package B5, as Chiseled Bookshelf
 * Visualizer): its name and, for enchanted books, the enchantments. Needs the contents from the server.
 */
public final class ShelfNames {
    private static final int MAX_ENCHANTMENTS = 3;
    private static final int LINE = 10;

    private ShelfNames() {
    }

    public static void register() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, TrueEssentials.id("shelf_book"),
                (graphics, delta) -> draw(graphics));
    }

    private static void draw(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!TrueEssentialsClient.CONFIG.get().build().shelfNames() || minecraft.level == null || minecraft.gui.screen() != null
                || !(minecraft.hitResult instanceof BlockHitResult hit)) {
            return;
        }
        BlockState state = minecraft.level.getBlockState(hit.getBlockPos());
        if (!(state.getBlock() instanceof ChiseledBookShelfBlock shelf)
                || !(minecraft.level.getBlockEntity(hit.getBlockPos()) instanceof ChiseledBookShelfBlockEntity books)) {
            return;
        }
        var slot = shelf.getHitSlot(hit, state.getValue(ChiseledBookShelfBlock.FACING));
        if (slot.isEmpty()) {
            return;
        }
        ItemStack book = books.getItem(slot.getAsInt());
        if (book.isEmpty()) {
            return;
        }
        List<Component> lines = new ArrayList<>();
        lines.add(book.getStyledHoverName());
        ItemEnchantments stored = book.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : stored.entrySet()) {
            if (lines.size() > MAX_ENCHANTMENTS) {
                break;
            }
            lines.add(Enchantment.getFullname(entry.getKey(), entry.getIntValue()));
        }
        int y = graphics.guiHeight() / 2 + 12;
        for (Component line : lines) {
            graphics.centeredText(minecraft.font, line, graphics.guiWidth() / 2, y, 0xFFFFFFFF);
            y += LINE;
        }
    }
}
