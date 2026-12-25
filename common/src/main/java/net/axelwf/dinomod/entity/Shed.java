package net.axelwf.dinomod.entity;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import org.joml.Vector3f;

/**
 * Something that falls off now and then and grows back, like antlers, see {@link Shedding}.
 *
 * @param bones what that is: every bone whose name starts with one of these
 * @param pause ticks from one time to the next, give or take a fifth
 * @param regrowth ticks until it is whole again
 * @param item what is left on the ground
 * @param places where each of them lies in the end, in pixels of the resting model
 * @param without what it attacks with meanwhile. It does not charge then
 */
public record Shed(List<String> bones, int pause, int regrowth, Supplier<Item> item, List<Vector3f> places, Attacks without) {
}
