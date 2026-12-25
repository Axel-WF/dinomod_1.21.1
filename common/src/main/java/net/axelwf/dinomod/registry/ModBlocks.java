package net.axelwf.dinomod.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.block.GeyserBlock;
import net.axelwf.dinomod.block.TarBlock;
import net.axelwf.dinomod.egg.EggBlock;
import net.axelwf.dinomod.egg.EggBlockEntity;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.herd.HerdStationBlock;
import net.axelwf.dinomod.nest.NestBlock;
import net.axelwf.dinomod.nest.NestBlockEntity;
import net.axelwf.dinomod.remains.RemainsBlock;
import net.axelwf.dinomod.remains.RemainsBlockEntity;
import net.axelwf.dinomod.work.WorkAntennaBlock;
import net.axelwf.dinomod.work.WorkAntennaBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Blocks, and what is in them. */
public final class ModBlocks {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(DinoMod.MOD_ID, Registries.BLOCK);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(DinoMod.MOD_ID, Registries.BLOCK_ENTITY_TYPE);

    public static final RegistrySupplier<EggBlock> EGG = BLOCKS.register("egg", () -> new EggBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.SAND).strength(0.5F).sound(SoundType.BONE_BLOCK).noOcclusion().pushReaction(PushReaction.DESTROY)));

    private static final int ANTENNA_GLOW = 5;

    /** One for each size of eggs. */
    public static final Map<EggTraits.Size, RegistrySupplier<NestBlock>> NESTS = new EnumMap<>(EggTraits.Size.class);

    static {
        for (EggTraits.Size size : EggTraits.Size.values()) {
            NESTS.put(size, BLOCKS.register("nest_" + size.getSerializedName(), () -> new NestBlock(size, BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD).strength(6.0F).sound(SoundType.MUDDY_MANGROVE_ROOTS).noOcclusion().forceSolidOn().pushReaction(PushReaction.BLOCK))));
        }
    }

    public static final RegistrySupplier<WorkAntennaBlock> WORK_ANTENNA = BLOCKS.register("work_antenna", () -> new WorkAntennaBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.COLOR_ORANGE).strength(1.0F).sound(SoundType.COPPER).noOcclusion().lightLevel(state -> ANTENNA_GLOW).pushReaction(PushReaction.DESTROY)));

    public static final RegistrySupplier<HerdStationBlock> HERD_STATION = BLOCKS.register("herd_station", () -> new HerdStationBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD).noOcclusion().ignitedByLava()));

    /** No explosion and no piston takes it from its owner. */
    public static final RegistrySupplier<RemainsBlock> REMAINS = BLOCKS.register("remains", () -> new RemainsBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.SAND).strength(1.0F, 1200.0F).sound(SoundType.BONE_BLOCK).noOcclusion().forceSolidOn().pushReaction(PushReaction.BLOCK)));

    public static final RegistrySupplier<TarBlock> TAR = BLOCKS.register("tar", () -> new TarBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.COLOR_BLACK).strength(1.5F).sound(SoundType.HONEY_BLOCK).isViewBlocking((state, level, pos) -> true).isSuffocating((state, level, pos) -> false)));

    public static final RegistrySupplier<GeyserBlock> GEYSER = BLOCKS.register("geyser", () -> new GeyserBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.TERRACOTTA_WHITE).strength(1.5F).requiresCorrectToolForDrops().sound(SoundType.CALCITE).randomTicks()));

    public static final RegistrySupplier<BlockEntityType<EggBlockEntity>> EGG_ENTITY = ENTITIES.register("egg",
        () -> BlockEntityType.Builder.of(EggBlockEntity::new, EGG.get()).build(null));

    public static final RegistrySupplier<BlockEntityType<NestBlockEntity>> NEST_ENTITY = ENTITIES.register("nest",
        () -> BlockEntityType.Builder.of(NestBlockEntity::new, NESTS.values().stream().map(Supplier::get).toArray(Block[]::new)).build(null));

    public static final RegistrySupplier<BlockEntityType<WorkAntennaBlockEntity>> WORK_ANTENNA_ENTITY = ENTITIES.register("work_antenna",
        () -> BlockEntityType.Builder.of(WorkAntennaBlockEntity::new, WORK_ANTENNA.get()).build(null));

    public static final RegistrySupplier<BlockEntityType<RemainsBlockEntity>> REMAINS_ENTITY = ENTITIES.register("remains",
        () -> BlockEntityType.Builder.of(RemainsBlockEntity::new, REMAINS.get()).build(null));

    private ModBlocks() {
    }

    public static void register() {
        BLOCKS.register();
        ENTITIES.register();
    }
}
