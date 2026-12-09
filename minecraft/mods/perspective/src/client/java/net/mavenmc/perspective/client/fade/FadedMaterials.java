package net.mavenmc.perspective.client.fade;

import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.mavenmc.perspective.client.mixin.RenderSetupAccessor;
import net.mavenmc.perspective.client.mixin.RenderTypeAccessor;
import net.mavenmc.perspective.client.mixin.TextureBindingAccessor;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.resources.Identifier;

/** Semi-transparent versions of render types and item models (created once, then reused). */
final class FadedMaterials {
    private static final int MAX_CACHED_QUADS = 16384;
    private static final Map<RenderType, RenderType> TYPES = new Reference2ObjectOpenHashMap<>();
    private static final Map<BakedQuad, BakedQuad> QUADS = new Reference2ObjectOpenHashMap<>();

    private FadedMaterials() {
    }

    /** {@code color} (ARGB) with its opacity multiplied by {@code alpha}. */
    static int fade(int color, float alpha) {
        return Math.round((color >>> 24) * alpha) << 24 | color & 0xFFFFFF;
    }

    /** The same texture on a blending render type; types that already blend (glint, glowing eyes) stay. */
    static RenderType type(RenderType type) {
        return type.hasBlending() || type.isOutline() ? type : TYPES.computeIfAbsent(type, FadedMaterials::createType);
    }

    private static RenderType createType(RenderType type) {
        Object setup = ((RenderTypeAccessor) type).truePerspective$setup();
        Object texture = ((RenderSetupAccessor) setup).truePerspective$textures().get("Sampler0");
        return texture == null ? type : RenderTypes.entityTranslucentCull(((TextureBindingAccessor) texture).truePerspective$location());
    }

    /**
     * Item quads without their own tint are drawn white and solid, whatever tints are given. The faded copies all have
     * a tint: index 0 is plain white, the original index moves up by one ({@link #tints}).
     */
    static ItemQuads quads(ItemQuads quads) {
        if (QUADS.size() > MAX_CACHED_QUADS) {
            QUADS.clear();
        }
        List<BakedQuad> faded = new ArrayList<>(quads.all().size());
        for (BakedQuad quad : quads.all()) {
            faded.add(QUADS.computeIfAbsent(quad, FadedMaterials::createQuad));
        }
        return new ItemQuads(faded, List.of(), faded);
    }

    private static BakedQuad createQuad(BakedQuad quad) {
        BakedQuad.MaterialInfo material = quad.materialInfo();
        Identifier atlas = material.sprite().atlasLocation();
        BakedQuad.MaterialInfo faded = new BakedQuad.MaterialInfo(material.sprite(), material.layer(),
                RenderTypes.itemTranslucent(atlas), RenderTypes.itemTranslucentGlint(atlas),
                RenderTypes.itemTranslucentGlintSpecial(atlas), material.isTinted() ? material.tintIndex() + 1 : 0,
                material.shadeDirectionOverride(), material.lightEmission());
        return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(), quad.packedUV0(),
                quad.packedUV1(), quad.packedUV2(), quad.packedUV3(), quad.direction(), faded);
    }

    /** Tints for {@link #quads}; indices without a tint are white like in vanilla. */
    static int[] tints(int[] tints, ItemQuads quads, float alpha) {
        int count = tints.length;
        for (BakedQuad quad : quads.all()) {
            count = Math.max(count, quad.materialInfo().tintIndex() + 1);
        }
        int[] faded = new int[count + 1];
        faded[0] = fade(-1, alpha);
        for (int i = 0; i < count; i++) {
            faded[i + 1] = fade(i < tints.length ? tints[i] : -1, alpha);
        }
        return faded;
    }
}
