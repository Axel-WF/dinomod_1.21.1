package net.axelwf.dinomod.spawning;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobSpawnType;

/** A herd, a pack or a loner that is just appearing, one after the other. */
final class ArrivingGroup {
    private static final int TRIES = 20;
    /** How far from the first one the others stand, in widths of their bodies. */
    private static final double SPREAD = 2.0;
    private static final double MORE_SPREAD = 1.2;
    /** In groups of at least this many some are young. */
    private static final int FAMILY = 3;
    private static final float YOUNG_CHANCE = 0.25F;
    private static final float YOUNGEST = 0.15F;
    private static final float OLDEST = 0.9F;

    private final ServerLevel level;
    private final SpawnRule rule;
    private final DinosaurEntity first;
    private final int size;
    private final boolean settled;
    private int placed;

    /**
     * @param first already where it will stand
     * @param settled whether they live in land that was not there a moment ago, so nobody can notice that they were not either
     */
    ArrivingGroup(ServerLevel level, SpawnRule rule, DinosaurEntity first, int size, boolean settled) {
        this.level = level;
        this.rule = rule;
        this.first = first;
        this.size = size;
        this.settled = settled;
    }

    /** Returns whether there are more to come. */
    boolean placeNext() {
        if (placed == 0) {
            add(first, false);
        } else if (rule.species().create(level) instanceof DinosaurEntity next && settle(next)) {
            // The first two are the parents.
            add(next, placed >= FAMILY - 1 && level.random.nextFloat() < YOUNG_CHANCE);
        }
        return ++placed < size;
    }

    private boolean settle(DinosaurEntity dinosaur) {
        for (int i = 0; i < TRIES; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double distance = dinosaur.getBbWidth() * (SPREAD + MORE_SPREAD * placed * level.random.nextDouble());
            BlockPos place = BlockPos.containing(first.getX() + Math.cos(angle) * distance, first.getY(), first.getZ() + Math.sin(angle) * distance);
            double nearest = rule.place().nearest();
            if (SpawnPlaces.settle(level, dinosaur, rule.place(), place) && (settled ? SpawnPlaces.isAway(level, dinosaur, nearest) : SpawnPlaces.isHidden(level, dinosaur, nearest))) {
                return true;
            }
        }
        return false;
    }

    private void add(DinosaurEntity dinosaur, boolean young) {
        dinosaur.finalizeSpawn(level, level.getCurrentDifficultyAt(dinosaur.blockPosition()), MobSpawnType.NATURAL, null);
        if (young) {
            dinosaur.growth().set(Mth.nextFloat(level.random, YOUNGEST, OLDEST));
        }
        dinosaur.visit().start();
        level.addFreshEntity(dinosaur);
        // Where nothing moves yet it would not be counted.
        ((DinosaurTracker) level).dinomod$dinosaurs().add(dinosaur);
    }
}
