package net.axelwf.dinomod.entity.ai;

import java.util.HashMap;
import java.util.Map;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;

/** Blocks that somebody at work could not get to. It leaves them alone for a while. */
final class OutOfReach {
    private static final int TICKS = 5 * 60 * 20;

    private final DinosaurEntity dinosaur;
    /** Until when. */
    private final Map<BlockPos, Integer> blocks = new HashMap<>();

    OutOfReach(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    void add(BlockPos block) {
        blocks.put(block, dinosaur.tickCount + TICKS);
    }

    boolean contains(BlockPos block) {
        return blocks.getOrDefault(block, 0) > dinosaur.tickCount;
    }

    /** Call this now and then. */
    void clean() {
        blocks.values().removeIf(until -> dinosaur.tickCount >= until);
    }
}
