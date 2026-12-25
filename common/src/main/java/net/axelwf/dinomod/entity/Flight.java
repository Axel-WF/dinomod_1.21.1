package net.axelwf.dinomod.entity;

import org.jetbrains.annotations.Nullable;

/**
 * How a species flies. Speeds are in blocks per second for an adult.
 *
 * @param diveSpeed how fast it gets with folded wings, straight down
 * @param slam what happens to whatever it dives into
 * @param flap one beat of its wings
 * @param glider what is different for somebody who is almost too big to fly, or null
 */
public record Flight(FreeMotion motion, float diveSpeed, Slam slam, DinosaurSounds.Sound flap, @Nullable Glider glider) {
    public Flight(FreeMotion motion, float diveSpeed, Slam slam, DinosaurSounds.Sound flap) {
        this(motion, diveSpeed, slam, flap, null);
    }

    /**
     * It needs room to take off and gets tired from hovering, but gliding down costs it nothing, however fast it is.
     *
     * @param pitch how many degrees down that is
     * @param above blocks of free air it needs above its feet to take off
     * @param around how far its wings reach beyond its box then
     * @param hoverCost stamina it takes to hover for a second. Without any it sinks
     */
    public record Glider(float pitch, float above, float around, float hoverCost) {
    }

    /**
     * @param minDamage from the slowest dive of an adult
     * @param maxDamage from the fastest one
     * @param radius blocks around the target or the place it hits. Everything in there takes half the damage
     */
    public record Slam(float minDamage, float maxDamage, float radius) {
    }
}
