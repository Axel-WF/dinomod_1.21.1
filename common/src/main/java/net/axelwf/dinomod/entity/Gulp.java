package net.axelwf.dinomod.entity;

import org.joml.Vector3f;

/**
 * What a species swallows whole, see {@link Swallowing}. It needs a mouth in its {@link Grasp}, and the animations {@code peck_up} and
 * {@code swallow}. Sizes are for scale 1.
 *
 * @param size the biggest prey that fits down its throat, in blocks of body, see {@link Swallowing#size}
 * @param pickTick tick of {@code peck_up} in which its mouth shuts
 * @param swallowTick tick of {@code swallow} in which the prey is gone
 * @param margin how far around its mouth it still gets something
 * @param place where the middle of its prey is, from the joint of the skull, in pixels of the resting model
 */
public record Gulp(float size, int pickTick, int swallowTick, float margin, Vector3f place) {
}
