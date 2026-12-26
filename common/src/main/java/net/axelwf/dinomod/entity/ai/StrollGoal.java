package net.axelwf.dinomod.entity.ai;

import java.util.List;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.axelwf.dinomod.zoo.Pen;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Strolls around, and stops before its head is in a wall. A tame one that follows its owner stays near, but never walks over them or into another one.
 * One in a pen goes anywhere in there, mostly to where nobody is, and now and then to one of its kind.
 */
public class StrollGoal extends WaterAvoidingRandomStrollGoal {
    private static final int TRIES = 6;
    /** One in this many strolls in a pen leads to one of its kind, and how far from it that ends, as a share of both their sizes. */
    private static final int VISITS = 3;
    private static final double BESIDE = 0.9;
    /** Paths end up to two blocks short of a place, and that is a lot in a pen. It walks on until it is this close, for so many ticks at most. */
    private static final double ARRIVAL_DISTANCE = 0.6;
    private static final int LAST_BIT_TICKS = 60;

    private final DinosaurEntity dinosaur;
    private final Company company;
    /** Where it goes in its pen, or null. */
    private @Nullable Vec3 spot;
    private int lastBit;

    public StrollGoal(DinosaurEntity dinosaur, double speed) {
        super(dinosaur, speed);
        this.dinosaur = dinosaur;
        this.company = new Company(dinosaur);
    }

    /** Vanilla animals stand still when no player is within 32 blocks. These are seen from much further away. */
    @Override
    public boolean canUse() {
        mob.setNoActionTime(0);
        return super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        Path path = mob.getNavigation().getPath();
        return super.canContinueToUse() ? path == null || !dinosaur.elbowroom().isDoneAtWall(path) : spot != null && lastBit < LAST_BIT_TICKS && !mob.isVehicle();
    }

    @Override
    public void start() {
        super.start();
        lastBit = 0;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (spot == null || !mob.getNavigation().isDone()) {
            return;
        }
        lastBit++;
        if (spot.subtract(mob.position()).horizontalDistance() < ARRIVAL_DISTANCE || !((DinosaurNavigation) mob.getNavigation()).closeIn(spot, speedModifier)) {
            spot = null;
        }
    }

    @Override
    public void stop() {
        super.stop();
        spot = null;
    }

    @Override
    protected @Nullable Vec3 getPosition() {
        Pen pen = dinosaur.residing().pen();
        spot = pen == null ? null : placeIn(pen);
        if (pen != null) {
            return spot;
        }
        LivingEntity owner = company.owner();
        for (int i = 0; i < TRIES; i++) {
            Vec3 wish = super.getPosition();
            Vec3 place = wish == null ? null : dinosaur.elbowroom().stopBefore(wish);
            if (place != null && (owner == null || company.leavesRoom(owner, place))) {
                return place;
            }
        }
        return null;
    }

    private @Nullable Vec3 placeIn(Pen pen) {
        RandomSource random = dinosaur.getRandom();
        List<DinosaurEntity> others = ((DinosaurTracker) dinosaur.level()).dinomod$dinosaurs().stream()
            .filter(other -> other != dinosaur && other.isAlive() && pen.contains(other.position())).toList();
        List<DinosaurEntity> mates = random.nextInt(VISITS) == 0 ? others.stream().filter(dinosaur.pack()::isMate).toList() : List.of();
        DinosaurEntity mate = mates.isEmpty() ? null : mates.get(random.nextInt(mates.size()));
        Vec3 best = null;
        double most = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < TRIES; i++) {
            Vec3 wish = mate == null ? pen.randomPlace(random)
                : mate.position().add(Vec3.directionFromRotation(0.0F, random.nextFloat() * 360.0F).scale((mate.bodyRadius() + dinosaur.bodyRadius()) * BESIDE));
            Vec3 place = pen.contains(wish) && dinosaur.level().getFluidState(BlockPos.containing(wish).below()).isEmpty() ? dinosaur.elbowroom().stopBefore(wish) : null;
            if (place == null || !pen.contains(place)) {
                continue;
            }
            double room = others.stream().mapToDouble(other -> other.position().distanceTo(place) - other.bodyRadius()).min().orElse(0.0);
            if (room > most) {
                most = room;
                best = place;
            }
        }
        return best;
    }
}
