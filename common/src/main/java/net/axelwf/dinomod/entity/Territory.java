package net.axelwf.dinomod.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import org.jetbrains.annotations.Nullable;

/** Where a tame tiny one lives: around the place where it was won over or born. It takes no orders, so that is all its owner decides. */
final class Territory {
    private static final int RANGE = 8;
    private static final String TAG = "Territory";

    private final DinosaurEntity dinosaur;
    private @Nullable BlockPos center;

    Territory(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    void settle() {
        if (dinosaur.species().isTiny()) {
            center = dinosaur.blockPosition();
            dinosaur.restrictTo(center, RANGE);
        }
    }

    void save(CompoundTag tag) {
        if (center != null) {
            tag.put(TAG, NbtUtils.writeBlockPos(center));
        }
    }

    void load(CompoundTag tag) {
        center = NbtUtils.readBlockPos(tag, TAG).orElse(null);
        if (center != null) {
            dinosaur.restrictTo(center, RANGE);
        }
    }
}
