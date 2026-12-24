package net.axelwf.dinomod.entity;

import org.joml.Vector3f;

/**
 * How a species steals food from players, see {@link Stealing}.
 *
 * @param company how many of them it takes, or they do not dare
 * @param swarm with this many they attack a player who is badly hurt, instead of stealing
 * @param pause ticks until the same player can lose something again, to any of them
 * @param feast ticks after which the thief eats what it has got
 * @param mouth where the middle of the item is, in pixels from the joint of the head, y up
 * @param turn how that is turned, in degrees
 * @param itemSize in blocks at scale 1
 */
public record Steal(int company, int swarm, int pause, int feast, Vector3f mouth, Vector3f turn, float itemSize) {
}
