package net.axelwf.dinomod.entity;

import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import org.jetbrains.annotations.Nullable;

/**
 * How males and females of a species differ from the model and its attributes, see {@link Dimorphism}. Without this they look alike, and only a
 * symbol tells them apart. The young of both look alike as well, without anything that only one sex has.
 *
 * @param matures how far it is grown when the difference starts to show, from 0 to 1
 */
public record Sexes(Look male, Look female, float matures) {
    public Look look(boolean female) {
        return female ? this.female : male;
    }

    /**
     * @param attributes factors for its attributes, like its size. For its health at most 1
     * @param endurance factor for its stamina
     * @param hidden what it does not have: every bone whose name starts with one of these
     * @param sizes of its bones, by name without {@code left_} and {@code right_}, like in {@link net.axelwf.dinomod.animation.NewbornShape}
     * @param charges whether it runs things over, if its species does
     * @param shed what falls off and grows back, or null
     */
    public record Look(Map<Holder<Attribute>, Double> attributes, float endurance, List<String> hidden, Map<String, Float> sizes, Attacks attacks, boolean charges, @Nullable Shed shed) {
    }
}
