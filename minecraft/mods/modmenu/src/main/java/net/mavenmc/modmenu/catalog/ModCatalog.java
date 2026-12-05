package net.mavenmc.modmenu.catalog;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModEnvironment;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.Person;

/**
 * Reads all installed mods from Fabric Loader. Understands the common {@code custom.modmenu} metadata
 * (badges, parent) so third-party mods are grouped and labelled as their authors intended.
 */
public final class ModCatalog {
    public static final int ICON_SIZE = 64;
    static final String FABRIC_API = "fabric-api";
    private static final Set<String> SYSTEM_IDS = Set.of("minecraft", "java", "fabricloader", "mixinextras");

    private ModCatalog() {
    }

    /** Snapshot of all installed mods. Cheap; call once per screen opening. */
    public static List<ModInfo> load() {
        List<ModInfo> mods = new ArrayList<>();
        boolean fabricApiInstalled = FabricLoader.getInstance().isModLoaded(FABRIC_API);
        for (ModContainer container : FabricLoader.getInstance().getAllMods()) {
            String containingId = container.getContainingMod().map(c -> c.getMetadata().getId()).orElse(null);
            mods.add(applyGrouping(toInfo(container.getMetadata()), containingId, fabricApiInstalled));
        }
        return List.copyOf(mods);
    }

    public static ModInfo toInfo(ModMetadata metadata) {
        String id = metadata.getId();
        Set<Badge> badges = EnumSet.noneOf(Badge.class);
        if (id.startsWith("true_")) {
            badges.add(Badge.TRUE);
        }
        if (SYSTEM_IDS.contains(id)) {
            badges.add(Badge.SYSTEM);
        }
        if (metadata.getEnvironment() == ModEnvironment.CLIENT
                && FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            badges.add(Badge.CLIENT);
        }
        String parent = null;

        CustomValue modmenu = metadata.getCustomValue("modmenu");
        if (modmenu != null && modmenu.getType() == CustomValue.CvType.OBJECT) {
            CustomValue.CvObject object = modmenu.getAsObject();
            CustomValue badgeList = object.get("badges");
            if (badgeList != null && badgeList.getType() == CustomValue.CvType.ARRAY) {
                for (CustomValue badge : badgeList.getAsArray()) {
                    if (badge.getType() == CustomValue.CvType.STRING) {
                        switch (badge.getAsString()) {
                            case "library" -> badges.add(Badge.LIBRARY);
                            case "deprecated" -> badges.add(Badge.DEPRECATED);
                            default -> { }
                        }
                    }
                }
            }
            parent = readParent(object.get("parent"));
        }
        // Older metadata style.
        CustomValue api = metadata.getCustomValue("modmenu:api");
        if (api != null && api.getType() == CustomValue.CvType.BOOLEAN && api.getAsBoolean()) {
            badges.add(Badge.LIBRARY);
        }
        if (parent == null) {
            parent = readParent(metadata.getCustomValue("modmenu:parent"));
        }

        List<String> authors = metadata.getAuthors().stream().map(Person::getName).toList();
        String icon = metadata.getIconPath(ICON_SIZE).orElse(null);
        return new ModInfo(id, metadata.getName(), metadata.getVersion().getFriendlyString(),
                metadata.getDescription(), authors, badges, parent, icon);
    }

    /**
     * Fills in grouping the mod's own metadata does not declare (same idea as Mod Menu's built-in rules):
     * <ul>
     *   <li>{@code fabric-*} modules belong to Fabric API (if installed) and are libraries;
     *       Fabric API itself is a library.</li>
     *   <li>Mods bundled inside another mod (jar-in-jar) are libraries of that mod,
     *       except True mods, which are always listed on their own.</li>
     * </ul>
     */
    public static ModInfo applyGrouping(ModInfo mod, String containingModId, boolean fabricApiInstalled) {
        if (mod.has(Badge.TRUE) || mod.has(Badge.SYSTEM)) {
            return mod;
        }
        String parent = mod.parentId();
        Set<Badge> badges = EnumSet.noneOf(Badge.class);
        badges.addAll(mod.badges());
        if (mod.id().equals(FABRIC_API)) {
            badges.add(Badge.LIBRARY);
        } else if (fabricApiInstalled && mod.id().startsWith("fabric-")) {
            badges.add(Badge.LIBRARY);
            parent = parent == null ? FABRIC_API : parent;
        } else if (containingModId != null) {
            badges.add(Badge.LIBRARY);
            parent = parent == null ? containingModId : parent;
        }
        return new ModInfo(mod.id(), mod.name(), mod.version(), mod.description(), mod.authors(), badges, parent, mod.iconPath());
    }

    private static String readParent(CustomValue value) {
        if (value == null) {
            return null;
        }
        if (value.getType() == CustomValue.CvType.STRING) {
            return value.getAsString();
        }
        if (value.getType() == CustomValue.CvType.OBJECT) {
            CustomValue id = value.getAsObject().get("id");
            return id != null && id.getType() == CustomValue.CvType.STRING ? id.getAsString() : null;
        }
        return null;
    }
}
