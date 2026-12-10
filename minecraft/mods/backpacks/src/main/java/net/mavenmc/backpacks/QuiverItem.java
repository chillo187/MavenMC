package net.mavenmc.backpacks;

import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The Quiver item: right-click opens its 3 x 3 arrow inventory; sneak + right-click puts it on the back. In inventories it
 * takes arrows like a bundle.
 */
public class QuiverItem extends Item {
    public QuiverItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (player.isSecondaryUseActive()) {
                BackSlot.equipFromHand(serverPlayer, hand);
            } else {
                ItemStack stack = player.getItemInHand(hand);
                int locked = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
                QuiverMenu.open(serverPlayer, stack, changed -> { }, locked, p -> p.getItemInHand(hand) == stack, null);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * The quiver on the cursor clicked on a slot, like a bundle: left-click takes the slot's arrows in; right-click on
     * an empty slot puts the last arrow stack there.
     */
    @Override
    public boolean overrideStackedOnOther(ItemStack quiver, Slot slot, ClickAction action, Player player) {
        ItemStack other = slot.getItem();
        if (action == ClickAction.PRIMARY && Quiver.mayHold(other)) {
            int fits = Quiver.insert(quiver.copy(), other.copy());
            if (fits > 0) {
                Quiver.insert(quiver, slot.safeTake(other.getCount(), fits, player));
                playSound(player, SoundEvents.BUNDLE_INSERT);
            } else {
                playSound(player, SoundEvents.BUNDLE_INSERT_FAIL);
            }
            return true;
        }
        if (action == ClickAction.SECONDARY && other.isEmpty()) {
            ItemStack removed = Quiver.removeLast(quiver);
            if (!removed.isEmpty()) {
                ItemStack rest = slot.safeInsert(removed);
                if (!rest.isEmpty()) {
                    Quiver.insert(quiver, rest);
                }
                playSound(player, SoundEvents.BUNDLE_REMOVE_ONE);
            }
            return true;
        }
        return false;
    }

    /**
     * Arrows on the cursor clicked on a quiver in a slot (also a quiver installed in a backpack bay): left-click puts
     * them in; right-click with an empty cursor takes the last arrow stack out.
     */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack quiver, ItemStack other, Slot slot, ClickAction action, Player player,
                                            SlotAccess access) {
        if (action == ClickAction.PRIMARY && Quiver.mayHold(other)) {
            if (Quiver.insert(quiver, other) > 0) {
                playSound(player, SoundEvents.BUNDLE_INSERT);
                slot.setChanged();
            } else {
                playSound(player, SoundEvents.BUNDLE_INSERT_FAIL);
            }
            return true;
        }
        if (action == ClickAction.SECONDARY && other.isEmpty()) {
            ItemStack removed = Quiver.removeLast(quiver);
            if (!removed.isEmpty()) {
                access.set(removed);
                playSound(player, SoundEvents.BUNDLE_REMOVE_ONE);
                slot.setChanged();
            }
            return true;
        }
        return false;
    }

    private static void playSound(Player player, net.minecraft.sounds.SoundEvent sound) {
        player.playSound(sound, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
    }

    /** Hovering shows the arrows like a bundle: a slot grid, or "Empty" with a short description, and a fill bar. */
    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        return Optional.of(new QuiverTooltip(stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY),
                Quiver.count(stack), Quiver.capacity()));
    }

    /** Quivers never go into shulker boxes, bundles or backpacks (no nesting). */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }
}
