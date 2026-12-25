package net.axelwf.dinomod.entity;

import java.util.List;
import org.joml.Vector3f;

/**
 * How a species carries a rider, or only its saddle. Lengths are in blocks at scale 1.
 *
 * @param bone the bone its saddle sits on
 * @param seats where its riders sit, in pixels of the resting model. Whoever sits in the first one steers. Empty if nobody rides it
 * @param walkSpeed multiple of its movement speed
 * @param runSpeed multiple of its movement speed
 * @param bite where its bite hits when a rider aims it
 * @param lowBiteHeight targets that do not stand taller than this are bitten at the ground
 * @param dismountDistance how far from its centre a rider gets off. That is next to its legs
 * @param cameraDistance how far the third person camera stays away
 * @param seatBones the bone each seat moves with, for a saddle whose parts sit on several of them
 */
public record Mount(String bone, List<Vector3f> seats, float walkSpeed, float runSpeed, BiteArea bite, float lowBiteHeight, float dismountDistance, float cameraDistance, List<String> seatBones) {
    /** With all of its seats on the same bone as the saddle. */
    public Mount(String bone, List<Vector3f> seats, float walkSpeed, float runSpeed, BiteArea bite, float lowBiteHeight, float dismountDistance, float cameraDistance) {
        this(bone, seats, walkSpeed, runSpeed, bite, lowBiteHeight, dismountDistance, cameraDistance, seats.stream().map(seat -> bone).toList());
    }

    /** For those that nobody rides, and that never bite for anybody. */
    public static Mount none(String bone, float runSpeed) {
        return new Mount(bone, List.of(), 1.0F, runSpeed, new BiteArea(0.0F, 0.0F, 0.0F, 0.0F, 0.0F), 0.0F, 1.0F, 4.0F);
    }

    /** With one seat. */
    public Mount(String bone, Vector3f seat, float walkSpeed, float runSpeed, BiteArea bite, float lowBiteHeight, float dismountDistance, float cameraDistance) {
        this(bone, List.of(seat), walkSpeed, runSpeed, bite, lowBiteHeight, dismountDistance, cameraDistance);
    }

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
