package net.mavenmc.portals.link;

import com.mojang.serialization.Codec;
import net.mavenmc.portals.TruePortals;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** The fixed links of a server, saved with the overworld's data (one file for all dimensions). */
public final class FixedLinkData extends SavedData {
    public static final Codec<FixedLinkData> CODEC = FixedLinks.CODEC.xmap(FixedLinkData::new, FixedLinkData::links);
    public static final SavedDataType<FixedLinkData> TYPE = new SavedDataType<>(TruePortals.id("fixed_links"), FixedLinkData::new, CODEC, null);

    private final FixedLinks links;

    public FixedLinkData() {
        this(new FixedLinks());
    }

    private FixedLinkData(FixedLinks links) {
        this.links = links;
    }

    public static FixedLinkData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    /** The links; call {@link #setDirty()} after changing them. */
    public FixedLinks links() {
        return links;
    }
}
