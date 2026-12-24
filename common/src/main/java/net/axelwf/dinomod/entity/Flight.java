package net.axelwf.dinomod.entity;

/**
 * How a species flies. Speeds are in blocks per second for an adult.
 *
 * @param diveSpeed how fast it gets with folded wings, straight down
 * @param slam what happens to whatever it dives into
 * @param flap one beat of its wings
 */
public record Flight(FreeMotion motion, float diveSpeed, Slam slam, DinosaurSounds.Sound flap) {
    /**
     * @param minDamage from the slowest dive of an adult
     * @param maxDamage from the fastest one
     * @param radius blocks around the target or the place it hits. Everything in there takes half the damage
     */
    public record Slam(float minDamage, float maxDamage, float radius) {
    }
}
