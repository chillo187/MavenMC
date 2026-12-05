package net.mavenmc.modmenu.catalog;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Search, filter and sort settings of the mods screen.
 *
 * @param text          search text (case-insensitive)
 * @param scope         which mods to show
 * @param showLibraries whether library mods are listed
 * @param sort          sort order
 */
public record ModQuery(String text, Scope scope, boolean showLibraries, Sort sort) {
    public enum Scope { ALL, TRUE_MODS, OTHER_MODS }

    public enum Sort { NAME_ASCENDING, NAME_DESCENDING }

    public static final ModQuery DEFAULT = new ModQuery("", Scope.ALL, false, Sort.NAME_ASCENDING);

    public ModQuery {
        text = text == null ? "" : text;
    }

    public ModQuery withText(String newText) {
        return new ModQuery(newText, scope, showLibraries, sort);
    }

    public ModQuery withScope(Scope newScope) {
        return new ModQuery(text, newScope, showLibraries, sort);
    }

    public ModQuery withShowLibraries(boolean show) {
        return new ModQuery(text, scope, show, sort);
    }

    public ModQuery withSort(Sort newSort) {
        return new ModQuery(text, scope, showLibraries, newSort);
    }

    /**
     * Applies the query. Without search text, child mods (with an installed parent) are hidden behind
     * their parent; with search text, every matching mod is shown.
     */
    public List<ModInfo> apply(List<ModInfo> mods) {
        String query = text.strip().toLowerCase(Locale.ROOT);
        Set<String> installedIds = mods.stream().map(ModInfo::id).collect(Collectors.toSet());
        Comparator<ModInfo> byName = Comparator.comparing((ModInfo mod) -> mod.name().toLowerCase(Locale.ROOT))
                .thenComparing(ModInfo::id);
        return mods.stream()
                .filter(mod -> switch (scope) {
                    case ALL -> true;
                    case TRUE_MODS -> mod.has(Badge.TRUE);
                    case OTHER_MODS -> !mod.has(Badge.TRUE);
                })
                .filter(mod -> showLibraries || !mod.has(Badge.LIBRARY) || !query.isEmpty())
                .filter(mod -> query.isEmpty()
                        ? mod.parentId() == null || !installedIds.contains(mod.parentId())
                        : mod.matches(query))
                .sorted(sort == Sort.NAME_ASCENDING ? byName : byName.reversed())
                .toList();
    }
}
