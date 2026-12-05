package net.mavenmc.modmenu.catalog;

/** Labels shown next to a mod in the list. */
public enum Badge {
    /** One of our True mods (mod id starts with {@code true_}). */
    TRUE,
    /** Minecraft, Java or the mod loader. */
    SYSTEM,
    /** Mod only runs on the client. */
    CLIENT,
    /** Library / API mod (hidden by default). */
    LIBRARY,
    /** Marked as deprecated by its author. */
    DEPRECATED
}
