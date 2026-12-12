package net.mavenmc.modmenu.client.screen;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.mavenmc.modmenu.catalog.ModInfo;
import net.mavenmc.modmenu.client.TrueModMenuClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

/**
 * Loads mod icons lazily into GPU textures and frees them again when the screen closes,
 * so repeated openings do not leak textures.
 */
final class ModIconCache implements AutoCloseable {
    /** Loaded icon: texture id plus its pixel size (icons are drawn scaled). */
    record Icon(Identifier texture, int width, int height) {
    }

    private final Map<String, Optional<Icon>> icons = new HashMap<>();

    Optional<Icon> get(ModInfo mod) {
        return icons.computeIfAbsent(mod.id(), id -> load(mod));
    }

    private Optional<Icon> load(ModInfo mod) {
        if (mod.iconPath() == null) {
            return Optional.empty();
        }
        Optional<Path> path = FabricLoader.getInstance().getModContainer(mod.id())
                .flatMap(container -> container.findPath(mod.iconPath()));
        if (path.isEmpty()) {
            return Optional.empty();
        }
        try (InputStream in = Files.newInputStream(path.get())) {
            NativeImage image = NativeImage.read(in);
            int width = image.getWidth();
            int height = image.getHeight();
            Identifier id = Identifier.fromNamespaceAndPath(TrueModMenuClient.MOD_ID, "mod_icon/" + sanitize(mod.id()));
            // 26.4: textures are registered as providers (as Mod Menu 22 does for its icons).
            Minecraft.getInstance().getTextureManager().registerProvider(id,
                    new ExternalTextureProvider(TextureResources.from2dImage(() -> "true_modmenu icon " + mod.id(), image)));
            return Optional.of(new Icon(id, width, height));
        } catch (Exception e) {
            TrueModMenuClient.LOGGER.debug("Cannot load icon of {}: {}", mod.id(), e.toString());
            return Optional.empty();
        }
    }

    private static String sanitize(String id) {
        return id.replaceAll("[^a-z0-9_.-]", "_");
    }

    @Override
    public void close() {
        icons.values().forEach(icon -> icon.ifPresent(i -> Minecraft.getInstance().getTextureManager().release(i.texture())));
        icons.clear();
    }
}
