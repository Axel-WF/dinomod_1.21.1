package net.axelwf.dinomod.entity.ai;

import java.util.Comparator;
import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Comes for food that lies around when it is hungry, and bends down to eat it. */
public final class ScavengeGoal extends Goal {
    /** How far from its body it notices food, in blocks. */
    private static final double DISTANCE = 16.0;
    private static final int LOOK_INTERVAL = 20;
    private static final int PATH_INTERVAL = 10;
    private static final int GIVE_UP_TICKS = 300;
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
    private @Nullable ItemEntity food;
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
        return food != null;
    }

    private boolean isFreeToEat() {
        return dinosaur.food().isHungry() && !dinosaur.isAirborne() && dinosaur.isOrderedToSit() == staying;
    }

    private boolean isWorthIt(ItemEntity item) {
        return dinosaur.food().wants(item) && (!staying || distance(item) <= reach.max() && isLevelWith(item));
    }

    @Override
    public boolean canContinueToUse() {
        return dinosaur.isPickingUp() || food != null && isWorthIt(food) && isFreeToEat() && dinosaur.tickCount < giveUpAt;
    }

    @Override
    public void start() {
        nextPath = 0;
        backingUp = 0;
        giveUpAt = dinosaur.tickCount + GIVE_UP_TICKS;
    }

    @Override
    public void stop() {
        if (dinosaur.tickCount >= giveUpAt) {
            // It cannot get there, so it does not try again right away.
            nextLook = dinosaur.tickCount + GIVE_UP_TICKS;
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
        dinosaur.getLookControl().setLookAt(food, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
        if (dinosaur.diving().isAquatic()) {
            swim();
        } else if (dinosaur.isPickingUp()) {
            if (dinosaur.isMouthDown() && dinosaur.food().wants(food)) {
                dinosaur.food().eat(food);
                giveUpAt = dinosaur.tickCount + GIVE_UP_TICKS;
            }
        } else if (!dinosaur.isRooted() && isWorthIt(food) && isFreeToEat()) {
            // Goals are only asked every other tick whether they go on, so without this it would bite once more.
            walk();
        }
    }

    private void swim() {
        Vec3 place = food.position();
        dinosaur.diving().swimTowards(place, dinosaur.diving().motion().speed());
        if (dinosaur.tickCount >= nextGulp && dinosaur.food().wants(food) && dinosaur.closestPoint(place).closerThan(place, TOUCH)) {
            nextGulp = dinosaur.tickCount + GULP_INTERVAL;
            dinosaur.food().eat(food);
        }
    }

    private void walk() {
        double distance = distance(food);
        if (distance > reach.max() || !isLevelWith(food)) {
            if (!staying && dinosaur.tickCount >= nextPath) {
                nextPath = dinosaur.tickCount + PATH_INTERVAL;
                dinosaur.getNavigation().moveTo(food, speed);
            }
            return;
        }
        dinosaur.getNavigation().stop();
        float angle = dinosaur.turnTowards(food.position());
        if (!staying && distance < reach.min() && backingUp++ < BACK_UP_TICKS) {
            dinosaur.getMoveControl().strafe(BACK_UP_SPEED, 0.0F);
        } else if (angle <= MAX_ANGLE && dinosaur.pickUp()) {
            backingUp = 0;
        }
    }

    /** From its centre, in blocks at scale 1. */
    private double distance(ItemEntity item) {
        return item.position().subtract(dinosaur.position()).horizontalDistance() / dinosaur.getScale();
    }

    private boolean isLevelWith(ItemEntity item) {
        return Math.abs(item.getY() - dinosaur.getY()) <= Math.max(HEIGHT * dinosaur.getScale(), 1.0);
    }
}
