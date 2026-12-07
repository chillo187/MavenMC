package net.mavenmc.accessories.client.render;

import eu.pb4.trinkets.api.client.TrinketRendererRegistry;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.mavenmc.accessories.Accessory;
import net.mavenmc.accessories.AccessoryItems;
import net.mavenmc.accessories.TrueAccessories;
import net.mavenmc.accessories.client.AccessoriesClientConfig;
import net.mavenmc.accessories.client.TrueAccessoriesClient;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/**
 * Which model and texture each accessory wears (owner decision 2026-12-07: the Artifacts models). Rings and belts are
 * not drawn (Q14). Textures: {@code tools/accessories/third_party/import_models.py}.
 */
public final class WornAccessoryModels {
    private static final ModelLayerLocation HEART_NECKLACE = layer("heart_necklace", AccessoryMeshes::heartNecklace, 64, 48);
    private static final ModelLayerLocation CHARM_OF_SHRINKING = layer("charm_of_shrinking", AccessoryMeshes::charmOfShrinking, 64, 48);
    private static final ModelLayerLocation CROWN = layer("crown", AccessoryMeshes::crown, 64, 32);
    private static final ModelLayerLocation ANGLERS_HAT = layer("anglers_hat", AccessoryMeshes::anglersHat, 32, 32);
    private static final ModelLayerLocation SNORKEL = layer("snorkel", AccessoryMeshes::snorkel, 64, 32);
    private static final ModelLayerLocation GOGGLES = layer("goggles", AccessoryMeshes::nightVisionGoggles, 32, 32);
    private static final ModelLayerLocation GLOVE_WIDE = layer("glove_wide", () -> AccessoryMeshes.glove(false), 32, 32);
    private static final ModelLayerLocation GLOVE_SLIM = layer("glove_slim", () -> AccessoryMeshes.glove(true), 32, 32);
    private static final ModelLayerLocation CLAWS_WIDE = layer("claws_wide", () -> AccessoryMeshes.claws(false), 32, 16);
    private static final ModelLayerLocation CLAWS_SLIM = layer("claws_slim", () -> AccessoryMeshes.claws(true), 32, 16);
    private static final ModelLayerLocation BOOTS_SMALL = layer("boots_small", () -> AccessoryMeshes.boots(0.5F), 32, 32);
    private static final ModelLayerLocation BOOTS_LARGE = layer("boots_large", () -> AccessoryMeshes.boots(1.25F), 32, 32);
    private static final ModelLayerLocation BUNNY_HOPPERS = layer("bunny_hoppers", AccessoryMeshes::bunnyHoppers, 64, 32);
    private static final ModelLayerLocation FLIPPERS = layer("flippers", AccessoryMeshes::flippers, 64, 64);
    private static final ModelLayerLocation STEADFAST_SPIKES = layer("steadfast_spikes", AccessoryMeshes::steadfastSpikes, 64, 32);

    private WornAccessoryModels() {
    }

    private static ModelLayerLocation layer(String name, Supplier<MeshDefinition> mesh, int width, int height) {
        ModelLayerLocation location = new ModelLayerLocation(TrueAccessories.id(name), "main");
        ModelLayerRegistry.registerModelLayer(location, () -> LayerDefinition.create(mesh.get(), width, height));
        return location;
    }

    private static Identifier texture(String name) {
        return TrueAccessories.id("textures/entity/accessory/" + name + ".png");
    }

    private static AccessoriesClientConfig config() {
        return TrueAccessoriesClient.config();
    }

    private static final Predicate<HumanoidRenderState> NECKLACES = s -> config().showNecklaces();
    private static final Predicate<HumanoidRenderState> HEAD_PIECES = s -> config().showHeadPieces()
            && (config().headPiecesOverHelmet() || s.headEquipment.isEmpty());
    private static final Predicate<HumanoidRenderState> GLASSES = s -> config().showGlasses();
    private static final Predicate<HumanoidRenderState> GLOVES = s -> config().showGloves();
    private static final Predicate<HumanoidRenderState> SHOES = s -> config().showShoes();

    /** Registers the layers (class load) and one renderer per drawn accessory. */
    public static void register() {
        Function<Identifier, RenderType> cutout = RenderTypes::armorCutoutNoCull;
        Function<Identifier, RenderType> translucent = RenderTypes::entityTranslucent;

        for (Accessory necklace : new Accessory[] {Accessory.GOLDEN_HEART_NECKLACE, Accessory.IRON_SHIELD_NECKLACE,
                Accessory.PRISMARINE_NECKLACE, Accessory.BLAZE_NECKLACE, Accessory.NETHERITE_NECKLACE}) {
            simple(necklace, NECKLACES, HEART_NECKLACE, translucent, null);
        }
        simple(Accessory.SHRINKING_CHARM, NECKLACES, CHARM_OF_SHRINKING, translucent, null);

        simple(Accessory.GOLDEN_CIRCLET, HEAD_PIECES, CROWN, cutout, null);
        simple(Accessory.DIAMOND_CROWN, HEAD_PIECES, CROWN, cutout, null);
        simple(Accessory.FEATHER_CIRCLET, HEAD_PIECES, ANGLERS_HAT, cutout, null);

        simple(Accessory.DIVING_GOGGLES, GLASSES, SNORKEL, translucent, null);
        simple(Accessory.MINERS_GOGGLES, GLASSES, GOGGLES, cutout, "miners_goggles_overlay");
        simple(Accessory.COPPER_MONOCLE, GLASSES, GOGGLES, cutout, "copper_monocle_overlay");

        arms(Accessory.LEATHER_GLOVES, GLOVE_WIDE, GLOVE_SLIM, "leather_gloves_wide", "leather_gloves_slim");
        arms(Accessory.IRON_GAUNTLETS, GLOVE_WIDE, GLOVE_SLIM, "iron_gauntlets_wide", "iron_gauntlets_slim");
        arms(Accessory.CLIMBERS_GLOVES, CLAWS_WIDE, CLAWS_SLIM, "climbers_gloves", "climbers_gloves");

        simple(Accessory.RABBIT_FOOT_SHOES, SHOES, BUNNY_HOPPERS, cutout, null);
        simple(Accessory.FLIPPERS, SHOES, FLIPPERS, cutout, null);
        simple(Accessory.STEADFAST_SPIKES, SHOES, STEADFAST_SPIKES, cutout, null);
        // Running shoes sit a little wider over boots (Artifacts BootArtifactRenderer).
        TrinketRendererRegistry.registerRenderer(AccessoryItems.get(Accessory.RUNNING_SHOES), context -> {
            HumanoidModel<HumanoidRenderState> small = model(context, BOOTS_SMALL, cutout);
            HumanoidModel<HumanoidRenderState> large = model(context, BOOTS_LARGE, cutout);
            Identifier texture = texture("running_shoes");
            return new WornAccessoryRenderer(SHOES, s -> s.feetEquipment.isEmpty() ? small : large, s -> texture, null);
        });
    }

    private static HumanoidModel<HumanoidRenderState> model(EntityRendererProvider.Context context, ModelLayerLocation layer,
            Function<Identifier, RenderType> renderType) {
        return new HumanoidModel<>(context.bakeLayer(layer), renderType);
    }

    private static void simple(Accessory accessory, Predicate<HumanoidRenderState> shown, ModelLayerLocation layer,
            Function<Identifier, RenderType> renderType, String glow) {
        Identifier texture = texture(accessory.itemId());
        Identifier glowTexture = glow == null ? null : texture(glow);
        TrinketRendererRegistry.registerRenderer(AccessoryItems.get(accessory), context -> {
            HumanoidModel<HumanoidRenderState> model = model(context, layer, renderType);
            return new WornAccessoryRenderer(shown, s -> model, s -> texture, glowTexture);
        });
    }

    private static void arms(Accessory accessory, ModelLayerLocation wide, ModelLayerLocation slim, String wideTexture,
            String slimTexture) {
        Identifier wideId = texture(wideTexture);
        Identifier slimId = texture(slimTexture);
        TrinketRendererRegistry.registerRenderer(AccessoryItems.get(accessory), context -> {
            HumanoidModel<HumanoidRenderState> wideModel = model(context, wide, RenderTypes::armorCutoutNoCull);
            HumanoidModel<HumanoidRenderState> slimModel = model(context, slim, RenderTypes::armorCutoutNoCull);
            return new WornAccessoryRenderer(GLOVES, s -> WornAccessoryRenderer.slim(s) ? slimModel : wideModel,
                    s -> WornAccessoryRenderer.slim(s) ? slimId : wideId, null);
        });
    }
}
