package net.mavenmc.combat.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.mavenmc.combat.TrueCombat;
import net.mavenmc.combat.config.CombatConfig;
import net.mavenmc.combat.network.AttackAnimationPayload;
import net.mavenmc.combat.network.CombatRulesPayload;
import net.mavenmc.combat.network.SheathPayload;
import net.mavenmc.combat.network.DodgeStatePayload;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.mavenmc.combat.network.GuardStatePayload;
import net.mavenmc.combat.network.StaminaPayload;
import net.mavenmc.combat.network.RollAnimationPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** Client entrypoint of True Combat: the roll key (left Alt, owner decision 2026-12-05) and the state copy. */
public final class TrueCombatClient implements ClientModInitializer {
    public static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "combat"));
    /** Roll key. Default left Alt (dodge key; a new id, so saved R bindings do not carry over). */
    public static final KeyMapping ROLL_KEY = new KeyMapping("key.true_combat.dodge_roll", InputConstants.Type.KEYBOARD,
            InputConstants.KEY_LALT, CATEGORY);

    /** Sheathe/draw key: R (owner decision 2026-12-05): the main weapon goes on the back or belt and comes back. */
    public static final KeyMapping SHEATH_KEY = new KeyMapping("key.true_combat.sheath", InputConstants.Type.KEYBOARD,
            InputConstants.KEY_R, CATEGORY);

    @Override
    public void onInitializeClient() {
        KeyMappingHelper.registerKeyMapping(ROLL_KEY);
        KeyMappingHelper.registerKeyMapping(SHEATH_KEY);
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatar) {
                helper.register(new SheathLayer(avatar, context.getItemModelResolver()));
                helper.register(new WeaponTrails(avatar));
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(DodgeStatePayload.TYPE, (payload, context) -> DodgeClient.accept(payload));
        ClientPlayNetworking.registerGlobalReceiver(RollAnimationPayload.TYPE, (payload, context) ->
                DodgeAnimations.start(context.client(), payload.entityId(), payload.directionX(), payload.directionZ()));
        ClientPlayNetworking.registerGlobalReceiver(CombatRulesPayload.TYPE, (payload, context) -> AttackClient.accept(payload));
        ClientPlayNetworking.registerGlobalReceiver(AttackAnimationPayload.TYPE, (payload, context) ->
                CombatAnimations.play(context.client(), payload.entityId(), payload.animation(), payload.fadeTicks(), payload.speed(),
                        payload.lockTicks()));
        ClientPlayNetworking.registerGlobalReceiver(StaminaPayload.TYPE, (payload, context) -> StaminaClient.accept(payload));
        ClientPlayNetworking.registerGlobalReceiver(GuardStatePayload.TYPE, (payload, context) ->
                GuardClient.accept(context.client(), payload));
        CombatAnimations.initialize();
        StanceAnimations.initialize();
        RangedAnimations.initialize();
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            DodgeClient.reset();
            AttackClient.reset();
            GuardClient.reset();
            StaminaClient.reset();
            DodgeAnimations.clear();
            StanceAnimations.clear();
            RangedAnimations.clear();
            WeaponTrails.clear();
        });
        ClientTickEvents.END_CLIENT_TICK.register(TrueCombatClient::tick);
        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR,
                Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "dodge_cooldown"), new DodgeIndicator());
        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR,
                Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "stamina_wheel"), new StaminaHud());
        TrueCombat.LOGGER.info("[{}] Client initialization complete.", TrueCombat.MOD_ID);
    }

    private static void tick(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.isPaused()) {
            while (ROLL_KEY.consumeClick()) {
                // Drop presses made while no world is open or the game is paused.
            }
            while (SHEATH_KEY.consumeClick()) {
                // same
            }
            return;
        }
        DodgeClient.tick();
        DodgeAnimations.tick(minecraft);
        StanceAnimations.tick(minecraft);
        RangedAnimations.tick(minecraft);
        AttackClient.tick(minecraft);
        GuardClient.tick(minecraft);
        CombatAnimations.tick(minecraft);
        while (ROLL_KEY.consumeClick()) {
            DodgeClient.tryRoll(minecraft);
        }
        while (SHEATH_KEY.consumeClick()) {
            if (AttackClient.rules() != null && AttackClient.rules().weaponMovesets()) {
                ClientPlayNetworking.send(SheathPayload.INSTANCE);
            }
        }
    }
}
