package net.mavenmc.backpacks.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Optional link to the accessory sidebar of True Accessories, which sits at the same place left of the inventory
 * (request of the True Accessories chat 2026-12-07): only one of the two is open at a time. Looked up by name, so
 * True Backpacks has no build or runtime dependency on True Accessories; without it every call is a no-op.
 */
final class AccessorySidebarBridge {
    private static final Logger LOGGER = LoggerFactory.getLogger("true_backpacks");
    private static final String CLASS = "net.mavenmc.accessories.client.AccessorySidebar";
    private static final MethodHandle IS_OPEN;
    private static final MethodHandle CLOSE;

    static {
        MethodHandle isOpen = null;
        MethodHandle close = null;
        if (FabricLoader.getInstance().isModLoaded("true_accessories")) {
            try {
                Class<?> sidebar = Class.forName(CLASS);
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                isOpen = lookup.findStatic(sidebar, "isOpen", MethodType.methodType(boolean.class));
                try {
                    close = lookup.findStatic(sidebar, "close", MethodType.methodType(void.class));
                } catch (NoSuchMethodException e) {
                    LOGGER.info("True Accessories has no AccessorySidebar.close(); the backpack panel gives way instead");
                }
            } catch (ReflectiveOperationException e) {
                LOGGER.warn("True Accessories sidebar not found, backpack panel and sidebar may overlap", e);
            }
        }
        IS_OPEN = isOpen;
        CLOSE = close;
    }

    private AccessorySidebarBridge() {
    }

    static boolean isOpen() {
        if (IS_OPEN == null) {
            return false;
        }
        try {
            return (boolean) IS_OPEN.invokeExact();
        } catch (Throwable e) {
            return false;
        }
    }

    /** Closes the sidebar; returns false if it stays open (True Accessories without {@code close()}). */
    static boolean close() {
        if (!isOpen()) {
            return true;
        }
        if (CLOSE == null) {
            return false;
        }
        try {
            CLOSE.invokeExact();
        } catch (Throwable e) {
            return false;
        }
        return !isOpen();
    }
}
