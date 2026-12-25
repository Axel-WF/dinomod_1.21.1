package net.axelwf.dinomod.entity.ai;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Where the target of a goal is, and how fast it goes. Players do not report their speed to the server, so it is measured. */
final class Quarry {
    private static final double SMOOTHING = 0.3;

    private Vec3 position = Vec3.ZERO;
    private Vec3 velocity = Vec3.ZERO;

    void start(LivingEntity target) {
        position = target.position();
        velocity = Vec3.ZERO;
    }

    /** Has to run every tick. */
    void watch(LivingEntity target) {
        velocity = velocity.lerp(target.position().subtract(position).multiply(1.0, 0.0, 1.0), SMOOTHING);
        position = target.position();
    }

    /** Blocks per tick, level with the ground. */
    Vec3 velocity() {
        return velocity;
    }
}
