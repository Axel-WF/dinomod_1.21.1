package net.axelwf.dinomod.client;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** Whoever rides a ball runs on top of it, backwards, as fast as it turns, with his arms out. */
public final class BallRunner {
    /** Double steps for each turn of the ball. */
    private static final float STEPS = 2.7F;
    private static final float STRIDE = 0.9F;
    /** Radians. */
    private static final float ARMS = 1.15F;
    private static final float SWAY = 0.12F;

    private BallRunner() {
    }

    /** How much he stands instead of sitting, from 0 to 1. */
    private static float upright(Entity rider, float partialTick) {
        return rider.getVehicle() instanceof DinosaurEntity dinosaur && !dinosaur.grasping().holds(rider) ? dinosaur.rolling().upright(partialTick) : 0.0F;
    }

    public static boolean isStanding(Entity rider) {
        return upright(rider, 1.0F) > 0.5F;
    }

    /** @param age his age in ticks, with the part of the one that is not over yet */
    public static void run(HumanoidModel<?> model, Entity rider, float age) {
        float partialTick = Mth.frac(age);
        float weight = upright(rider, partialTick);
        if (weight <= 0.0F || !(rider.getVehicle() instanceof DinosaurEntity dinosaur)) {
            return;
        }
        float step = -Mth.TWO_PI * STEPS * dinosaur.rolling().turns(partialTick);
        if (isStanding(rider)) {
            model.rightLeg.setRotation(Mth.cos(step) * STRIDE * weight, 0.0F, 0.05F);
            model.leftLeg.setRotation(-Mth.cos(step) * STRIDE * weight, 0.0F, -0.05F);
        }
        float sway = Mth.sin(step) * SWAY;
        model.rightArm.xRot = Mth.lerp(weight, model.rightArm.xRot, -0.15F);
        model.leftArm.xRot = Mth.lerp(weight, model.leftArm.xRot, -0.15F);
        model.rightArm.zRot = Mth.lerp(weight, model.rightArm.zRot, ARMS + sway);
        model.leftArm.zRot = Mth.lerp(weight, model.leftArm.zRot, -ARMS + sway);
    }
}
