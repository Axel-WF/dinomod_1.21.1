package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Strolls around. A tame one that follows its owner stays near, but never walks over them or into another one. */
public class StrollGoal extends WaterAvoidingRandomStrollGoal {
    private static final int TRIES = 6;

    private final Company company;

    public StrollGoal(DinosaurEntity dinosaur, double speed) {
        super(dinosaur, speed);
        this.company = new Company(dinosaur);
    }

    /** Vanilla animals stand still when no player is within 32 blocks. These are seen from much further away. */
    @Override
    public boolean canUse() {
        mob.setNoActionTime(0);
        return super.canUse();
    }

    @Override
    protected @Nullable Vec3 getPosition() {
        LivingEntity owner = company.owner();
        if (owner == null) {
            return super.getPosition();
        }
        for (int i = 0; i < TRIES; i++) {
            Vec3 place = super.getPosition();
            if (place != null && company.leavesRoom(owner, place)) {
                return place;
            }
        }
        return null;
    }
}
