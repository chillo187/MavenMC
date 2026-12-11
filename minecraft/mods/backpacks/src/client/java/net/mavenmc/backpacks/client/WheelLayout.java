package net.mavenmc.backpacks.client;

import java.util.ArrayList;
import java.util.List;
import net.mavenmc.backpacks.ModuleItem;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;

/**
 * The nine segments of the quiver / tool wheel (owner-approved design 2026-12-11).
 * <ul>
 *   <li>Quiver: one segment per arrow type with the total count (two stacks of arrows are one segment), then one free
 *       segment per empty slot; the remaining segments are greyed – the quiver has no room left for another type.</li>
 *   <li>Tool belt: one segment per slot (tool or free).</li>
 * </ul>
 */
final class WheelLayout {
    enum State { ITEM, FREE, FULL }

    /** One segment: the item shown (one of its stacks), the total count and the slot it stands for (-1 if none). */
    record Segment(ItemStack shown, int count, int slot, State state) {
    }

    private WheelLayout() {
    }

    static List<Segment> quiver(NonNullList<ItemStack> contents) {
        List<Segment> segments = new ArrayList<>();
        List<Integer> free = new ArrayList<>();
        for (int slot = 0; slot < contents.size(); slot++) {
            ItemStack stack = contents.get(slot);
            if (stack.isEmpty()) {
                free.add(slot);
                continue;
            }
            int existing = -1;
            for (int i = 0; i < segments.size(); i++) {
                if (ItemStack.isSameItemSameComponents(segments.get(i).shown(), stack)) {
                    existing = i;
                }
            }
            if (existing < 0) {
                segments.add(new Segment(stack, stack.getCount(), slot, State.ITEM));
            } else {
                Segment s = segments.get(existing);
                segments.set(existing, new Segment(s.shown(), s.count() + stack.getCount(), s.slot(), State.ITEM));
            }
        }
        for (int slot : free) {
            segments.add(new Segment(ItemStack.EMPTY, 0, slot, State.FREE));
        }
        while (segments.size() < ModuleItem.SIZE) {
            segments.add(new Segment(ItemStack.EMPTY, 0, -1, State.FULL));
        }
        return segments;
    }

    static List<Segment> toolBelt(NonNullList<ItemStack> contents) {
        List<Segment> segments = new ArrayList<>();
        for (int slot = 0; slot < contents.size(); slot++) {
            ItemStack stack = contents.get(slot);
            segments.add(stack.isEmpty() ? new Segment(ItemStack.EMPTY, 0, slot, State.FREE)
                    : new Segment(stack, stack.getCount(), slot, State.ITEM));
        }
        return segments;
    }

    /** The segment holding the chosen quiver slot (its arrow type), or -1. */
    static int chosen(List<Segment> segments, NonNullList<ItemStack> contents, int selectedSlot) {
        ItemStack selected = selectedSlot >= 0 && selectedSlot < contents.size() ? contents.get(selectedSlot) : ItemStack.EMPTY;
        if (selected.isEmpty()) {
            return -1;
        }
        for (int i = 0; i < segments.size(); i++) {
            if (segments.get(i).state() == State.ITEM && ItemStack.isSameItemSameComponents(segments.get(i).shown(), selected)) {
                return i;
            }
        }
        return -1;
    }
}
