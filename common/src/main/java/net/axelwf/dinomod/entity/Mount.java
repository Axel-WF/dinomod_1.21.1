package net.axelwf.dinomod.entity;

import org.joml.Vector3f;

/**
 * How a species carries a rider.
 *
 * @param bone the bone its saddle sits on
 * @param seat where the rider sits, in pixels of the resting model
 * @param walkSpeed multiple of its movement speed
 * @param runSpeed multiple of its movement speed
 * @param bite where its bite hits when a rider aims it
 * @param lowBiteHeight targets that do not stand taller than this are bitten at the ground, in blocks
 * @param cameraDistance how far the third person camera stays away, in blocks
 */
public record Mount(String bone, Vector3f seat, float walkSpeed, float runSpeed, BiteArea bite, float lowBiteHeight, float cameraDistance) {
    /**
     * A box in front of the dinosaur, in blocks. Riders cannot aim as well as a hunting dinosaur, so it is much bigger than the jaws.
     *
     * @param near distance from the dinosaur's centre to where it starts
     * @param far distance to where it ends
     * @param width how wide it is
     * @param height how far up it goes from the feet
     */
    public record BiteArea(float near, float far, float width, float height) {
    }
}
