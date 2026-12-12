package net.mavenmc.portals.client;

import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.design.DesignerMessagePayload;
import net.mavenmc.portals.destination.HubOpenPayload;
import net.mavenmc.portals.destination.HubSelectPayload;
import net.mavenmc.portals.destination.NamedPortalsPayload;
import net.mavenmc.portals.destination.Target;
import net.mavenmc.portals.design.OpenDesignerPayload;
import net.mavenmc.portals.editor.PortalInfoPayload;
import net.mavenmc.portals.label.AimLabelsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Client entry point of True Portals: the portal editor (TP8a) and name tags shown when aimed at (TP8c). */
public final class TruePortalsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(PortalInfoPayload.TYPE, (payload, context) -> show(context.client(), payload));
        ClientPlayNetworking.registerGlobalReceiver(AimLabelsPayload.TYPE, (payload, context) -> AimLabelHud.accept(payload));
        ClientPlayNetworking.registerGlobalReceiver(NamedPortalsPayload.TYPE, (payload, context) -> {
            if (context.client().gui.screen() instanceof HubTargetsScreen hub) {
                hub.showNamedPortals(payload.portals());
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(HubOpenPayload.TYPE, (payload, context) -> {
            if (context.client().gui.screen() == null) {
                List<Target> targets = payload.targets();
                context.client().gui.setScreen(new TargetPickerScreen(Component.translatable("true_portals.network.select_title"), null, targets,
                        target -> ClientPlayNetworking.send(new HubSelectPayload(payload.hub(), targets.indexOf(target)))));
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(OpenDesignerPayload.TYPE,
                (payload, context) -> context.client().gui.setScreen(new NewPortalScreen(payload)));
        ClientPlayNetworking.registerGlobalReceiver(DesignerMessagePayload.TYPE, (payload, context) -> {
            if (context.client().gui.screen() instanceof NewPortalScreen designer) {
                designer.showMessage(payload.message());
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> AimLabelHud.clear());
        HudElementRegistry.addLast(TruePortals.id("aim_label"), AimLabelHud::extract);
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
