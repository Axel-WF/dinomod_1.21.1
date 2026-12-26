package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Strolls around, and stops before its head is in a wall. A tame one that follows its owner stays near, but never walks over them or into another one.
 * One in a pen stays in there. */
public class StrollGoal extends WaterAvoidingRandomStrollGoal {
    private static final int TRIES = 6;

    private final DinosaurEntity dinosaur;
    private final Company company;

    public StrollGoal(DinosaurEntity dinosaur, double speed) {
        super(dinosaur, speed);
        this.dinosaur = dinosaur;
        this.company = new Company(dinosaur);
    }

    /** Vanilla animals stand still when no player is within 32 blocks. These are seen from much further away. */
    @Override
    public boolean canUse() {
        mob.setNoActionTime(0);
        return super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        Path path = mob.getNavigation().getPath();
        return super.canContinueToUse() && (path == null || !dinosaur.elbowroom().isDoneAtWall(path));
    }

    @Override
    protected @Nullable Vec3 getPosition() {
        LivingEntity owner = company.owner();
        for (int i = 0; i < TRIES; i++) {
            Vec3 wish = super.getPosition();
            Vec3 place = wish == null ? null : dinosaur.elbowroom().stopBefore(wish);
            if (place != null && dinosaur.residing().mayGoTo(place) && (owner == null || company.leavesRoom(owner, place))) {
                return place;
            }
        }
        return null;
    }
}
