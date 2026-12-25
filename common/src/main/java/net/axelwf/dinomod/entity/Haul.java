package net.axelwf.dinomod.entity;

import org.joml.Vector3f;

/**
 * How a species carries a log where everybody can see it, with the animations {@code load}, {@code haul} and {@code unload}. In pixels of the
 * resting model.
 *
 * @param bone what the log lies on
 * @param place where its middle is, from the joint of that bone
 * @param turn how it is turned there, in degrees
 * @param length how long it is. That is across his way
 * @param width how thick it is
 */
public record Haul(String bone, Vector3f place, Vector3f turn, float length, float width) {
}
