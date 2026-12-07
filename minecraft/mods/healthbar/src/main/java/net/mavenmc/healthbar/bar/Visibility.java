package net.mavenmc.healthbar.bar;

import net.mavenmc.healthbar.config.HealthBarConfig;

/** Whether an entity gets a health bar (spec H2, H4, H11, H12) – pure logic, the client collects the facts. */
public final class Visibility {
    /** Which "who" switch an entity falls under. */
    public enum Group {
        HOSTILE,
        PASSIVE,
        PET,
        PLAYER,
        SELF
    }

    /**
     * Facts about one entity.
     *
     * @param inRange      within the configured range
     * @param lineOfSight  the player can see it (bars never show through walls)
     * @param hovered      in the crosshair
     * @param damaged      lost health in the last seconds and is not fully healed
     * @param aggressive   a mob that is attacking someone
     * @param hidden       invisible, dead or on the block list
     */
    public record Facts(Group group, boolean inRange, boolean lineOfSight, boolean hovered, boolean damaged,
                        boolean aggressive, boolean hidden) {
    }

    private Visibility() {
    }

    public static boolean shows(HealthBarConfig config, Facts facts) {
        if (!config.enabled() || facts.hidden() || !facts.inRange() || !groupEnabled(config, facts.group())) {
            return false;
        }
        // The own player is never hidden by the line of sight (third person camera behind it).
        if (!facts.lineOfSight() && facts.group() != Group.SELF) {
            return false;
        }
        if (config.showAlways() || !(config.showHovered() || config.showDamaged() || config.showAggressive())) {
            return true;
        }
        return config.showHovered() && facts.hovered()
                || config.showDamaged() && facts.damaged()
                || config.showAggressive() && facts.aggressive();
    }

    public static boolean groupEnabled(HealthBarConfig config, Group group) {
        return switch (group) {
            case HOSTILE -> config.hostile();
            case PASSIVE -> config.passive();
            case PET -> config.pets();
            case PLAYER -> config.players();
            case SELF -> config.self();
        };
    }
}
