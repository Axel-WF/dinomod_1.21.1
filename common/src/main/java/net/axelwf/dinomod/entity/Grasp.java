package net.axelwf.dinomod.entity;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * What a species can pick up and carry, see {@link Grasping}. Lengths are in blocks at scale 1.
 *
 * @param preyWidth widest prey it can lift
 * @param preyHeight tallest prey it can lift
 * @param squeeze what being grabbed costs the prey. In claws without a rider the same again every second
 * @param claws how it does that in the air, or null
 * @param trunk how it does that on the ground, or null
 * @param jaws how it does that with its mouth, or null
 */
public record Grasp(float preyWidth, float preyHeight, float squeeze, @Nullable Claws claws, @Nullable Trunk trunk, @Nullable Jaws jaws) {
    public Grasp(float preyWidth, float preyHeight, float squeeze, @Nullable Claws claws, @Nullable Trunk trunk) {
        this(preyWidth, preyHeight, squeeze, claws, trunk, null);
    }

    /**
     * Its feet, with the animations {@code grab}, {@code carry} and {@code drop}. It never takes players.
     *
     * @param reach how far in front of its middle the claws close
     * @param depth how far below its feet they do
     */
    public record Claws(float reach, float depth) {
    }

    /**
     * For lifting somebody up and hurling him away, with the animations {@code grab}, {@code hold} and {@code throw}. It takes players as well.
     *
     * @param bone what it holds them with
     * @param place where the middle of its prey is, from the joint of that bone, in pixels of the resting model
     * @param reach how far in front of its middle it closes
     * @param height how high above the ground it does
     * @param ticks how long it holds on
     * @param riderTicks how long at most when a rider decides
     * @param grip damage it takes to make it let go
     * @param speed how fast its prey flies ahead, in blocks per tick
     * @param rise the same upwards
     */
    public record Trunk(String bone, Vector3f place, float reach, float height, int ticks, int riderTicks, float grip, float speed, float rise) {
    }

    /**
     * Its mouth. It throws itself at its prey, see {@link Lunging}, with the animations {@code lunge}, {@code lunge_miss} and {@code drop}, and
     * lets go of it on its own when {@link Drowning} is done with it. It takes players and small dinosaurs as well.
     *
     * @param bone the skull
     * @param jaw the lower jaw, which opens wider for thicker prey
     * @param place where the middle of its prey is, from the joint of the skull, in pixels of the resting model
     * @param area where the jaws are when they shut, from where it is then
     * @param reach how far ahead of its middle prey should be then
     * @param height how high above its feet
     * @param stretch how much further than in the animation it can throw itself
     * @param rise how far it can throw itself up
     * @param grip damage it takes to make it let go
     * @param ticks how long it holds on at most
     * @param roll what it does with its prey
     */
    public record Jaws(String bone, String jaw, Vector3f place, Mount.BiteArea area, float reach, float height, float stretch, float rise, float grip, int ticks, DeathRoll roll) {
    }
}
