package net.mavenmc.essentials.client.food;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.consume_effects.ConsumeEffect;

/** Food values of an item and what eating it would do (package G1, port of AppleSkin's FoodHelper). */
final class FoodValues {
    static final float REGEN_EXHAUSTION_INCREMENT = 6.0F;
    static final float MAX_EXHAUSTION = 4.0F;
    private static final FoodProperties EMPTY_FOOD = new FoodProperties.Builder().build();

    /** Food and how it is consumed. */
    record Food(FoodProperties food, Consumable consumable, ItemStack stack) {
    }

    private FoodValues() {
    }

    static boolean isFood(ItemStack stack) {
        return stack.has(DataComponents.FOOD) && stack.has(DataComponents.CONSUMABLE);
    }

    static boolean canConsume(Player player, FoodProperties food) {
        return player.canEat(food.canAlwaysEat());
    }

    /** The food values of {@code stack}, or null if it is no food. */
    static Food query(ItemStack stack) {
        if (!isFood(stack)) {
            return null;
        }
        return new Food(stack.getOrDefault(DataComponents.FOOD, EMPTY_FOOD), stack.getOrDefault(DataComponents.CONSUMABLE, Consumables.DEFAULT_FOOD),
                stack);
    }

    /** Food with a harmful effect (rotten flesh, raw chicken…) uses the green hunger icons. */
    static boolean isRotten(Consumable consumable) {
        for (ConsumeEffect effect : consumable.onConsumeEffects()) {
            if (effect instanceof ApplyStatusEffectsConsumeEffect apply) {
                for (MobEffectInstance instance : apply.effects()) {
                    if (instance.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** Health the food will restore: natural regeneration from the new hunger and saturation, plus regeneration effects. */
    static float estimatedHealthIncrement(Player player, Food food) {
        if (!player.isHurt()) {
            return 0;
        }
        FoodData stats = player.getFoodData();
        int foodLevel = Math.min(stats.getFoodLevel() + food.food().nutrition(), 20);
        float healthIncrement = 0;
        if (foodLevel >= 18.0F && FoodClient.naturalRegeneration()) {
            float saturationLevel = Math.min(stats.getSaturationLevel() + food.food().saturation(), (float) foodLevel);
            healthIncrement = estimatedHealthIncrement(foodLevel, saturationLevel, FoodClient.exhaustion(player));
        }
        for (ConsumeEffect effect : food.consumable().onConsumeEffects()) {
            if (effect instanceof ApplyStatusEffectsConsumeEffect apply) {
                for (MobEffectInstance instance : apply.effects()) {
                    if (instance.getEffect() == MobEffects.REGENERATION) {
                        healthIncrement += (float) Math.floor(instance.getDuration() / Math.max(50 >> instance.getAmplifier(), 1));
                        break;
                    }
                }
            }
        }
        return healthIncrement;
    }

    static float estimatedHealthIncrement(int foodLevel, float saturationLevel, float exhaustionLevel) {
        float health = 0;
        if (!Float.isFinite(exhaustionLevel) || !Float.isFinite(saturationLevel)) {
            return 0;
        }
        while (foodLevel >= 18) {
            while (exhaustionLevel > MAX_EXHAUSTION) {
                exhaustionLevel -= MAX_EXHAUSTION;
                if (saturationLevel > 0) {
                    saturationLevel = Math.max(saturationLevel - 1, 0);
                } else {
                    foodLevel -= 1;
                }
            }
            // Float.compare treats values too small to change the exhaustion as zero (no endless loop).
            if (foodLevel >= 20 && Float.compare(saturationLevel, Float.MIN_NORMAL) > 0) {
                // Fast regeneration: jump straight to the step where exhaustion passes its maximum.
                float limitedSaturationLevel = Math.min(saturationLevel, REGEN_EXHAUSTION_INCREMENT);
                float exhaustionUntilAboveMax = Math.nextUp(MAX_EXHAUSTION) - exhaustionLevel;
                int steps = Math.max(1, (int) Math.ceil(exhaustionUntilAboveMax / limitedSaturationLevel));
                health += (limitedSaturationLevel / REGEN_EXHAUSTION_INCREMENT) * steps;
                exhaustionLevel += limitedSaturationLevel * steps;
            } else if (foodLevel >= 18) {
                health += 1;
                exhaustionLevel += REGEN_EXHAUSTION_INCREMENT;
            }
        }
        return health;
    }
}
