package net.axelwf.dinomod.entity;

/**
 * Where a small species sits on the shoulder of its owner, see {@link Perching}. It needs the animations {@code shoulder}, for its whole
 * body, and {@code shoulder_call} if it warns from up there. Lengths are in blocks, for a player who stands upright.
 *
 * @param right from the middle of the player's feet
 * @param up the same upwards
 * @param back the same backwards
 * @param dodge how much further out it moves when the player turns the head towards a side
 */
public record Perch(double right, double up, double back, double dodge) {
}
