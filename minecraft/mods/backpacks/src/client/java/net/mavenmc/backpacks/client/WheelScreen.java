package net.mavenmc.backpacks.client;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.backpacks.ModuleItem;
import net.mavenmc.backpacks.Quiver;
import net.mavenmc.backpacks.SelectToolPayload;
import net.mavenmc.backpacks.ToolBelt;
import net.mavenmc.backpacks.SelectQuiverSlotPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The quiver / tool wheel (spec section 13): opens while the wheel key (C) is held, shows the nine slots in a ring,
 * and chooses the slot the mouse points at when the key is let go (quiver: the arrow type; tool belt: swap with the
 * held item). Scrolling switches between the available wheels; the hotbar does not scroll while a screen is open.
 * The wheel used last opens
 * first next time.
 */
public final class WheelScreen extends Screen {
    private static final int RADIUS = 46;
    private static final int DEAD_ZONE = 14;
    private static final int GREEN = 0xFF55DD55;

    /** The kinds of wheel; only those the player can use right now are offered. */
    enum Kind {
        QUIVER,
        TOOL_BELT;

        Component title() {
            return Component.translatable("gui.true_backpacks.wheel." + name().toLowerCase(java.util.Locale.ROOT));
        }

        /** The module item behind this wheel (worn or installed), or null. */
        ItemStack module(Minecraft minecraft) {
            if (minecraft.player == null) {
                return null;
            }
            if (this == QUIVER) {
                Quiver.Ref quiver = Quiver.active(minecraft.player);
                return quiver == null ? null : quiver.quiver();
            }
            ToolBelt.Ref belt = ToolBelt.active(minecraft.player);
            return belt == null ? null : belt.belt();
        }
    }

    private static Kind last = Kind.QUIVER;

    private final List<Kind> kinds;
    private int current;
    private boolean done;
    /** Mouse position of the last frame (GUI coordinates), used when the key is let go. */
    private int lastMouseX = Integer.MIN_VALUE / 2;
    private int lastMouseY;

    private WheelScreen(List<Kind> kinds) {
        super(Component.translatable("key.true_backpacks.wheel"));
        this.kinds = kinds;
        this.current = Math.max(0, kinds.indexOf(last));
    }

    /** Opens the wheel if the player has something to choose from; otherwise shows a short hint. */
    public static void open(Minecraft minecraft) {
        List<Kind> kinds = new ArrayList<>();
        for (Kind kind : Kind.values()) {
            if (kind.module(minecraft) != null) {
                kinds.add(kind);
            }
        }
        if (kinds.isEmpty()) {
            if (minecraft.player != null) {
                minecraft.player.sendOverlayMessage(Component.translatable("gui.true_backpacks.wheel.empty"));
            }
            return;
        }
        minecraft.gui.setScreen(new WheelScreen(kinds));
    }

    private Kind kind() {
        return kinds.get(current);
    }

    private NonNullList<ItemStack> stacks() {
        ItemStack module = kind().module(minecraft);
        return module == null ? NonNullList.withSize(ModuleItem.SIZE, ItemStack.EMPTY) : ModuleItem.contents(module);
    }

    /** The chosen arrow slot (quiver wheel only; the tool wheel swaps and has no chosen slot). */
    private int selected() {
        ItemStack module = kind().module(minecraft);
        return kind() == Kind.QUIVER && module != null ? Quiver.selected(module) : -1;
    }

    private int centreX() {
        return width / 2;
    }

    private int centreY() {
        return height / 2;
    }

    private static double angle(int index) {
        return -Math.PI / 2 + index * 2 * Math.PI / ModuleItem.SIZE;
    }

    /** The slot the mouse points at, or -1 inside the small dead zone in the middle. */
    private int pointed(double mouseX, double mouseY) {
        double dx = mouseX - centreX();
        double dy = mouseY - centreY();
        if (dx * dx + dy * dy < DEAD_ZONE * DEAD_ZONE) {
            return -1;
        }
        double a = Math.atan2(dy, dx) + Math.PI / 2;
        double step = 2 * Math.PI / ModuleItem.SIZE;
        int index = (int) Math.floor((a + step / 2) / step);
        return Math.floorMod(index, ModuleItem.SIZE);
    }

    @Override
    public void tick() {
        if (kind().module(minecraft) == null) {
            onClose();
        }
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (TrueBackpacksClient.WHEEL_KEY.matches(event)) {
            confirm();
            return true;
        }
        return super.keyReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0 && kinds.size() > 1) {
            current = Math.floorMod(current + (scrollY > 0 ? -1 : 1), kinds.size());
            last = kind();
        }
        return true;
    }

    private void confirm() {
        if (done) {
            return;
        }
        done = true;
        last = kind();
        int slot = pointed(lastMouseX, lastMouseY);
        if (slot >= 0 && kind() == Kind.QUIVER && !stacks().get(slot).isEmpty() && slot != selected()) {
            ClientPlayNetworking.send(new SelectQuiverSlotPayload(slot));
        }
        // Tool wheel: swap the held item with the slot; an empty slot takes the held tool (like gigaherz's Tool Belt).
        boolean holding = minecraft.player != null && !minecraft.player.getMainHandItem().isEmpty();
        if (slot >= 0 && kind() == Kind.TOOL_BELT && (holding || !stacks().get(slot).isEmpty())) {
            ClientPlayNetworking.send(new SelectToolPayload(slot));
        }
        onClose();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // No blur or darkening: the world stays visible behind the wheel.
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        NonNullList<ItemStack> stacks = stacks();
        int pointed = pointed(mouseX, mouseY);
        int selected = selected();
        int cx = centreX();
        int cy = centreY();
        for (int i = 0; i < ModuleItem.SIZE; i++) {
            int x = cx + (int) Math.round(Math.cos(angle(i)) * RADIUS) - 10;
            int y = cy + (int) Math.round(Math.sin(angle(i)) * RADIUS) - 10;
            if (i == selected) {
                graphics.fill(x - 1, y - 1, x + 21, y + 21, GREEN);
            }
            graphics.fill(x, y, x + 20, y + 20, i == pointed ? 0xC0FFFFFF : 0xA0000000);
            ItemStack stack = stacks.get(i);
            if (!stack.isEmpty()) {
                graphics.item(stack, x + 2, y + 2);
                graphics.itemDecorations(font, stack, x + 2, y + 2);
            }
        }
        // Title and hint above the ring, the pointed arrow's name below it: nothing covers the crosshair or the hotbar.
        graphics.centeredText(font, kind().title(), cx, cy - RADIUS - 34, 0xFFFFFFFF);
        graphics.centeredText(font, Component.translatable("gui.true_backpacks.wheel.hint"), cx, cy - RADIUS - 22, 0xFFAAAAAA);
        ItemStack hovered = pointed >= 0 ? stacks.get(pointed) : ItemStack.EMPTY;
        if (!hovered.isEmpty()) {
            graphics.centeredText(font, hovered.getHoverName(), cx, cy + RADIUS + 16, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
