package net.mavenmc.portals.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.portals.editor.SetFramePayload;
import net.mavenmc.portals.frame.FrameBlocks;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * Frame block list of the portal designer (TP8d, first version: every allowed block with a search field; categories
 * like the creative inventory follow in the next step). A click on a block gives the portal that frame.
 */
public final class FramePickerScreen extends Screen {
    private static final int WIDTH = 236;
    private static final int HEIGHT = 230;
    private static final int PAD = 10;
    private static final int SLOT = 18;
    private static final int COLUMNS = 12;
    private static final int VISIBLE_ROWS = 9;
    private static final int TEXT = 0xFF404040;

    private final PortalEditorScreen parent;
    private final List<Block> all = new ArrayList<>();
    private List<Block> shown = List.of();
    private EditBox search;
    private int scroll;
    private int left;
    private int top;

    public FramePickerScreen(PortalEditorScreen parent) {
        super(Component.translatable("true_portals.editor.frame.title"));
        this.parent = parent;
        for (Block block : BuiltInRegistries.BLOCK) {
            if (FrameBlocks.allowed(block)) {
                all.add(block);
            }
        }
    }

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT) / 2;
        String typed = this.search != null ? this.search.getValue() : "";
        this.search = new EditBox(this.font, gridLeft() + 1, this.top + 22, COLUMNS * SLOT - 2, 16,
                Component.translatable("true_portals.editor.frame.search"));
        this.search.setValue(typed);
        this.search.setResponder(text -> filter());
        this.addRenderableWidget(this.search);
        this.setInitialFocus(this.search);
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> this.onClose())
                .bounds(this.left + (WIDTH - 100) / 2, this.top + HEIGHT - 26, 100, 20).build());
        filter();
    }

    private void filter() {
        String query = this.search.getValue().toLowerCase(Locale.ROOT).strip();
        List<Block> result = new ArrayList<>();
        for (Block block : all) {
            if (query.isEmpty() || block.getName().getString().toLowerCase(Locale.ROOT).contains(query)
                    || BuiltInRegistries.BLOCK.getKey(block).getPath().contains(query)) {
                result.add(block);
            }
        }
        this.shown = result;
        this.scroll = Math.max(0, Math.min(this.scroll, maxScroll()));
    }

    private int gridLeft() {
        return this.left + (WIDTH - COLUMNS * SLOT) / 2;
    }

    private int gridTop() {
        return this.top + 44;
    }

    private int maxScroll() {
        return Math.max(0, (shown.size() + COLUMNS - 1) / COLUMNS - VISIBLE_ROWS);
    }

    private int indexAt(double mx, double my) {
        int col = (int) Math.floor((mx - gridLeft()) / SLOT);
        int row = (int) Math.floor((my - gridTop()) / SLOT);
        if (mx < gridLeft() || my < gridTop() || col >= COLUMNS || row >= VISIBLE_ROWS) {
            return -1;
        }
        int index = (row + scroll) * COLUMNS + col;
        return index < shown.size() ? index : -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            int index = indexAt(event.x(), event.y());
            if (index >= 0) {
                Block block = shown.get(index);
                this.minecraft.gui.setScreen(parent);
                ClientPlayNetworking.send(new SetFramePayload(parent.info().pos(), BuiltInRegistries.BLOCK.getKey(block).toString()));
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        this.scroll = Math.max(0, Math.min(maxScroll(), this.scroll - (int) Math.signum(scrollY)));
        return true;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        PortalEditorScreen.raised(graphics, this.left, this.top, this.left + WIDTH, this.top + HEIGHT);
        graphics.centeredText(this.font, this.title, this.left + WIDTH / 2, this.top + 9, TEXT);
        int gx = gridLeft();
        int gy = gridTop();
        graphics.fill(gx - 1, gy - 1, gx + COLUMNS * SLOT + 1, gy + VISIBLE_ROWS * SLOT + 1, 0xFF373737);
        graphics.fill(gx, gy, gx + COLUMNS * SLOT, gy + VISIBLE_ROWS * SLOT, 0xFF8B8B8B);
        int hovered = indexAt(mouseX, mouseY);
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            for (int col = 0; col < COLUMNS; col++) {
                int index = (row + scroll) * COLUMNS + col;
                if (index >= shown.size()) {
                    break;
                }
                int sx = gx + col * SLOT;
                int sy = gy + row * SLOT;
                if (index == hovered) {
                    graphics.fill(sx, sy, sx + SLOT, sy + SLOT, 0x80FFFFFF);
                }
                graphics.item(new ItemStack(shown.get(index)), sx + 1, sy + 1);
            }
        }
        if (shown.isEmpty()) {
            graphics.centeredText(this.font, Component.translatable("true_portals.editor.frame.none"), this.left + WIDTH / 2,
                    gy + VISIBLE_ROWS * SLOT / 2 - 4, 0xFFFFFFFF);
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        if (hovered >= 0) {
            graphics.setTooltipForNextFrame(this.font, List.of(shown.get(hovered).getName()), Optional.empty(), mouseX, mouseY);
        }
    }
}
