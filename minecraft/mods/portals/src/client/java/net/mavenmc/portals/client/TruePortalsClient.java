package net.mavenmc.portals.client;

import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.design.BlueprintGhostsPayload;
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
            } else if (context.client().player != null && !payload.message().isEmpty()) {
                // Answer to a blueprint placed from the preview (no designer open).
                context.client().player.sendSystemMessage(Component.translatable(payload.message()));
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            AimLabelHud.clear();
            BlueprintGhosts.clear();
            net.mavenmc.portals.style.PortalStyles.clientEntries = List.of();
            net.mavenmc.portals.client.view.PortalView.clear();
            BlueprintPlacement.cancel();
        });
        ClientTickEvents.START_CLIENT_TICK.register(BlueprintPlacement::tick);
        ClientTickEvents.START_CLIENT_TICK.register(minecraft -> {
            if (!BlueprintPlacement.active()) {
                BlueprintGhosts.tick(minecraft);
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(AimLabelHud::tick);
        ClientPlayNetworking.registerGlobalReceiver(BlueprintGhostsPayload.TYPE, (payload, context) -> BlueprintGhosts.accept(payload));
        ClientPlayNetworking.registerGlobalReceiver(net.mavenmc.portals.view.ViewLinksPayload.TYPE,
                (payload, context) -> net.mavenmc.portals.client.view.PortalView.accept(payload));
        LevelRenderEvents.COLLECT_SUBMITS.register(net.mavenmc.portals.client.view.PortalView::collect);
        // Seeing through portals is switched in the mod settings only (owner 2026-12-18: no hotkey).
        net.mavenmc.portals.client.view.PortalView.setEnabled(TruePortals.config().seesThroughPortals());
        net.mavenmc.portals.view.Seamless.clientCheck(net.mavenmc.portals.client.view.PortalSeamless::applies);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> net.mavenmc.portals.client.view.PortalSeamless.reset());
        ClientTickEvents.END_CLIENT_TICK.register(net.mavenmc.portals.client.view.PortalSeamless::tick);
        TruePortals.managedConfig().addListener(config -> net.mavenmc.portals.client.view.PortalView.setEnabled(config.seesThroughPortals()));
        ClientPlayNetworking.registerGlobalReceiver(net.mavenmc.portals.style.PortalParticlesPayload.TYPE,
                (payload, context) -> net.mavenmc.portals.style.PortalStyles.clientEntries = List.copyOf(payload.entries()));
        LevelRenderEvents.COLLECT_SUBMITS.register(GhostRenderer::collect);
        HudElementRegistry.addLast(TruePortals.id("blueprint_placement"), BlueprintPlacement::hud);
        HudElementRegistry.addLast(TruePortals.id("portal_view"), (graphics, delta) -> {
            if (TruePortals.config().viewStats() && net.mavenmc.portals.client.view.PortalView.lastMillis() > 0) {
                net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
                graphics.text(mc.font, net.minecraft.network.chat.Component.translatable("true_portals.view.stats",
                        String.format("%.1f", net.mavenmc.portals.client.view.PortalView.lastMillis()),
                        String.format("%.1f", net.mavenmc.portals.client.view.PortalView.averageMillis())), 4, 4, 0xFFFFFF55, true);
            }
        });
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
