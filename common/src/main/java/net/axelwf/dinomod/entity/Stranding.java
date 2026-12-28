package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.entity.ai.FreeSteering;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What happens to an aquatic species out of the water: it hops towards the nearest water while it has breath, and then it dies. */
final class Stranding {
    /** Breath it gets back per tick in the water, in ticks. */
    private static final int RECOVERY = 6;
    /** From the last breath to its death, in ticks, and how often it gets hurt in that time. */
    private static final float DYING_TICKS = 400.0F;
    private static final int DAMAGE_INTERVAL = 20;
    private static final int HOP_INTERVAL = 26;
    private static final int HOP_VARIATION = 14;
    /** Blocks per tick, forwards and up. */
    private static final double HOP_SPEED = 0.34;
    private static final double HOP_HEIGHT = 0.42;
    /** Share of a hop it still manages without breath. */
    private static final double WEAK_HOP = 0.35;
    /** Degrees per tick it turns in the middle of a hop. */
    private static final float HOP_TURN = 3.0F;
    private static final int LOOK_INTERVAL = 40;
    private static final int DIRECTIONS = 16;
    private static final int LOOK_DISTANCE = 32;
    private static final int LOOK_STEP = 2;
    /** Highest and lowest place where it notices water, and how much of it has to be there, in blocks from its feet. */
    private static final int LOOK_UP = 1;
    private static final int LOOK_DOWN = 10;
    private static final int ENOUGH_WATER = 5;

    private final DinosaurEntity dinosaur;
    private @Nullable Vec3 water;
    private @Nullable Vec3 heading;
    private int nextHop;
    private int nextLook;
    private boolean grounded;

    Stranding(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** From 1 in the water to 0. Known on both sides. */
    float breath() {
        return Mth.clamp((float) dinosaur.getAirSupply() / dinosaur.getMaxAirSupply(), 0.0F, 1.0F);
    }

    /** Runs on the server. */
    void tick() {
        // In a net it hangs wet, and keeps its breath however long the flight is.
        if (!dinosaur.diving().isAquatic() || !dinosaur.isAlive() || dinosaur.isBundled()) {
            return;
        }
        int air = dinosaur.getAirSupply();
        if (dinosaur.isInDeepWater() || dinosaur.crawls() && dinosaur.isInWater()) {
            dinosaur.setAirSupply(Math.min(air + RECOVERY, dinosaur.getMaxAirSupply()));
        } else if (air > 0) {
            dinosaur.setAirSupply(air - 1);
        } else if (dinosaur.tickCount % DAMAGE_INTERVAL == 0) {
            dinosaur.hurt(dinosaur.damageSources().dryOut(), dinosaur.getMaxHealth() * DAMAGE_INTERVAL / DYING_TICKS);
        }
        if (dinosaur.isStranded() && dinosaur.onGround() && !grounded) {
            dinosaur.slap(breath());
        }
        grounded = dinosaur.onGround();
    }

    /** Moves it on the side that is in charge of that. */
    void travel() {
        if (dinosaur.onGround() && dinosaur.isAlive() && dinosaur.tickCount >= nextHop) {
            nextHop = dinosaur.tickCount + HOP_INTERVAL + dinosaur.getRandom().nextInt(HOP_VARIATION);
            heading = heading();
            double strength = Mth.lerp(breath(), WEAK_HOP, 1.0);
            Vec3 way = heading == null ? Vec3.ZERO : heading.scale(HOP_SPEED * strength);
            dinosaur.setDeltaMovement(way.x, HOP_HEIGHT * strength, way.z);
            dinosaur.setOnGround(false);
            dinosaur.hasImpulse = true;
        }
        if (heading != null && !dinosaur.onGround()) {
            dinosaur.setYRot(Mth.approachDegrees(dinosaur.getYRot(), FreeSteering.yawOf(heading), HOP_TURN));
            dinosaur.yBodyRot = dinosaur.getYRot();
        }
        dinosaur.coast();
    }

    /** Where its rider wants to go, or to the nearest water. Null for hopping in place. */
    private @Nullable Vec3 heading() {
        Player rider = dinosaur.riding().rider();
        if (rider != null) {
            return rider.zza > 0.0F ? Vec3.directionFromRotation(0.0F, rider.getYRot()) : null;
        }
        if (dinosaur.tickCount >= nextLook) {
            nextLook = dinosaur.tickCount + LOOK_INTERVAL;
            water = findWater();
        }
        return water == null ? null : water.subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0).normalize();
    }

    private @Nullable Vec3 findWater() {
        for (int distance = LOOK_STEP; distance <= LOOK_DISTANCE; distance += LOOK_STEP) {
            for (int i = 0; i < DIRECTIONS; i++) {
                Vec3 place = dinosaur.position().add(Vec3.directionFromRotation(0.0F, i * 360.0F / DIRECTIONS).scale(distance));
                if (isDeep(place)) {
                    return place;
                }
            }
        }
        return null;
    }

    private boolean isDeep(Vec3 place) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(place).above(LOOK_UP).mutable();
        if (!dinosaur.level().hasChunkAt(pos)) {
            return false;
        }
        int depth = 0;
        for (int i = 0; i <= LOOK_UP + LOOK_DOWN; i++, pos.move(0, -1, 0)) {
            if (dinosaur.level().getFluidState(pos).is(FluidTags.WATER)) {
                if (++depth == ENOUGH_WATER) {
                    return true;
                }
            } else if (depth > 0 || !dinosaur.level().getBlockState(pos).getCollisionShape(dinosaur.level(), pos).isEmpty()) {
                return false;
            }
        }
        return false;
    }
}
