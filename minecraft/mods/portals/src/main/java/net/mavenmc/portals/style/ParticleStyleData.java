package net.mavenmc.portals.style;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.mavenmc.portals.TruePortals;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** The portal particle settings of a server, saved with the overworld's data (one file for all dimensions). */
public final class ParticleStyleData extends SavedData {
    public static final Codec<ParticleStyleData> CODEC = ParticleStyle.CODEC.listOf().xmap(ParticleStyleData::new, ParticleStyleData::styles);
    public static final SavedDataType<ParticleStyleData> TYPE =
            new SavedDataType<>(TruePortals.id("particles"), ParticleStyleData::new, CODEC, null);

    private final List<ParticleStyle> styles;

    public ParticleStyleData() {
        this(List.of());
    }

    private ParticleStyleData(List<ParticleStyle> styles) {
        this.styles = new ArrayList<>(styles);
    }

    public static ParticleStyleData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    /** The settings; call {@link #setDirty()} after changing them. */
    public List<ParticleStyle> styles() {
        return styles;
    }
}
