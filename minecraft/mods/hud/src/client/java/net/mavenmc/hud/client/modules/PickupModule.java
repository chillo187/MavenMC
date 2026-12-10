package net.mavenmc.hud.client.modules;

import java.util.HashSet;
import java.util.Set;
import net.mavenmc.hud.api.HudModule;
import net.mavenmc.hud.client.TrueHudClient;
import net.mavenmc.hud.config.HudConfig;
import net.mavenmc.hud.config.PickupSettings;
import net.mavenmc.hud.layout.ModuleLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Pick-up Notifier (reference: Pick Up Notifier). Lists what the own player picked up: items, experience and
 * arrows, bottom right. Entries of the same item are combined, stay {@code displayTicks} and then slide out to
 * the side while text and background fade (D5: the icon is not faded, no render mixins).
 *
 * <p>Storage: a fixed array of reusable entries (no growing collections, nothing allocated while drawing).
 */
public final class PickupModule implements HudModule {
    /** Most entries kept; Pick Up Notifier limits the list to half the screen height, we additionally cap it. */
    static final int CAPACITY = 16;
    private static final int ROW = 18;
    private static final int ICON = 16;
    private static final int GAP = 3;
    private static final int SLIDE_TICKS = 20;
    private static final int XP_COLOR = 0xFF80FF20;
    private static final Identifier TOOLTIP_BACKGROUND = Identifier.fromNamespaceAndPath("minecraft", "tooltip/background");
    private static final Identifier TOOLTIP_FRAME = Identifier.fromNamespaceAndPath("minecraft", "tooltip/frame");

    private static PickupModule instance;
    /** Icon of experience entries, created on first use (items are not registered yet when the class loads). */
    private ItemStack experienceIcon;

    private static final class Entry {
        ItemStack stack = ItemStack.EMPTY;
        boolean experience;
        /** The combined "Various items" entry (Loot Journal). */
        boolean various;
        /** Ticks left of the pulse animation. */
        int pulse;
        boolean named;
        int count;
        int age;
        String name = "";
        String text = "";
        int color;
        int textWidth;
    }

    private final Entry[] entries = new Entry[CAPACITY];
    /** Entries in use: index 0 is the oldest (top), size-1 the newest (bottom). */
    private int size;
    private int width;
    private boolean dirty;

    private static final int PULSE_TICKS = 6;
    /** New entries created in the current tick, for the "Various items" limit. */
    private int newThisTick;
    private ItemStack variousIcon;

    private String hiddenSource;
    private final Set<Item> hidden = new HashSet<>();
    private final java.util.List<net.minecraft.tags.TagKey<Item>> hiddenTags = new java.util.ArrayList<>();
    private final Set<String> hiddenMods = new HashSet<>();

    public PickupModule() {
        for (int i = 0; i < CAPACITY; i++) {
            entries[i] = new Entry();
        }
        instance = this;
    }

    @Override
    public String id() {
        return HudConfig.PICKUPS;
    }

    @Override
    public Component name() {
        return Component.translatable("true_hud.module.pickups");
    }

    @Override
    public ModuleLayout defaultLayout() {
        return HudConfig.BUILT_IN_DEFAULTS.get(HudConfig.PICKUPS);
    }

    /** Called by the packet mixin on the game thread, before the picked-up entity is removed. */
    public static void onTake(Minecraft minecraft, int entityId, int collectorId, int amount) {
        PickupModule module = instance;
        if (module == null || minecraft.player == null || minecraft.level == null
                || collectorId != minecraft.player.getId() || !TrueHudClient.config().visible(HudConfig.PICKUPS)) {
            return; // only the own pick-ups (owner decision 5)
        }
        PickupSettings settings = TrueHudClient.config().pickups();
        if (settings.disableInCreative() && minecraft.player.isCreative()) {
            return;
        }
        Entity entity = minecraft.level.getEntity(entityId);
        if (entity instanceof ItemEntity item && settings.items()) {
            module.add(settings, item.getItem(), Math.max(1, amount), false);
        } else if (entity instanceof AbstractArrow arrow && settings.arrows()) {
            module.add(settings, arrow.getPickupItemStackOrigin(), Math.max(1, amount), false);
        } else if (entity instanceof ExperienceOrb orb && settings.experience()) {
            module.add(settings, ItemStack.EMPTY, orb.getValue(), true);
        }
    }

    /**
     * Partial pick-up reported by the server part (I3c). When only part of a stack fits into the inventory the
     * game sends no pick-up packet at all (Inventory.add returns false), so the item would be missing from the
     * list; Pick Up Notifier fixes this with its server part, we do the same. The item entity is still there.
     */
    public static void onPartialPickup(Minecraft minecraft, int entityId, int amount) {
        if (minecraft.player != null) {
            onTake(minecraft, entityId, minecraft.player.getId(), amount);
        }
    }

    private Entry add(PickupSettings settings, ItemStack stack, int count, boolean experience) {
        if (!experience && (stack.isEmpty() || isHidden(settings, stack)
                || (settings.journal().hideCommon() && stack.getRarity() == net.minecraft.world.item.Rarity.COMMON))) {
            return null;
        }
        boolean named = !experience && stack.has(DataComponents.CUSTOM_NAME);
        Entry target = experience ? findExperience() : findCombinable(settings, stack, named);
        int limit = settings.journal().variousLimit();
        if (target == null && !experience && limit > 0 && newThisTick >= limit) {
            // Too many different items at once (Loot Journal): the rest go into one "Various items" entry.
            target = findVarious();
            if (target == null) {
                target = newEntry();
                target.stack = ItemStack.EMPTY;
                target.experience = false;
                target.various = true;
                target.named = false;
                target.count = 0;
                target.name = Component.translatable("true_hud.pickups.various").getString();
                target.color = 0xFFFFFFFF;
            }
        }
        if (target == null) {
            newThisTick++;
            target = newEntry();
            target.various = false;
            target.stack = experience ? ItemStack.EMPTY : stack.copyWithCount(1);
            target.experience = experience;
            target.named = named;
            target.count = 0;
            if (experience) {
                target.name = Component.translatable("true_hud.pickups.experience").getString();
                target.color = XP_COLOR;
            } else {
                target.name = stack.getHoverName().getString();
                // The styled name carries the rarity colour (as in tooltips).
                net.minecraft.network.chat.TextColor rarity = stack.getStyledHoverName().getStyle().getColor();
                target.color = settings.rarityColor() && rarity != null ? 0xFF000000 | rarity.getValue() : 0xFFFFFFFF;
            }
        }
        if (target.count > 0 && settings.journal().pulse()) {
            target.pulse = PULSE_TICKS; // the entry got more (Loot Journal)
        }
        target.count += count;
        target.age = 0; // more of the same item: the entry stays longer (like Pick Up Notifier)
        dirty = true;
        return target;
    }

    private Entry newEntry() {
        if (size == CAPACITY) {
            // Drop the oldest entry; reuse its object.
            Entry oldest = entries[0];
            System.arraycopy(entries, 1, entries, 0, CAPACITY - 1);
            entries[CAPACITY - 1] = oldest;
            size--;
        }
        Entry entry = entries[size++];
        entry.pulse = 0;
        return entry;
    }

    private Entry findVarious() {
        for (int i = 0; i < size; i++) {
            if (entries[i].various) {
                return entries[i];
            }
        }
        return null;
    }

    /** Count of the newest entry (for the client game test). */
    public int newestCount() {
        return size == 0 ? 0 : entries[size - 1].count;
    }

    private Entry findExperience() {
        for (int i = 0; i < size; i++) {
            if (entries[i].experience) {
                return entries[i];
            }
        }
        return null;
    }

    private Entry findCombinable(PickupSettings settings, ItemStack stack, boolean named) {
        if (settings.combine() == PickupSettings.Combine.NEVER
                || (named && settings.combine() == PickupSettings.Combine.EXCLUDE_NAMED)) {
            return null;
        }
        for (int i = 0; i < size; i++) {
            Entry entry = entries[i];
            if (entry.experience || entry.various || entry.age >= settings.displayTicks()) {
                continue; // an entry already leaving is not reused
            }
            boolean same = settings.combine() == PickupSettings.Combine.ALWAYS
                    ? entry.stack.is(stack.getItem())
                    : !entry.named && ItemStack.isSameItemSameComponents(entry.stack, stack);
            if (same) {
                return entry;
            }
        }
        return null;
    }

    /** Hidden items, item tags ("#…") and mods ("@…"); the list is parsed again only when the setting changes. */
    private boolean isHidden(PickupSettings settings, ItemStack stack) {
        String source = settings.hiddenItems();
        if (!source.equals(hiddenSource)) {
            hiddenSource = source;
            hidden.clear();
            hiddenTags.clear();
            hiddenMods.clear();
            for (String raw : source.split(",")) {
                String part = raw.trim();
                if (part.startsWith("@") && part.length() > 1) {
                    hiddenMods.add(part.substring(1));
                } else if (part.startsWith("#")) {
                    Identifier id = Identifier.tryParse(part.substring(1));
                    if (id != null) {
                        hiddenTags.add(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, id));
                    }
                } else if (!part.isEmpty()) {
                    Identifier id = Identifier.tryParse(part);
                    if (id != null) {
                        BuiltInRegistries.ITEM.getOptional(id).ifPresent(hidden::add);
                    }
                }
            }
        }
        if (hidden.contains(stack.getItem())) {
            return true;
        }
        for (int i = 0; i < hiddenTags.size(); i++) {
            if (stack.is(hiddenTags.get(i))) {
                return true;
            }
        }
        return !hiddenMods.isEmpty() && hiddenMods.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace());
    }

    @Override
    public void tick(Minecraft minecraft) {
        if (minecraft.player == null) {
            size = 0;
            return;
        }
        newThisTick = 0;
        PickupSettings settings = TrueHudClient.config().pickups();
        int end = settings.displayTicks() + (settings.fadeOut() ? SLIDE_TICKS : 0);
        int kept = 0;
        for (int i = 0; i < size; i++) {
            Entry entry = entries[i];
            if (entry.pulse > 0) {
                entry.pulse--;
            }
            if (++entry.age < end) {
                entries[i] = entries[kept];
                entries[kept++] = entry;
            } else {
                dirty = true;
            }
        }
        size = kept;
        if (settings.inventoryTotal() && size > 0 && minecraft.player.tickCount % 10 == 0) {
            dirty = true; // inventory totals change after the pick-up is synced
        }
        if (dirty) {
            rebuild(minecraft, settings);
        }
    }

    private void rebuild(Minecraft minecraft, PickupSettings settings) {
        dirty = false;
        int max = 0;
        for (int i = 0; i < size; i++) {
            Entry entry = entries[i];
            StringBuilder text = new StringBuilder();
            if (settings.showName()) {
                text.append(entry.name);
            }
            boolean amountText = settings.amount() == PickupSettings.AmountStyle.TEXT
                    || settings.amount() == PickupSettings.AmountStyle.BOTH || entry.experience;
            if (amountText && (entry.count > 1 || settings.showSingleCount() || entry.experience)) {
                String number = number(settings, entry.count);
                text.insert(0, entry.experience ? "+" + number + " " : "");
                if (!entry.experience) {
                    text.append(text.isEmpty() ? "" : " ").append('x').append(number);
                }
            }
            if (settings.inventoryTotal() && !entry.experience && !entry.various) {
                text.append(" (").append(total(minecraft.player.getInventory(), entry.stack.getItem())).append(')');
            }
            entry.text = text.toString().strip();
            entry.textWidth = minecraft.font.width(entry.text);
            int row = entry.textWidth + (settings.showIcon() ? ICON + (entry.textWidth > 0 ? GAP : 0) : 0);
            max = Math.max(max, row);
        }
        width = max;
    }

    /** Amount as text; with short numbers 1000 → 1K, 12500 → 12K, 1500000 → 1.5M (Loot Journal). */
    static String number(PickupSettings settings, int count) {
        if (!settings.journal().shortNumbers() || count < 1000) {
            return Integer.toString(count);
        }
        if (count < 1_000_000) {
            return count < 10_000 && count % 1000 >= 100
                    ? (count / 1000) + "." + (count % 1000 / 100) + "K" : (count / 1000) + "K";
        }
        return count < 10_000_000 && count % 1_000_000 >= 100_000
                ? (count / 1_000_000) + "." + (count % 1_000_000 / 100_000) + "M" : (count / 1_000_000) + "M";
    }

    private static int total(Inventory inventory, Item item) {
        int total = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    /** Rows that fit into half the screen height (like Pick Up Notifier). */
    private int visibleRows(Minecraft minecraft) {
        int maxRows = Math.max(1, minecraft.getWindow().getGuiScaledHeight() / 2 / ROW);
        return Math.min(size, maxRows);
    }

    @Override
    public boolean hasContent(Minecraft minecraft) {
        return size > 0;
    }

    @Override
    public int width(Minecraft minecraft) {
        return width;
    }

    @Override
    public int height(Minecraft minecraft) {
        int rows = visibleRows(minecraft);
        // The entry backgrounds reach the outer edge of the module box (2 px padding), so with offset 0 they sit
        // flush in the screen corner.
        return rows == 0 ? 0 : rows * ROW - 3;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, Minecraft minecraft, int textColor) {
        PickupSettings settings = TrueHudClient.config().pickups();
        int rows = visibleRows(minecraft);
        int first = size - rows; // the newest entries
        for (int row = 0; row < rows; row++) {
            Entry entry = entries[first + row];
            int rowWidth = entry.textWidth + (settings.showIcon() ? ICON + (entry.textWidth > 0 ? GAP : 0) : 0);
            float alpha = 1f;
            int slide = 0;
            if (settings.fadeOut() && entry.age > settings.displayTicks()) {
                float progress = Math.min(1f, (entry.age - settings.displayTicks()) / (float) SLIDE_TICKS);
                alpha = 1f - progress;
                slide = Math.round(progress * (rowWidth + 8));
            }
            int x = width - rowWidth + slide; // right-aligned rows, leaving to the right (screen edge)
            int y = row * ROW;
            int textY = y + (ICON - minecraft.font.lineHeight) / 2 + 1;
            drawBackground(graphics, settings.background(), x - 2, y - 1, rowWidth + 4, ROW, alpha);
            int textX = x;
            if (settings.showIcon()) {
                if (experienceIcon == null) {
                    experienceIcon = Items.EXPERIENCE_BOTTLE.getDefaultInstance();
                }
                if (variousIcon == null) {
                    variousIcon = Items.BUNDLE.getDefaultInstance();
                }
                ItemStack icon = entry.experience ? experienceIcon : entry.various ? variousIcon : entry.stack;
                org.joml.Matrix3x2fStack pose = graphics.pose();
                pose.pushMatrix();
                if (entry.pulse > 0) {
                    // Pulse: grows by up to 25 % and back (Loot Journal), around the icon centre.
                    float t = entry.pulse / (float) PULSE_TICKS;
                    float scale = 1f + 0.25f * (float) Math.sin(Math.PI * t);
                    pose.translate(x + ICON / 2f, y + ICON / 2f);
                    pose.scale(scale, scale);
                    pose.translate(-(x + ICON / 2f), -(y + ICON / 2f));
                }
                graphics.item(icon, x, y);
                if (!entry.experience && (settings.amount() == PickupSettings.AmountStyle.SPRITE
                        || settings.amount() == PickupSettings.AmountStyle.BOTH)) {
                    graphics.itemDecorations(minecraft.font, icon, x, y, entry.count > 1 || settings.showSingleCount()
                            ? number(settings, entry.count) : "");
                }
                pose.popMatrix();
                textX += ICON + GAP;
            }
            if (entry.textWidth > 0) {
                int a = Math.max(4, Math.round(alpha * 255)); // fully transparent text would be drawn opaque
                graphics.text(minecraft.font, entry.text, textX, textY, (a << 24) | (entry.color & 0xFFFFFF), true);
            }
        }
    }

    private static void drawBackground(GuiGraphicsExtractor graphics, PickupSettings.Background style, int x, int y,
                                       int w, int h, float alpha) {
        switch (style) {
            case CHAT -> graphics.fill(x, y, x + w, y + h, ((int) (alpha * 0x80) << 24));
            case TOOLTIP -> {
                // Vanilla tooltip sprites (nine-sliced, 9 px border around the content area).
                int color = ((int) (alpha * 255) << 24) | 0xFFFFFF;
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, TOOLTIP_BACKGROUND, x - 9, y - 9, w + 18, h + 18, color);
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, TOOLTIP_FRAME, x - 9, y - 9, w + 18, h + 18, color);
            }
            case NONE -> {
            }
        }
    }

    /** Text of the entries from oldest to newest (for the client game test). */
    public String entriesText() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < size; i++) {
            text.append(entries[i].text).append('\n');
        }
        return text.toString();
    }
}
