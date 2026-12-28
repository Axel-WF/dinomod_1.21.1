package net.axelwf.dinomod.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.block.GeyserBlock;
import net.axelwf.dinomod.block.TarBlock;
import net.axelwf.dinomod.compendium.ComputerBlock;
import net.axelwf.dinomod.egg.EggBlock;
import net.axelwf.dinomod.egg.EggBlockEntity;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.herd.HerdStationBlock;
import net.axelwf.dinomod.nest.NestBlock;
import net.axelwf.dinomod.nest.NestBlockEntity;
import net.axelwf.dinomod.nest.NestLook;
import net.axelwf.dinomod.nest.NestScenery;
import net.axelwf.dinomod.nest.TurtleNestBlock;
import net.axelwf.dinomod.nest.TurtleNestBlockEntity;
import net.axelwf.dinomod.nest.TurtleTrackBlock;
import net.axelwf.dinomod.remains.RemainsBlock;
import net.axelwf.dinomod.remains.RemainsBlockEntity;
import net.axelwf.dinomod.work.WorkAntennaBlock;
import net.axelwf.dinomod.work.WorkAntennaBlockEntity;
import net.axelwf.dinomod.zoo.AquariumGlassBlock;
import net.axelwf.dinomod.zoo.ConcreteBaseBlock;
import net.axelwf.dinomod.zoo.FeedingTroughBlock;
import net.axelwf.dinomod.zoo.FeedingTroughBlockEntity;
import net.axelwf.dinomod.zoo.HologramProjectorBlock;
import net.axelwf.dinomod.zoo.HologramProjectorBlockEntity;
import net.axelwf.dinomod.zoo.MetalSkullBlock;
import net.axelwf.dinomod.zoo.MetalSkullBlockEntity;
import net.axelwf.dinomod.zoo.PaddockStationBlock;
import net.axelwf.dinomod.zoo.PaddockStationBlockEntity;
import net.axelwf.dinomod.zoo.PostLampBlock;
import net.axelwf.dinomod.zoo.SkeletonStandBlock;
import net.axelwf.dinomod.zoo.SkeletonStandBlockEntity;
import net.axelwf.dinomod.zoo.SteelCableBlock;
import net.axelwf.dinomod.zoo.SteelGateBlock;
import net.axelwf.dinomod.zoo.SteelGateBlockEntity;
import net.axelwf.dinomod.zoo.SteelPostBlock;
import net.axelwf.dinomod.zoo.WarningSignBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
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
            NESTS.put(size, BLOCKS.register("nest_" + size.getSerializedName(), () -> new NestBlock(size, NestLook.TWIGS, BlockBehaviour.Properties.of()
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

    private static final int LAMP_LIGHT = 15;

    public static final RegistrySupplier<ConcreteBaseBlock> CONCRETE_BASE = BLOCKS.register("concrete_base", () -> new ConcreteBaseBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.STONE).strength(1.8F, 6.0F).sound(SoundType.STONE).forceSolidOn()));

    public static final RegistrySupplier<SteelPostBlock> STEEL_POST = BLOCKS.register("steel_post", () -> new SteelPostBlock(steel(SoundType.METAL)));

    /** There is no item for it, see {@link net.axelwf.dinomod.zoo.SteelCableBlock}. */
    public static final RegistrySupplier<SteelCableBlock> STEEL_CABLE = BLOCKS.register("steel_cable", () -> new SteelCableBlock(steel(SoundType.CHAIN).noLootTable()));

    public static final RegistrySupplier<SteelGateBlock> STEEL_GATE = BLOCKS.register("steel_gate", () -> new SteelGateBlock(steel(SoundType.METAL)));

    public static final RegistrySupplier<PostLampBlock> POST_LAMP = BLOCKS.register("post_lamp", () -> new PostLampBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.METAL).strength(1.0F).sound(SoundType.LANTERN).noOcclusion().lightLevel(state -> state.getValue(PostLampBlock.LIT) ? LAMP_LIGHT : 0).pushReaction(PushReaction.DESTROY)));

    public static final RegistrySupplier<WarningSignBlock> WARNING_SIGN = BLOCKS.register("warning_sign", () -> new WarningSignBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.COLOR_YELLOW).strength(1.0F).sound(SoundType.METAL).noOcclusion().noCollission().pushReaction(PushReaction.DESTROY)));

    public static final RegistrySupplier<PaddockStationBlock> PADDOCK_STATION = BLOCKS.register("paddock_station", () -> new PaddockStationBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.COLOR_GREEN).strength(2.0F, 6.0F).sound(SoundType.METAL).noOcclusion()));

    public static final RegistrySupplier<FeedingTroughBlock> FEEDING_TROUGH = BLOCKS.register("feeding_trough", () -> new FeedingTroughBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD).noOcclusion()));

    /** Like {@link #REMAINS}, which may be on it. */
    public static final RegistrySupplier<SkeletonStandBlock> SKELETON_STAND = BLOCKS.register("skeleton_stand", () -> new SkeletonStandBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.DEEPSLATE).strength(1.5F, 1200.0F).sound(SoundType.POLISHED_DEEPSLATE).noOcclusion().forceSolidOn().pushReaction(PushReaction.BLOCK)));

    /** One does not see where one block ends and the next one begins. */
    public static final RegistrySupplier<Block> CLEAR_GLASS = BLOCKS.register("clear_glass", () -> new TransparentBlock(glass()
        .isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor((state, level, pos) -> false).isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false)) {
    });

    /** Thick glass for tanks, see {@link AquariumGlassBlock}. Not noOcclusion like other glass. */
    public static final RegistrySupplier<Block> AQUARIUM_GLASS = BLOCKS.register("aquarium_glass", () -> new AquariumGlassBlock(BlockBehaviour.Properties.of()
        .strength(0.8F).sound(SoundType.GLASS)
        .isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor((state, level, pos) -> false).isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false)));

    public static final RegistrySupplier<Block> CLEAR_GLASS_PANE = BLOCKS.register("clear_glass_pane", () -> new IronBarsBlock(glass()) {
    });

    /** Both only come from a turtle, see {@link net.axelwf.dinomod.nest.BeachNights}, so there are no items for them. */
    public static final RegistrySupplier<TurtleNestBlock> TURTLE_NEST = BLOCKS.register("turtle_nest", () -> new TurtleNestBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.SAND).strength(2.0F).sound(SoundType.SAND).noOcclusion().forceSolidOn().noLootTable().pushReaction(PushReaction.DESTROY)));

    public static final RegistrySupplier<TurtleTrackBlock> TURTLE_TRACK = BLOCKS.register("turtle_track", () -> new TurtleTrackBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.NONE).instabreak().sound(SoundType.SAND).noCollission().noOcclusion().replaceable().noLootTable().pushReaction(PushReaction.DESTROY)));

    public static final RegistrySupplier<BlockEntityType<EggBlockEntity>> EGG_ENTITY = ENTITIES.register("egg",
        () -> BlockEntityType.Builder.of(EggBlockEntity::new, EGG.get()).build(null));

    public static final RegistrySupplier<BlockEntityType<NestBlockEntity>> NEST_ENTITY = ENTITIES.register("nest",
        () -> BlockEntityType.Builder.of(NestBlockEntity::new, nests().toArray(Block[]::new)).build(null));

    public static final RegistrySupplier<BlockEntityType<WorkAntennaBlockEntity>> WORK_ANTENNA_ENTITY = ENTITIES.register("work_antenna",
        () -> BlockEntityType.Builder.of(WorkAntennaBlockEntity::new, WORK_ANTENNA.get()).build(null));

    public static final RegistrySupplier<BlockEntityType<RemainsBlockEntity>> REMAINS_ENTITY = ENTITIES.register("remains",
        () -> BlockEntityType.Builder.of(RemainsBlockEntity::new, REMAINS.get()).build(null));

    public static final RegistrySupplier<BlockEntityType<SteelGateBlockEntity>> STEEL_GATE_ENTITY = ENTITIES.register("steel_gate",
        () -> BlockEntityType.Builder.of(SteelGateBlockEntity::new, STEEL_GATE.get()).build(null));

    public static final RegistrySupplier<BlockEntityType<PaddockStationBlockEntity>> PADDOCK_STATION_ENTITY = ENTITIES.register("paddock_station",
        () -> BlockEntityType.Builder.of(PaddockStationBlockEntity::new, PADDOCK_STATION.get()).build(null));

    public static final RegistrySupplier<BlockEntityType<FeedingTroughBlockEntity>> FEEDING_TROUGH_ENTITY = ENTITIES.register("feeding_trough",
        () -> BlockEntityType.Builder.of(FeedingTroughBlockEntity::new, FEEDING_TROUGH.get()).build(null));

    public static final RegistrySupplier<BlockEntityType<SkeletonStandBlockEntity>> SKELETON_STAND_ENTITY = ENTITIES.register("skeleton_stand",
        () -> BlockEntityType.Builder.of(SkeletonStandBlockEntity::new, SKELETON_STAND.get()).build(null));

    public static final RegistrySupplier<BlockEntityType<TurtleNestBlockEntity>> TURTLE_NEST_ENTITY = ENTITIES.register("turtle_nest",
        () -> BlockEntityType.Builder.of(TurtleNestBlockEntity::new, TURTLE_NEST.get()).build(null));

    /** Nests in the sea, by what they are built of. */
    public static final Map<NestLook, RegistrySupplier<NestBlock>> SEA_NESTS = new EnumMap<>(NestLook.class);

    static {
        for (NestLook look : List.of(NestLook.SEA, NestLook.REEF)) {
            SEA_NESTS.put(look, BLOCKS.register("nest_" + look.getSerializedName(), () -> new NestBlock(EggTraits.Size.MEDIUM, look, BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE).strength(6.0F).sound(SoundType.GRAVEL).noOcclusion().forceSolidOn().pushReaction(PushReaction.BLOCK))));
        }
    }

    /** There is only one of each, so nothing takes it from its owner either. */
    public static final RegistrySupplier<MetalSkullBlock> METAL_SKULL = BLOCKS.register("metal_skull", () -> new MetalSkullBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.DEEPSLATE).strength(1.0F, 1200.0F).sound(SoundType.POLISHED_DEEPSLATE).noOcclusion().forceSolidOn().pushReaction(PushReaction.BLOCK)));

    public static final RegistrySupplier<BlockEntityType<MetalSkullBlockEntity>> METAL_SKULL_ENTITY = ENTITIES.register("metal_skull",
        () -> BlockEntityType.Builder.of(MetalSkullBlockEntity::new, METAL_SKULL.get()).build(null));

    public static final RegistrySupplier<HologramProjectorBlock> HOLOGRAM_PROJECTOR = BLOCKS.register("hologram_projector", () -> new HologramProjectorBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.METAL).strength(2.0F, 6.0F).sound(SoundType.COPPER).noOcclusion().lightLevel(state -> state.getValue(HologramProjectorBlock.LIT) ? 12 : 0)));

    public static final RegistrySupplier<BlockEntityType<HologramProjectorBlockEntity>> HOLOGRAM_PROJECTOR_ENTITY = ENTITIES.register("hologram_projector",
        () -> BlockEntityType.Builder.of(HologramProjectorBlockEntity::new, HOLOGRAM_PROJECTOR.get()).build(null));

    public static final RegistrySupplier<ComputerBlock> COMPUTER = BLOCKS.register("computer", () -> new ComputerBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.BLOCK)
        .lightLevel(ComputerBlock::light).emissiveRendering((state, level, pos) -> ComputerBlock.isScreen(state))));

    private static final UniformInt AMBER_EXPERIENCE = UniformInt.of(2, 5);

    public static final RegistrySupplier<Block> AMBER_ORE = BLOCKS.register("amber_ore", () -> new DropExperienceBlock(AMBER_EXPERIENCE, BlockBehaviour.Properties.of()
        .mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(3.0F, 3.0F)));

    public static final RegistrySupplier<Block> DEEPSLATE_AMBER_ORE = BLOCKS.register("deepslate_amber_ore", () -> new DropExperienceBlock(AMBER_EXPERIENCE, BlockBehaviour.Properties.of()
        .mapColor(MapColor.DEEPSLATE).instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(4.5F, 3.0F).sound(SoundType.DEEPSLATE)));

    public static final RegistrySupplier<Block> AMBER_BLOCK = BLOCKS.register("amber_block", () -> new Block(BlockBehaviour.Properties.of()
        .mapColor(MapColor.COLOR_ORANGE).requiresCorrectToolForDrops().strength(3.0F, 3.0F).sound(SoundType.AMETHYST)));

    public static final RegistrySupplier<Block> AMBER_GLASS = BLOCKS.register("amber_glass", () -> new TransparentBlock(glass().mapColor(MapColor.COLOR_ORANGE)
        .isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor((state, level, pos) -> false).isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false)) {
    });

    private ModBlocks() {
    }

    /** All of them. */
    public static List<NestBlock> nests() {
        return Stream.concat(NESTS.values().stream(), SEA_NESTS.values().stream()).map(Supplier::get).toList();
    }

    /** The one for such eggs. */
    public static NestBlock nest(EggTraits eggs, NestScenery scenery) {
        return (eggs.isAquatic() ? SEA_NESTS.get(scenery.underWater()) : NESTS.get(eggs.size())).get();
    }

    private static BlockBehaviour.Properties steel(SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(sound).noOcclusion().forceSolidOn();
    }

    private static BlockBehaviour.Properties glass() {
        return BlockBehaviour.Properties.of().strength(0.3F).sound(SoundType.GLASS).noOcclusion();
    }

    public static void register() {
        BLOCKS.register();
        ENTITIES.register();
    }
}
