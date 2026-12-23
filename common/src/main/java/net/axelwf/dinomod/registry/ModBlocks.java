package net.axelwf.dinomod.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.egg.EggBlock;
import net.axelwf.dinomod.egg.EggBlockEntity;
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

    public static final RegistrySupplier<BlockEntityType<EggBlockEntity>> EGG_ENTITY = ENTITIES.register("egg",
        () -> BlockEntityType.Builder.of(EggBlockEntity::new, EGG.get()).build(null));

    private ModBlocks() {
    }

    public static void register() {
        BLOCKS.register();
        ENTITIES.register();
    }
}
