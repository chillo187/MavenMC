package net.mavenmc.enchanting.client.mixin;

import java.util.Optional;
import net.mavenmc.enchanting.grind.Disenchanting;
import net.mavenmc.enchanting.network.Rules;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.GrindstoneScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.GrindstoneMenu;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Shows the level cost of disenchanting right under the grindstone result, short ("Cost: 2") so it stays clear
 * of the input slots: green when the player can pay, red otherwise (spec 3.3, Grind Enchantments shows it the same way). Why a mixin: the
 * grindstone screen has no label hook; this adds an override of the container screen's label drawing.
 */
@Mixin(GrindstoneScreen.class)
abstract class GrindstoneScreenMixin extends AbstractContainerScreen<GrindstoneMenu> {
    private GrindstoneScreenMixin(GrindstoneMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);
        if (Rules.fromServer() == null) {
            return;
        }
        Optional<Disenchanting.Plan> plan = Disenchanting.plan(this.menu.getSlot(0).getItem(), this.menu.getSlot(1).getItem());
        LocalPlayer player = this.minecraft.player;
        if (plan.isEmpty() || player == null || player.hasInfiniteMaterials()) {
            return;
        }
        int cost = plan.get().cost(Rules.current());
        if (cost <= 0) {
            return;
        }
        boolean affordable = Disenchanting.affordable(plan.get(), player);
        Component text = Component.translatable("true_enchanting.grindstone.cost", cost);
        int x = this.imageWidth - 8 - this.font.width(text) - 2;
        int y = 58;
        graphics.fill(x - 2, y - 2, this.imageWidth - 8, y + 10, 0x4F000000);
        graphics.text(this.font, text, x, y, affordable ? 0xFF80FF20 : 0xFFFF6060, true);
    }
}
