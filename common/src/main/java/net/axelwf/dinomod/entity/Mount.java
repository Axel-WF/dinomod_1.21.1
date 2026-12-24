package net.axelwf.dinomod.entity;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * How a species carries a rider, or only its saddle. Lengths are in blocks at scale 1.
 *
 * @param bone the bone its saddle sits on
 * @param seat where the rider sits, in pixels of the resting model, or null if nobody rides it
 * @param walkSpeed multiple of its movement speed
 * @param runSpeed multiple of its movement speed
 * @param bite where its bite hits when a rider aims it
 * @param lowBiteHeight targets that do not stand taller than this are bitten at the ground
 * @param dismountDistance how far from its centre a rider gets off. That is next to its legs
 * @param cameraDistance how far the third person camera stays away
 */
public record Mount(String bone, @Nullable Vector3f seat, float walkSpeed, float runSpeed, BiteArea bite, float lowBiteHeight, float dismountDistance, float cameraDistance) {
    /**
     * A box in front of the dinosaur. Riders cannot aim as well as a hunting dinosaur, so it is much bigger than the jaws.
     *
     * @param near distance from the dinosaur's centre to where it starts
     * @param far distance to where it ends
     * @param width how wide it is
     * @param height how far up it goes from the feet
     * @param depth how far down it goes from the feet, for slopes
     */
    public record BiteArea(float near, float far, float width, float height, float depth) {
    }
}
