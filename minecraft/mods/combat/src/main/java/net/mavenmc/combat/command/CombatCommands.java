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
import net.minecraft.world.item.ItemStack;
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
        }
        dispatcher.register(root);
    }

    /** Weapon type, base item and test model ({@code null}: the base item's own model) of every test weapon. */
    private static final String[][] TEST_KIT = {
            {"sword", "iron_sword", null},
            {"axe", "iron_axe", null},
            {"dagger", "iron_sword", "test/dagger"},
            {"katana", "iron_sword", "test/katana"},
            {"tachi", "iron_sword", "test/tachi"},
            {"longsword", "iron_sword", "test/longsword"},
            {"greatsword", "iron_sword", "test/greatsword"},
            {"spear", "iron_sword", "test/spear"},
            {"trident", "trident", null},
    };

    public static int testKit(ServerPlayer player) {
        for (String[] entry : TEST_KIT) {
            ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(entry[1])));
            stack.set(WeaponTypes.COMPONENT, new WeaponComponent(Identifier.fromNamespaceAndPath(TrueCombat.MOD_ID, entry[0])));
            stack.set(DataComponents.CUSTOM_NAME, Component.translatable("true_combat.testkit." + entry[0]));
            if (entry[2] != null) {
                stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(TrueCombat.MOD_ID, entry[2]));
            }
            player.getInventory().add(stack); // a full inventory simply gets fewer test weapons
        }
        return TEST_KIT.length;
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
