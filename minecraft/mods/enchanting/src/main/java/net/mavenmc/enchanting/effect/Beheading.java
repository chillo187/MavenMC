package net.mavenmc.enchanting.effect;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.FillPlayerHead;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * Beheading (spec 3.5 #5): a mob or player killed by a player with a Beheading axe drops its head with a chance
 * of 3 % per level. Added to the normal death drops (Fabric loot event), so the doMobLoot rule and other mods'
 * drops keep working; a head that already dropped (e.g. a wither skeleton skull) is not doubled.
 */
public final class Beheading {
    public static final float CHANCE_PER_LEVEL = 0.03f;

    private static final Map<EntityType<?>, Item> HEADS = Map.of(
            EntityTypes.ZOMBIE, Items.ZOMBIE_HEAD,
            EntityTypes.SKELETON, Items.SKELETON_SKULL,
            EntityTypes.WITHER_SKELETON, Items.WITHER_SKELETON_SKULL,
            EntityTypes.CREEPER, Items.CREEPER_HEAD,
            EntityTypes.PIGLIN, Items.PIGLIN_HEAD,
            EntityTypes.PLAYER, Items.PLAYER_HEAD);

    private Beheading() {
    }

    /** Fabric MODIFY_DROPS: adds the head to the death drops when the roll succeeds. */
    public static void addHead(LootContext context, List<ItemStack> drops) {
        Entity dead = context.getOptional(LootContextParams.THIS_ENTITY);
        DamageSource source = context.getOptional(LootContextParams.DAMAGE_SOURCE);
        if (dead == null || source == null || context.getOptional(LootContextParams.LAST_DAMAGE_PLAYER) == null) {
            return;
        }
        ItemStack weapon = source.getWeaponItem();
        int level = TrueEnchantments.level(context.getLevel().registryAccess(), TrueEnchantments.BEHEADING, weapon);
        ItemStack head = rollHead(dead.getType(), level, context.getRandom());
        if (head.isEmpty() || drops.stream().anyMatch(stack -> stack.is(head.getItem()))) {
            return;
        }
        if (head.is(Items.PLAYER_HEAD)) {
            drops.add(new FillPlayerHead(Optional.empty(), LootContext.EntityTarget.THIS).run(head, context));
        } else {
            drops.add(head);
        }
    }

    /** The head for this entity type when the roll succeeds, else an empty stack. */
    public static ItemStack rollHead(EntityType<?> type, int level, RandomSource random) {
        Item head = HEADS.get(type);
        if (head == null || level <= 0 || random.nextFloat() >= CHANCE_PER_LEVEL * level) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(head);
    }
}
