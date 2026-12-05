package net.mavenmc.core.config;

import com.google.gson.JsonObject;
import java.util.function.UnaryOperator;

/**
 * Upgrades a raw config file from {@code fromVersion} to {@code fromVersion + 1}.
 *
 * @param fromVersion schema version this step starts from
 * @param step        transformation of the raw JSON object (may modify and return the given object)
 */
public record ConfigMigration(int fromVersion, UnaryOperator<JsonObject> step) {
}
