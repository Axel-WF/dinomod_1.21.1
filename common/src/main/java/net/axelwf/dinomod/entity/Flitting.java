package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.entity.ai.Course;
import net.axelwf.dinomod.entity.ai.FreeSteering;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Flying of the small ones, see {@link Flit}. There may be dozens of them, so they neither look for ways nor for obstacles: where to go is up to
 * {@link net.axelwf.dinomod.entity.ai.FlitGoal}, which only picks places in sight. On the server, apart from whether it flies or sits.
 */
public final class Flitting {
    /** It slows down this close to where it wants to stop, in blocks. */
    private static final double SLOW_DOWN_DISTANCE = 1.5;
    private static final float SLOWEST = 0.25F;
    /** And stands in the air this close to it. */
    private static final double STILL = 0.4;
    private static final float MAX_PITCH = 70.0F;
    /** How fast it strays to the side, and up and down, in radians per tick. */
    private static final float SWAY = 0.31F;
    private static final float BOB = 0.47F;
    /** Blocks per tick it sinks when nothing leads it any more. */
    private static final double SINK = 0.08;
    /** For how long others see somebody take off. */
    private static final int FOLLOWED_TICKS = 60;
    /** Of birds. */
    private static final DinosaurSounds.Sound TAKE_OFF = new DinosaurSounds.Sound(SoundEvents.PARROT_FLY, 0.4F, 1.4F);

    private final DinosaurEntity dinosaur;
    private final @Nullable Flit flit;
    private final @Nullable FreeSteering steering;
    private @Nullable FreeMotion motion;
    private @Nullable Vec3 destination;
    private float speed;
    private boolean blocked;
    private int followedUntil;

    Flitting(DinosaurEntity dinosaur, @Nullable Flit flit) {
        this.dinosaur = dinosaur;
        this.flit = flit;
        this.steering = flit == null ? null : new FreeSteering(dinosaur, this::motion);
        setPace(1.0F);
    }

    /** Whether its species does this at all. */
    public boolean canFly() {
        return flit != null;
    }

    public @Nullable Flit flit() {
        return flit;
    }

    public FreeMotion motion() {
        return motion;
    }

    void setPace(float pace) {
        motion = flit == null ? null : flit.motion().at(pace);
    }

    /** Whether it sits somewhere that would not hold it by itself. Known on every side. */
    public boolean isPerched() {
        return dinosaur.action() == DinosaurAction.PERCH;
    }

    /** Whether something was in its way since the last time somebody asked. */
    public boolean wasBlocked() {
        boolean before = blocked;
        blocked = false;
        return before;
    }

    /** Whether it has left the ground a moment ago, so that others of its flock do the same. */
    public boolean hasJustTakenOff() {
        return dinosaur.isAirborne() && dinosaur.tickCount < followedUntil;
    }

    public void takeOff() {
        if (!dinosaur.isAirborne()) {
            followedUntil = isPerched() ? 0 : dinosaur.tickCount + FOLLOWED_TICKS;
            dinosaur.stopIdling();
            dinosaur.setAirborne(true);
            steering.start(Vec3.ZERO);
            if (flit.walks()) {
                dinosaur.play(TAKE_OFF);
            }
        }
    }

    /** It drops, wherever it is. */
    void stop() {
        if (flit != null) {
            dinosaur.setAirborne(false);
        }
    }

    /** Heads for a place, for this tick only. */
    public void flyTo(Vec3 place, float blocksPerSecond) {
        destination = place;
        speed = blocksPerSecond;
    }

    /** Sits down right there, looking that way. */
    public void sitDown(Vec3 place, float yaw) {
        dinosaur.setAirborne(false);
        dinosaur.setPos(place);
        dinosaur.setYRot(yaw);
        dinosaur.yBodyRot = yaw;
        dinosaur.yHeadRot = yaw;
        dinosaur.setDeltaMovement(Vec3.ZERO);
        dinosaur.perform(DinosaurAction.PERCH);
    }

    /** Runs on the side that moves it. */
    void travel() {
        Vec3 velocity;
        double distance = destination == null ? 0.0 : destination.distanceTo(dinosaur.position());
        if (destination != null && distance < STILL) {
            velocity = steering.follow(new Course(dinosaur.getYRot(), 0.0F, 0.0F, true));
        } else if (destination == null) {
            velocity = steering.follow(new Course(dinosaur.getYRot(), 0.0F, 0.0F, true)).subtract(0.0, SINK, 0.0);
        } else {
            Vec3 way = destination.subtract(dinosaur.position());
            float share = Mth.clamp((float) (distance / SLOW_DOWN_DISTANCE), SLOWEST, 1.0F);
            float age = dinosaur.tickCount + dinosaur.getId() * 7;
            velocity = steering.follow(new Course(FreeSteering.yawOf(way) + Mth.sin(age * SWAY) * flit.wobble() * share,
                Mth.clamp(FreeSteering.pitchOf(way) + Mth.sin(age * BOB) * flit.wobble() * share, -MAX_PITCH, MAX_PITCH), speed * share, true));
        }
        dinosaur.setDeltaMovement(velocity);
        dinosaur.move(MoverType.SELF, velocity);
        blocked |= dinosaur.horizontalCollision || dinosaur.verticalCollision;
        if (dinosaur.onGround() && destination == null || !dinosaur.isAlive()) {
            dinosaur.setAirborne(false);
        }
        dinosaur.resetFallDistance();
        destination = null;
    }
}
