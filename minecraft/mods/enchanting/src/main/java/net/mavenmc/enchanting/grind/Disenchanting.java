package net.mavenmc.enchanting.grind;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.Optional;
import net.mavenmc.enchanting.network.Rules;
import net.mavenmc.enchanting.network.RulesPayload;
import net.minecraft.core.Holder;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Disenchanting at the grindstone (spec 3.3, after Grind Enchantments), no extra block:
 * <ul>
 *   <li>enchanted item + plain book → enchanted book with all non-curse enchantments at full level; the item
 *       stays, without those enchantments;</li>
 *   <li>enchanted book with several enchantments + plain book → the first enchantment moves to the new book.</li>
 * </ul>
 * Curses never move (vanilla rule). Costs experience levels per moved enchantment. Without a plain book the
 * grindstone works exactly as in vanilla.
 */
public final class Disenchanting {
    /** What happens when the result is taken. {@code source} is the slot (0 or 1) of the enchanted stack. */
    public record Plan(int source, ItemStack result, int moved) {
        public int cost(RulesPayload rules) {
            return moved * rules.grindCost();
        }
    }

    private Disenchanting() {
    }

    /** The disenchanting plan for the two grindstone inputs, if they are an enchanted stack and a plain book. */
    public static Optional<Plan> plan(ItemStack first, ItemStack second) {
        if (!Rules.current().grindEnabled()) {
            return Optional.empty();
        }
        if (second.is(Items.BOOK) && !first.is(Items.BOOK)) {
            return planFor(0, first);
        }
        if (first.is(Items.BOOK) && !second.is(Items.BOOK)) {
            return planFor(1, second);
        }
        return Optional.empty();
    }

    private static Optional<Plan> planFor(int source, ItemStack enchanted) {
        ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(enchanted);
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        boolean fromBook = enchanted.is(Items.ENCHANTED_BOOK);
        int[] moved = {0};
        EnchantmentHelper.updateEnchantments(book, result -> {
            for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
                if (isCurse(entry.getKey()) || fromBook && moved[0] == 1) {
                    continue;
                }
                result.set(entry.getKey(), entry.getIntValue());
                moved[0]++;
            }
        });
        if (moved[0] == 0) {
            return Optional.empty();
        }
        if (fromBook && nonCurses(enchantments) < 2) {
            // A book with a single enchantment would only be copied onto another book: nothing to split.
            return Optional.empty();
        }
        return Optional.of(new Plan(source, book, moved[0]));
    }

    /** Whether the player can pay for the plan (creative players always can). */
    public static boolean affordable(Plan plan, Player player) {
        return player.hasInfiniteMaterials() || player.experienceLevel >= plan.cost(Rules.current());
    }

    /**
     * Applies the plan when the result is taken: removes the moved enchantments from the source, uses up one
     * book and charges the levels. The source item stays in its slot.
     */
    public static void apply(Plan plan, Container inputs, Player player) {
        ItemStack source = inputs.getItem(plan.source()).copy();
        ItemEnchantments moved = EnchantmentHelper.getEnchantmentsForCrafting(plan.result());
        EnchantmentHelper.updateEnchantments(source, remaining -> remaining.removeIf(moved.keySet()::contains));
        if (source.is(Items.ENCHANTED_BOOK) && EnchantmentHelper.getEnchantmentsForCrafting(source).isEmpty()) {
            source = source.transmuteCopy(Items.BOOK);
        }
        ItemStack books = inputs.getItem(1 - plan.source()).copy();
        books.shrink(1);
        if (!player.hasInfiniteMaterials()) {
            player.giveExperienceLevels(-plan.cost(Rules.current()));
        }
        inputs.setItem(1 - plan.source(), books.isEmpty() ? ItemStack.EMPTY : books);
        inputs.setItem(plan.source(), source);
    }

    private static boolean isCurse(Holder<Enchantment> enchantment) {
        return enchantment.is(EnchantmentTags.CURSE);
    }

    private static int nonCurses(ItemEnchantments enchantments) {
        int count = 0;
        for (Holder<Enchantment> enchantment : enchantments.keySet()) {
            if (!isCurse(enchantment)) {
                count++;
            }
        }
        return count;
    }
}
