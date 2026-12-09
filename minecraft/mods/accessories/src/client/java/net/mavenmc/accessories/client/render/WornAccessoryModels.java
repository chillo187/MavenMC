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
 * Which model and texture each accessory wears (owner decision 2026-12-07: the Artifacts models). Rings and plain belts
 * are not drawn (Q14); the S2 belt charms are. Textures: {@code tools/accessories/third_party/import_models.py}.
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
    // S2 (2026-12-08)
    private static final ModelLayerLocation DRINKING_HAT = layer("drinking_hat", AccessoryMeshes::drinkingHat, 64, 32);
    private static final ModelLayerLocation COWBOY_HAT = layer("cowboy_hat", AccessoryMeshes::cowboyHat, 32, 32);
    private static final ModelLayerLocation PENDANT = layer("pendant", AccessoryMeshes::pendant, 64, 48);
    private static final ModelLayerLocation CHARM_OF_SINKING = layer("charm_of_sinking", AccessoryMeshes::charmOfSinking, 64, 48);
    private static final ModelLayerLocation OBSIDIAN_SKULL = layer("obsidian_skull", AccessoryMeshes::obsidianSkull, 32, 32);
    private static final ModelLayerLocation ANTIDOTE_VESSEL = layer("antidote_vessel", AccessoryMeshes::antidoteVessel, 32, 32);
    private static final ModelLayerLocation UNIVERSAL_ATTRACTOR = layer("universal_attractor", AccessoryMeshes::universalAttractor, 32, 32);
    private static final ModelLayerLocation GOLDEN_HOOK_WIDE = layer("golden_hook_wide", () -> AccessoryMeshes.goldenHook(false), 64, 32);
    private static final ModelLayerLocation GOLDEN_HOOK_SLIM = layer("golden_hook_slim", () -> AccessoryMeshes.goldenHook(true), 64, 32);
    private static final ModelLayerLocation PICKAXE_HEATER_WIDE = layer("pickaxe_heater_wide", () -> AccessoryMeshes.pickaxeHeater(false), 64, 32);
    private static final ModelLayerLocation PICKAXE_HEATER_SLIM = layer("pickaxe_heater_slim", () -> AccessoryMeshes.pickaxeHeater(true), 64, 32);
    private static final ModelLayerLocation BRACELET_WIDE = layer("bracelet_wide", () -> AccessoryMeshes.bracelet(false), 32, 32);
    private static final ModelLayerLocation BRACELET_SLIM = layer("bracelet_slim", () -> AccessoryMeshes.bracelet(true), 32, 32);
    private static final ModelLayerLocation VAMPIRE_FANGS = layer("vampire_fangs", AccessoryMeshes::vampireFangs, 32, 16);
    private static final ModelLayerLocation LUCKY_CHARM = layer("lucky_charm", AccessoryMeshes::luckyCharm, 64, 48);
    private static final ModelLayerLocation SNOWSHOES = layer("snowshoes", AccessoryMeshes::snowshoes, 64, 64);
    private static final ModelLayerLocation KITTY_SLIPPERS = layer("kitty_slippers", AccessoryMeshes::kittySlippers, 64, 32);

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
    /** Belt charms (S2); plain belts stay invisible (Q14). */
    private static final Predicate<HumanoidRenderState> BELTS = s -> config().showBelts();

    /** Registers the layers (class load) and one renderer per drawn accessory. */
    public static void register() {
        Function<Identifier, RenderType> cutout = RenderTypes::armorCutoutNoCull;
        Function<Identifier, RenderType> translucent = RenderTypes::entityTranslucent;

        for (Accessory necklace : new Accessory[] {Accessory.PANIC_NECKLACE, Accessory.IRON_SHIELD_NECKLACE,
                Accessory.PRISMARINE_NECKLACE, Accessory.BLAZE_NECKLACE, Accessory.NETHERITE_NECKLACE}) {
            simple(necklace, NECKLACES, HEART_NECKLACE, translucent, null);
        }
        simple(Accessory.SHRINKING_CHARM, NECKLACES, CHARM_OF_SHRINKING, translucent, null);

        simple(Accessory.GOLDEN_CIRCLET, HEAD_PIECES, CROWN, cutout, null);
        simple(Accessory.DIAMOND_CROWN, HEAD_PIECES, CROWN, cutout, null);
        simple(Accessory.ANGLERS_HAT, HEAD_PIECES, ANGLERS_HAT, cutout, null);

        simple(Accessory.DIVING_GOGGLES, GLASSES, SNORKEL, translucent, null);
        simple(Accessory.MINERS_GOGGLES, GLASSES, GOGGLES, cutout, "miners_goggles_overlay");
        simple(Accessory.COPPER_MONOCLE, GLASSES, GOGGLES, cutout, "copper_monocle_overlay");

        arms(Accessory.LEATHER_GLOVES, GLOVE_WIDE, GLOVE_SLIM, "leather_gloves_wide", "leather_gloves_slim");
        arms(Accessory.IRON_GAUNTLETS, GLOVE_WIDE, GLOVE_SLIM, "iron_gauntlets_wide", "iron_gauntlets_slim");
        arms(Accessory.DIGGING_CLAWS, CLAWS_WIDE, CLAWS_SLIM, "digging_claws", "digging_claws");

        simple(Accessory.RABBIT_FOOT_SHOES, SHOES, BUNNY_HOPPERS, cutout, null);
        simple(Accessory.FLIPPERS, SHOES, FLIPPERS, cutout, null);
        simple(Accessory.STEADFAST_SPIKES, SHOES, STEADFAST_SPIKES, cutout, null);
        // ---- S2 (2026-12-08) ----
        simple(Accessory.NOVELTY_DRINKING_HAT, HEAD_PIECES, DRINKING_HAT, cutout, null);
        simple(Accessory.PLASTIC_DRINKING_HAT, HEAD_PIECES, DRINKING_HAT, cutout, null);
        simple(Accessory.COWBOY_HAT, HEAD_PIECES, COWBOY_HAT, cutout, null);
        simple(Accessory.THORN_PENDANT, NECKLACES, PENDANT, translucent, null);
        simple(Accessory.CHARM_OF_SINKING, NECKLACES, CHARM_OF_SINKING, translucent, null);
        belt(Accessory.OBSIDIAN_SKULL, OBSIDIAN_SKULL, 4.5F, -4F, -0.5F);
        belt(Accessory.ANTIDOTE_VESSEL, ANTIDOTE_VESSEL, 4F, -3F, -0.5F);
        belt(Accessory.UNIVERSAL_ATTRACTOR, UNIVERSAL_ATTRACTOR, 2.5F, -3F, 0F);
        arms(Accessory.FIRE_GAUNTLET, GLOVE_WIDE, GLOVE_SLIM, "fire_gauntlet_wide", "fire_gauntlet_slim", true);
        arms(Accessory.GOLDEN_HOOK, GOLDEN_HOOK_WIDE, GOLDEN_HOOK_SLIM, "golden_hook_wide", "golden_hook_slim", false);
        arms(Accessory.PICKAXE_HEATER, PICKAXE_HEATER_WIDE, PICKAXE_HEATER_SLIM, "pickaxe_heater_wide", "pickaxe_heater_slim", true);
        arms(Accessory.WITHERED_BRACELET, BRACELET_WIDE, BRACELET_SLIM, "withered_bracelet_wide", "withered_bracelet_slim", false);
        simple(Accessory.KITTY_SLIPPERS, SHOES, KITTY_SLIPPERS, cutout, null);
        boots(Accessory.ROOTED_BOOTS);
        boots(Accessory.STRIDER_SHOES);
        // Running shoes sit a little wider over boots (Artifacts BootArtifactRenderer).
        boots(Accessory.RUNNING_SHOES);
        // ---- S5 (2026-12-09) ----
        simple(Accessory.VAMPIRE_FANGS, HEAD_PIECES, VAMPIRE_FANGS, cutout, null);
        simple(Accessory.LUCKY_CHARM, NECKLACES, LUCKY_CHARM, translucent, null);
        simple(Accessory.CRYSTAL_HEART, NECKLACES, HEART_NECKLACE, translucent, null);
        simple(Accessory.SNOWSHOES, SHOES, SNOWSHOES, cutout, null);
    }

    /** Boots that sit a little wider over worn boots (Artifacts BootArtifactRenderer). */
    private static void boots(Accessory accessory) {
        Identifier texture = texture(accessory.itemId());
        TrinketRendererRegistry.registerRenderer(AccessoryItems.get(accessory), context -> {
            HumanoidModel<HumanoidRenderState> small = model(context, BOOTS_SMALL, RenderTypes::armorCutoutNoCull);
            HumanoidModel<HumanoidRenderState> large = model(context, BOOTS_LARGE, RenderTypes::armorCutoutNoCull);
            return new WornAccessoryRenderer(SHOES, s -> s.feetEquipment.isEmpty() ? small : large, s -> texture, null);
        });
    }

    private static void belt(Accessory accessory, ModelLayerLocation layer, float x, float z, float rotation) {
        Identifier texture = texture(accessory.itemId());
        TrinketRendererRegistry.registerRenderer(AccessoryItems.get(accessory), context -> {
            HumanoidModel<HumanoidRenderState> model = new WornBeltModel(context.bakeLayer(layer),
                    RenderTypes::armorCutoutNoCull, x, z, rotation);
            return new WornAccessoryRenderer(BELTS, s -> model, s -> texture, null);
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
            return new WornAccessoryRenderer(shown, s -> model, s -> texture, glowTexture == null ? null : s -> glowTexture);
        });
    }

    private static void arms(Accessory accessory, ModelLayerLocation wide, ModelLayerLocation slim, String wideTexture,
            String slimTexture) {
        arms(accessory, wide, slim, wideTexture, slimTexture, false);
    }

    /** Gloves for wide and slim arms; {@code glowing}: a full-bright "_overlay" texture (fire gauntlet, heater). */
    private static void arms(Accessory accessory, ModelLayerLocation wide, ModelLayerLocation slim, String wideTexture,
            String slimTexture, boolean glowing) {
        Identifier wideId = texture(wideTexture);
        Identifier slimId = texture(slimTexture);
        Identifier wideGlow = glowing ? texture(wideTexture + "_overlay") : null;
        Identifier slimGlow = glowing ? texture(slimTexture + "_overlay") : null;
        TrinketRendererRegistry.registerRenderer(AccessoryItems.get(accessory), context -> {
            HumanoidModel<HumanoidRenderState> wideModel = model(context, wide, RenderTypes::armorCutoutNoCull);
            HumanoidModel<HumanoidRenderState> slimModel = model(context, slim, RenderTypes::armorCutoutNoCull);
            return new WornAccessoryRenderer(GLOVES, s -> WornAccessoryRenderer.slim(s) ? slimModel : wideModel,
                    s -> WornAccessoryRenderer.slim(s) ? slimId : wideId,
                    glowing ? s -> WornAccessoryRenderer.slim(s) ? slimGlow : wideGlow : null);
        });
    }
}
