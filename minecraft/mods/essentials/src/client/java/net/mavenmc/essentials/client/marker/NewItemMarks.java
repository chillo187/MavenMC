package net.mavenmc.essentials.client.marker;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.config.MarkerSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Remembers which stacks of the player inventory were newly picked up (package E4). A mark belongs to the item, so it
 * moves along when the item is sorted or moved to another slot.
 *
 * <p>The game reports every item the player picks up; only then, and while there are marks, the slots are compared once
 * per tick. Items that only change their place (sorting, auto refill, crafting screens) are never new.
 */
public final class NewItemMarks {
    /** How long after the pick-up the stack may arrive in the inventory. */
    private static final int ARRIVAL_TICKS = 20;
    /** How long a mark survives while its item is in no slot and not on the cursor. */
    private static final int MOVE_TICKS = 10;
    private static final int SLOTS = Inventory.SLOT_OFFHAND + 1;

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

    private static void update(LocalPlayer player) {
        Inventory inventory = player.getInventory();
        List<Integer> changed = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!ItemStack.isSameItemSameComponents(BEFORE[slot], inventory.getItem(slot))) {
                changed.add(slot);
                if (MARKS[slot] != null) {
                    MOVING.add(new Waiting(MARKS[slot], MOVE_TICKS));
                    MARKS[slot] = null;
                }
            }
        }
        for (int slot : changed) {
            ItemStack now = inventory.getItem(slot);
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

    private static void remember(LocalPlayer player) {
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack now = player.getInventory().getItem(slot);
            if (BEFORE[slot] == null || !ItemStack.matches(BEFORE[slot], now)) {
                BEFORE[slot] = now.copy();
            }
        }
        carriedBefore = player.containerMenu.getCarried().copy();
    }

    private static int amount(LocalPlayer player, ItemStack kind) {
        int amount = count(player.containerMenu.getCarried(), kind);
        for (int slot = 0; slot < SLOTS; slot++) {
            amount += count(player.getInventory().getItem(slot), kind);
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
