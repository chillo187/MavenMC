package net.mavenmc.enchanting.table;

import net.mavenmc.enchanting.TrueEnchanting;
import net.mavenmc.enchanting.config.EnchantingConfig;
import net.mavenmc.enchanting.mixin.EnchantmentMenuAccessor;
import net.mavenmc.enchanting.mixin.PlayerAccessor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;

/**
 * Rerolling the enchanting table offers (spec 3.2, after Easy Magic): new random offers for a small lapis and
 * experience-point cost. The gamble stays – the offers are as random as vanilla ones, only the hint is shown.
 * Server side; every request is checked here.
 */
public final class Reroll {
    /** Why a reroll did not happen (for tests and logs). */
    public enum Result {
        DONE, DISABLED, NO_TABLE, NO_OFFERS, NOT_ENOUGH_LAPIS, NOT_ENOUGH_XP
    }

    private Reroll() {
    }

    public static Result reroll(ServerPlayer player) {
        EnchantingConfig config = TrueEnchanting.config();
        if (!config.rerollEnabled()) {
            return Result.DISABLED;
        }
        if (!(player.containerMenu instanceof EnchantmentMenu menu) || !menu.stillValid(player)) {
            return Result.NO_TABLE;
        }
        if (!hasOffers(menu)) {
            return Result.NO_OFFERS;
        }
        EnchantmentMenuAccessor access = (EnchantmentMenuAccessor) menu;
        Container slots = access.trueEnchanting$enchantSlots();
        if (!player.hasInfiniteMaterials()) {
            ItemStack lapis = slots.getItem(1);
            if (lapis.getCount() < config.rerollLapis()) {
                return Result.NOT_ENOUGH_LAPIS;
            }
            if (Experience.totalPoints(player.experienceLevel, player.experienceProgress) < config.rerollXp()) {
                return Result.NOT_ENOUGH_XP;
            }
            lapis.shrink(config.rerollLapis());
            player.giveExperiencePoints(-config.rerollXp());
        }
        int seed = player.getRandom().nextInt();
        ((PlayerAccessor) player).trueEnchanting$setEnchantmentSeed(seed);
        access.trueEnchanting$enchantmentSeed().set(seed);
        // setChanged (not only slotsChanged): saves and syncs the kept slots, so a used-up lapis disappears
        // for everyone, and recomputes the offers of every open menu.
        slots.setChanged();
        player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0f, 1.0f);
        return Result.DONE;
    }

    /** The table currently offers at least one enchantment (an enchantable item lies in it). */
    public static boolean hasOffers(EnchantmentMenu menu) {
        for (int cost : menu.costs) {
            if (cost > 0) {
                return true;
            }
        }
        return false;
    }
}
