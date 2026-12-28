package net.axelwf.dinomod.zoo;

import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.registry.ModComponents;
import net.axelwf.dinomod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Keeps the {@link MetalSkull}, and what else was on its item, like a name from an anvil. */
public final class MetalSkullBlockEntity extends BlockEntity {
    private static final String SKULL_TAG = "Skull";

    private @Nullable MetalSkull skull;

    public MetalSkullBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.METAL_SKULL_ENTITY.get(), pos, state);
    }

    /** Null for a moment while it is placed, or for good if a command placed it. */
    public @Nullable MetalSkull skull() {
        return skull;
    }

    ItemStack toStack() {
        ItemStack stack = new ItemStack(ModItems.METAL_SKULL.get());
        stack.applyComponents(collectComponents());
        return stack;
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        skull = components.get(ModComponents.METAL_SKULL.get());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(ModComponents.METAL_SKULL.get(), skull);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (skull != null) {
            tag.put(SKULL_TAG, MetalSkull.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), skull).getOrThrow());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        MetalSkull before = skull;
        skull = MetalSkull.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get(SKULL_TAG)).result().orElse(null);
        if (level != null && level.isClientSide && skull != null && !skull.equals(before)) {
            // Only now the renderer knows whether it is bigger than its block.
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
