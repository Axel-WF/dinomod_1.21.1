package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Flies after its owner when walking would take too long, and stays above until the owner is on the ground. */
public final class FlyAfterOwnerGoal extends FlyGoal {
    private static final double START_DISTANCE = 24.0;
    /** The owner is this far above it, or it is this far above the owner. */
    private static final double START_HEIGHT = 5.0;
    private static final double LAND_DISTANCE = 14.0;
    /** How far off its place near the owner it may come down. */
    private static final double LANDING_RADIUS = 2.0;
    private static final double RADIUS = 9.0;
    private static final double HEIGHT = 8.0;
    /** Any further away than this it hurries. */
    private static final double HURRY_DISTANCE = 32.0;

    private final Company company;

    public FlyAfterOwnerGoal(DinosaurEntity dinosaur) {
        super(dinosaur);
        this.company = new Company(dinosaur);
    }

    @Override
    public boolean canUse() {
        LivingEntity owner = dinosaur.getOwner();
        if (owner == null || !dinosaur.isTame() || dinosaur.unableToMoveToOwner() || owner.level() != dinosaur.level()) {
            return false;
        }
        return dinosaur.isAirborne() || (isFar(owner) || Math.abs(owner.getY() - dinosaur.getY()) > START_HEIGHT && dinosaur.distanceTo(owner) > RADIUS)
            && dinosaur.flying().canTakeOff();
    }

    /** Goes on until it has landed. */
    @Override
    public boolean canContinueToUse() {
        LivingEntity owner = dinosaur.getOwner();
        return owner != null && dinosaur.isTame() && !dinosaur.unableToMoveToOwner() && owner.level() == dinosaur.level()
            && !isDone();
    }

    private boolean isFar(LivingEntity owner) {
        return owner.position().subtract(dinosaur.position()).horizontalDistance() > START_DISTANCE;
    }

    @Override
    protected void fly() {
        LivingEntity owner = dinosaur.getOwner();
        if (owner == null) {
            return;
        }
        Vec3 place = owner.position();
        double distance = place.subtract(dinosaur.position()).horizontalDistance();
        if (distance < LAND_DISTANCE && (owner.onGround() || owner.getRootVehicle().onGround())) {
            Vec3 free = company.placeOnGround(owner);
            land(free == null ? place : free, LANDING_RADIUS);
            return;
        }
        stayUp();
        if (distance > LAND_DISTANCE) {
            boolean hurries = distance > HURRY_DISTANCE && !dinosaur.stamina().isExhausted();
            dinosaur.flying().flyTowards(above(place), hurries ? dinosaur.flying().motion().sprintSpeed() : normalSpeed());
        } else {
            circle(place, RADIUS, HEIGHT + Math.max(place.y - groundAt(place), 0.0), true, normalSpeed() * 0.7F);
        }
    }

    private Vec3 above(Vec3 place) {
        return new Vec3(place.x, Math.max(place.y, groundAt(place)) + HEIGHT, place.z);
    }
}
