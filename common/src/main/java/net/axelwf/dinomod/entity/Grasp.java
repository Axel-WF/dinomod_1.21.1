package net.axelwf.dinomod.entity;

import java.util.List;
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
 * @param sling how it carries those of its rider besides that, or null
 */
public record Grasp(float preyWidth, float preyHeight, float squeeze, @Nullable Claws claws, @Nullable Trunk trunk, @Nullable Jaws jaws, @Nullable Sling sling) {
    public Grasp(float preyWidth, float preyHeight, float squeeze, @Nullable Claws claws, @Nullable Trunk trunk) {
        this(preyWidth, preyHeight, squeeze, claws, trunk, null);
    }

    public Grasp(float preyWidth, float preyHeight, float squeeze, @Nullable Claws claws, @Nullable Trunk trunk, @Nullable Jaws jaws) {
        this(preyWidth, preyHeight, squeeze, claws, trunk, jaws, null);
    }

    /** What it holds things with if that is its mouth, or null. */
    @Nullable Mouth mouth() {
        return jaws != null ? new Mouth(jaws.bone(), jaws.jaw(), jaws.place()) : trunk != null && trunk.jaw() != null ? new Mouth(trunk.bone(), trunk.jaw(), trunk.place()) : null;
    }

    /**
     * Where prey is while it is in a mouth.
     *
     * @param bone the skull
     * @param jaw the lower jaw, which opens wider for thicker prey
     * @param place where the middle of its prey is, from the joint of the skull, in pixels of the resting model
     */
    public record Mouth(String bone, String jaw, Vector3f place) {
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
     * A long beak does the same.
     *
     * @param bone what it holds them with
     * @param jaw the lower half of a beak, or null if it is a trunk
     * @param place where the middle of its prey is, from the joint of that bone, in pixels of the resting model
     * @param reach how far in front of its middle it closes
     * @param height how high above the ground it does
     * @param ticks how long it holds on
     * @param riderTicks how long at most when a rider decides
     * @param grip damage it takes to make it let go
     * @param speed how fast its prey flies ahead, in blocks per tick
     * @param rise the same upwards
     */
    public record Trunk(String bone, @Nullable String jaw, Vector3f place, float reach, float height, int ticks, int riderTicks, float grip, float speed, float rise) {
        public Trunk(String bone, Vector3f place, float reach, float height, int ticks, int riderTicks, float grip, float speed, float rise) {
            this(bone, null, place, reach, height, ticks, riderTicks, grip, speed, rise);
        }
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
     * @param roll what it does with its prey, or null if it only shakes it, see {@link Mauling}
     */
    public record Jaws(String bone, String jaw, Vector3f place, Mount.BiteArea area, float reach, float height, float stretch, float rise, float grip, int ticks, @Nullable DeathRoll roll) {
    }

    /**
     * A net that hangs under it, see {@link Slinging}. Takes tame dinosaurs of its rider and his team.
     *
     * @param size the biggest one it lifts, in {@link DinosaurSpecies#herdPoints} of a grown one: 2 is everybody but the giants
     * @param capacity how much fits into it, in blocks of body, see {@link Slinging#bulk}
     * @param most how many of them at once
     * @param length how far below the lowest of its ropes their backs hang, in blocks at scale 1
     * @param slowdown share of its speed that a full net takes
     * @param effort how much more stamina hurrying costs with a full net
     * @param ropes where the four ropes are tied to it: front left, front right, back left, back right
     */
    public record Sling(float size, float capacity, int most, float length, float slowdown, float effort, List<Rope> ropes) {
    }

    /** @param offset from the joint of the bone, in pixels of the resting model */
    public record Rope(String bone, Vector3f offset) {
    }
}
