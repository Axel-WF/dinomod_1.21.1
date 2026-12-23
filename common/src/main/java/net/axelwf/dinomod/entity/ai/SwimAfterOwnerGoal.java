package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.FreeMotion;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Stays close to an owner in deep water without crowding them, see {@link Company}, and dives when the owner does.
 * Getting there from the shore is up to {@link FollowGoal}.
 */
public final class SwimAfterOwnerGoal extends Goal {
    /** How far off its place it has to be to swim there, and to hurry, in blocks. */
    private static final double DRIFT = 4.0;
    private static final double HURRY_DISTANCE = 12.0;
    private static final double ARRIVAL_DISTANCE = 4.0;
    private static final int LOOK_INTERVAL = 10;
    /** How long it stands in the way before it moves, and how long it tries to get to its place, in ticks. */
    private static final int PATIENCE = 30;
    private static final int GIVE_UP_TICKS = 200;
    /** How far above or below itself it lets its owner get, in blocks. */
    private static final double SAME_DEPTH = 3.0;
    /** Blocks of water above the owner's eyes that make it follow under the surface. */
    private static final double DIVE_DEPTH = 1.5;
    private static final double SURFACE_SPEED = 1.6;

    private final DinosaurEntity dinosaur;
    private final Company company;
    /** Where it is going, or null while it is fine where it is. */
    private @Nullable Vec3 place;
    private int nextLook;
    private int inTheWay;
    private int giveUpAt;

    public SwimAfterOwnerGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        this.company = new Company(dinosaur);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity owner = dinosaur.getOwner();
        return owner != null && dinosaur.isTame() && !dinosaur.unableToMoveToOwner() && owner.level() == dinosaur.level()
            && dinosaur.diving().isSwimming() && owner.getRootVehicle().isInWater();
    }

    @Override
    public void start() {
        place = null;
        nextLook = 0;
        inTheWay = 0;
        dinosaur.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity owner = dinosaur.getOwner();
        if (owner == null) {
            return;
        }
        dinosaur.getLookControl().setLookAt(owner, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
        Vec3 way = owner.position().subtract(dinosaur.diving().center());
        double missing = way.horizontalDistance() - company.distance(owner);
        if (dinosaur.tickCount >= nextLook) {
            nextLook = dinosaur.tickCount + LOOK_INTERVAL;
            findPlace(owner, missing);
        }
        if (!dinosaur.diving().isAquatic() && !isUnderWater(owner)) {
            if (place != null) {
                dinosaur.getMoveControl().setWantedPosition(place.x, place.y, place.z, SURFACE_SPEED);
            }
        } else if (place != null) {
            FreeMotion motion = dinosaur.diving().motion();
            dinosaur.diving().swimTowards(place, missing > HURRY_DISTANCE ? motion.sprintSpeed() : motion.speed());
        } else {
            dinosaur.diving().swim(new Course(dinosaur.getYRot(), 0.0F, 0.0F, true), Math.abs(way.y) > SAME_DEPTH ? way.y : 0.0);
        }
    }

    /** @param missing how much too far away it is, in blocks */
    private void findPlace(LivingEntity owner, double missing) {
        inTheWay = company.isInTheWay(owner) || company.isCrowding() ? inTheWay + LOOK_INTERVAL : 0;
        if (missing > DRIFT || inTheWay >= PATIENCE) {
            inTheWay = 0;
            place = company.placeInWater(owner);
            giveUpAt = dinosaur.tickCount + GIVE_UP_TICKS;
        } else if (place != null && (dinosaur.tickCount >= giveUpAt || place.subtract(dinosaur.diving().center()).horizontalDistance() < ARRIVAL_DISTANCE)) {
            place = null;
        }
    }

    private static boolean isUnderWater(LivingEntity owner) {
        return owner.level().getFluidState(BlockPos.containing(owner.getEyePosition().add(0.0, DIVE_DEPTH, 0.0))).is(FluidTags.WATER);
    }
}
