package net.mavenmc.essentials.client.inventory;

import it.unimi.dsi.fastutil.Hash;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenCustomHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import net.mavenmc.essentials.config.SortOrder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Puts slots into the wanted order of their items. */
final class ItemOrder {
    private static final Hash.Strategy<ItemStack> SAME_ITEM_AND_COMPONENTS = new Hash.Strategy<>() {
        @Override
        public int hashCode(ItemStack stack) {
            return stack == null ? 0 : ItemStack.hashItemAndComponents(stack);
        }

        @Override
        public boolean equals(ItemStack a, ItemStack b) {
            return a == b || a != null && b != null && ItemStack.isSameItemSameComponents(a, b);
        }
    };

    /** Places in the creative search tab: of each item, and of each variant (potions, enchanted books ...). */
    private static final Object2IntMap<Item> ITEM_RANKS = new Object2IntOpenHashMap<>();
    private static final Object2IntMap<ItemStack> VARIANT_RANKS = new Object2IntOpenCustomHashMap<>(SAME_ITEM_AND_COMPONENTS);
    /** The tab content the ranks were made from. */
    private static Collection<ItemStack> rankedItems = List.of();
    private static int rankedSize;

    static {
        ITEM_RANKS.defaultReturnValue(Integer.MAX_VALUE);
        VARIANT_RANKS.defaultReturnValue(Integer.MAX_VALUE);
    }

    private ItemOrder() {
    }

    /** Menu indexes of the filled slots, sorted by their items. */
    static List<Integer> sorted(Minecraft minecraft, List<Slot> slots, SortOrder order) {
        updateRanks(minecraft);
        List<Slot> filled = new ArrayList<>(slots.size());
        Object2IntMap<ItemStack> amounts = new Object2IntOpenCustomHashMap<>(SAME_ITEM_AND_COMPONENTS);
        for (Slot slot : slots) {
            if (slot.hasItem()) {
                filled.add(slot);
                amounts.put(slot.getItem(), amounts.getInt(slot.getItem()) + slot.getItem().getCount());
            }
        }
        Comparator<ItemStack> creative = Comparator.<ItemStack>comparingInt(stack -> ITEM_RANKS.getInt(stack.getItem()))
                .thenComparingInt(VARIANT_RANKS::getInt);
        Comparator<ItemStack> name = Comparator.comparing(stack -> stack.getHoverName().getString(), String.CASE_INSENSITIVE_ORDER);
        Comparator<ItemStack> itemId = Comparator.comparing(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        Comparator<ItemStack> first = switch (order) {
            case CREATIVE -> creative;
            case NAME -> name.thenComparing(creative);
            case ITEM_ID -> itemId.thenComparing(creative);
            case AMOUNT -> Comparator.<ItemStack>comparingInt(amounts::getInt).reversed().thenComparing(creative);
        };
        // The last steps keep variants of one item in a fixed order, so sorting twice changes nothing.
        Comparator<ItemStack> complete = first.thenComparing(itemId).thenComparing(name)
                .thenComparingInt(ItemStack::getDamageValue).thenComparingInt(ItemStack::hashItemAndComponents);
        filled.sort(Comparator.comparing(Slot::getItem, complete));
        return filled.stream().map(slot -> slot.index).toList();
    }

    /**
     * Vanilla fills the creative tabs only when the creative inventory opens for the first time; this does the same,
     * including the search trees that the creative screen updates only together with the tabs.
     */
    private static void updateRanks(Minecraft minecraft) {
        ClientPacketListener connection = minecraft.getConnection();
        if (connection == null || minecraft.level == null || minecraft.player == null) {
            return;
        }
        HolderLookup.Provider registries = minecraft.level.registryAccess();
        boolean operatorTab = minecraft.player.canUseGameMasterBlocks() && minecraft.options.operatorItemsTab().get();
        if (CreativeModeTabs.tryRebuildTabContents(connection.enabledFeatures(), operatorTab, registries)) {
            List<ItemStack> all = List.copyOf(CreativeModeTabs.searchTab().getDisplayItems());
            connection.searchTrees().updateCreativeTooltips(registries, all);
            connection.searchTrees().updateCreativeTags(all);
        }
        Collection<ItemStack> items = CreativeModeTabs.searchTab().getDisplayItems();
        if (items == rankedItems && items.size() == rankedSize) {
            return;
        }
        ITEM_RANKS.clear();
        VARIANT_RANKS.clear();
        int rank = 0;
        for (ItemStack stack : items) {
            ITEM_RANKS.putIfAbsent(stack.getItem(), rank);
            VARIANT_RANKS.putIfAbsent(stack, rank);
            rank++;
        }
        rankedItems = items;
        rankedSize = items.size();
    }
}
