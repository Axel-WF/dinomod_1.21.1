package net.axelwf.dinomod.entity;

/**
 * How a species moves under water. Speeds are in blocks per second for an adult, lengths in blocks at scale 1.
 *
 * @param stride blocks one beat of the tail covers under water, to one side and back
 * @param belly how far its belly is above the feet of the standing model. Its legs are folded away under water, so nothing below this touches the ground
 * @param middle how far the middle of its trunk is above the feet of the standing model
 * @param snout how far in front of its middle it needs room to swim. That is where its snout is, but a long neck bends out of the way
 * @param top how high its back or sail reaches above the feet of the standing model, which it keeps out of the ice above
 * @param bankHeight highest bank it climbs out of the water
 * @param biteStrength what its bites do in deep water, as a multiple of what they do on land
 * @param aquatic whether it lives in the water: it has no legs, never comes out by itself, and dies on land
 * @param leap how far above the water the middle of its body gets when it shoots out at full speed, in blocks in the world. Only aquatic ones do that
 */
public record Dive(FreeMotion motion, float stride, float belly, float middle, float snout, float top, float bankHeight, float biteStrength, boolean aquatic, float leap) {
    private static final float NORMAL_LEAP = 6.0F;

    public Dive(FreeMotion motion, float stride, float belly, float middle, float snout, float top, float bankHeight, float biteStrength, boolean aquatic) {
        this(motion, stride, belly, middle, snout, top, bankHeight, biteStrength, aquatic, NORMAL_LEAP);
    }
}
