package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.FreeMotion;
import net.axelwf.dinomod.spawning.SpawnRules;
import net.axelwf.dinomod.zoo.Tank;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Never stops: one long way after another through its waters, mostly deep down, at times with its fin out, and now and then with a leap. A tame one does that while it wanders, but without leaps, which would take it too far. */
public final class CruiseGoal extends Goal {
    /** Share of its normal speed when nothing hurries it. */
    private static final float CALM = 0.65F;
    private static final SwimRoute ROUTE = new SwimRoute(16.0, 48.0, 5.0, 5.0, 0.3F);
    private static final double ARRIVAL_DISTANCE = 8.0;
    /** Gives up getting somewhere after this. */
    private static final int PATIENCE = 300;
    /** How often it leaps out of the water. */
    private static final float LEAP_CHANCE = 0.08F;
    /** Water it needs above it to get fast enough, how steeply it goes up, and for how long at most. */
    private static final double RUN_UP = 14.0;
    private static final float LEAP_PITCH = -55.0F;
    private static final int LEAP_TICKS = 80;

    private final DinosaurEntity dinosaur;
    private @Nullable Vec3 place;
    private int until;
    private int leapUntil;

    public CruiseGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return dinosaur.residing().roamsFreely() && dinosaur.isDiving();
    }

    @Override
    public void start() {
        place = null;
        leapUntil = 0;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        FreeMotion motion = dinosaur.diving().motion();
        if (dinosaur.tickCount < leapUntil && dinosaur.isInWater()) {
            dinosaur.diving().swim(new Course(dinosaur.getYRot(), LEAP_PITCH, motion.sprintSpeed(), false), 0.0);
            return;
        }
        leapUntil = 0;
        // In a tank a big one is there much sooner, or it would circle around the place.
        double arrival = dinosaur.residing().tank() == null ? ARRIVAL_DISTANCE : Math.max(ARRIVAL_DISTANCE, dinosaur.bodyRadius());
        if (place == null || dinosaur.tickCount >= until || place.distanceTo(dinosaur.diving().center()) < arrival) {
            pickNext();
        }
        if (place != null) {
            dinosaur.diving().swimTowards(place, motion.speed() * CALM);
        }
    }

    private void pickNext() {
        Vec3 center = dinosaur.diving().center();
        place = null;
        until = dinosaur.tickCount + PATIENCE;
        Tank tank = dinosaur.residing().tank();
        if (tank != null) {
            place = tank.randomPlace(dinosaur.getRandom(), Mth.ceil(dinosaur.bodyRadius()));
            return;
        }
        if (!dinosaur.isTame() && dinosaur.getRandom().nextFloat() < LEAP_CHANCE && SwimRoute.surface(dinosaur, center) - center.y >= RUN_UP) {
            leapUntil = dinosaur.tickCount + LEAP_TICKS;
            return;
        }
        place = ROUTE.next(dinosaur, dinosaur.isTame() ? null : SpawnRules.depth(dinosaur.getType()));
    }
}
