package net.mavenmc.portals.frame;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.mavenmc.portals.TruePortals;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** The portals with an editor-made frame, saved with the overworld's data (one file for all dimensions). */
public final class PortalFrameData extends SavedData {
    public static final Codec<PortalFrameData> CODEC = PortalFrame.CODEC.listOf().xmap(PortalFrameData::new, PortalFrameData::frames);
    public static final SavedDataType<PortalFrameData> TYPE =
            new SavedDataType<>(TruePortals.id("frames"), PortalFrameData::new, CODEC, null);

    private final List<PortalFrame> frames;

    public PortalFrameData() {
        this(List.of());
    }

    private PortalFrameData(List<PortalFrame> frames) {
        this.frames = new ArrayList<>(frames);
    }

    public static PortalFrameData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    /** The entries; call {@link #setDirty()} after changing them. */
    public List<PortalFrame> frames() {
        return frames;
    }
}
