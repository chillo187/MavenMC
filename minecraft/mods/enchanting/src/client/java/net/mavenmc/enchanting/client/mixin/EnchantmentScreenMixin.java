package net.mavenmc.enchanting.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.enchanting.TrueEnchanting;
import net.mavenmc.enchanting.client.tooltip.EnchantmentLines;
import net.mavenmc.enchanting.network.LevelPayload;
import net.mavenmc.enchanting.network.RerollPayload;
import net.mavenmc.enchanting.network.Rules;
import net.mavenmc.enchanting.network.RulesPayload;
import net.mavenmc.enchanting.table.Experience;
import net.mavenmc.enchanting.table.LevelChoice;
import net.mavenmc.enchanting.table.LevelChoiceHolder;
import net.mavenmc.enchanting.table.Reroll;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Enchanting table screen (spec 3.2): while an item lies in the table, a reroll button takes the place of the
 * book (Easy Magic); it shows its cost on hover. A slim slider under the offers picks the level of the third
 * offer (E3). The offer hint shows the description of the hinted enchantment. Why a mixin: the book and the hint tooltip exist only inside this screen's own drawing and
 * click code; Fabric's screen events cannot replace the book or add lines to the hint tooltip.
 */
@Mixin(EnchantmentScreen.class)
abstract class EnchantmentScreenMixin extends AbstractContainerScreen<EnchantmentMenu> {
    @Unique
    private static final Identifier BUTTON = Identifier.withDefaultNamespace("widget/button");
    @Unique
    private static final Identifier BUTTON_HIGHLIGHTED = Identifier.withDefaultNamespace("widget/button_highlighted");
    @Unique
    private static final Identifier BUTTON_DISABLED = Identifier.withDefaultNamespace("widget/button_disabled");
    @Unique
    private static final Identifier ICON = TrueEnchanting.id("table/reroll");
    /** The reroll button, centred where vanilla draws the book (extractBook: leftPos + 14, topPos + 14, 38 × 31). */
    @Unique
    private static final int BUTTON_X = 25;
    @Unique
    private static final int BUTTON_Y = 22;
    @Unique
    private static final int BUTTON_WIDTH = 16;
    @Unique
    private static final int BUTTON_HEIGHT = 16;

    /** The level slider under the offers (fits between the last offer and the inventory, no window change). */
    @Unique
    private static final int SLIDER_X = 60;
    @Unique
    private static final int SLIDER_Y = 73;
    @Unique
    private static final int SLIDER_WIDTH = 108;
    @Unique
    private static final int SLIDER_HEIGHT = 10;
    @Unique
    private static final int KNOB_WIDTH = 6;

    /** The level while the knob is dragged (-1: not dragging). */
    @Unique
    private int trueEnchanting$dragLevel = -1;
    /** The level last sent to the server (-1: none yet). */
    @Unique
    private int trueEnchanting$lastSent = -1;

    /** The enchantment of the hint that is being built, between the name and the line being added. */
    @Unique
    private Holder<Enchantment> trueEnchanting$hinted;

    private EnchantmentScreenMixin(EnchantmentMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;getFullname(Lnet/minecraft/core/Holder;I)Lnet/minecraft/network/chat/Component;"))
    private Component trueEnchanting$rememberHint(Holder<Enchantment> enchantment, int level, Operation<Component> original) {
        trueEnchanting$hinted = enchantment;
        return original.call(enchantment, level);
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z", ordinal = 0))
    private boolean trueEnchanting$describeHint(List<Object> lines, Object line, Operation<Boolean> original) {
        boolean added = original.call(lines, line);
        Holder<Enchantment> hinted = trueEnchanting$hinted;
        trueEnchanting$hinted = null;
        if (hinted != null && TrueEnchanting.config().tableDescriptions()) {
            lines.addAll(EnchantmentLines.descriptionLines(hinted));
        }
        return added;
    }

    @WrapOperation(method = "extractBackground", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/EnchantmentScreen;extractBook(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V"))
    private void trueEnchanting$bookOrButton(EnchantmentScreen screen, GuiGraphicsExtractor graphics, int x, int y, Operation<Void> original,
                                             @Local(argsOnly = true, ordinal = 0) int mouseX, @Local(argsOnly = true, ordinal = 1) int mouseY) {
        RulesPayload rules = trueEnchanting$rules();
        if (rules == null) {
            original.call(screen, graphics, x, y);
            return;
        }
        int left = this.leftPos + BUTTON_X;
        int top = this.topPos + BUTTON_Y;
        Identifier sprite = !trueEnchanting$affordable(rules) ? BUTTON_DISABLED
                : trueEnchanting$overButton(mouseX, mouseY) ? BUTTON_HIGHLIGHTED : BUTTON;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, left, top, BUTTON_WIDTH, BUTTON_HEIGHT);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ICON, left + 2, top + 2, 12, 12);
    }

    @Inject(method = "extractBackground", at = @At("TAIL"))
    private void trueEnchanting$drawSlider(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor graphics,
                                           @Local(argsOnly = true, ordinal = 0) int mouseX, @Local(argsOnly = true, ordinal = 1) int mouseY) {
        int max = trueEnchanting$sliderMax();
        if (max < 0) {
            return;
        }
        int left = this.leftPos + SLIDER_X;
        int trackTop = this.topPos + SLIDER_Y + 3;
        // Inset track like a vanilla slot: dark top/left, white bottom/right, grey inside.
        graphics.fill(left, trackTop, left + SLIDER_WIDTH, trackTop + 1, 0xFF373737);
        graphics.fill(left, trackTop, left + 1, trackTop + 4, 0xFF373737);
        graphics.fill(left + 1, trackTop + 3, left + SLIDER_WIDTH, trackTop + 4, 0xFFFFFFFF);
        graphics.fill(left + SLIDER_WIDTH - 1, trackTop + 1, left + SLIDER_WIDTH, trackTop + 4, 0xFFFFFFFF);
        graphics.fill(left + 1, trackTop + 1, left + SLIDER_WIDTH - 1, trackTop + 3, 0xFF8B8B8B);
        int knob = trueEnchanting$knobX(trueEnchanting$sliderLevel(), max);
        // Filled part in the experience bar's green.
        graphics.fill(left + 1, trackTop + 1, knob + KNOB_WIDTH / 2, trackTop + 2, 0xFF80FF20);
        graphics.fill(left + 1, trackTop + 2, knob + KNOB_WIDTH / 2, trackTop + 3, 0xFF4E9A15);
        // Knob like a small vanilla button.
        int top = this.topPos + SLIDER_Y;
        boolean hovered = trueEnchanting$dragLevel >= 0 || trueEnchanting$overSlider(mouseX, mouseY);
        graphics.fill(knob, top, knob + KNOB_WIDTH, top + SLIDER_HEIGHT, 0xFF000000);
        graphics.fill(knob + 1, top + 1, knob + KNOB_WIDTH - 1, top + SLIDER_HEIGHT - 1, hovered ? 0xFFDCDCDC : 0xFFC6C6C6);
        graphics.fill(knob + 1, top + 1, knob + KNOB_WIDTH - 1, top + 2, 0xFFFFFFFF);
        graphics.fill(knob + 1, top + 1, knob + 2, top + SLIDER_HEIGHT - 1, 0xFFFFFFFF);
        graphics.fill(knob + 1, top + SLIDER_HEIGHT - 2, knob + KNOB_WIDTH - 1, top + SLIDER_HEIGHT - 1, 0xFF555555);
        graphics.fill(knob + KNOB_WIDTH - 2, top + 2, knob + KNOB_WIDTH - 1, top + SLIDER_HEIGHT - 1, 0xFF555555);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (trueEnchanting$dragLevel >= 0) {
            trueEnchanting$setFromMouse(event.x());
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (trueEnchanting$dragLevel >= 0) {
            trueEnchanting$dragLevel = -1;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        int max = trueEnchanting$sliderMax();
        if (max >= 0 && scrollY != 0 && trueEnchanting$overSlider(x, y)) {
            trueEnchanting$send(LevelChoice.clamp(trueEnchanting$sliderLevel() + (scrollY > 0 ? 1 : -1), max));
            return true;
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void trueEnchanting$bookTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        RulesPayload rules = trueEnchanting$rules();
        if (rules != null && trueEnchanting$overButton(mouseX, mouseY)) {
            graphics.setComponentTooltipForNextFrame(this.font, trueEnchanting$rerollTooltip(rules), mouseX, mouseY);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void trueEnchanting$clickBook(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && trueEnchanting$sliderMax() >= 0 && trueEnchanting$overSlider(event.x(), event.y())) {
            trueEnchanting$dragLevel = trueEnchanting$sliderLevel();
            trueEnchanting$setFromMouse(event.x());
            cir.setReturnValue(true);
            return;
        }
        RulesPayload rules = trueEnchanting$rules();
        if (rules != null && event.button() == InputConstants.MOUSE_BUTTON_LEFT && trueEnchanting$overButton(event.x(), event.y())) {
            if (trueEnchanting$affordable(rules)) {
                ClientPlayNetworking.send(RerollPayload.INSTANCE);
                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
            }
            cir.setReturnValue(true);
        }
    }

    /** The slider's highest level, or -1 when the slider is not shown (no offers, or not on this server). */
    @Unique
    private int trueEnchanting$sliderMax() {
        RulesPayload rules = Rules.fromServer();
        if (rules == null || !rules.levelChoice() || !ClientPlayNetworking.canSend(LevelPayload.TYPE) || !Reroll.hasOffers(this.menu)) {
            return -1;
        }
        return Math.max(LevelChoice.MIN_LEVEL, ((LevelChoiceHolder) this.menu).trueEnchanting$maxLevel().get());
    }

    /** The level the knob stands on: while dragging the local value, otherwise the third offer's level. */
    @Unique
    private int trueEnchanting$sliderLevel() {
        if (trueEnchanting$dragLevel >= 0) {
            return trueEnchanting$dragLevel;
        }
        int chosen = ((LevelChoiceHolder) this.menu).trueEnchanting$chosenLevel().get();
        if (chosen > 0) {
            return chosen;
        }
        return this.menu.costs[2] > 0 ? this.menu.costs[2] : LevelChoice.MIN_LEVEL;
    }

    @Unique
    private int trueEnchanting$knobX(int level, int max) {
        int travel = SLIDER_WIDTH - KNOB_WIDTH;
        float t = max <= LevelChoice.MIN_LEVEL ? 1.0f : (float) (LevelChoice.clamp(level, max) - LevelChoice.MIN_LEVEL) / (max - LevelChoice.MIN_LEVEL);
        return this.leftPos + SLIDER_X + Math.round(t * travel);
    }

    @Unique
    private boolean trueEnchanting$overSlider(double x, double y) {
        double left = this.leftPos + SLIDER_X;
        double top = this.topPos + SLIDER_Y;
        return x >= left && x < left + SLIDER_WIDTH && y >= top && y < top + SLIDER_HEIGHT;
    }

    @Unique
    private void trueEnchanting$setFromMouse(double x) {
        int max = trueEnchanting$sliderMax();
        if (max < 0) {
            return;
        }
        double travel = SLIDER_WIDTH - KNOB_WIDTH;
        double t = Math.max(0, Math.min(1, (x - (this.leftPos + SLIDER_X + KNOB_WIDTH / 2.0)) / travel));
        int level = LevelChoice.MIN_LEVEL + (int) Math.round(t * (max - LevelChoice.MIN_LEVEL));
        trueEnchanting$dragLevel = level;
        trueEnchanting$send(level);
    }

    /** Sends a new level once (dragging produces many mouse events for the same level). */
    @Unique
    private void trueEnchanting$send(int level) {
        if (level != trueEnchanting$lastSent) {
            trueEnchanting$lastSent = level;
            ClientPlayNetworking.send(new LevelPayload(level));
        }
    }

    /** The server's reroll rules, or null when rerolling is not possible right now. */
    @Unique
    private RulesPayload trueEnchanting$rules() {
        RulesPayload rules = Rules.fromServer();
        if (rules == null || !rules.rerollEnabled() || !ClientPlayNetworking.canSend(RerollPayload.TYPE) || !Reroll.hasOffers(this.menu)) {
            return null;
        }
        return rules;
    }

    @Unique
    private boolean trueEnchanting$overButton(double x, double y) {
        double left = this.leftPos + BUTTON_X;
        double top = this.topPos + BUTTON_Y;
        return x >= left && x < left + BUTTON_WIDTH && y >= top && y < top + BUTTON_HEIGHT;
    }

    @Unique
    private boolean trueEnchanting$affordable(RulesPayload rules) {
        LocalPlayer player = this.minecraft.player;
        if (player == null) {
            return false;
        }
        if (player.hasInfiniteMaterials()) {
            return true;
        }
        return this.menu.getGoldCount() >= rules.rerollLapis()
                && Experience.totalPoints(player.experienceLevel, player.experienceProgress) >= rules.rerollXp();
    }

    @Unique
    private List<Component> trueEnchanting$rerollTooltip(RulesPayload rules) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("true_enchanting.table.reroll").withStyle(ChatFormatting.WHITE));
        lines.add(Component.translatable("true_enchanting.table.reroll.hint").withStyle(ChatFormatting.DARK_GRAY));
        LocalPlayer player = this.minecraft.player;
        if (player != null && !player.hasInfiniteMaterials()) {
            if (rules.rerollLapis() > 0) {
                boolean enough = this.menu.getGoldCount() >= rules.rerollLapis();
                lines.add(Component.translatable(rules.rerollLapis() == 1 ? "container.enchant.lapis.one" : "container.enchant.lapis.many", rules.rerollLapis())
                        .withStyle(enough ? ChatFormatting.GRAY : ChatFormatting.RED));
            }
            if (rules.rerollXp() > 0) {
                boolean enough = Experience.totalPoints(player.experienceLevel, player.experienceProgress) >= rules.rerollXp();
                lines.add(Component.translatable("true_enchanting.table.reroll.xp", rules.rerollXp())
                        .withStyle(enough ? ChatFormatting.GRAY : ChatFormatting.RED));
            }
        }
        return lines;
    }
}
