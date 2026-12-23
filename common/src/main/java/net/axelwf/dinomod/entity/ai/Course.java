package net.axelwf.dinomod.entity.ai;

/**
 * Where a dinosaur wants to go when no ground holds it.
 *
 * @param yaw where to head
 * @param pitch how far down, in degrees
 * @param speed blocks per second, negative to back up
 * @param brake whether it slows down as hard as it can, instead of drifting
 */
public record Course(float yaw, float pitch, float speed, boolean brake) {
    public Course withPitch(float pitch) {
        return new Course(yaw, pitch, speed, brake);
    }

    public Course withSpeed(float speed) {
        return new Course(yaw, pitch, speed, brake);
    }
}
