package net.axelwf.dinomod.entity.ai;

import java.util.Comparator;
import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Comes for food that lies around when it is hungry, and bends down to eat it. That may also be the body of a big dinosaur. */
public final class ScavengeGoal extends Goal {
    /** How far from its body it notices food, in blocks. */
    private static final double DISTANCE = 16.0;
    private static final int LOOK_INTERVAL = 20;
    private static final int PATH_INTERVAL = 10;
    private static final int GIVE_UP_TICKS = 300;
    /** The same for a body, which is farther away, and others may be in its way. */
    private static final int GIVE_UP_ON_BODY_TICKS = 1200;
    private static final float MAX_ANGLE = 12.0F;
    /** How much higher or lower than its feet the food may lie, in blocks and at scale 1. */
    private static final double HEIGHT = 2.0;
    private static final float BACK_UP_SPEED = -0.5F;
    /** After backing up for this long it tries anyway. */
    private static final int BACK_UP_TICKS = 40;
    /** In the water it only has to touch its food, in blocks. */
    private static final double TOUCH = 1.0;
    private static final int GULP_INTERVAL = 20;

    private final DinosaurEntity dinosaur;
    private final double speed;
    private final HuntGoal.Reach reach;
    private final boolean staying;
    private @Nullable Entity food;
    private int backingUp;
    private int nextGulp;
    private int nextLook;
    private int nextPath;
    private int giveUpAt;

    /**
     * @param speed multiple of its movement speed
     * @param reach where its mouth comes down
     * @param staying whether this is for one that was told to stay, which only takes what it can reach. It needs one goal for each
     */
    public ScavengeGoal(DinosaurEntity dinosaur, double speed, HuntGoal.Reach reach, boolean staying) {
        this.dinosaur = dinosaur;
        this.speed = speed;
        this.reach = reach;
        this.staying = staying;
        // The order to stay keeps the legs.
        setFlags(staying ? EnumSet.of(Flag.LOOK) : EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.tickCount < nextLook || dinosaur.isRooted() || !isFreeToEat()) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        food = dinosaur.level().getEntitiesOfClass(ItemEntity.class, dinosaur.partBounds().inflate(DISTANCE), this::isWorthIt).stream()
            .min(Comparator.comparingDouble(dinosaur::distanceToSqr)).orElse(null);
        if (food == null) {
            DinosaurEntity body = dinosaur.food().findBody();
            food = body != null && isWorthIt(body) ? body : null;
        }
        return food != null;
    }

    /** Where it has to bite. A body is long, so that is wherever it is closest. */
    private Vec3 place(Entity food) {
        return food instanceof DinosaurEntity body ? body.closestPoint(dinosaur.position()) : food.position();
    }

    private boolean isWanted(Entity food) {
        return food instanceof ItemEntity item ? dinosaur.food().wants(item) : food instanceof DinosaurEntity body && dinosaur.food().wants(body);
    }

    private void eat(Entity food) {
        if (food instanceof ItemEntity item) {
            dinosaur.food().eat(item);
        } else if (food instanceof DinosaurEntity body) {
            dinosaur.food().eat(body);
        }
    }

    private boolean isFreeToEat() {
        return dinosaur.food().isHungry() && !dinosaur.isAirborne() && dinosaur.isOrderedToSit() == staying && !dinosaur.herding().isLost();
    }

    private boolean isWorthIt(Entity food) {
        return isWanted(food) && (!staying || distance(food) <= reach.max() && isLevelWith(food));
    }

    @Override
    public boolean canContinueToUse() {
        return dinosaur.isPickingUp() || food != null && isWorthIt(food) && isFreeToEat() && dinosaur.tickCount < giveUpAt;
    }

    @Override
    public void start() {
        nextPath = 0;
        backingUp = 0;
        giveUpAt = dinosaur.tickCount + patience();
    }

    private int patience() {
        return food instanceof DinosaurEntity ? GIVE_UP_ON_BODY_TICKS : GIVE_UP_TICKS;
    }

    @Override
    public void stop() {
        if (dinosaur.tickCount >= giveUpAt) {
            // It cannot get there, so it does not try again right away.
            if (food instanceof DinosaurEntity body) {
                dinosaur.food().giveUpOn(body);
            } else {
                nextLook = dinosaur.tickCount + GIVE_UP_TICKS;
            }
        }
        food = null;
        dinosaur.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (food == null) {
            return;
        }
        Vec3 place = place(food);
        dinosaur.getLookControl().setLookAt(place.x, place.y, place.z, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
        if (dinosaur.diving().isAquatic()) {
            swim(place);
        } else if (dinosaur.isPickingUp()) {
            if (dinosaur.isMouthDown() && isWanted(food)) {
                eat(food);
                giveUpAt = dinosaur.tickCount + patience();
            }
        } else if (!dinosaur.isRooted() && isWorthIt(food) && isFreeToEat()) {
            // Goals are only asked every other tick whether they go on, so without this it would bite once more.
            walk(place);
        }
    }

    private void swim(Vec3 place) {
        dinosaur.diving().swimTowards(place, dinosaur.diving().motion().speed());
        if (dinosaur.tickCount >= nextGulp && isWanted(food) && dinosaur.closestPoint(place).closerThan(place, TOUCH)) {
            nextGulp = dinosaur.tickCount + GULP_INTERVAL;
            eat(food);
        }
    }

    private void walk(Vec3 place) {
        double distance = distance(food);
        if (distance > reach.max() || !isLevelWith(food)) {
            if (!staying && !((DinosaurNavigation) dinosaur.getNavigation()).closeIn(place, speed) && dinosaur.tickCount >= nextPath) {
                nextPath = dinosaur.tickCount + PATH_INTERVAL;
                dinosaur.getNavigation().moveTo(place.x, place.y, place.z, speed);
            }
            return;
        }
        dinosaur.getNavigation().stop();
        float angle = dinosaur.turnTowards(place);
        if (!staying && distance < reach.min() && backingUp++ < BACK_UP_TICKS) {
            dinosaur.getMoveControl().strafe(BACK_UP_SPEED, 0.0F);
        } else if (angle <= MAX_ANGLE && dinosaur.pickUp()) {
            backingUp = 0;
        }
    }

    /** From its centre, in blocks at scale 1. */
    private double distance(Entity food) {
        return place(food).subtract(dinosaur.position()).horizontalDistance() / dinosaur.getScale();
    }

    private boolean isLevelWith(Entity food) {
        return Math.abs(food.getY() - dinosaur.getY()) <= Math.max(HEIGHT * dinosaur.getScale(), 1.0);
    }
}
