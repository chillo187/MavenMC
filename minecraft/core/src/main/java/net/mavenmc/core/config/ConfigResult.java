package net.mavenmc.core.config;

/**
 * Outcome of loading a config file.
 *
 * @param value  the values to use (the defaults if the file was invalid)
 * @param status what happened
 * @param error  human-readable reason if {@code status == INVALID}, otherwise {@code null}
 */
public record ConfigResult<T>(T value, Status status, String error) {
    public enum Status {
        /** File did not exist and was created with defaults. */
        CREATED,
        /** File was read unchanged. */
        LOADED,
        /** File was valid but rewritten (migrated or missing fields added). */
        UPDATED,
        /** File could not be used; defaults are used and the file is left untouched. */
        INVALID
    }
}
