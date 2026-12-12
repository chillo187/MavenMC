package net.mavenmc.portals.design;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.mavenmc.portals.TruePortals;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** The placed blueprints of a server, saved with the overworld's data (one file for all dimensions). */
public final class BlueprintData extends SavedData {
    public static final Codec<BlueprintData> CODEC = Blueprint.CODEC.listOf().xmap(BlueprintData::new, BlueprintData::blueprints);
    public static final SavedDataType<BlueprintData> TYPE =
            new SavedDataType<>(TruePortals.id("blueprints"), BlueprintData::new, CODEC, null);

    private final List<Blueprint> blueprints;

    public BlueprintData() {
        this(List.of());
    }

    private BlueprintData(List<Blueprint> blueprints) {
        this.blueprints = new ArrayList<>(blueprints);
    }

    public static BlueprintData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    /** The blueprints; call {@link #setDirty()} after changing them. */
    public List<Blueprint> blueprints() {
        return blueprints;
    }
}
