package net.mavenmc.monsters.mudblaze;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.mavenmc.monsters.TrueMonsters;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

/** Registration of the Mud Blaze (working name): entity type, attributes, spawn egg, its mud ball and the ball's item. */
public final class MudBlazes {
    public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueMonsters.id("mud_blaze"));
    public static final ResourceKey<EntityType<?>> MUD_BALL_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            TrueMonsters.id("mud_ball"));
    /** Same size as the vanilla blaze (it uses the blaze model). Made of earth: not immune to fire. */
    public static final EntityType<MudBlaze> MUD_BLAZE = EntityType.Builder
            .<MudBlaze>of(MudBlaze::new, MobCategory.MONSTER)
            .sized(0.6F, 1.8F)
            .clientTrackingRange(8)
            .build(KEY);
    /** The thrown mud ball: small and fast-updating like the snowball. */
    public static final EntityType<MudBall> MUD_BALL = EntityType.Builder
            .<MudBall>of(MudBall::new, MobCategory.MISC)
            .sized(0.25F, 0.25F)
            .clientTrackingRange(4)
            .updateInterval(10)
            .noLootTable()
            .build(MUD_BALL_KEY);

    public static Item spawnEgg;
    /** Item that the flying mud ball shows and breaks into (like the snowball's); not in any creative tab. */
    public static Item mudBall;

    private MudBlazes() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, MUD_BLAZE);
        Registry.register(BuiltInRegistries.ENTITY_TYPE, MUD_BALL_KEY, MUD_BALL);
        FabricDefaultAttributeRegistry.register(MUD_BLAZE, MudBlaze.createAttributes());
        ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, TrueMonsters.id("mud_blaze_spawn_egg"));
        spawnEgg = Registry.register(BuiltInRegistries.ITEM, eggKey,
                new SpawnEggItem(new Item.Properties().spawnEgg(MUD_BLAZE).setId(eggKey)));
        ResourceKey<Item> ballKey = ResourceKey.create(Registries.ITEM, TrueMonsters.id("mud_ball"));
        mudBall = Registry.register(BuiltInRegistries.ITEM, ballKey, new Item(new Item.Properties().setId(ballKey)));
    }
}
