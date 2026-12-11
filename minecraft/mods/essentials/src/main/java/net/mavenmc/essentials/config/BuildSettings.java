package net.mavenmc.essentials.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigField;

/**
 * Building and decoration (packages B1 to B3). On a server its own file counts, in singleplayer this one.
 *
 * @param invisibleFrames  Shift + right click with a glass pane hides an item frame holding an item
 * @param lockFrames       right click with honeycomb locks the rotation of a frame, shears unlock it
 * @param freeLadders      ladders hold without a wall: on a block below or under another ladder
 * @param climbableChains  vertical chains can be climbed like ladders
 * @param extendDownward   Shift + right click with ladders or chains on them extends them downwards
 * @param connectFences    fences, walls, panes and bars connect to each other
 */
public record BuildSettings(boolean invisibleFrames, boolean lockFrames, boolean freeLadders,
                            boolean climbableChains, boolean extendDownward, boolean connectFences) {
    public static final BuildSettings DEFAULTS = new BuildSettings(true, true, true, true, true, true);

    static final MapCodec<BuildSettings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "invisibleFrames", DEFAULTS.invisibleFrames).forGetter(BuildSettings::invisibleFrames),
            ConfigField.of(Codec.BOOL, "lockFrames", DEFAULTS.lockFrames).forGetter(BuildSettings::lockFrames),
            ConfigField.of(Codec.BOOL, "freeLadders", DEFAULTS.freeLadders).forGetter(BuildSettings::freeLadders),
            ConfigField.of(Codec.BOOL, "climbableChains", DEFAULTS.climbableChains).forGetter(BuildSettings::climbableChains),
            ConfigField.of(Codec.BOOL, "extendDownward", DEFAULTS.extendDownward).forGetter(BuildSettings::extendDownward),
            ConfigField.of(Codec.BOOL, "connectFences", DEFAULTS.connectFences).forGetter(BuildSettings::connectFences)
    ).apply(instance, BuildSettings::new));

    public BuildSettings withInvisibleFrames(boolean value) {
        return new BuildSettings(value, lockFrames, freeLadders, climbableChains, extendDownward, connectFences);
    }

    public BuildSettings withLockFrames(boolean value) {
        return new BuildSettings(invisibleFrames, value, freeLadders, climbableChains, extendDownward, connectFences);
    }

    public BuildSettings withFreeLadders(boolean value) {
        return new BuildSettings(invisibleFrames, lockFrames, value, climbableChains, extendDownward, connectFences);
    }

    public BuildSettings withClimbableChains(boolean value) {
        return new BuildSettings(invisibleFrames, lockFrames, freeLadders, value, extendDownward, connectFences);
    }

    public BuildSettings withExtendDownward(boolean value) {
        return new BuildSettings(invisibleFrames, lockFrames, freeLadders, climbableChains, value, connectFences);
    }

    public BuildSettings withConnectFences(boolean value) {
        return new BuildSettings(invisibleFrames, lockFrames, freeLadders, climbableChains, extendDownward, value);
    }
}
