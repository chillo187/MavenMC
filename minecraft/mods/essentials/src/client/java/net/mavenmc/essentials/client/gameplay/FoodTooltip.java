package net.mavenmc.essentials.client.gameplay;

import java.util.Optional;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.mavenmc.essentials.TrueEssentials;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

/** Food and saturation of food as icons in the tooltip (package G1, as AppleSkin): shanks, then gold saturation. */
public final class FoodTooltip {
    private static final Identifier FOOD_FULL = Identifier.withDefaultNamespace("hud/food_full");
    private static final Identifier FOOD_HALF = Identifier.withDefaultNamespace("hud/food_half");
    private static final Identifier SATURATION_FULL = TrueEssentials.id("hud/saturation_full");
    private static final Identifier SATURATION_HALF = TrueEssentials.id("hud/saturation_half");
    private static final int ICON = 9;

    /** Nutrition and saturation in half icons. */
    public record Data(int food, int saturation) implements TooltipComponent {
    }

    private FoodTooltip() {
    }

    public static void register() {
        ClientTooltipComponentCallback.EVENT.register(data -> data instanceof Data food ? new Client(food) : null);
    }

    /** The tooltip image of food, or null to keep the item's own. */
    public static Optional<TooltipComponent> image(ItemStack stack) {
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food == null || !TrueEssentialsClient.CONFIG.get().gameplay().foodValues()) {
            return null;
        }
        return Optional.of(new Data(food.nutrition(), Mth.ceil(food.saturation())));
    }

    private record Client(Data data) implements ClientTooltipComponent {
        private static int icons(int halves) {
            return (halves + 1) / 2;
        }

        @Override
        public int getHeight(Font font) {
            return ICON + 2;
        }

        @Override
        public int getWidth(Font font) {
            return (icons(data.food()) + icons(data.saturation())) * (ICON - 1) + 6;
        }

        @Override
        public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
            int at = row(graphics, x, y, data.food(), FOOD_FULL, FOOD_HALF);
            row(graphics, at + 4, y, data.saturation(), SATURATION_FULL, SATURATION_HALF);
        }

        private static int row(GuiGraphicsExtractor graphics, int x, int y, int halves, Identifier full, Identifier half) {
            for (int i = 0; i < icons(halves); i++) {
                Identifier sprite = i * 2 + 1 < halves ? full : half;
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, ICON, ICON, 0xFFFFFFFF);
                x += ICON - 1;
            }
            return x;
        }
    }
}
