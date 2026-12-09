package net.mavenmc.accessories.mimic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.storage.loot.LootTable;
import net.mavenmc.accessories.TrueAccessories;

/**
 * Underground campsite from Artifacts (MIT, Copyright (c) 2019 Wouter Pauwels; S4): campfire, bed or barrels,
 * crafting station, furnace and a chest – which is a dormant Mimic in 30 % of the campsites. Ported from Artifacts'
 * CampsiteFeature, AbstractCampsiteFeature and CampsiteFeatureConfiguration (26.1; in 26.3 a feature is a record
 * holding its own configuration); Artifacts' option to use wooden chests of other mods is left out.
 */
public record CampsiteFeature(
        CampsiteChestConfiguration chestConfig,
        BlockStateProvider litCampfires,
        BlockStateProvider unlitCampfires,
        BlockStateProvider decorations,
        BlockStateProvider craftingStations,
        BlockStateProvider furnaces,
        BlockStateProvider furnaceChimneys,
        BlockStateProvider beds,
        BlockStateProvider lightSources,
        BlockStateProvider unlitLightSources,
        BlockStateProvider floor
) implements Feature {

    public static final ResourceKey<LootTable> BARREL_LOOT = ResourceKey.create(Registries.LOOT_TABLE,
            TrueAccessories.id("chests/campsite_barrel"));
    /** Artifacts' defaults (general.campsite): light sources allowed. */
    private static final boolean ALLOW_LIGHT_SOURCES = true;

    public static final MapCodec<CampsiteFeature> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    CampsiteChestConfiguration.CODEC.fieldOf("chest").forGetter(CampsiteFeature::chestConfig),
                    BlockStateProvider.DIRECT_CODEC.fieldOf("lit_campfires").forGetter(CampsiteFeature::litCampfires),
                    BlockStateProvider.DIRECT_CODEC.fieldOf("unlit_campfires").forGetter(CampsiteFeature::unlitCampfires),
                    BlockStateProvider.DIRECT_CODEC.fieldOf("decorations").forGetter(CampsiteFeature::decorations),
                    BlockStateProvider.DIRECT_CODEC.fieldOf("crafting_stations").forGetter(CampsiteFeature::craftingStations),
                    BlockStateProvider.DIRECT_CODEC.fieldOf("furnaces").forGetter(CampsiteFeature::furnaces),
                    BlockStateProvider.DIRECT_CODEC.fieldOf("furnace_chimneys").forGetter(CampsiteFeature::furnaceChimneys),
                    BlockStateProvider.DIRECT_CODEC.fieldOf("beds").forGetter(CampsiteFeature::beds),
                    BlockStateProvider.DIRECT_CODEC.fieldOf("light_sources").forGetter(CampsiteFeature::lightSources),
                    BlockStateProvider.DIRECT_CODEC.fieldOf("unlit_light_sources").forGetter(CampsiteFeature::unlitLightSources),
                    BlockStateProvider.DIRECT_CODEC.fieldOf("floor").forGetter(CampsiteFeature::floor)
            ).apply(instance, CampsiteFeature::new)
    );

    @Override
    public MapCodec<CampsiteFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        CampsiteFeature config = this;

        BlockPos.betweenClosedStream(origin.offset(-2, 0, -2), origin.offset(2, 2, 2))
                .filter(pos -> Math.abs(pos.getX() - origin.getX()) < 2 ||  Math.abs(pos.getZ() - origin.getZ()) < 2)
                .filter(pos -> !level.getBlockState(pos).isAir())
                .forEach(pos -> setBlock(level, pos, Blocks.CAVE_AIR.defaultBlockState()));

        placeFloor(config, level, origin, random);
        placeCampfire(config, level, origin, random);

        Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos pos = origin.relative(direction, 2);

        if (random.nextInt(3) == 0) {
            BlockPos.betweenClosedStream(
                    pos.relative(direction.getClockWise()),
                    pos.relative(direction.getCounterClockWise())
            ).forEach(barrelPos -> {
                placeBarrel(level, barrelPos, random);
                if (random.nextInt(3) == 0) {
                    placeBarrel(level, barrelPos.above(), random);
                }
            });
        } else {
            Direction bedDirection = random.nextBoolean() ? direction.getClockWise() : direction.getCounterClockWise();
            BlockState bedBlock = config.beds().getState(level, random, pos).setValue(BedBlock.FACING, bedDirection);
            setBlock(level, pos, bedBlock.setValue(BedBlock.PART, BedPart.HEAD));
            setBlock(level, pos.relative(bedDirection.getOpposite()), bedBlock.setValue(BedBlock.PART, BedPart.FOOT));
            placeBarrel(level, pos.relative(bedDirection), random);
            placeLightSource(config, level, pos.relative(bedDirection).above(), random);
        }

        direction = random.nextBoolean() ? direction.getClockWise() : direction.getCounterClockWise();
        pos = origin.relative(direction, 2);

        List<BlockPos> positions = BlockPos.betweenClosedStream(
                pos.relative(direction.getClockWise()),
                pos.relative(direction.getCounterClockWise())
        ).map(BlockPos::immutable).collect(Collectors.toCollection(ArrayList::new));

        Collections.shuffle(positions);

        placeCraftingStation(config, level, positions.removeFirst(), random, direction.getOpposite());
        placeFurnace(config, level, positions.removeFirst(), random, direction.getOpposite());
        placeChest(level, positions.removeFirst(), random, direction.getOpposite(), config.chestConfig());

        return true;
    }

    private void placeFloor(CampsiteFeature config, WorldGenLevel level, BlockPos origin, RandomSource random) {
        BlockPos.betweenClosedStream(origin.offset(-2, -1, -2), origin.offset(2, -1, 2))
                .filter(pos -> Math.abs(pos.getX() - origin.getX()) < 2 ||  Math.abs(pos.getZ() - origin.getZ()) < 2)
                .forEach(pos -> {
                    if (!level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP)) {
                        setBlock(level, pos, config.floor().getState(level, random, pos));
                    } else if (random.nextBoolean()) {
                        if (level.getBlockState(pos).is(Blocks.DEEPSLATE)) {
                            setBlock(level, pos, Blocks.COBBLED_DEEPSLATE.defaultBlockState());
                        } else if (level.getBlockState(pos).is(Blocks.STONE)) {
                            setBlock(level, pos, Blocks.COBBLESTONE.defaultBlockState());
                        }
                    }
                });
    }

    private void placeCampfire(CampsiteFeature config, WorldGenLevel level, BlockPos origin, RandomSource random) {
        BlockState campfire = config.unlitCampfires().getState(level, random, origin);
        if (ALLOW_LIGHT_SOURCES && random.nextFloat() < 0.10) {
            campfire = config.litCampfires().getState(level, random, origin);
        }
        setBlock(level, origin, campfire);
    }

    private void placeLightSource(CampsiteFeature config, WorldGenLevel level, BlockPos pos, RandomSource random) {
        if (random.nextFloat() < 0.5) {
            BlockState lightSource = config.unlitLightSources().getState(level, random, pos);
            if (ALLOW_LIGHT_SOURCES && random.nextFloat() < 0.30) {
                lightSource = config.lightSources().getState(level, random, pos);
            }
            setBlock(level, pos, lightSource);
        }
    }

    private void placeCraftingStation(CampsiteFeature config, WorldGenLevel level, BlockPos pos, RandomSource random, Direction facing) {
        BlockState craftingStation = config.craftingStations().getState(level, random, pos);
        if (craftingStation.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            craftingStation = craftingStation.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        }
        setBlock(level, pos, craftingStation);
        if (random.nextInt(3) == 0) {
            setBlock(level, pos.above(), config.decorations().getState(level, random, pos));
        }
    }

    private void placeFurnace(CampsiteFeature config, WorldGenLevel level, BlockPos pos, RandomSource random, Direction facing) {
        BlockState furnace = config.furnaces().getState(level, random, pos);
        furnace = furnace.setValue(FurnaceBlock.FACING, facing);
        setBlock(level, pos, furnace);
        if (random.nextBoolean()) {
            setBlock(level, pos.above(), config.furnaceChimneys().getState(level, random, pos));
        }
    }

    private void placeBarrel(WorldGenLevel level, BlockPos pos, RandomSource random) {
        BlockState barrel = Blocks.BARREL.defaultBlockState();
        if (random.nextBoolean()) {
            barrel = barrel.setValue(BarrelBlock.FACING, Direction.UP);
        } else {
            barrel = barrel.setValue(BarrelBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random));
        }
        setBlock(level, pos, barrel);
        RandomizableContainer.setBlockEntityLootTable(level, random, pos, BARREL_LOOT);
    }

    public void placeChest(WorldGenLevel level, BlockPos pos, RandomSource random, Direction facing, CampsiteChestConfiguration config) {
        if (random.nextFloat() < config.getMimicChance()) {
            Mimic mimic = MimicAndCampsites.MIMIC.create(level.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
            if (mimic != null) {
                mimic.setDormant(true);
                mimic.setFacing(facing);
                mimic.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                level.addFreshEntity(mimic);
            }
        } else {
            BlockState chest = Blocks.CHEST.defaultBlockState();

            if (random.nextFloat() < config.trappedChestChance()) {
                setBlock(level, pos.below(), Blocks.TNT.defaultBlockState());
                chest = Blocks.TRAPPED_CHEST.defaultBlockState();
                setBlock(level, pos, Blocks.TRAPPED_CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random)));
            }

            if (chest.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
                chest = chest.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
            }
            setBlock(level, pos, chest);

            config.chestLootTable().ifPresent(lootTable -> RandomizableContainer.setBlockEntityLootTable(level, random, pos, lootTable));
        }
    }
}
