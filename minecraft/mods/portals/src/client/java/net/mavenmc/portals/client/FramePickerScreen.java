package net.mavenmc.portals.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.portals.editor.SetFramePayload;
import net.mavenmc.portals.frame.FrameBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

/**
 * Frame block list of the portal designer (TP8d/TP8e): like the creative inventory – one tab per creative category that
 * holds allowed frame blocks (same order and icons), plus "All" – with a search field inside the chosen tab. The
 * current frame block is marked; a click on a block gives the portal that frame.
 */
public final class FramePickerScreen extends Screen {
    private static final int WIDTH = 236;
    private static final int HEIGHT = 250;
    private static final int PAD = 10;
    private static final int SLOT = 18;
    private static final int COLUMNS = 12;
    private static final int VISIBLE_ROWS = 9;
    private static final int TEXT = 0xFF404040;

    private final PortalEditorScreen parent;
    private static final int TAB = 22;
    private static final int TABS_PER_ROW = 9;

    private final List<Block> all = new ArrayList<>();
    /** Creative categories with allowed blocks, in the creative inventory's order. */
    private final List<Category> categories = new ArrayList<>();
    /** Chosen tab: -1 = all. */
    private int category = -1;
    private List<Block> shown = List.of();
    private EditBox search;
    private int scroll;
    private int left;
    private int top;

    public FramePickerScreen(PortalEditorScreen parent) {
        super(Component.translatable("true_portals.editor.frame.title"));
        this.parent = parent;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            // Same contents as the creative inventory (it rebuilds them the same way when it opens).
            CreativeModeTabs.tryRebuildTabContents(minecraft.level.enabledFeatures(), false, minecraft.level.registryAccess());
            for (CreativeModeTab tab : CreativeModeTabs.tabs()) {
                if (tab.getType() != CreativeModeTab.Type.CATEGORY) {
                    continue;
                }
                List<Block> blocks = new ArrayList<>();
                for (ItemStack stack : tab.getDisplayItems()) {
                    if (stack.getItem() instanceof BlockItem item && FrameBlocks.allowed(item.getBlock()) && !blocks.contains(item.getBlock())) {
                        blocks.add(item.getBlock());
                    }
                }
                if (!blocks.isEmpty()) {
                    categories.add(new Category(tab.getDisplayName(), tab.getIconItem(), blocks));
                }
            }
        }
        for (Block block : BuiltInRegistries.BLOCK) {
            if (FrameBlocks.allowed(block)) {
                all.add(block);
            }
        }
    }

    /** One creative category: name, icon and its allowed blocks. */
    private record Category(Component name, ItemStack icon, List<Block> blocks) {
    }

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT) / 2;
        String typed = this.search != null ? this.search.getValue() : "";
        this.search = new EditBox(this.font, gridLeft() + 1, searchTop(), COLUMNS * SLOT - 2, 16,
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
        for (Block block : category < 0 ? all : categories.get(category).blocks()) {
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

    private int tabRows() {
        return (categories.size() + 1 + TABS_PER_ROW - 1) / TABS_PER_ROW;
    }

    private int tabsTop() {
        return this.top + 22;
    }

    private int searchTop() {
        return tabsTop() + tabRows() * TAB + 2;
    }

    private int gridTop() {
        return searchTop() + 20;
    }

    private int visibleRows() {
        return Math.max(1, Math.min(VISIBLE_ROWS, (this.top + HEIGHT - 32 - gridTop()) / SLOT));
    }

    /** Tab under the mouse: -1 = all, -2 = none. */
    private int tabAt(double mx, double my) {
        int col = (int) Math.floor((mx - gridLeft()) / TAB);
        int row = (int) Math.floor((my - tabsTop()) / TAB);
        if (mx < gridLeft() || my < tabsTop() || col >= TABS_PER_ROW || row >= tabRows()) {
            return -2;
        }
        int index = row * TABS_PER_ROW + col;
        return index <= categories.size() ? index - 1 : -2;
    }

    private void drawTab(GuiGraphicsExtractor graphics, int index, ItemStack icon, int mouseX, int mouseY) {
        int slot = index + 1;
        int x = gridLeft() + (slot % TABS_PER_ROW) * TAB;
        int y = tabsTop() + (slot / TABS_PER_ROW) * TAB;
        boolean selected = index == category;
        graphics.fill(x, y, x + TAB - 2, y + TAB - 2, selected ? 0xFFFFFFFF : 0xFF373737);
        graphics.fill(x + 1, y + 1, x + TAB - 3, y + TAB - 3, selected ? 0xFFC6C6C6 : 0xFF8B8B8B);
        graphics.item(icon, x + 2, y + 2);
    }

    private int maxScroll() {
        return Math.max(0, (shown.size() + COLUMNS - 1) / COLUMNS - visibleRows());
    }

    private int indexAt(double mx, double my) {
        int col = (int) Math.floor((mx - gridLeft()) / SLOT);
        int row = (int) Math.floor((my - gridTop()) / SLOT);
        if (mx < gridLeft() || my < gridTop() || col >= COLUMNS || row >= visibleRows()) {
            return -1;
        }
        int index = (row + scroll) * COLUMNS + col;
        return index < shown.size() ? index : -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            int tab = tabAt(event.x(), event.y());
            if (tab >= -1) {
                this.category = tab;
                this.scroll = 0;
                filter();
                return true;
            }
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

    private Block currentFrame() {
        Identifier id = Identifier.tryParse(parent.info().frameBlock());
        return id == null ? null : BuiltInRegistries.BLOCK.getValue(id);
    }

    /** Selects a tab by index (-1 = all); used by the client game test. */
    public void selectCategory(int index) {
        this.category = Math.max(-1, Math.min(index, categories.size() - 1));
        this.scroll = 0;
        filter();
    }

    public int categoryCount() {
        return categories.size();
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
        graphics.fill(gx - 1, gy - 1, gx + COLUMNS * SLOT + 1, gy + visibleRows() * SLOT + 1, 0xFF373737);
        graphics.fill(gx, gy, gx + COLUMNS * SLOT, gy + visibleRows() * SLOT, 0xFF8B8B8B);
        drawTab(graphics, -1, new ItemStack(Items.COMPASS), mouseX, mouseY);
        for (int i = 0; i < categories.size(); i++) {
            drawTab(graphics, i, categories.get(i).icon(), mouseX, mouseY);
        }
        int hovered = indexAt(mouseX, mouseY);
        Block current = currentFrame();
        for (int row = 0; row < visibleRows(); row++) {
            for (int col = 0; col < COLUMNS; col++) {
                int index = (row + scroll) * COLUMNS + col;
                if (index >= shown.size()) {
                    break;
                }
                int sx = gx + col * SLOT;
                int sy = gy + row * SLOT;
                if (shown.get(index) == current) {
                    graphics.fill(sx, sy, sx + SLOT, sy + SLOT, 0xFFFFFFFF);
                    graphics.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, 0xFF5D9E3C);
                }
                if (index == hovered) {
                    graphics.fill(sx, sy, sx + SLOT, sy + SLOT, 0x80FFFFFF);
                }
                graphics.item(new ItemStack(shown.get(index)), sx + 1, sy + 1);
            }
        }
        if (shown.isEmpty()) {
            graphics.centeredText(this.font, Component.translatable("true_portals.editor.frame.none"), this.left + WIDTH / 2,
                    gy + visibleRows() * SLOT / 2 - 4, 0xFFFFFFFF);
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        if (hovered >= 0) {
            graphics.setTooltipForNextFrame(this.font, List.of(shown.get(hovered).getName()), Optional.empty(), mouseX, mouseY);
        }
        int tab = tabAt(mouseX, mouseY);
        if (tab >= -1) {
            Component name = tab == -1 ? Component.translatable("true_portals.editor.frame.all") : categories.get(tab).name();
            graphics.setTooltipForNextFrame(this.font, List.of(name), Optional.empty(), mouseX, mouseY);
        }
    }
}
