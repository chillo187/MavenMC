package net.mavenmc.essentials.client.food;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.mavenmc.essentials.TrueEssentials;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.config.GameplaySettings;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;
import net.minecraft.util.StringDecomposer;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.joml.Matrix3x2fStack;

/**
 * Food values in the tooltip (package G1, port of AppleSkin's TooltipOverlayHandler): a row of hunger shanks (with
 * empty shanks behind them) and below it a row of small saturation icons. Added as an empty text line at the end of
 * the tooltip, which {@code ClientTooltipComponentMixin} turns into {@link Overlay}.
 */
public final class FoodTooltip {
    private static final Identifier HUNGER_OUTLINE = TrueEssentials.id("tooltip_hunger_outline");
    private static final Identifier FOOD_EMPTY = Identifier.withDefaultNamespace("hud/food_empty");
    private static final Identifier FOOD_HALF = Identifier.withDefaultNamespace("hud/food_half");
    private static final Identifier FOOD_FULL = Identifier.withDefaultNamespace("hud/food_full");
    private static final Identifier FOOD_HALF_HUNGER = Identifier.withDefaultNamespace("hud/food_half_hunger");
    private static final Identifier FOOD_FULL_HUNGER = Identifier.withDefaultNamespace("hud/food_full_hunger");

    private FoodTooltip() {
    }

    /** An empty text line that carries the overlay through the tooltip lines. */
    public static final class Line implements Component, FormattedCharSequence {
        private static final List<Component> NO_SIBLINGS = new ArrayList<>();
        public final Overlay overlay;

        Line(Overlay overlay) {
            this.overlay = overlay;
        }

        @Override
        public Style getStyle() {
            return Style.EMPTY;
        }

        @Override
        public ComponentContents getContents() {
            return PlainTextContents.EMPTY;
        }

        @Override
        public List<Component> getSiblings() {
            return NO_SIBLINGS;
        }

        @Override
        public FormattedCharSequence getVisualOrderText() {
            return this;
        }

        @Override
        public boolean accept(FormattedCharSink visitor) {
            return StringDecomposer.iterateFormatted(this, getStyle(), visitor);
        }
    }

    /** Outline of a hunger icon when the modified value differs from the default one (other mods' changes). */
    private enum Outline {
        NEGATIVE,
        EXTRA,
        NORMAL,
        PARTIAL,
        MISSING;

        int argb() {
            return switch (this) {
                case NEGATIVE -> FoodHud.argb(1.0F, 1.0F, 1.0F, 1.0F);
                case EXTRA -> FoodHud.argb(0.06F, 0.32F, 0.02F, 1.0F);
                case NORMAL -> FoodHud.argb(0.0F, 0.0F, 0.0F, 1.0F);
                case PARTIAL -> FoodHud.argb(0.53F, 0.21F, 0.08F, 1.0F);
                case MISSING -> FoodHud.argb(0.62F, 0.0F, 0.0F, 0.5F);
            };
        }

        static Outline get(int modified, int defaultHunger, int i) {
            if (modified < 0) {
                return NEGATIVE;
            } else if (modified > defaultHunger && defaultHunger <= i) {
                return EXTRA;
            } else if (modified > i + 1 || defaultHunger == modified) {
                return NORMAL;
            } else if (modified == i + 1) {
                return PARTIAL;
            }
            return MISSING;
        }
    }

    /** The drawn food values: hunger row and saturation row. */
    public static final class Overlay implements ClientTooltipComponent, TooltipComponent {
        private final FoodValues.Food food;
        private int hungerBars;
        private String hungerBarsText;
        private int saturationBars;
        private String saturationBarsText;

        Overlay(FoodValues.Food food) {
            this.food = food;
            int hunger = food.food().nutrition();
            float saturation = food.food().saturation();
            this.hungerBars = (int) Math.ceil(Math.abs(hunger) / 2f);
            if (this.hungerBars > 10) {
                this.hungerBarsText = "x" + ((hunger < 0 ? -1 : 1) * this.hungerBars);
                this.hungerBars = 1;
            }
            this.saturationBars = (int) Math.ceil(Math.abs(saturation) / 2f);
            if (this.saturationBars > 10 || this.saturationBars == 0) {
                this.saturationBarsText = "x" + ((saturation < 0 ? -1 : 1) * this.saturationBars);
                this.saturationBars = 1;
            }
        }

        @Override
        public int getHeight(Font font) {
            // hunger + spacing + saturation + spacing
            return 9 + 1 + 7 + 3;
        }

        @Override
        public int getWidth(Font font) {
            int hunger = this.hungerBars * 9 + (this.hungerBarsText != null ? font.width(this.hungerBarsText) : 0);
            int saturation = this.saturationBars * 7 + (this.saturationBarsText != null ? font.width(this.saturationBarsText) : 0);
            return Math.max(hunger, saturation);
        }

        @Override
        public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
            draw(graphics, font, x, y);
        }

        private void draw(GuiGraphicsExtractor graphics, Font font, int tooltipX, int tooltipY) {
            Matrix3x2fStack pose = graphics.pose();
            int defaultHunger = this.food.food().nutrition();
            int modifiedHunger = defaultHunger;
            boolean rotten = FoodValues.isRotten(this.food.consumable());
            // From right to left so that the icons "face" the right way.
            int x = tooltipX + (this.hungerBars - 1) * 9;
            int y = tooltipY;
            for (int i = 0; i < this.hungerBars * 2; i += 2) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FOOD_EMPTY, x, y, 9, 9);
                Outline outline = Outline.get(modifiedHunger, defaultHunger, i);
                if (outline != Outline.NORMAL) {
                    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HUNGER_OUTLINE, x, y, 9, 9, outline.argb());
                }
                boolean defaultHalf = defaultHunger - 1 == i;
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, icon(rotten, defaultHalf), x, y, 9, 9, FoodHud.argb(1.0F, 1.0F, 1.0F, 0.25F));
                if (modifiedHunger > i) {
                    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, icon(rotten, modifiedHunger - 1 == i), x, y, 9, 9);
                }
                x -= 9;
            }
            if (this.hungerBarsText != null) {
                x += 18;
                pose.pushMatrix();
                pose.translate(x, y);
                pose.scale(0.75F, 0.75F);
                graphics.text(font, this.hungerBarsText, 2, 2, 0xFFAAAAAA);
                pose.popMatrix();
            }
            x = tooltipX;
            y += 10;
            float saturation = this.food.food().saturation();
            float absSaturation = Math.abs(saturation);
            x += (this.saturationBars - 1) * 7;
            for (int i = 0; i < this.saturationBars * 2; i += 2) {
                float bar = (absSaturation - i) / 2f;
                int color = absSaturation <= i ? FoodHud.argb(1.0F, 1.0F, 1.0F, 0.5F) : FoodHud.argb(1.0F, 1.0F, 1.0F, 1.0F);
                int u = bar >= 1 ? 21 : bar > 0.5 ? 14 : bar > 0.25 ? 7 : bar > 0 ? 0 : 28;
                graphics.blit(RenderPipelines.GUI_TEXTURED, FoodHud.ICONS, x, y, u, saturation >= 0 ? 27 : 34, 7, 7, 256, 256, color);
                x -= 7;
            }
            if (this.saturationBarsText != null) {
                x += 14;
                pose.pushMatrix();
                pose.translate(x, y);
                pose.scale(0.75F, 0.75F);
                graphics.text(font, this.saturationBarsText, 2, 1, 0xFFAAAAAA);
                pose.popMatrix();
            }
        }

        private static Identifier icon(boolean rotten, boolean half) {
            return half ? (rotten ? FOOD_HALF_HUNGER : FOOD_HALF) : (rotten ? FOOD_FULL_HUNGER : FOOD_FULL);
        }
    }

    /** Adds the food line to the tooltip lines of {@code stack} (ItemStack.getTooltipLines). */
    public static void addTo(ItemStack stack, TooltipFlag flag, List<Component> lines) {
        if (stack == null || lines == null || !show(stack, flag)) {
            return;
        }
        FoodValues.Food food = FoodValues.query(stack);
        if (food == null) {
            return;
        }
        Overlay overlay = new Overlay(food);
        if (overlay.hungerBars > 0) {
            try {
                lines.add(new Line(overlay));
            } catch (UnsupportedOperationException ignored) {
                // An immutable list (hidden tooltip): no food line.
            }
        }
    }

    private static boolean show(ItemStack stack, TooltipFlag flag) {
        if (stack.isEmpty()) {
            return false;
        }
        if (!flag.isCreative() && stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT).hideTooltip()) {
            return false;
        }
        GameplaySettings settings = TrueEssentialsClient.CONFIG.get().gameplay();
        return (settings.foodTooltip() && shiftDown() || settings.foodTooltipAlways()) && FoodValues.isFood(stack);
    }

    private static boolean shiftDown() {
        return InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
    }
}
