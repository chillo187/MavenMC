package net.mavenmc.essentials.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigField;

/**
 * Building and decoration (packages B1 to B3). On a server its own file counts, in singleplayer this one.
 *
 * @param invisibleFrames  Shift + right click with a glass pane hides an item frame holding an item
 * @param freeLadders      ladders hold without a wall: on a block below or under another ladder
 * @param climbableChains  vertical chains can be climbed like ladders
 * @param extendDownward   Shift + right click with ladders or chains on them extends them downwards
 * @param connectFences    fences, walls, panes and bars connect to each other
 * @param armorStandArms   newly placed armor stands have arms
 * @param armorStandPoses  Shift + right click with an empty hand switches through the 13 Bedrock poses
 * @param armorStandMenu   right click on the base plate opens an inventory with pose button (server rule)
 * @param shelfGlint       enchanted books in chiseled bookshelves shimmer
 * @param shelfNames       the book under the crosshair in a chiseled bookshelf is named below it
 */
public record BuildSettings(boolean invisibleFrames, boolean freeLadders,
                            boolean climbableChains, boolean extendDownward, boolean connectFences,
                            boolean armorStandArms, boolean armorStandPoses, boolean armorStandMenu, boolean shelfGlint,
                            boolean shelfNames) {
    public static final BuildSettings DEFAULTS = new BuildSettings(true, true, true, true, true, true, true, true, true, true);

    static final MapCodec<BuildSettings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "invisibleFrames", DEFAULTS.invisibleFrames).forGetter(BuildSettings::invisibleFrames),
            ConfigField.of(Codec.BOOL, "freeLadders", DEFAULTS.freeLadders).forGetter(BuildSettings::freeLadders),
            ConfigField.of(Codec.BOOL, "climbableChains", DEFAULTS.climbableChains).forGetter(BuildSettings::climbableChains),
            ConfigField.of(Codec.BOOL, "extendDownward", DEFAULTS.extendDownward).forGetter(BuildSettings::extendDownward),
            ConfigField.of(Codec.BOOL, "connectFences", DEFAULTS.connectFences).forGetter(BuildSettings::connectFences),
            ConfigField.of(Codec.BOOL, "armorStandArms", DEFAULTS.armorStandArms).forGetter(BuildSettings::armorStandArms),
            ConfigField.of(Codec.BOOL, "armorStandPoses", DEFAULTS.armorStandPoses).forGetter(BuildSettings::armorStandPoses),
            ConfigField.of(Codec.BOOL, "armorStandMenu", DEFAULTS.armorStandMenu).forGetter(BuildSettings::armorStandMenu),
            ConfigField.of(Codec.BOOL, "shelfGlint", DEFAULTS.shelfGlint).forGetter(BuildSettings::shelfGlint),
            ConfigField.of(Codec.BOOL, "shelfNames", DEFAULTS.shelfNames).forGetter(BuildSettings::shelfNames)
    ).apply(instance, BuildSettings::new));

    public BuildSettings withInvisibleFrames(boolean value) {
        return new BuildSettings(value, freeLadders, climbableChains, extendDownward, connectFences, armorStandArms, armorStandPoses, armorStandMenu, shelfGlint, shelfNames);
    }

    public BuildSettings withFreeLadders(boolean value) {
        return new BuildSettings(invisibleFrames, value, climbableChains, extendDownward, connectFences, armorStandArms, armorStandPoses, armorStandMenu, shelfGlint, shelfNames);
    }

    public BuildSettings withClimbableChains(boolean value) {
        return new BuildSettings(invisibleFrames, freeLadders, value, extendDownward, connectFences, armorStandArms, armorStandPoses, armorStandMenu, shelfGlint, shelfNames);
    }

    public BuildSettings withExtendDownward(boolean value) {
        return new BuildSettings(invisibleFrames, freeLadders, climbableChains, value, connectFences, armorStandArms, armorStandPoses, armorStandMenu, shelfGlint, shelfNames);
    }

    public BuildSettings withConnectFences(boolean value) {
        return new BuildSettings(invisibleFrames, freeLadders, climbableChains, extendDownward, value, armorStandArms, armorStandPoses, armorStandMenu, shelfGlint, shelfNames);
    }

    public BuildSettings withArmorStandArms(boolean value) {
        return new BuildSettings(invisibleFrames, freeLadders, climbableChains, extendDownward, connectFences, value, armorStandPoses, armorStandMenu, shelfGlint, shelfNames);
    }

    public BuildSettings withArmorStandPoses(boolean value) {
        return new BuildSettings(invisibleFrames, freeLadders, climbableChains, extendDownward, connectFences, armorStandArms, value, armorStandMenu, shelfGlint, shelfNames);
    }

    public BuildSettings withShelfGlint(boolean value) {
        return new BuildSettings(invisibleFrames, freeLadders, climbableChains, extendDownward, connectFences, armorStandArms, armorStandPoses, armorStandMenu, value, shelfNames);
    }

    public BuildSettings withShelfNames(boolean value) {
        return new BuildSettings(invisibleFrames, freeLadders, climbableChains, extendDownward, connectFences, armorStandArms, armorStandPoses, armorStandMenu, shelfGlint, value);
    }

    public BuildSettings withArmorStandMenu(boolean value) {
        return new BuildSettings(invisibleFrames, freeLadders, climbableChains, extendDownward, connectFences, armorStandArms, armorStandPoses, value,
                shelfGlint, shelfNames);
    }
}
