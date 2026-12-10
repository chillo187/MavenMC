package net.mavenmc.backpacks.client;

import net.mavenmc.backpacks.BackSlot;
import net.mavenmc.backpacks.BackpackItem;
import net.mavenmc.backpacks.BackpackSlots;
import net.mavenmc.hud.api.HudModule;
import net.mavenmc.hud.api.HudModuleRegistrar;
import net.mavenmc.hud.api.TrueHudPlugin;
import net.mavenmc.hud.layout.Anchor;
import net.mavenmc.hud.layout.ModuleLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Optional True HUD integration (entrypoint {@code true_hud}, spec section 3): the worn backpack's icon with its used
 * and total slots, e.g. "12/45". (The Quiver module becomes an ammunition source in package M2.) Fabric only loads this
 * class when True HUD is installed.
 */
public final class BackpackHudPlugin implements TrueHudPlugin {
    public static final String MODULE_ID = "true_backpacks:backpack";

    @Override
    public void registerModules(HudModuleRegistrar registrar) {
        registrar.register(new BackpackModule());
    }

    static final class BackpackModule implements HudModule {
        /** Right of the hotbar, like True HUD's own modules beside the hotbar (owner preference). */
        static final int DEFAULT_OFFSET_X = 93 + 20;

        private ItemStack worn = ItemStack.EMPTY;
        private ItemContainerContents counted;
        private int countedUnlocked;
        private String text = "";

        @Override
        public String id() {
            return MODULE_ID;
        }

        @Override
        public Component name() {
            return Component.translatable("true_backpacks.hud.backpack");
        }

        @Override
        public ModuleLayout defaultLayout() {
            return ModuleLayout.at(true, Anchor.BOTTOM_CENTER, DEFAULT_OFFSET_X, 3);
        }

        /** Counted once per tick (the guide's rule: no inventory scans per frame). */
        @Override
        public void tick(Minecraft minecraft) {
            ItemStack stack = minecraft.player == null ? ItemStack.EMPTY : BackSlot.worn(minecraft.player);
            if (!(stack.getItem() instanceof BackpackItem)) {
                worn = ItemStack.EMPTY;
                counted = null;
                text = "";
                return;
            }
            ItemContainerContents contents = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
            int unlocked = BackpackSlots.unlocked(stack);
            if (stack != worn || contents != counted || unlocked != countedUnlocked) {
                int used = (int) contents.nonEmptyItemCopyStream().count();
                text = used + "/" + unlocked;
                counted = contents;
                countedUnlocked = unlocked;
            }
            worn = stack;
        }

        @Override
        public boolean hasContent(Minecraft minecraft) {
            return !worn.isEmpty();
        }

        @Override
        public int width(Minecraft minecraft) {
            return 18 + minecraft.font.width(text);
        }

        @Override
        public int height(Minecraft minecraft) {
            return 16;
        }

        @Override
        public void render(GuiGraphicsExtractor graphics, Minecraft minecraft, int textColor) {
            graphics.item(worn, 0, 0);
            graphics.text(minecraft.font, text, 18, 4, textColor, true);
        }
    }
}
