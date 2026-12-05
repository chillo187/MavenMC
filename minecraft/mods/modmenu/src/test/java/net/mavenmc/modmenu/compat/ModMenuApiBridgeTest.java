package net.mavenmc.modmenu.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ModMenuApiBridgeTest {
    /** Stand-in for ModMenuApi: same method names and default behaviour. */
    public interface FakeApi {
        default FakeFactory getModConfigScreenFactory() {
            return parent -> null;
        }

        default Map<String, FakeFactory> getProvidedConfigScreenFactories() {
            return Map.of();
        }
    }

    /** Stand-in for ConfigScreenFactory. */
    @FunctionalInterface
    public interface FakeFactory {
        Object create(Object parent);
    }

    private final ModMenuApiBridge bridge = new ModMenuApiBridge(FakeApi.class, FakeFactory.class);

    @Test
    void onlyOverriddenOwnFactoriesCount() {
        FakeApi withScreen = new FakeApi() {
            @Override
            public FakeFactory getModConfigScreenFactory() {
                return parent -> "screen of a for " + parent;
            }
        };
        FakeApi withoutScreen = new FakeApi() {
        };

        Map<String, Object> factories = bridge.collect(List.of(
                new ModMenuApiBridge.Provider("a", withScreen),
                new ModMenuApiBridge.Provider("b", withoutScreen)));

        assertEquals(List.of("a"), List.copyOf(factories.keySet()));
        assertEquals("screen of a for parent", bridge.create(factories.get("a"), "parent").orElseThrow());
    }

    @Test
    void ownFactoryWinsOverProvidedOne() {
        FakeApi provider = new FakeApi() {
            @Override
            public Map<String, FakeFactory> getProvidedConfigScreenFactories() {
                return Map.of("a", parent -> "provided", "c", parent -> "provided for c");
            }
        };
        FakeApi own = new FakeApi() {
            @Override
            public FakeFactory getModConfigScreenFactory() {
                return parent -> "own";
            }
        };

        Map<String, Object> factories = bridge.collect(List.of(
                new ModMenuApiBridge.Provider("p", provider),
                new ModMenuApiBridge.Provider("a", own)));

        assertEquals("own", bridge.create(factories.get("a"), null).orElseThrow());
        assertEquals("provided for c", bridge.create(factories.get("c"), null).orElseThrow());
        assertFalse(factories.containsKey("p"));
    }

    @Test
    void failingProvidersAndFactoriesAreSkipped() {
        FakeApi broken = new FakeApi() {
            @Override
            public FakeFactory getModConfigScreenFactory() {
                throw new IllegalStateException("broken mod");
            }
        };
        FakeFactory throwing = parent -> {
            throw new IllegalStateException("broken screen");
        };

        assertTrue(bridge.collect(List.of(new ModMenuApiBridge.Provider("x", broken))).isEmpty());
        assertTrue(bridge.create(throwing, null).isEmpty());
        assertTrue(bridge.create((FakeFactory) parent -> null, null).isEmpty());
    }
}
