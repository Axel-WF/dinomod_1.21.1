package net.axelwf.dinomod.entity;

import org.jetbrains.annotations.Nullable;

/**
 * How a species flies. Speeds are in blocks per second for an adult.
 *
 * @param diveSpeed how fast it gets with folded wings, straight down
 * @param slam what happens to whatever it dives into
 * @param flap one beat of its wings
 * @param grasp what it can carry in its claws, or null if it cannot
 */
public record Flight(FreeMotion motion, float diveSpeed, Slam slam, DinosaurSounds.Sound flap, @Nullable Grasp grasp) {
    /**
     * @param minDamage from the slowest dive of an adult
     * @param maxDamage from the fastest one
     * @param radius blocks around the target or the place it hits. Everything in there takes half the damage
     */
    public record Slam(float minDamage, float maxDamage, float radius) {
    }

    /**
     * Lengths are in blocks at scale 1.
     *
     * @param preyWidth widest prey it can lift
     * @param preyHeight tallest prey it can lift
     * @param reach how far in front of its middle the claws close
     * @param depth how far below its feet they do
     * @param squeeze what its claws cost the prey when they close, and every second after that
     */
    public record Grasp(float preyWidth, float preyHeight, float reach, float depth, float squeeze) {
    }
}
