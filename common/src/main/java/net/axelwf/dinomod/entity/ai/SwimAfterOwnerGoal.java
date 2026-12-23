package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.FreeMotion;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Stays close to an owner in deep water, and dives when the owner does. Getting there from the shore is up to {@link FollowGoal}. */
public final class SwimAfterOwnerGoal extends Goal {
    /** How close it gets, and from which distance it hurries, in blocks. */
    private static final double CLOSE_ENOUGH = 10.0;
    /** The same for those that are much longer than that. */
    private static final double AQUATIC_CLOSE_ENOUGH = 15.0;
    private static final double HURRY_DISTANCE = 24.0;
    /** How far above or below itself it lets its owner get, in blocks. */
    private static final double SAME_DEPTH = 3.0;
    /** Blocks of water above the owner's eyes that make it follow under the surface. */
    private static final double DIVE_DEPTH = 1.5;
    private static final double SURFACE_SPEED = 1.6;

    private final DinosaurEntity dinosaur;

    public SwimAfterOwnerGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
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
        double distance = way.horizontalDistance();
        double closeEnough = dinosaur.diving().isAquatic() ? AQUATIC_CLOSE_ENOUGH : CLOSE_ENOUGH;
        if (!dinosaur.diving().isAquatic() && !isUnderWater(owner)) {
            if (distance > closeEnough) {
                dinosaur.getMoveControl().setWantedPosition(owner.getX(), owner.getY(), owner.getZ(), SURFACE_SPEED);
            }
        } else if (distance > closeEnough) {
            FreeMotion motion = dinosaur.diving().motion();
            dinosaur.diving().swimTowards(owner.position(), distance > HURRY_DISTANCE ? motion.sprintSpeed() : motion.speed());
        } else {
            dinosaur.diving().swim(new Course(dinosaur.getYRot(), 0.0F, 0.0F, true), Math.abs(way.y) > SAME_DEPTH ? way.y : 0.0);
        }
    }

    private static boolean isUnderWater(LivingEntity owner) {
        return owner.level().getFluidState(BlockPos.containing(owner.getEyePosition().add(0.0, DIVE_DEPTH, 0.0))).is(FluidTags.WATER);
    }
}
