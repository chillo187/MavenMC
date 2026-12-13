package net.mavenmc.monsters;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.mavenmc.monsters.ashguardian.AshGuardians;
import net.mavenmc.monsters.blossommoth.BlossomMoths;
import net.mavenmc.monsters.carnivorousplant.CarnivorousPlants;
import net.mavenmc.monsters.dryad.Dryads;
import net.mavenmc.monsters.elderent.ElderEnts;
import net.mavenmc.monsters.flameghost.FlameGhosts;
import net.mavenmc.monsters.forestspider.ForestSpiders;
import net.mavenmc.monsters.foreststag.ForestStags;
import net.mavenmc.monsters.frilllizard.FrillLizards;
import net.mavenmc.monsters.ghoststump.GhostStumps;
import net.mavenmc.monsters.lanternslime.LanternSlimes;
import net.mavenmc.monsters.magmabeetle.MagmaBeetles;
import net.mavenmc.monsters.magmamonitor.MagmaMonitors;
import net.mavenmc.monsters.mudblaze.MudBlazes;
import net.mavenmc.monsters.nagaqueen.NagaQueens;
import net.mavenmc.monsters.rootbiter.RootBiters;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTabs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common entrypoint of True Monsters (server and client): own vanilla-style monsters (docs/specs/TRUE_MONSTERS.md).
 * Monsters: the Magma Monitor (working name, owner concept sheet 2026-12-12), the Ash Guardian, the Flame Ghost and
 * the Magma Beetle (owner concept sheets 2026-12-13), the Mud Blaze and the Lantern Slime (working names, owner
 * reference pictures 2026-12-13), the Forest Stag, the Root Biter, the Blossom Moth, the Forest Spider and the Ghost
 * Stump (working names, owner concept sheets 2026-12-13).
 */
public final class TrueMonsters implements ModInitializer {
    public static final String MOD_ID = "true_monsters";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        MagmaMonitors.register();
        AshGuardians.register();
        FlameGhosts.register();
        MagmaBeetles.register();
        MudBlazes.register();
        LanternSlimes.register();
        ForestStags.register();
        RootBiters.register();
        BlossomMoths.register();
        ForestSpiders.register();
        GhostStumps.register();
        Dryads.register();
        CarnivorousPlants.register();
        FrillLizards.register();
        ElderEnts.register();
        NagaQueens.register();
        // Spawn eggs sit in the vanilla spawn egg tab, like every other mob's.
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(output -> {
            output.accept(MagmaMonitors.spawnEgg);
            output.accept(AshGuardians.spawnEgg);
            output.accept(FlameGhosts.spawnEgg);
            output.accept(MagmaBeetles.spawnEgg);
            output.accept(MudBlazes.spawnEgg);
            output.accept(LanternSlimes.spawnEgg);
            output.accept(ForestStags.spawnEgg);
            output.accept(RootBiters.spawnEgg);
            output.accept(BlossomMoths.spawnEgg);
            output.accept(ForestSpiders.spawnEgg);
            output.accept(GhostStumps.spawnEgg);
            output.accept(Dryads.spawnEgg);
            output.accept(CarnivorousPlants.spawnEgg);
            output.accept(FrillLizards.spawnEgg);
            output.accept(ElderEnts.spawnEgg);
            output.accept(NagaQueens.spawnEgg);
        });
        LOGGER.info("[{}] Common initialization complete.", MOD_ID);
    }
}
