package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import java.util.List;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Landfall;
import net.axelwf.dinomod.nest.BeachNights;
import net.axelwf.dinomod.nest.BeachRoute;
import net.axelwf.dinomod.nest.TurtleNestBlock;
import net.axelwf.dinomod.nest.TurtleNestBlockEntity;
import net.axelwf.dinomod.nest.TurtleTrackBlock;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Comes out of the sea at night, crawls up the beach, buries her eggs and goes back. {@link BeachNights} decides who does that, and when. */
public final class NestAshoreGoal extends Goal {
    /** How fast she swims there, in blocks per second, and how far over the ground. */
    private static final float SWIM_SPEED = 2.4F;
    private static final double SWIM_HEIGHT = 1.5;
    /** Close enough to deep water, to the shore, and to every place on land, in blocks. */
    private static final double NEAR_SEA = 6.0;
    private static final double NEAR_SHORE = 2.5;
    private static final double NEAR_STEP = 0.4;
    /** She is not on her way anymore this far beside it, in blocks. */
    private static final double LOST = 4.0;
    /** She rests after so many blocks on the way up. */
    private static final int BREATH = 7;
    /** One turn of each animation in ticks, and how often she does it. */
    private static final int DIG_TICKS = 4 * 72;
    private static final int LAY_TICKS = 2 * 100;
    private static final int COVER_TURN = 64;
    private static final int COVER_TICKS = 3 * COVER_TURN;
    /** She gives up after this, in ticks. */
    private static final int PATIENCE = 9600;
    /** And skips a place where she does not get any closer for so long. */
    private static final int STUCK = 160;

    private final DinosaurEntity dinosaur;
    private final Landfall landfall;
    private double closest;
    private int closestAt;

    public NestAshoreGoal(DinosaurEntity dinosaur, Landfall landfall) {
        this.dinosaur = dinosaur;
        this.landfall = landfall;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (landfall.route() != null && dinosaur.isTame()) {
            landfall.end();
        }
        return landfall.route() != null && !dinosaur.isKnockedOut() && dinosaur.getTarget() == null;
    }

    @Override
    public void start() {
        dinosaur.getNavigation().stop();
        startStep();
    }

    @Override
    public void stop() {
        dinosaur.stopIdling();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        BeachRoute route = landfall.route();
        if (route == null || !(dinosaur.level() instanceof ServerLevel level)) {
            return;
        }
        if (landfall.grow() > PATIENCE) {
            landfall.end();
            return;
        }
        switch (landfall.phase()) {
            case COME -> come(route);
            case CLIMB -> {
                if (walk(level, route, route.up())) {
                    enter(Landfall.Phase.DIG);
                }
            }
            case DIG -> {
                if (work(DinosaurAction.DIG) >= DIG_TICKS) {
                    enter(BeachNights.of(level).dig(level, route, dinosaur.getUUID()) == null ? Landfall.Phase.LEAVE : Landfall.Phase.LAY);
                }
            }
            case LAY -> {
                if (work(DinosaurAction.LAY) >= LAY_TICKS) {
                    lay(level, route);
                    enter(Landfall.Phase.COVER);
                }
            }
            case COVER -> {
                int worked = work(DinosaurAction.COVER);
                if (worked > 0 && worked % COVER_TURN == 0) {
                    TurtleNestBlockEntity nest = TurtleNestBlock.at(level, route.nest());
                    if (nest != null) {
                        nest.cover();
                    }
                }
                if (worked >= COVER_TICKS) {
                    enter(Landfall.Phase.LEAVE);
                }
            }
            case LEAVE -> {
                if (walk(level, route, route.back())) {
                    landfall.end();
                }
            }
        }
    }

    private void enter(Landfall.Phase phase) {
        dinosaur.stopIdling();
        landfall.enter(phase);
        startStep();
    }

    private void startStep() {
        closest = Double.POSITIVE_INFINITY;
        closestAt = dinosaur.tickCount;
    }

    /** First to the deep water in front of the beach, and from there straight to the shore. */
    private void come(BeachRoute route) {
        boolean outside = landfall.step() == 0;
        Vec3 place = outside ? Vec3.atBottomCenterOf(route.sea()) : route.up().getFirst().middle();
        double distance = place.subtract(dinosaur.position()).horizontalDistance();
        if (outside && distance < NEAR_SEA) {
            landfall.advance();
            return;
        }
        dinosaur.diving().swimThrough(place.add(0.0, outside ? SWIM_HEIGHT : 0.0, 0.0), SWIM_SPEED);
        if (!outside && (distance < NEAR_SHORE || !dinosaur.isDiving())) {
            // It is too shallow to go under.
            enter(Landfall.Phase.CLIMB);
        }
    }

    /** From place to place, with a track behind her. Returns whether that was the last one. */
    private boolean walk(ServerLevel level, BeachRoute route, List<BeachRoute.Step> steps) {
        if (landfall.step() >= steps.size()) {
            return true;
        }
        if (dinosaur.isActing()) {
            closestAt = dinosaur.tickCount;
            return false;
        }
        BeachRoute.Step step = steps.get(landfall.step());
        Vec3 way = step.middle().subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0);
        double left = way.dot(Vec3.directionFromRotation(0.0F, step.way() * 360.0F / TurtleTrackBlock.WAYS + 180.0F));
        double distance = way.length();
        if (distance < closest - NEAR_STEP) {
            closest = distance;
            closestAt = dinosaur.tickCount;
        }
        if (left < NEAR_STEP && distance < LOST || dinosaur.tickCount - closestAt > STUCK) {
            BeachNights.of(level).tread(level, route, step);
            landfall.advance();
            startStep();
            if (landfall.phase() == Landfall.Phase.CLIMB && landfall.step() % BREATH == 0 && landfall.step() < steps.size() - 1 && !dinosaur.isInWater()) {
                dinosaur.animate(DinosaurAction.PANT);
            }
        } else if (dinosaur.isDiving()) {
            dinosaur.diving().swimThrough(step.middle().add(0.0, SWIM_HEIGHT, 0.0), SWIM_SPEED);
        } else {
            dinosaur.getMoveControl().setWantedPosition(step.pos().getX() + 0.5, step.pos().getY(), step.pos().getZ() + 0.5, 1.0);
        }
        return false;
    }

    /** Goes on with it, also after something came in between. Returns for how many ticks she has done it, or 0 if she does not in this one. */
    private int work(DinosaurAction action) {
        if (dinosaur.action() != action) {
            dinosaur.animate(action);
            return 0;
        }
        return landfall.work();
    }

    private void lay(ServerLevel level, BeachRoute route) {
        TurtleNestBlockEntity nest = TurtleNestBlock.at(level, route.nest());
        if (nest == null) {
            return;
        }
        RandomSource random = dinosaur.getRandom();
        nest.fill();
        for (int eggs = BeachNights.clutch(random); eggs > 0; eggs--) {
            // Nobody knows the father.
            nest.lay(random.nextBoolean() ? DinosaurEgg.of(dinosaur, dinosaur, random) : DinosaurEgg.natural(dinosaur.getType(), random));
        }
    }
}
