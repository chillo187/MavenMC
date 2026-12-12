package net.mavenmc.portals.destination;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.mavenmc.portals.TruePortals;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** The portals with a place or network destination, saved with the overworld's data (one file for all dimensions). */
public final class DestinationData extends SavedData {
    public static final Codec<DestinationData> CODEC = DestinationEntry.CODEC.listOf().xmap(DestinationData::new, DestinationData::entries);
    public static final SavedDataType<DestinationData> TYPE =
            new SavedDataType<>(TruePortals.id("destinations"), DestinationData::new, CODEC, null);

    private final List<DestinationEntry> entries;

    public DestinationData() {
        this(List.of());
    }

    private DestinationData(List<DestinationEntry> entries) {
        this.entries = new ArrayList<>(entries);
    }

    public static DestinationData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    /** The entries; call {@link #setDirty()} after changing them. */
    public List<DestinationEntry> entries() {
        return entries;
    }
}
