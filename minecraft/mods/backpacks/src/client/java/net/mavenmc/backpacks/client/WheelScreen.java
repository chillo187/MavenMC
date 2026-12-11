package net.mavenmc.backpacks.client;

import java.util.ArrayList;
import net.mavenmc.backpacks.TrueBackpacks;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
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
    /** Geometry of the wheel textures (textures/gui/wheel, made by tools/wheel_textures.py): 128 x 128 GUI pixels. */
    private static final int BOX = 128;
    private static final int TEX = 512;
    private static final int R_OUT = 58;
    private static final int ICON_RADIUS = 43;
    private static final int DEAD_ZONE = 14;
    private static final double STEP = 2 * Math.PI / ModuleItem.SIZE;
    private static final float SMALL = 2.0F / 3.0F;
    private static final int SEGMENT_COLOR = 0xDC222830;
    private static final Identifier SEGMENT = TrueBackpacks.id("textures/gui/wheel/segment.png");
    private static final Identifier SEGMENT_HOVER = TrueBackpacks.id("textures/gui/wheel/segment_hover.png");
    private static final Identifier SEGMENT_FULL = TrueBackpacks.id("textures/gui/wheel/segment_full.png");
    private static final Identifier RIM = TrueBackpacks.id("textures/gui/wheel/rim.png");
    private static final Identifier CENTRE = TrueBackpacks.id("textures/gui/wheel/centre.png");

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
        return -Math.PI / 2 + index * STEP;
    }

    /** The segment the mouse points at, or -1 inside the dead zone in the middle. */
    private int pointed(double mouseX, double mouseY) {
        double dx = mouseX - centreX();
        double dy = mouseY - centreY();
        if (dx * dx + dy * dy < DEAD_ZONE * DEAD_ZONE) {
            return -1;
        }
        double a = Math.atan2(dy, dx) + Math.PI / 2;
        int index = (int) Math.floor((a + STEP / 2) / STEP);
        return Math.floorMod(index, ModuleItem.SIZE);
    }

    private List<WheelLayout.Segment> segments() {
        NonNullList<ItemStack> stacks = stacks();
        return kind() == Kind.QUIVER ? WheelLayout.quiver(stacks) : WheelLayout.toolBelt(stacks);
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
        int pointed = pointed(lastMouseX, lastMouseY);
        WheelLayout.Segment segment = pointed >= 0 ? segments().get(pointed) : null;
        if (segment != null && kind() == Kind.QUIVER && segment.state() == WheelLayout.State.ITEM
                && WheelLayout.chosen(segments(), stacks(), selected()) != pointed) {
            // The first slot of the chosen arrow type; the quiver then uses that type first (Quiver#findAmmo).
            ClientPlayNetworking.send(new SelectQuiverSlotPayload(segment.slot()));
        }
        // Tool wheel: swap the held item with the slot; a free slot takes the held tool (like gigaherz's Tool Belt).
        boolean holding = minecraft.player != null && !minecraft.player.getMainHandItem().isEmpty();
        if (segment != null && kind() == Kind.TOOL_BELT && segment.slot() >= 0
                && (holding || segment.state() == WheelLayout.State.ITEM)) {
            ClientPlayNetworking.send(new SelectToolPayload(segment.slot()));
        }
        onClose();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // No blur or darkening: the world stays visible behind the wheel.
    }

    /** Draws a wheel texture (128 x 128 GUI pixels around the centre), turned to segment {@code index}. */
    private static void blitTurned(GuiGraphicsExtractor graphics, Identifier texture, int cx, int cy, int index, int color) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(cx, cy);
        graphics.pose().rotate((float) (index * STEP));
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, -BOX / 2, -BOX / 2, 0, 0, BOX, BOX, TEX, TEX, TEX, TEX, color);
        graphics.pose().popMatrix();
    }

    /** Minecraft font without shadow, scaled (2/3 for counts and the hint, owner 2026-12-11). */
    private void smallText(GuiGraphicsExtractor graphics, String text, float x, float y, int color) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(SMALL, SMALL);
        graphics.text(font, text, 0, 0, color, false);
        graphics.pose().popMatrix();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        List<WheelLayout.Segment> segments = segments();
        int pointed = pointed(mouseX, mouseY);
        if (pointed >= 0 && segments.get(pointed).state() == WheelLayout.State.FULL) {
            pointed = -1;
        }
        int chosen = kind() == Kind.QUIVER ? WheelLayout.chosen(segments, stacks(), selected()) : -1;
        int cx = centreX();
        int cy = centreY();
        for (int i = 0; i < segments.size(); i++) {
            WheelLayout.State state = segments.get(i).state();
            if (i == pointed) {
                blitTurned(graphics, SEGMENT_HOVER, cx, cy, i, 0xFFFFFFFF);
            } else if (state == WheelLayout.State.FULL) {
                blitTurned(graphics, SEGMENT_FULL, cx, cy, i, 0xFFFFFFFF);
            } else {
                blitTurned(graphics, SEGMENT, cx, cy, i, SEGMENT_COLOR);
            }
            if (i == chosen) {
                blitTurned(graphics, RIM, cx, cy, i, 0xFFFFFFFF);
            }
        }
        graphics.blit(RenderPipelines.GUI_TEXTURED, CENTRE, cx - BOX / 2, cy - BOX / 2, 0, 0, BOX, BOX, TEX, TEX, TEX, TEX);
        for (int i = 0; i < segments.size(); i++) {
            WheelLayout.Segment segment = segments.get(i);
            if (segment.state() != WheelLayout.State.ITEM) {
                continue;
            }
            int x = cx + (int) Math.round(Math.cos(angle(i)) * ICON_RADIUS);
            int y = cy + (int) Math.round(Math.sin(angle(i)) * ICON_RADIUS);
            graphics.item(segment.shown(), x - 8, y - 9);
            if (segment.count() > 1) {
                String count = String.valueOf(segment.count());
                smallText(graphics, count, x + 9.5F - font.width(count) * SMALL, y + 3.0F, 0xFFECEEF0);
            }
        }
        WheelLayout.Segment hovered = pointed >= 0 ? segments.get(pointed) : null;
        if (hovered != null && hovered.state() == WheelLayout.State.ITEM) {
            graphics.item(hovered.shown(), cx - 8, cy - 8);
            Component name = hovered.shown().getHoverName();
            graphics.text(font, name, cx - font.width(name) / 2, cy + R_OUT + 6, 0xFFFFBE46, false);
        }
        // Title and hint above the ring, the name below it: nothing covers the crosshair or the hotbar.
        Component title = kind().title();
        graphics.text(font, title, cx - font.width(title) / 2, cy - R_OUT - 19, 0xFFFFFFFF, false);
        Component hint = Component.translatable("gui.true_backpacks.wheel.hint");
        smallText(graphics, hint.getString(), cx - font.width(hint) * SMALL / 2, cy - R_OUT - 9, 0xFFBEC2C8);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
