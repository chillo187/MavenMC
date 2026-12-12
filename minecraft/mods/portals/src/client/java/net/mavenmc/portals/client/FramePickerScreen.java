package net.mavenmc.portals.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import net.mavenmc.portals.design.IgnitionItems;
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
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Block and item list of the portal designer: frame blocks from the creative tabs "Building blocks", "Colored blocks" and
 * "Natural blocks" (TP8e), or ignition items in the tabs tools, liquids and items (TP8h) – plus "All" and a search field
 * inside the chosen tab. The current choice is marked; a click chooses an entry and returns to the designer.
 */
public final class FramePickerScreen extends Screen {
    /** What the list offers: frame blocks (block ids) or ignition items (item ids). */
    public enum Mode { FRAME, IGNITION }

    private static final int WIDTH = 236;
    private static final int HEIGHT = 250;
    private static final int SLOT = 18;
    private static final int COLUMNS = 12;
    private static final int VISIBLE_ROWS = 9;
    private static final int TAB = 22;
    private static final int TABS_PER_ROW = 9;
    private static final int TEXT = 0xFF404040;

    private final Screen parent;
    private final Mode mode;
    private final String current;
    private final Consumer<String> onPick;
    private final List<Item> all = new ArrayList<>();
    /** Creative categories with allowed entries, in the creative inventory's order. */
    private final List<Category> categories = new ArrayList<>();
    /** Chosen tab: -1 = all. */
    private int category = -1;
    private List<Item> shown = List.of();
    private EditBox search;
    private int scroll;
    private int left;
    private int top;

    /** Frame block list for the designer of an existing portal. */
    public FramePickerScreen(PortalEditorScreen parent) {
        this(parent, Mode.FRAME, parent.currentFrame(), parent::pickFrame);
    }

    FramePickerScreen(Screen parent, Mode mode, String current, Consumer<String> onPick) {
        super(Component.translatable(mode == Mode.FRAME ? "true_portals.editor.frame.title" : "true_portals.designer.item_title"));
        this.parent = parent;
        this.mode = mode;
        this.current = current;
        this.onPick = onPick;
        if (mode == Mode.IGNITION) {
            // Ignition: only the agreed categories (owner decision 2026-12-12): tools, liquids, items.
            ignitionCategory(IgnitionItems.Category.TOOLS, Items.FLINT_AND_STEEL);
            ignitionCategory(IgnitionItems.Category.LIQUIDS, Items.WATER_BUCKET);
            ignitionCategory(IgnitionItems.Category.ITEMS, Items.ENDER_EYE);
        } else {
            // Frames: only the building, coloured and natural blocks of the creative inventory (owner decision 2026-12-12).
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level != null) {
                CreativeModeTabs.tryRebuildTabContents(minecraft.level.enabledFeatures(), false, minecraft.level.registryAccess());
                for (ResourceKey<CreativeModeTab> key : FRAME_TABS) {
                    CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(key);
                    if (tab == null) {
                        continue;
                    }
                    List<Item> items = new ArrayList<>();
                    for (ItemStack stack : tab.getDisplayItems()) {
                        if (allowed(stack.getItem()) && !items.contains(stack.getItem())) {
                            items.add(stack.getItem());
                        }
                    }
                    if (!items.isEmpty()) {
                        categories.add(new Category(tab.getDisplayName(), tab.getIconItem(), items));
                    }
                }
            }
        }
        for (Category c : categories) {
            for (Item item : c.items()) {
                if (!all.contains(item)) {
                    all.add(item);
                }
            }
        }
    }

    private static final List<ResourceKey<CreativeModeTab>> FRAME_TABS =
            List.of(CreativeModeTabs.BUILDING_BLOCKS, CreativeModeTabs.COLORED_BLOCKS, CreativeModeTabs.NATURAL_BLOCKS);

    private void ignitionCategory(IgnitionItems.Category category, Item icon) {
        categories.add(new Category(Component.translatable("true_portals.designer.ignition_category." + category.name().toLowerCase(Locale.ROOT)),
                new ItemStack(icon), new ArrayList<>(IgnitionItems.items(category))));
    }

    private boolean allowed(Item item) {
        return switch (mode) {
            case FRAME -> item instanceof BlockItem block && FrameBlocks.allowed(block.getBlock());
            case IGNITION -> IgnitionItems.method(item) != null;
        };
    }

    private String idOf(Item item) {
        return mode == Mode.FRAME && item instanceof BlockItem block
                ? BuiltInRegistries.BLOCK.getKey(block.getBlock()).toString()
                : BuiltInRegistries.ITEM.getKey(item).toString();
    }

    /** One creative category: name, icon and its allowed entries. */
    private record Category(Component name, ItemStack icon, List<Item> items) {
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
        List<Item> result = new ArrayList<>();
        for (Item item : category < 0 ? all : categories.get(category).items()) {
            if (query.isEmpty() || new ItemStack(item).getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)
                    || BuiltInRegistries.ITEM.getKey(item).getPath().contains(query)) {
                result.add(item);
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

    private void drawTab(GuiGraphicsExtractor graphics, int index, ItemStack icon) {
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
                selectCategory(tab);
                return true;
            }
            int index = indexAt(event.x(), event.y());
            if (index >= 0) {
                this.minecraft.gui.setScreen(parent);
                onPick.accept(idOf(shown.get(index)));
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

    /** Selects a tab by index (-1 = all); also used by the client game test. */
    public void selectCategory(int index) {
        this.category = Math.max(-1, Math.min(index, categories.size() - 1));
        this.scroll = 0;
        filter();
    }

    public int categoryCount() {
        return categories.size();
    }

    private Item currentItem() {
        Identifier id = Identifier.tryParse(current);
        if (id == null) {
            return null;
        }
        return mode == Mode.FRAME ? BuiltInRegistries.BLOCK.getValue(id).asItem() : BuiltInRegistries.ITEM.getValue(id);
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
        PortalEditorScreen.centered(graphics, this.font, this.title, this.left + WIDTH / 2, this.top + 9, TEXT);
        drawTab(graphics, -1, new ItemStack(Items.COMPASS));
        for (int i = 0; i < categories.size(); i++) {
            drawTab(graphics, i, categories.get(i).icon());
        }
        int gx = gridLeft();
        int gy = gridTop();
        int rows = visibleRows();
        graphics.fill(gx - 1, gy - 1, gx + COLUMNS * SLOT + 1, gy + rows * SLOT + 1, 0xFF373737);
        graphics.fill(gx, gy, gx + COLUMNS * SLOT, gy + rows * SLOT, 0xFF8B8B8B);
        int hovered = indexAt(mouseX, mouseY);
        Item chosen = currentItem();
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < COLUMNS; col++) {
                int index = (row + scroll) * COLUMNS + col;
                if (index >= shown.size()) {
                    break;
                }
                int sx = gx + col * SLOT;
                int sy = gy + row * SLOT;
                if (shown.get(index) == chosen) {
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
                    gy + rows * SLOT / 2 - 4, 0xFFFFFFFF);
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        if (hovered >= 0) {
            graphics.setTooltipForNextFrame(this.font, List.of(new ItemStack(shown.get(hovered)).getHoverName()), Optional.empty(), mouseX, mouseY);
        }
        int tab = tabAt(mouseX, mouseY);
        if (tab >= -1) {
            Component name = tab == -1 ? Component.translatable("true_portals.editor.frame.all") : categories.get(tab).name();
            graphics.setTooltipForNextFrame(this.font, List.of(name), Optional.empty(), mouseX, mouseY);
        }
    }
}
