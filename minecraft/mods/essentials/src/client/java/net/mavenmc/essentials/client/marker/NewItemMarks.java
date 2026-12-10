package net.mavenmc.essentials.client.marker;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.client.inventory.InventoryScreens;
import net.mavenmc.essentials.config.MarkerSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Remembers which stacks of the player inventory were newly picked up (package E4). A mark belongs to the item, so it
 * moves along when the item is sorted or moved to another slot.
 *
 * <p>Items that go into the worn backpack of True Backpacks (inventory full, magnet module) are marked there too.
 *
 * <p>The game reports every item the player picks up; only then, and while there are marks, the slots are compared once
 * per tick. Items that only change their place (sorting, auto refill, crafting screens) are never new.
 */
public final class NewItemMarks {
    /** How long after the pick-up the stack may arrive in the inventory. */
    private static final int ARRIVAL_TICKS = 20;
    /** How long a mark survives while its item is in no slot and not on the cursor. */
    private static final int MOVE_TICKS = 10;
    /** Slots of the player inventory (with armor and off-hand), then those of the worn backpack. */
    public static final int BACKPACK_START = Inventory.SLOT_OFFHAND + 1;
    /** Slots of a backpack (True Backpacks). */
    private static final int BACKPACK_SLOTS = 54;
    public static final int SLOTS = BACKPACK_START + BACKPACK_SLOTS;

    /** A marked item and the color of its name. */
    private record Mark(ItemStack kind, int nameColor) {
    }

    /** A kind of item that is expected in, or on its way to, another slot. */
    private static final class Waiting {
        final Mark mark;
        int ticks;

        Waiting(Mark mark, int ticks) {
            this.mark = mark;
            this.ticks = ticks;
        }
    }

    private static final Mark[] MARKS = new Mark[SLOTS];
    /** Contents in the last tick; valid while tracking. */
    private static final ItemStack[] BEFORE = new ItemStack[SLOTS];
    private static final ItemStack[] NOW = new ItemStack[SLOTS];
    /** Id of the backpack menu that shows the worn backpack, or -1. */
    private static int wornMenu = -1;
    private static int checkedMenu = -1;
    private static ItemStack carriedBefore = ItemStack.EMPTY;
    private static boolean tracking;
    private static final List<Waiting> PICKED_UP = new ArrayList<>();
    private static final List<Waiting> MOVING = new ArrayList<>();
    private static LocalPlayer owner;
    private static boolean screenWasOpen;

    private NewItemMarks() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(NewItemMarks::tick);
    }

    /** The player picked up some of this item; called before the inventory shows it. */
    public static void pickedUp(LocalPlayer player, ItemStack stack) {
        if (stack.isEmpty() || !TrueEssentialsClient.CONFIG.get().marker().highlightNew()) {
            return;
        }
        if (player != owner) {
            reset();
            owner = player;
        }
        if (!tracking) {
            read(player);
            remember(player);
            tracking = true;
        }
        for (Waiting waiting : PICKED_UP) {
            if (ItemStack.isSameItemSameComponents(waiting.mark.kind, stack)) {
                waiting.ticks = ARRIVAL_TICKS;
                return;
            }
        }
        TextColor color = stack.getStyledHoverName().getStyle().getColor();
        PICKED_UP.add(new Waiting(new Mark(stack.copyWithCount(1), color == null ? 0xFFFFFFFF : 0xFF000000 | color.getValue()),
                ARRIVAL_TICKS));
    }

    public static boolean isMarked(int slot) {
        return slot >= 0 && slot < SLOTS && MARKS[slot] != null;
    }

    /** Color of the marked item's name. */
    static int nameColor(int slot) {
        return MARKS[slot].nameColor;
    }

    public static void clear(int slot) {
        MARKS[slot] = null;
    }

    private static void reset() {
        Arrays.fill(MARKS, null);
        PICKED_UP.clear();
        MOVING.clear();
        tracking = false;
        checkedMenu = -1;
        wornMenu = -1;
    }

    private static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        MarkerSettings settings = TrueEssentialsClient.CONFIG.get().marker();
        if (player != owner || !settings.highlightNew()) {
            reset();
            owner = player;
        }
        boolean screenOpen = minecraft.gui.screen() instanceof AbstractContainerScreen<?>;
        boolean closed = screenWasOpen && !screenOpen;
        screenWasOpen = screenOpen;
        if (!tracking) {
            return;
        }
        update(player);
        if (settings.clearOnSelect()) {
            clear(player.getInventory().getSelectedSlot());
        }
        if (closed && settings.clearOnClose()) {
            Arrays.fill(MARKS, null);
            MOVING.clear();
        }
        tracking = !PICKED_UP.isEmpty() || !MOVING.isEmpty() || hasMarks();
    }

    private static boolean hasMarks() {
        for (Mark mark : MARKS) {
            if (mark != null) {
                return true;
            }
        }
        return false;
    }

    /** Whether the open menu shows the worn backpack; its backpack slots then belong to the marks after the inventory. */
    public static boolean showsWornBackpack(AbstractContainerMenu menu) {
        return menu.containerId == wornMenu;
    }

    private static void update(LocalPlayer player) {
        read(player);
        List<Integer> changed = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!ItemStack.isSameItemSameComponents(BEFORE[slot], NOW[slot])) {
                changed.add(slot);
                if (MARKS[slot] != null) {
                    MOVING.add(new Waiting(MARKS[slot], MOVE_TICKS));
                    MARKS[slot] = null;
                }
            }
        }
        for (int slot : changed) {
            ItemStack now = NOW[slot];
            if (now.isEmpty()) {
                continue;
            }
            Waiting moved = find(MOVING, now);
            if (moved != null) {
                MOVING.remove(moved);
                MARKS[slot] = moved.mark;
                continue;
            }
            Waiting pickedUp = find(PICKED_UP, now);
            if (pickedUp != null && amount(player, now) > amountBefore(now)) {
                MARKS[slot] = pickedUp.mark;
            }
        }
        ItemStack carried = player.containerMenu.getCarried();
        MOVING.removeIf(waiting -> !ItemStack.isSameItemSameComponents(waiting.mark.kind, carried) && --waiting.ticks <= 0);
        PICKED_UP.removeIf(waiting -> --waiting.ticks <= 0);
        remember(player);
    }

    private static Waiting find(List<Waiting> list, ItemStack stack) {
        for (Waiting waiting : list) {
            if (ItemStack.isSameItemSameComponents(waiting.mark.kind, stack)) {
                return waiting;
            }
        }
        return null;
    }

    /**
     * The current contents: the inventory, then the worn backpack. While the worn backpack is open its menu is read,
     * because the menu and the inventory are updated together, the backpack item itself a moment later.
     */
    private static void read(LocalPlayer player) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < BACKPACK_START; slot++) {
            NOW[slot] = inventory.getItem(slot);
        }
        Arrays.fill(NOW, BACKPACK_START, SLOTS, ItemStack.EMPTY);
        ItemStack worn = BackpackAccess.worn(player);
        if (worn.isEmpty()) {
            return;
        }
        NonNullList<ItemStack> items = NonNullList.withSize(BACKPACK_SLOTS, ItemStack.EMPTY);
        worn.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        AbstractContainerMenu menu = player.containerMenu;
        if (menu.containerId != checkedMenu) {
            // A backpack screen shows the worn backpack when it shows the same contents (it may also be one in the hand).
            checkedMenu = menu.containerId;
            wornMenu = InventoryScreens.isBackpack(menu) && sameContents(menu, inventory, items) ? menu.containerId : -1;
        }
        for (int slot = 0; slot < BACKPACK_SLOTS; slot++) {
            NOW[BACKPACK_START + slot] = menu.containerId == wornMenu ? menu.slots.get(slot).getItem() : items.get(slot);
        }
    }

    private static boolean sameContents(AbstractContainerMenu menu, Inventory inventory, NonNullList<ItemStack> items) {
        if (menu.slots.size() < BACKPACK_SLOTS) {
            return false;
        }
        for (int slot = 0; slot < BACKPACK_SLOTS; slot++) {
            Slot shown = menu.slots.get(slot);
            if (shown.container == inventory || shown.getContainerSlot() != slot || !ItemStack.matches(shown.getItem(), items.get(slot))) {
                return false;
            }
        }
        return true;
    }

    private static void remember(LocalPlayer player) {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (BEFORE[slot] == null || !ItemStack.matches(BEFORE[slot], NOW[slot])) {
                BEFORE[slot] = NOW[slot].copy();
            }
        }
        carriedBefore = player.containerMenu.getCarried().copy();
    }

    private static int amount(LocalPlayer player, ItemStack kind) {
        int amount = count(player.containerMenu.getCarried(), kind);
        for (ItemStack stack : NOW) {
            amount += count(stack, kind);
        }
        return amount;
    }

    private static int amountBefore(ItemStack kind) {
        int amount = count(carriedBefore, kind);
        for (ItemStack stack : BEFORE) {
            amount += count(stack, kind);
        }
        return amount;
    }

    private static int count(ItemStack stack, ItemStack kind) {
        return ItemStack.isSameItemSameComponents(stack, kind) ? stack.getCount() : 0;
    }
}
