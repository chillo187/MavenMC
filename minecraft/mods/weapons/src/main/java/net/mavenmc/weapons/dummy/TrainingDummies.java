package net.mavenmc.weapons.dummy;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.mavenmc.weapons.TrueWeapons;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;

/** Registers the training dummy (entity, creative-only item without recipe, hit packet). */
public final class TrainingDummies {
    public static final ResourceKey<EntityType<?>> ENTITY_KEY =
            ResourceKey.create(Registries.ENTITY_TYPE, TrueWeapons.id("training_dummy"));
    public static final EntityType<TrainingDummy> TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, ENTITY_KEY,
            EntityType.Builder.<TrainingDummy>of(TrainingDummy::new, MobCategory.MISC)
                    .sized(0.8F, 2.125F).fireImmune().clientTrackingRange(10).build(ENTITY_KEY));
    public static final ResourceKey<Item> ITEM_KEY = ResourceKey.create(Registries.ITEM, TrueWeapons.id("training_dummy"));
    public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, ITEM_KEY,
            new TrainingDummyItem(new Item.Properties().stacksTo(16).setId(ITEM_KEY)));

    private TrainingDummies() {
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(TYPE, TrainingDummy.createAttributes());
        PayloadTypeRegistry.clientboundPlay().register(DummyHitPayload.TYPE, DummyHitPayload.CODEC);
    }

    static void reportHit(TrainingDummy dummy, float amount) {
        DummyHitPayload payload = new DummyHitPayload(dummy.getId(), amount);
        for (ServerPlayer player : PlayerLookup.tracking(dummy)) {
            if (ServerPlayNetworking.canSend(player, DummyHitPayload.TYPE)) {
                ServerPlayNetworking.send(player, payload);
            }
        }
    }
}
