package net.axelwf.dinomod.entity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;

/**
 * How males and females of a species differ from the model and its attributes, see {@link Dimorphism}. Without this they look alike, and only a
 * symbol tells them apart. The young of both look alike as well, without anything that only one sex has. Colors of their own are in the {@link ColorPalette}.
 *
 * @param matures how far it is grown when the difference starts to show, from 0 to 1
 * @param females share of females among those that are born or spawn. The warmth of an egg moves it up or down
 * @param warmFemales whether warm eggs become females, like those of turtles. Otherwise it is the cool ones
 */
public record Sexes(Look male, Look female, float matures, float females, boolean warmFemales) {
    /** The share of females of all that do not say otherwise. */
    static final float HALF = 0.5F;
    private static final float MATURES = 0.5F;

    /** The smaller sex has as much less health and damage as it is smaller, unless its look says otherwise. */
    public static Sexes of(Look male, Look female) {
        double bigger = Math.max(male.size(), female.size());
        return new Sexes(male.asStrong(male.size() / bigger), female.asStrong(female.size() / bigger), MATURES, HALF, false);
    }

    /** The same, but the difference starts to show when it is this far grown. */
    public Sexes from(float matures) {
        return new Sexes(male, female, matures, females, warmFemales);
    }

    /** The same, but with this share of females. */
    public Sexes withFemales(float share) {
        return new Sexes(male, female, matures, share, warmFemales);
    }

    /** The same, but warm eggs become females. */
    public Sexes withWarmFemales() {
        return new Sexes(male, female, matures, females, true);
    }

    public Look look(boolean female) {
        return female ? this.female : male;
    }

    /**
     * Starts with {@link #SAME}, and then says what is different.
     *
     * @param attributes factors for its attributes, like its size. For its health at most 1
     * @param endurance factor for its stamina
     * @param hidden what it does not have: every bone whose name starts with one of these, on both sides
     * @param sizes of its bones, by name without {@code left_} and {@code right_}, like in {@link net.axelwf.dinomod.animation.NewbornShape}
     * @param sunken pixels by which a part is lowered into the body, the same way
     * @param attacks what it does when it attacks, or null if that is as usual for its species
     * @param charges whether it runs things over, if its species does
     * @param shed what falls off and grows back, or null
     */
    public record Look(Map<Holder<Attribute>, Double> attributes, float endurance, List<String> hidden, Map<String, Float> sizes, Map<String, Float> sunken,
                       @Nullable Attacks attacks, boolean charges, @Nullable Shed shed) {
        /** Like the model. */
        public static final Look SAME = new Look(Map.of(), 1.0F, List.of(), Map.of(), Map.of(), null, true, null);

        public static Look scaled(double scale) {
            return SAME.with(Attributes.SCALE, scale);
        }

        public Look with(Holder<Attribute> attribute, double factor) {
            Map<Holder<Attribute>, Double> more = new HashMap<>(attributes);
            more.put(attribute, factor);
            return new Look(more, endurance, hidden, sizes, sunken, attacks, charges, shed);
        }

        public Look lasting(float endurance) {
            return new Look(attributes, endurance, hidden, sizes, sunken, attacks, charges, shed);
        }

        public Look without(String... hidden) {
            return new Look(attributes, endurance, List.of(hidden), sizes, sunken, attacks, charges, shed);
        }

        public Look sizes(Map<String, Float> sizes) {
            return new Look(attributes, endurance, hidden, sizes, sunken, attacks, charges, shed);
        }

        public Look sunken(Map<String, Float> sunken) {
            return new Look(attributes, endurance, hidden, sizes, sunken, attacks, charges, shed);
        }

        /** It attacks like this, and never charges. */
        public Look fighting(Attacks attacks) {
            return new Look(attributes, endurance, hidden, sizes, sunken, attacks, false, shed);
        }

        public Look shedding(Shed shed) {
            return new Look(attributes, endurance, hidden, sizes, sunken, attacks, charges, shed);
        }

        private double size() {
            return attributes.getOrDefault(Attributes.SCALE, 1.0);
        }

        private Look asStrong(double factor) {
            Map<Holder<Attribute>, Double> all = new HashMap<>(attributes);
            all.putIfAbsent(Attributes.MAX_HEALTH, factor);
            all.putIfAbsent(Attributes.ATTACK_DAMAGE, factor);
            return new Look(Map.copyOf(all), endurance, hidden, sizes, sunken, attacks, charges, shed);
        }
    }
}
