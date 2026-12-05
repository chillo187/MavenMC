package net.mavenmc.modmenu.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ModQueryTest {
    private static ModInfo mod(String id, String name, String description, List<String> authors, Set<Badge> badges, String parent) {
        return new ModInfo(id, name, "1.0.0", description, authors, badges, parent, null);
    }

    private final ModInfo trueCore = mod("true_core", "True Core", "Shared library", List.of("MavenMC"), Set.of(Badge.TRUE), null);
    private final ModInfo trueMenu = mod("true_modmenu", "True ModMenu", "Lists mods", List.of("MavenMC"), Set.of(Badge.TRUE, Badge.CLIENT), null);
    private final ModInfo fabricApi = mod("fabric-api", "Fabric API", "Core API", List.of("FabricMC"), Set.of(Badge.LIBRARY), null);
    private final ModInfo fabricModule = mod("fabric-networking-api-v1", "Fabric Networking API (v1)", "Networking", List.of("FabricMC"), Set.of(Badge.LIBRARY), "fabric-api");
    private final ModInfo sodium = mod("sodium", "Sodium", "Rendering engine", List.of("JellySquid"), Set.of(), null);
    private final ModInfo minecraft = mod("minecraft", "Minecraft", "", List.of(), Set.of(Badge.SYSTEM), null);
    private final List<ModInfo> all = List.of(trueCore, trueMenu, fabricApi, fabricModule, sodium, minecraft);

    private static List<String> ids(List<ModInfo> mods) {
        return mods.stream().map(ModInfo::id).toList();
    }

    @Test
    void defaultHidesLibrariesAndChildrenAndSortsByName() {
        assertEquals(List.of("minecraft", "sodium", "true_core", "true_modmenu"), ids(ModQuery.DEFAULT.apply(all)));
    }

    @Test
    void showLibrariesShowsParentButStillGroupsChildren() {
        List<ModInfo> result = ModQuery.DEFAULT.withShowLibraries(true).apply(all);

        assertEquals(List.of("fabric-api", "minecraft", "sodium", "true_core", "true_modmenu"), ids(result));
    }

    @Test
    void searchFindsChildrenAndLibrariesToo() {
        assertEquals(List.of("fabric-networking-api-v1"), ids(ModQuery.DEFAULT.withText("NETWORK").apply(all)));
    }

    @Test
    void searchMatchesAuthor() {
        assertEquals(List.of("sodium"), ids(ModQuery.DEFAULT.withText("jelly").apply(all)));
    }

    @Test
    void trueScopeShowsOnlyTrueMods() {
        assertEquals(List.of("true_core", "true_modmenu"), ids(ModQuery.DEFAULT.withScope(ModQuery.Scope.TRUE_MODS).apply(all)));
    }

    @Test
    void otherScopeExcludesTrueMods() {
        assertEquals(List.of("minecraft", "sodium"), ids(ModQuery.DEFAULT.withScope(ModQuery.Scope.OTHER_MODS).apply(all)));
    }

    @Test
    void descendingSortReversesOrder() {
        assertEquals(List.of("true_modmenu", "true_core", "sodium", "minecraft"),
                ids(ModQuery.DEFAULT.withSort(ModQuery.Sort.NAME_DESCENDING).apply(all)));
    }

    @Test
    void childWithoutInstalledParentIsShown() {
        ModInfo orphan = mod("addon", "Addon", "", List.of(), Set.of(), "not_installed");

        assertEquals(List.of("addon"), ids(ModQuery.DEFAULT.apply(List.of(orphan))));
    }

    @Test
    void summaryIsFirstDescriptionLine() {
        ModInfo info = mod("x", "X", "First line\nSecond line", List.of(), Set.of(), null);

        assertEquals("First line", info.summary());
    }

    @Test
    void blankNameFallsBackToId() {
        assertEquals("x", mod("x", " ", "", List.of(), Set.of(), null).name());
    }
}
