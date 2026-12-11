package net.mavenmc.backpacks;

import java.util.function.Consumer;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * The Tool Belt (modules rework M3, spec section 13): nine tools in the item, worn in the belt slot or installed in the
 * worn backpack's tool belt bay. The tool wheel swaps the held item with a belt slot (like gigaherz's Tool Belt).
 */
public final class ToolBelt {
    public static final int SIZE = ModuleItem.SIZE;

    /** The active tool belt of a player and how to save a changed copy of it. */
    public record Ref(ItemStack belt, Consumer<ItemStack> save) {
    }

    private static ToolBeltItem item;

    private ToolBelt() {
    }

    public static ToolBeltItem item() {
        return item;
    }

    static void register() {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, TrueBackpacks.id("tool_belt"));
        item = Registry.register(BuiltInRegistries.ITEM, key, new ToolBeltItem(new Item.Properties()
                .stacksTo(1)
                .component(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                // The contents are shown like a bundle (ModuleTooltip), not as vanilla's text lines.
                .component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.CONTAINER, true))
                .setId(key)));
    }

    /** Tools: single (non-stackable) items that may go into containers – no shulker boxes, backpacks or modules. */
    public static boolean mayHold(ItemStack stack) {
        return !stack.isEmpty() && stack.getMaxStackSize() == 1 && stack.getItem().canFitInsideContainerItems();
    }

    /**
     * The tool belt that works for this player: worn in the belt slot, else installed in the worn backpack's tool belt
     * bay; null if there is none.
     */
    public static Ref active(Player player) {
        ItemStack worn = BeltSlot.worn(player);
        if (worn.getItem() instanceof ToolBeltItem) {
            return new Ref(worn, changed -> {
                var inventory = BeltSlot.inventory(player);
                if (inventory != null) {
                    inventory.setItem(0, changed);
                }
            });
        }
        ItemStack backpack = BackSlot.worn(player);
        if (backpack.getItem() instanceof BackpackItem && BackpackModule.active(backpack, BackpackModule.TOOL_BELT)) {
            return new Ref(BackpackModule.installed(backpack, BackpackModule.TOOL_BELT),
                    changed -> BackpackModule.install(backpack, BackpackModule.TOOL_BELT, changed));
        }
        return null;
    }

    /**
     * The tool wheel chose a belt slot: the held item and that slot swap. If the held item is no tool, it goes into a
     * free inventory slot instead (and nothing happens without one). False if nothing changed.
     */
    public static boolean swap(Player player, int slot) {
        Ref ref = active(player);
        if (ref == null || slot < 0 || slot >= SIZE || player.isSpectator()) {
            return false;
        }
        NonNullList<ItemStack> items = ModuleItem.contents(ref.belt());
        ItemStack held = player.getMainHandItem();
        ItemStack tool = items.get(slot);
        if (held.isEmpty() && tool.isEmpty()) {
            return false;
        }
        if (held.isEmpty() || mayHold(held)) {
            items.set(slot, held.copy());
        } else {
            int free = player.getInventory().getFreeSlot();
            if (tool.isEmpty() || free < 0) {
                return false;
            }
            player.getInventory().setItem(free, held.copy());
            items.set(slot, ItemStack.EMPTY);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        ModuleItem.store(ref.belt(), items);
        ref.save().accept(ref.belt());
        return true;
    }
}
