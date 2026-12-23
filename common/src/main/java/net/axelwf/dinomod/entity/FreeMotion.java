package net.axelwf.dinomod.entity;

/**
 * How a species moves where no ground holds it, in the air or under water. Speeds are in blocks per second for an adult.
 *
 * @param speed how fast it goes without hurrying
 * @param sprintSpeed how fast it goes when it does
 * @param backSpeed how fast it backs up
 * @param acceleration blocks per second it gains every second
 * @param braking how much it loses every second when it brakes
 * @param drag how much it loses every second when it just lets itself drift
 * @param turnSpeed degrees per second it turns at most, up to its normal speed. Faster than that its curves get wider
 * @param pitchSpeed degrees per second by which its way turns up or down
 */
public record FreeMotion(float speed, float sprintSpeed, float backSpeed, float acceleration, float braking, float drag, float turnSpeed, float pitchSpeed) {
    /** The same for one that is not grown up. It is slower, but turns as well as an adult. */
    FreeMotion at(float pace) {
        return new FreeMotion(speed * pace, sprintSpeed * pace, backSpeed * pace, acceleration * pace, braking * pace, drag * pace, turnSpeed, pitchSpeed);
    }
}
