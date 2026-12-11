package net.mavenmc.essentials.client.beam;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import net.mavenmc.essentials.client.mixin.ItemStackRenderStateAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Reads how an item looks: its tint and the pixels of its texture (port of Loot Beams by Vitral). */
final class ItemLook {
    private ItemLook() {
    }

    private static ItemStackRenderState resolve(ItemStack stack) {
        Minecraft minecraft = Minecraft.getInstance();
        ItemStackRenderState state = new ItemStackRenderState();
        minecraft.getItemModelResolver().updateForTopItem(state, stack, ItemDisplayContext.GROUND, minecraft.level, null, 0);
        return state;
    }

    /** The first tint of the item's model that is not white (RGB), or -1. */
    static int tint(ItemStack stack) {
        ItemStackRenderStateAccessor state = (ItemStackRenderStateAccessor) resolve(stack);
        ItemStackRenderState.LayerRenderState[] layers = state.trueEssentials$layers();
        int count = Math.min(state.trueEssentials$activeLayerCount(), layers == null ? 0 : layers.length);
        for (int i = 0; i < count; i++) {
            for (int tint : layers[i].tintLayers()) {
                if ((tint & 0xFFFFFF) != 0xFFFFFF) {
                    return tint & 0xFFFFFF;
                }
            }
        }
        return -1;
    }

    /** The pixels (ARGB) of the item's particle texture, or null. */
    static int[] pixels(ItemStack stack) throws IOException {
        Material.Baked material = resolve(stack).pickParticleMaterial(RandomSource.create(0L));
        if (material == null || material.sprite() == null) {
            return null;
        }
        Identifier name = material.sprite().contents().name();
        if ("missingno".equals(name.getPath())) {
            return null;
        }
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager()
                .getResource(Identifier.fromNamespaceAndPath(name.getNamespace(), "textures/" + name.getPath() + ".png"));
        if (resource.isEmpty()) {
            return null;
        }
        try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
            int width = image.getWidth();
            int height = Math.min(image.getHeight(), width);
            int[] pixels = new int[width * height];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    pixels[y * width + x] = image.getPixel(x, y);
                }
            }
            return pixels;
        }
    }
}
