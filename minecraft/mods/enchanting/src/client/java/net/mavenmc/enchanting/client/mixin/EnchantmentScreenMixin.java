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
import net.mavenmc.enchanting.network.RerollPayload;
import net.mavenmc.enchanting.network.Rules;
import net.mavenmc.enchanting.network.RulesPayload;
import net.mavenmc.enchanting.table.Experience;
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
 * book (Easy Magic); it shows its cost on hover. The offer hint shows the description of the hinted
 * enchantment. Why a mixin: the book and the hint tooltip exist only inside this screen's own drawing and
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

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void trueEnchanting$bookTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        RulesPayload rules = trueEnchanting$rules();
        if (rules != null && trueEnchanting$overButton(mouseX, mouseY)) {
            graphics.setComponentTooltipForNextFrame(this.font, trueEnchanting$rerollTooltip(rules), mouseX, mouseY);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void trueEnchanting$clickBook(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        RulesPayload rules = trueEnchanting$rules();
        if (rules != null && event.button() == InputConstants.MOUSE_BUTTON_LEFT && trueEnchanting$overButton(event.x(), event.y())) {
            if (trueEnchanting$affordable(rules)) {
                ClientPlayNetworking.send(RerollPayload.INSTANCE);
                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
            }
            cir.setReturnValue(true);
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
