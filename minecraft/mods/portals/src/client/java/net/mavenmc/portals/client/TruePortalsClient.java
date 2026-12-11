package net.mavenmc.portals.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.portals.editor.PortalInfoPayload;
import net.minecraft.client.Minecraft;

/** Client entry point of True Portals: opens the portal editor when the server sends a portal's data (TP8a). */
public final class TruePortalsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(PortalInfoPayload.TYPE, (payload, context) -> show(context.client(), payload));
    }

    /** Opens the editor, or refreshes it when it already shows this portal (after a change). */
    public static void show(Minecraft minecraft, PortalInfoPayload info) {
        if (minecraft.gui.screen() instanceof PortalEditorScreen editor && editor.info().pos().equals(info.pos())) {
            editor.update(info);
        } else {
            minecraft.gui.setScreen(new PortalEditorScreen(info));
        }
    }
}
