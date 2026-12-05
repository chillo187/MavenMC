package net.mavenmc.modmenu.catalog;

/**
 * One declared dependency of a mod and whether it is satisfied in the current installation.
 *
 * @param modId            id of the other mod
 * @param kind             kind of relation
 * @param requirement      version requirement as written by the author (e.g. {@code >=0.20.1}), may be empty
 * @param installedVersion installed version of the other mod, or {@code null} if not installed
 * @param status           result of the check
 */
public record DependencyInfo(String modId, Kind kind, String requirement, String installedVersion, Status status) {
    public enum Kind { REQUIRED, RECOMMENDED, SUGGESTED, CONFLICTS, BREAKS }

    public enum Status {
        /** Present in a matching version (or, for conflicts/breaks: not present). */
        OK,
        /** Optional relation, other mod not installed – nothing to do. */
        OPTIONAL_MISSING,
        /** Required mod not installed. */
        MISSING,
        /** Installed, but the version does not match the requirement. */
        WRONG_VERSION,
        /** A conflicting or breaking mod is installed. */
        INCOMPATIBLE
    }

    /**
     * Evaluates one relation.
     *
     * @param installed       whether the other mod is installed
     * @param versionMatches  whether its installed version satisfies the requirement (ignored if not installed)
     */
    public static Status evaluate(Kind kind, boolean installed, boolean versionMatches) {
        return switch (kind) {
            case REQUIRED -> !installed ? Status.MISSING : versionMatches ? Status.OK : Status.WRONG_VERSION;
            case RECOMMENDED, SUGGESTED -> !installed ? Status.OPTIONAL_MISSING : versionMatches ? Status.OK : Status.WRONG_VERSION;
            case CONFLICTS, BREAKS -> installed && versionMatches ? Status.INCOMPATIBLE : Status.OK;
        };
    }

    /** Whether the player should be warned about this relation. */
    public boolean isProblem() {
        return status == Status.MISSING || status == Status.WRONG_VERSION || status == Status.INCOMPATIBLE;
    }
}
