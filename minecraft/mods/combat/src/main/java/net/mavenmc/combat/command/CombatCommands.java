package net.mavenmc.combat.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.mavenmc.combat.weapon.WeaponComponent;
import net.mavenmc.combat.weapon.WeaponTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import java.util.List;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.mavenmc.combat.TrueCombat;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/**
 * {@code /truecombat reload} – operators reload {@code config/true_combat.json} without a restart (spec C3).
 * {@code /truecombat testkit} – development environment only: one labelled test weapon per weapon type (larger
 * models for heavy weapons) to check attacks and stances until True Weapons brings real weapons.
 */
public final class CombatCommands {
    private CombatCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher));
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("truecombat")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("reload").executes(context -> reload(context.getSource())));
        if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
            root.then(Commands.literal("testkit").executes(context -> testKit(context.getSource().getPlayerOrException())));
            // Same as the sheathe key (animation bench).
            root.then(Commands.literal("sheathe").executes(context -> {
                net.mavenmc.combat.attack.SheathServer.toggle(context.getSource().getPlayerOrException(), TrueCombat.config());
                return 1;
            }));
        }
        dispatcher.register(root);
    }

    /**
     * Test weapons: weapon type, base item, test model ({@code null}: the base item's own) and, for the new types,
     * attack damage and attack speed. The attack speed equals the weapon type's {@code attack_speed}, so the attacks
     * play exactly at their intended speed (greatsword slow, dagger fast).
     */
    private record TestWeapon(String type, String item, String model, double damage, double speed) {
    }

    private static final List<TestWeapon> TEST_KIT = List.of(
            new TestWeapon("sword", "iron_sword", null, 0, 0),
            new TestWeapon("dagger", "iron_sword", "test/dagger", 4.0, 2.4),
            new TestWeapon("katana", "iron_sword", "test/katana", 6.0, 2.0),
            new TestWeapon("tachi", "iron_sword", "test/tachi", 7.0, 1.2),
            new TestWeapon("longsword", "iron_sword", "test/longsword", 7.0, 1.2),
            new TestWeapon("greatsword", "iron_sword", "test/greatsword", 10.0, 1.0),
            new TestWeapon("spear", "iron_sword", "test/spear", 7.0, 1.2),
            new TestWeapon("trident", "trident", null, 0, 0));
    /** Second dagger and sword for the off hand (dual wielding); they land in the free hotbar slot and the inventory. */
    private static final List<TestWeapon> DUAL_KIT = List.of(TEST_KIT.get(1), TEST_KIT.get(0));
    /** Vanilla weapons with their own model and name (assigned by tags), e.g. the vanilla spear; land in the inventory. */
    private static final List<String> VANILLA_KIT = List.of("iron_spear", "mace");

    /** Gives the test weapons; returns the number of weapon types in the kit. */
    public static int testKit(ServerPlayer player) {
        for (TestWeapon weapon : java.util.stream.Stream.concat(TEST_KIT.stream(), DUAL_KIT.stream()).toList()) {
            ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(weapon.item())));
            stack.set(WeaponTypes.COMPONENT, new WeaponComponent(Identifier.fromNamespaceAndPath(TrueCombat.MOD_ID, weapon.type())));
            stack.set(DataComponents.CUSTOM_NAME, Component.translatable("true_combat.testkit." + weapon.type()));
            if (weapon.model() != null) {
                stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(TrueCombat.MOD_ID, weapon.model()));
            }
            if (weapon.speed() > 0) {
                // Players have a base attack speed of 4 and a base damage of 1; the vanilla ids show them in the tooltip.
                stack.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                        .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Identifier.withDefaultNamespace("base_attack_damage"),
                                weapon.damage() - 1.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                        .add(Attributes.ATTACK_SPEED, new AttributeModifier(Identifier.withDefaultNamespace("base_attack_speed"),
                                weapon.speed() - 4.0, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                        .build());
            }
            player.getInventory().add(stack); // a full inventory simply gets fewer test weapons
        }
        VANILLA_KIT.forEach(item -> player.getInventory().add(
                new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(item)))));
        return TEST_KIT.size();
    }

    private static int reload(CommandSourceStack source) {
        return TrueCombat.managedConfig().reload().map(error -> {
            source.sendFailure(Component.translatable("true_combat.command.reload_failed", error));
            return 0;
        }).orElseGet(() -> {
            source.sendSuccess(() -> Component.translatable("true_combat.command.reloaded"), true);
            return 1;
        });
    }
}
