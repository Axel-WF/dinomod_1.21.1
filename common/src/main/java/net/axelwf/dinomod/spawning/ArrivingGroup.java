package net.axelwf.dinomod.spawning;

import java.util.ArrayList;
import java.util.List;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.ai.Shoal;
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
    /** The same for giants, in blocks. They keep about as far apart as they are long, but still see each other. */
    private static final double GIANT_SPREAD = 22.0;
    private static final double MORE_GIANT_SPREAD = 16.0;
    private static final int GIANT_TRIES = 50;
    /** How flat a group in the sea is, as a share of its width. */
    private static final double FLATNESS = 0.4;
    /** How far from a grown one the young ones in the sea are, in blocks, no matter how far apart the grown ones are. */
    private static final double BESIDE = 5.0;
    private static final double MORE_BESIDE = 4.0;
    /** Without young ones of its own in the rule, some are young in groups of at least this many. */
    private static final int FAMILY = 3;
    private static final float YOUNG_CHANCE = 0.25F;
    private static final float YOUNGEST = 0.15F;
    private static final float OLDEST = 0.9F;

    private final ServerLevel level;
    private final SpawnRule rule;
    private final DinosaurEntity first;
    /** How many there are without the young ones of its rule, and with them. */
    private final int grown;
    private final int size;
    /** How many of the grown ones are male, or -1 if that is up to chance. They come first. */
    private final int males;
    private final boolean settled;
    private final List<DinosaurEntity> mothers = new ArrayList<>();
    private int placed;

    /**
     * @param first already where it will stand
     * @param settled whether they live in land that was not there a moment ago, so nobody can notice that they were not either
     */
    ArrivingGroup(ServerLevel level, SpawnRule rule, DinosaurEntity first, int size, boolean settled) {
        this.level = level;
        this.rule = rule;
        this.first = first;
        this.grown = size;
        this.size = size + rule.young().map(young -> young.number(level.random, size)).orElse(0);
        this.males = rule.males().map(males -> males.number(level.random, size)).orElse(-1);
        this.settled = settled;
    }

    /** Places as many as come in one tick, and returns whether there are more. */
    boolean placeSome() {
        for (int i = 0; i < rule.crowd().pace(); i++) {
            if (!placeNext()) {
                return false;
            }
        }
        return true;
    }

    private boolean placeNext() {
        DinosaurEntity added = null;
        if (placed == 0) {
            added = first;
            add(first);
            chooseSex(first);
            if (grown == 1 && size > grown) {
                // Only a mother comes alone with her young.
                first.setFemale(true);
            }
        } else if (rule.create(level) instanceof DinosaurEntity next && settle(next)) {
            added = next;
            add(next);
            chooseSex(next);
            if (rule.young().isPresent()) {
                SpawnRule.Young young = rule.young().get();
                if (placed >= grown) {
                    grow(next, young.youngest(), young.oldest());
                } else if (placed == 1 && males < 0) {
                    next.setFemale(!first.isFemale());
                }
            } else if (placed >= FAMILY - 1 && rule.grown().isEmpty() && level.random.nextFloat() < YOUNG_CHANCE) {
                // The first two are the parents.
                grow(next, YOUNGEST, OLDEST);
            }
        }
        if (placed < grown && added != null && added.isFemale()) {
            mothers.add(added);
        }
        return ++placed < size;
    }

    private void chooseSex(DinosaurEntity dinosaur) {
        if (males >= 0 && placed < grown) {
            dinosaur.setFemale(placed >= males);
        }
    }

    private void grow(DinosaurEntity young, float youngest, float oldest) {
        young.growth().set(Mth.nextFloat(level.random, youngest, oldest));
    }

    private boolean settle(DinosaurEntity dinosaur) {
        if (rule.place() == SpawnRule.Place.SEA) {
            return placed < grown || mothers.isEmpty() ? settleInShoal(dinosaur) : settleBesideMother(dinosaur);
        }
        for (int i = 0; i < (rule.place() == SpawnRule.Place.OPEN ? GIANT_TRIES : TRIES); i++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double distance = rule.place() == SpawnRule.Place.OPEN ? GIANT_SPREAD + MORE_GIANT_SPREAD * level.random.nextDouble()
                : dinosaur.getBbWidth() * (SPREAD + MORE_SPREAD * placed * level.random.nextDouble());
            BlockPos place = BlockPos.containing(first.getX() + Math.cos(angle) * distance, first.getY(), first.getZ() + Math.sin(angle) * distance);
            double nearest = rule.nearest();
            if (SpawnPlaces.settle(level, dinosaur, rule.place(), place) && (settled ? SpawnPlaces.isAway(level, dinosaur, nearest) : SpawnPlaces.isHidden(level, dinosaur, nearest))) {
                return true;
            }
        }
        return false;
    }

    /** Close to the first one. Nobody has to look again whether that is out of sight. */
    private boolean settleInShoal(DinosaurEntity dinosaur) {
        double spread = Shoal.spread(dinosaur, size);
        for (int i = 0; i < TRIES; i++) {
            double angle = level.random.nextDouble() * Math.TAU;
            double distance = spread * Math.sqrt(level.random.nextDouble());
            if (SpawnPlaces.settleBeside(level, dinosaur, first, BlockPos.containing(first.getX() + Math.cos(angle) * distance, first.getY(), first.getZ() + Math.sin(angle) * distance), spread * FLATNESS)) {
                return true;
            }
        }
        return false;
    }

    /** Too far from them it would think that it is lost. */
    private boolean settleBesideMother(DinosaurEntity young) {
        DinosaurEntity mother = mothers.get(level.random.nextInt(mothers.size()));
        for (int i = 0; i < TRIES; i++) {
            double angle = level.random.nextDouble() * Math.TAU;
            double distance = BESIDE + MORE_BESIDE * level.random.nextDouble();
            if (SpawnPlaces.settleBeside(level, young, mother, BlockPos.containing(mother.getX() + Math.cos(angle) * distance, mother.getY(), mother.getZ() + Math.sin(angle) * distance), BESIDE * FLATNESS)) {
                return true;
            }
        }
        return false;
    }

    private void add(DinosaurEntity dinosaur) {
        dinosaur.finalizeSpawn(level, level.getCurrentDifficultyAt(dinosaur.blockPosition()), MobSpawnType.NATURAL, null);
        dinosaur.visit().start(rule.crowd().isFleeting());
        level.addFreshEntity(dinosaur);
        // Where nothing moves yet it would not be counted.
        ((DinosaurTracker) level).dinomod$dinosaurs().add(dinosaur);
    }
}
