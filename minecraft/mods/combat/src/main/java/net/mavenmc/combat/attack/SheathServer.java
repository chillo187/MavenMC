package net.mavenmc.combat.attack;

import net.mavenmc.combat.config.CombatConfig;
import net.mavenmc.combat.guard.GuardServer;
import net.mavenmc.combat.weapon.SheathedWeapons;
import net.mavenmc.combat.weapon.WeaponTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Sheathing and drawing (owner decision 2026-12-05): the sheathe key puts the weapon in the main hand (and the
 * off-hand weapon of a dual pair) into the weapon slot on the body – it stays visible on the back or at the belt while
 * the player uses tools, torches or the bare hands. The key draws it again into the hand: the main hand if it is
 * empty, otherwise a free hotbar slot, which is then selected. Holding another weapon and pressing the key swaps it with
 * the sheathed one. Server thread only.
 */
public final class SheathServer {
    private SheathServer() {
    }

    public static SheathedWeapons sheathed(ServerPlayer player) {
        return player.getAttachedOrElse(SheathedWeapons.ATTACHMENT, SheathedWeapons.EMPTY);
    }

    /** The sheathe/draw key. */
    public static void toggle(ServerPlayer player, CombatConfig config) {
        if (!player.isAlive() || player.isSpectator() || player.isUsingItem() || AttackServer.isAttacking(player)) {
            return;
        }
        Inventory inventory = player.getInventory();
        SheathedWeapons stored = sheathed(player);
        ItemStack hand = player.getMainHandItem();
        boolean weaponInHand = sheathable(player, hand, config);
        GuardServer.lower(player);
        if (weaponInHand) {
            // Sheathe (and swap with a weapon that was already sheathed).
            boolean dual = WeaponTypes.wielding(player.level().registryAccess(), player, config.weaponTypesByName())
                    .map(WeaponTypes.Wielding::dual).orElse(false);
            ItemStack off = dual ? player.getOffhandItem() : ItemStack.EMPTY;
            inventory.setItem(inventory.getSelectedSlot(), stored.main());
            if (dual) {
                inventory.setItem(Inventory.SLOT_OFFHAND, stored.off());
            } else if (!stored.off().isEmpty()) {
                give(player, stored.off());
            }
            player.setAttached(SheathedWeapons.ATTACHMENT, new SheathedWeapons(hand, off));
            sound(player, false);
        } else if (!stored.isEmpty()) {
            // Draw into the empty hand or a free hotbar slot.
            int slot = hand.isEmpty() ? inventory.getSelectedSlot() : freeHotbarSlot(inventory);
            if (slot < 0) {
                return; // no room in the hotbar: the weapon stays sheathed
            }
            inventory.setSelectedSlot(slot);
            inventory.setItem(slot, stored.main());
            if (!stored.off().isEmpty()) {
                if (player.getOffhandItem().isEmpty()) {
                    inventory.setItem(Inventory.SLOT_OFFHAND, stored.off());
                } else {
                    give(player, stored.off());
                }
            }
            player.removeAttached(SheathedWeapons.ATTACHMENT);
            sound(player, true);
        }
    }

    /** Items with a weapon type, plus bows and crossbows (owner request 2026-12-06) and the tag {@code true_combat:sheathable}. */
    public static boolean sheathable(ServerPlayer player, ItemStack stack, CombatConfig config) {
        return !stack.isEmpty() && (WeaponTypes.of(player.level().registryAccess(), stack, config.weaponTypesByName()).isPresent()
                || isRanged(stack));
    }

    /** Ranged weapons hang on the back: vanilla bows and crossbows (also other mods' subclasses) and the tag. */
    public static boolean isRanged(ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem || stack.is(SHEATHABLE);
    }

    /** Further items that can be sheathed onto the back (e.g. a weapon mod's ranged weapons that are no bows). */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> SHEATHABLE = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "sheathable"));

    private static int freeHotbarSlot(Inventory inventory) {
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            if (inventory.getItem(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack) && !stack.isEmpty()) {
            Containers.dropItemStack(player.level(), player.getX(), player.getY(), player.getZ(), stack);
        }
    }

    private static void sound(ServerPlayer player, boolean draw) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                draw ? SoundEvents.ARMOR_EQUIP_IRON : SoundEvents.ARMOR_EQUIP_GENERIC, SoundSource.PLAYERS, 0.6F, draw ? 1.2F : 0.9F);
    }

    /**
     * Before the player dies: the sheathed weapons go back into the inventory, so they drop with it like every other
     * item. Two cases leave them sheathed: a totem of undying in a hand will save the player (the death event runs
     * before the totem), and with keepInventory the weapons stay on the body through the respawn (the attachment is
     * copied on death) – putting them into a full inventory would drop them.
     *
     * @param keepInventory whether the game rule keepInventory is on
     */
    public static void beforeDeath(ServerPlayer player, net.minecraft.world.damagesource.DamageSource source, boolean keepInventory) {
        SheathedWeapons stored = sheathed(player);
        if (stored.isEmpty() || keepInventory || totemSaves(player, source)) {
            return;
        }
        player.removeAttached(SheathedWeapons.ATTACHMENT);
        give(player, stored.main());
        give(player, stored.off());
    }

    /** Whether a totem of undying (any item with death protection) in a hand saves the player from this damage. */
    static boolean totemSaves(ServerPlayer player, net.minecraft.world.damagesource.DamageSource source) {
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        for (net.minecraft.world.InteractionHand hand : net.minecraft.world.InteractionHand.values()) {
            if (player.getItemInHand(hand).has(net.minecraft.core.component.DataComponents.DEATH_PROTECTION)) {
                return true;
            }
        }
        return false;
    }
}
