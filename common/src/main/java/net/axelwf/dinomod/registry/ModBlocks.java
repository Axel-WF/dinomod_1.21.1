package net.axelwf.dinomod.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.egg.EggBlock;
import net.axelwf.dinomod.egg.EggBlockEntity;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.nest.NestBlock;
import net.axelwf.dinomod.nest.NestBlockEntity;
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

    /** One for each size of eggs. */
    public static final Map<EggTraits.Size, RegistrySupplier<NestBlock>> NESTS = new EnumMap<>(EggTraits.Size.class);

    static {
        for (EggTraits.Size size : EggTraits.Size.values()) {
            NESTS.put(size, BLOCKS.register("nest_" + size.getSerializedName(), () -> new NestBlock(size, BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD).strength(6.0F).sound(SoundType.MUDDY_MANGROVE_ROOTS).noOcclusion().forceSolidOn().pushReaction(PushReaction.BLOCK))));
        }
    }

    public static final RegistrySupplier<BlockEntityType<EggBlockEntity>> EGG_ENTITY = ENTITIES.register("egg",
        () -> BlockEntityType.Builder.of(EggBlockEntity::new, EGG.get()).build(null));

    public static final RegistrySupplier<BlockEntityType<NestBlockEntity>> NEST_ENTITY = ENTITIES.register("nest",
        () -> BlockEntityType.Builder.of(NestBlockEntity::new, NESTS.values().stream().map(Supplier::get).toArray(Block[]::new)).build(null));

    private ModBlocks() {
    }

    public static void register() {
        BLOCKS.register();
        ENTITIES.register();
    }
}
