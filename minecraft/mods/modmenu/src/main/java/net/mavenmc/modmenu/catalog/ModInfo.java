package net.mavenmc.modmenu.catalog;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable snapshot of one installed mod, independent of Minecraft classes (unit-testable).
 *
 * @param id          mod id
 * @param name        display name
 * @param version     version string
 * @param description full description (may be empty)
 * @param authors     author names
 * @param badges      labels
 * @param parentId    id of the parent mod for grouping (e.g. Fabric API modules), or {@code null}
 * @param iconPath    icon path inside the mod (from fabric.mod.json), or {@code null}
 */
public record ModInfo(String id, String name, String version, String description, List<String> authors,
                      Set<Badge> badges, String parentId, String iconPath) {
    public ModInfo {
        Objects.requireNonNull(id, "id");
        name = name == null || name.isBlank() ? id : name;
        version = version == null ? "" : version;
        description = description == null ? "" : description;
        authors = List.copyOf(authors);
        badges = Set.copyOf(badges);
    }

    public boolean has(Badge badge) {
        return badges.contains(badge);
    }

    /** First line of the description, used as summary in the list. */
    public String summary() {
        int newline = description.indexOf('\n');
        return (newline >= 0 ? description.substring(0, newline) : description).strip();
    }

    /** Whether the lower-case query appears in name, id, description or an author. */
    boolean matches(String lowerCaseQuery) {
        if (name.toLowerCase(Locale.ROOT).contains(lowerCaseQuery)
                || id.toLowerCase(Locale.ROOT).contains(lowerCaseQuery)
                || description.toLowerCase(Locale.ROOT).contains(lowerCaseQuery)) {
            return true;
        }
        return authors.stream().anyMatch(author -> author.toLowerCase(Locale.ROOT).contains(lowerCaseQuery));
    }
}
