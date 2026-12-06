package net.mavenmc.weapons.client.hitmarker;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.mavenmc.weapons.TrueWeapons;
import net.mavenmc.weapons.hitmarker.HitMarkerPayload;
import net.mavenmc.weapons.hitmarker.HitMarkers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;

/** Draws the hit marker over the crosshair for half a second (red on a kill) and plays the hit sound. */
public final class HitMarkerClient {
    private static final Identifier TEXTURE = TrueWeapons.id("textures/gui/hitmarker.png");
    private static final int SIZE = 11;
    private static final int SHOW_TICKS = 10; // half a second (owner 2026-12-06: 1 s was too long)
    private static final int WHITE = 0xFFFFFFFF;
    private static final int RED = 0xFFFF0000;

    private static int remainingTicks;
    private static boolean kill;

    private HitMarkerClient() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(HitMarkerPayload.TYPE, (payload, context) -> show(payload.kill()));
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            if (remainingTicks > 0) {
                remainingTicks--;
            }
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, TrueWeapons.id("hitmarker"),
                (graphics, deltaTracker) -> {
                    if (remainingTicks > 0) {
                        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, (graphics.guiWidth() - SIZE) / 2,
                                (graphics.guiHeight() - SIZE) / 2, 0.0F, 0.0F, SIZE, SIZE, SIZE, SIZE,
                                kill ? RED : WHITE);
                    }
                });
    }

    private static void show(boolean killed) {
        remainingTicks = SHOW_TICKS;
        kill = killed;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            minecraft.level.playLocalSound(minecraft.player.getX(), minecraft.player.getY(), minecraft.player.getZ(),
                    HitMarkers.SOUND, SoundSource.PLAYERS, 0.4F, 1.0F, false);
        }
    }
}
