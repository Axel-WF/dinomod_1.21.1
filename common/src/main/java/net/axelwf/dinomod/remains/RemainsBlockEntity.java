package net.axelwf.dinomod.remains;

import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.registry.ModComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Keeps the {@link Remains}. Only the server knows them. */
public final class RemainsBlockEntity extends BlockEntity {
    private static final String REMAINS_TAG = "Remains";

    private @Nullable Remains remains;

    public RemainsBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.REMAINS_ENTITY.get(), pos, state);
    }

    /** Null for a moment while it is placed, or for good if a command placed it. */
    public @Nullable Remains remains() {
        return remains;
    }

    void setRemains(Remains remains) {
        this.remains = remains;
        setChanged();
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        remains = components.get(ModComponents.REMAINS.get());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(ModComponents.REMAINS.get(), remains);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (remains != null) {
            tag.put(REMAINS_TAG, Remains.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), remains).getOrThrow());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        remains = Remains.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get(REMAINS_TAG)).result().orElse(null);
    }
}
