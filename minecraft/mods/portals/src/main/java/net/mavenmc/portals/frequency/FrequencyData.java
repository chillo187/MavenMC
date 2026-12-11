package net.mavenmc.portals.frequency;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.mavenmc.portals.TruePortals;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** The portal frequencies of a server, saved with the overworld's data (one file for all dimensions). */
public final class FrequencyData extends SavedData {
    public static final Codec<FrequencyData> CODEC = FrequencyEntry.CODEC.listOf().xmap(FrequencyData::new, FrequencyData::entries);
    public static final SavedDataType<FrequencyData> TYPE =
            new SavedDataType<>(TruePortals.id("frequencies"), FrequencyData::new, CODEC, null);

    private final List<FrequencyEntry> entries;

    public FrequencyData() {
        this(List.of());
    }

    private FrequencyData(List<FrequencyEntry> entries) {
        this.entries = new ArrayList<>(entries);
    }

    public static FrequencyData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    /** The entries; call {@link #setDirty()} after changing them. */
    public List<FrequencyEntry> entries() {
        return entries;
    }
}
