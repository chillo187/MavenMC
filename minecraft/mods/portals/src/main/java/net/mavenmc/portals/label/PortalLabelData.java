package net.mavenmc.portals.label;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.mavenmc.portals.TruePortals;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** The portal name tags of a server, saved with the overworld's data (one file for all dimensions). */
public final class PortalLabelData extends SavedData {
    public static final Codec<PortalLabelData> CODEC = PortalLabel.CODEC.listOf().xmap(PortalLabelData::new, PortalLabelData::labels);
    public static final SavedDataType<PortalLabelData> TYPE =
            new SavedDataType<>(TruePortals.id("labels"), PortalLabelData::new, CODEC, null);

    private final List<PortalLabel> labels;

    public PortalLabelData() {
        this(List.of());
    }

    private PortalLabelData(List<PortalLabel> labels) {
        this.labels = new ArrayList<>(labels);
    }

    public static PortalLabelData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    /** The tags; call {@link #setDirty()} after changing them. */
    public List<PortalLabel> labels() {
        return labels;
    }
}
