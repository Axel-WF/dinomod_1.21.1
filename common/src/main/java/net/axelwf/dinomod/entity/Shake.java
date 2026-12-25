package net.axelwf.dinomod.entity;

/**
 * How a species shakes trees, see {@link Shaking}.
 *
 * @param action its animation
 * @param reach how far in front of its centre the middle of the trunk is, in blocks at scale 1
 * @param tick when it hits the trunk
 */
public record Shake(DinosaurAction action, double reach, int tick) {
}
