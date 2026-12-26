package net.axelwf.dinomod.entity.ai;

import java.util.Comparator;
import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.FreeMotion;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Calm wild fish swim as one. The oldest of those nearby knows the way, and each of the others keeps its own place around it. Tame ones that were told
 * to wander go their own ways instead.
 */
public final class ShoalGoal extends Goal {
    private static final SwimRoute ANYWHERE = new SwimRoute(6.0, 20.0, 0.6, 0.7, 0.0F);
    /** For those that stay close to the ground. */
    private static final SwimRoute DEEP = new SwimRoute(4.0, 14.0, 0.6, 0.7, 0.0F).upTo(2.0);
    private static final double SIGHT = 16.0;
    private static final int LOOK_INTERVAL = 20;
    private static final double ARRIVAL_DISTANCE = 1.5;
    /** Gives up getting somewhere after this. */
    private static final int PATIENCE = 200;
    /** Those close to the ground hang in the water now and then, for this many ticks. */
    private static final int SHORTEST_REST = 100;
    private static final int LONGER_REST = 200;
    /** Share of its normal speed when nothing hurries it. */
    private static final float CALM = 0.6F;
    /** How far to the side and up its place in the shoal may be, in blocks. */
    private static final double WIDTH = 2.0;
    private static final double HEIGHT = 0.7;
    /** It heads for a point this far ahead of its place, so that it swims beside the others and not at them. */
    private static final double AHEAD = 2.0;
    /** Share of its normal speed it gains for every block it is behind, and the most it does. */
    private static final double CATCH_UP = 0.35;
    private static final float MAX_PACE = 1.6F;

    private final DinosaurEntity dinosaur;
    private final SwimRoute route;
    private final boolean deep;
    /** Its place in the shoal, seen from the first one. */
    private final Vec3 offset;
    private @Nullable DinosaurEntity leader;
    private @Nullable Vec3 place;
    private int nextLook;
    private int until;
    private int restUntil;

    /** @param deep whether it stays close to the ground */
    public ShoalGoal(DinosaurEntity dinosaur, boolean deep) {
        this.dinosaur = dinosaur;
        this.deep = deep;
        this.route = deep ? DEEP : ANYWHERE;
        RandomSource random = dinosaur.getRandom();
        this.offset = new Vec3(random.nextGaussian() * WIDTH * 0.5, (random.nextDouble() - 0.5) * 2.0 * HEIGHT, random.nextGaussian() * WIDTH * 0.5);
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        // One that can also walk goes down again from the surface.
        return dinosaur.residing().roamsFreely() && (dinosaur.isDiving() || !dinosaur.diving().isAquatic() && dinosaur.diving().isSwimming());
    }

    @Override
    public void start() {
        place = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    /** Whether the straight way to it is all water. Those that can walk would follow it over land into the next pond. */
    private boolean isInSameWater(DinosaurEntity mate) {
        Vec3 from = dinosaur.diving().center();
        Vec3 way = mate.diving().center().subtract(from);
        double distance = way.length();
        for (double step = 1.0; step < distance; step++) {
            if (!dinosaur.level().isWaterAt(BlockPos.containing(from.add(way.scale(step / distance))))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void tick() {
        if (dinosaur.tickCount >= nextLook) {
            nextLook = dinosaur.tickCount + LOOK_INTERVAL + dinosaur.getRandom().nextInt(LOOK_INTERVAL);
            leader = dinosaur.isTame() ? null : dinosaur.pack().mates(SIGHT).stream().filter(mate -> mate.isDiving() && mate.getId() < dinosaur.getId() && isInSameWater(mate)).min(Comparator.comparingInt(DinosaurEntity::getId)).orElse(null);
        }
        FreeMotion motion = dinosaur.diving().motion();
        if (leader != null && leader.isAlive()) {
            Vec3 forward = leader.forward();
            Vec3 wanted = leader.diving().center().add(offset);
            double behind = wanted.subtract(dinosaur.diving().center()).dot(forward);
            dinosaur.diving().swimThrough(wanted.add(forward.scale(AHEAD)), motion.speed() * (float) Math.clamp(CALM + behind * CATCH_UP, CALM * 0.5, MAX_PACE));
            return;
        }
        if (dinosaur.tickCount < restUntil) {
            return;
        }
        if (place != null && deep && place.distanceTo(dinosaur.diving().center()) < ARRIVAL_DISTANCE && dinosaur.getRandom().nextBoolean()) {
            restUntil = dinosaur.tickCount + SHORTEST_REST + dinosaur.getRandom().nextInt(LONGER_REST);
            place = null;
            return;
        }
        if (place == null || dinosaur.tickCount >= until || place.distanceTo(dinosaur.diving().center()) < ARRIVAL_DISTANCE) {
            place = route.next(dinosaur);
            until = dinosaur.tickCount + PATIENCE;
        }
        if (place != null) {
            dinosaur.diving().swimThrough(place, motion.speed() * CALM);
        }
    }
}
