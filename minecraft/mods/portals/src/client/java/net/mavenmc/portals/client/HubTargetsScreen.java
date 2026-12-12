package net.mavenmc.portals.client;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.portals.destination.DestinationEntry;
import net.mavenmc.portals.destination.DestinationMode;
import net.mavenmc.portals.destination.NamedPortalsPayload;
import net.mavenmc.portals.destination.SetDestinationPayload;
import net.mavenmc.portals.destination.Target;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Target list of a hub (TP6a, owner decision B: put together by hand, as in Wormhole): named portals and – in creative –
 * places, sorted with ▲ ▼, removed with ✕. "Apply" makes the portal a hub with this list.
 */
final class HubTargetsScreen extends Screen {
    private static final int WIDTH = 260;
    private static final int HEIGHT = 240;
    private static final int PAD = 10;
    private static final int ROW = 20;
    private static final int VISIBLE = 7;
    private static final int TEXT = 0xFF404040;

    private final PortalEditorScreen parent;
    private final List<Target> targets;
    private int scroll;
    private int left;
    private int top;

    HubTargetsScreen(PortalEditorScreen parent, List<Target> initial) {
        super(Component.translatable("true_portals.network.title"));
        this.parent = parent;
        this.targets = new ArrayList<>(initial);
    }

    /** The server answered with the named portals: let the player pick one to add. */
    void showNamedPortals(List<Target> portals) {
        this.minecraft.gui.setScreen(new TargetPickerScreen(this, portals, this::add));
    }

    private void add(Target target) {
        if (targets.size() < DestinationEntry.MAX_TARGETS) {
            targets.add(target);
            scroll = Math.max(0, targets.size() - VISIBLE);
        }
        this.rebuildWidgets();
    }

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = (this.height - HEIGHT) / 2;
        int x = this.left + PAD;
        int inner = WIDTH - 2 * PAD;
        int listTop = this.top + 24;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, targets.size() - VISIBLE)));
        for (int row = 0; row < VISIBLE && row + scroll < targets.size(); row++) {
            int index = row + scroll;
            int y = listTop + row * ROW;
            this.addRenderableWidget(small("▲", x + inner - 60, y, index > 0, () -> swap(index, index - 1)));
            this.addRenderableWidget(small("▼", x + inner - 40, y, index < targets.size() - 1, () -> swap(index, index + 1)));
            this.addRenderableWidget(small("✕", x + inner - 20, y, true, () -> {
                targets.remove(index);
                this.rebuildWidgets();
            }));
        }
        if (targets.size() > VISIBLE) {
            int y = listTop + VISIBLE * ROW;
            this.addRenderableWidget(small("▲", x, y, scroll > 0, () -> {
                scroll--;
                this.rebuildWidgets();
            }));
            this.addRenderableWidget(small("▼", x + 20, y, scroll < targets.size() - VISIBLE, () -> {
                scroll++;
                this.rebuildWidgets();
            }));
        }
        int y = this.top + HEIGHT - 54;
        int half = (inner - 4) / 2;
        Button addPortal = Button.builder(Component.translatable("true_portals.network.add_portal"),
                b -> ClientPlayNetworking.send(new NamedPortalsPayload(parent.info().pos(), List.of()))).bounds(x, y, half, 20).build();
        addPortal.active = targets.size() < DestinationEntry.MAX_TARGETS;
        this.addRenderableWidget(addPortal);
        boolean creative = this.minecraft.player != null && this.minecraft.player.getAbilities().instabuild;
        Button addPlace = Button.builder(Component.translatable("true_portals.network.add_place"),
                b -> this.minecraft.gui.setScreen(new PlaceScreen(this, null, true, this::add))).bounds(x + half + 4, y, half, 20).build();
        addPlace.active = creative && targets.size() < DestinationEntry.MAX_TARGETS;
        if (!creative) {
            addPlace.setTooltip(Tooltip.create(Component.translatable("true_portals.destination.creative_only")));
        }
        this.addRenderableWidget(addPlace);
        y += 24;
        this.addRenderableWidget(Button.builder(Component.translatable("true_portals.editor.label.apply"), b -> {
            this.minecraft.gui.setScreen(parent);
            ClientPlayNetworking.send(new SetDestinationPayload(parent.info().pos(), DestinationMode.NETWORK.ordinal(), List.copyOf(targets)));
        }).bounds(x, y, half, 20).build());
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> this.onClose()).bounds(x + half + 4, y, half, 20).build());
    }

    private Button small(String label, int x, int y, boolean active, Runnable action) {
        Button button = Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, 18, 18).build();
        button.active = active;
        return button;
    }

    private void swap(int a, int b) {
        Target first = targets.get(a);
        targets.set(a, targets.get(b));
        targets.set(b, first);
        this.rebuildWidgets();
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        PortalEditorScreen.raised(graphics, this.left, this.top, this.left + WIDTH, this.top + HEIGHT);
        PortalEditorScreen.centered(graphics, this.font, this.title, this.left + WIDTH / 2, this.top + 9, TEXT);
        int x = this.left + PAD;
        int listTop = this.top + 24;
        if (targets.isEmpty()) {
            graphics.text(this.font, Component.translatable("true_portals.network.no_targets"), x, listTop + 5, TEXT, false);
        }
        for (int row = 0; row < VISIBLE && row + scroll < targets.size(); row++) {
            graphics.text(this.font, describe(targets.get(row + scroll)), x, listTop + row * ROW + 5, TEXT, false);
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    static Component describe(Target target) {
        Component name = target.name().isBlank()
                ? Component.literal(target.x() + " / " + target.y() + " / " + target.z())
                : Component.literal(target.name());
        return Component.empty().append(name).append(" · ").append(PortalEditorScreen.dimensionName(target.dimension()));
    }
}
