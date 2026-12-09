package net.mavenmc.perspective.client;

import net.mavenmc.perspective.config.PerspectiveConfig;
import net.mavenmc.perspective.view.View;
import net.mavenmc.perspective.view.ViewCycle;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

/**
 * The active view. Vanilla's {@link CameraType} stays the single source for "first person or not", so other mods keep
 * working: the shoulder view is {@link CameraType#THIRD_PERSON_BACK} plus a flag here.
 */
public final class Views {
    private static boolean shoulder;
    private static boolean restored;

    private Views() {
    }

    public static View current(Minecraft minecraft) {
        return switch (minecraft.options.getCameraType()) {
            case FIRST_PERSON -> View.FIRST_PERSON;
            case THIRD_PERSON_FRONT -> View.THIRD_PERSON_FRONT;
            case THIRD_PERSON_BACK -> shoulder ? View.SHOULDER : View.THIRD_PERSON;
        };
    }

    /** F5: switches to the next enabled view and returns the vanilla camera type for it. */
    public static CameraType next() {
        Minecraft minecraft = Minecraft.getInstance();
        View next = ViewCycle.next(current(minecraft), TruePerspectiveClient.config()::enabled);
        CameraType type = enter(minecraft, next);
        ViewName.show(next);
        return type;
    }

    private static CameraType enter(Minecraft minecraft, View view) {
        if (shoulder && view != View.SHOULDER) {
            ShoulderCamera.leave(minecraft.player);
        }
        shoulder = view == View.SHOULDER;
        ShoulderCamera.reset();
        return switch (view) {
            case FIRST_PERSON -> CameraType.FIRST_PERSON;
            case THIRD_PERSON, SHOULDER -> CameraType.THIRD_PERSON_BACK;
            case THIRD_PERSON_FRONT -> CameraType.THIRD_PERSON_FRONT;
        };
    }

    static void tick(Minecraft minecraft) {
        // Other code changed the camera type directly: the shoulder view is over.
        if (shoulder && minecraft.options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
            shoulder = false;
            ShoulderCamera.reset();
        }
    }

    /** Key U: the other shoulder. */
    static void switchSide(Minecraft minecraft) {
        if (current(minecraft) != View.SHOULDER) {
            return;
        }
        var config = TruePerspectiveClient.managedConfig();
        config.save(config.get().with(b -> b.side = b.side.other()));
        ViewName.show(View.SHOULDER);
    }

    /** First world after the game start: back to the last used view. */
    static void restore(Minecraft minecraft) {
        if (restored) {
            return;
        }
        restored = true;
        PerspectiveConfig config = TruePerspectiveClient.config();
        if (config.rememberView() && config.enabled(config.lastView())) {
            minecraft.options.setCameraType(enter(minecraft, config.lastView()));
        }
    }

    static void remember(Minecraft minecraft) {
        var config = TruePerspectiveClient.managedConfig();
        View view = current(minecraft);
        if (restored && config.get().lastView() != view) {
            config.save(config.get().with(b -> b.lastView = view));
        }
    }
}
