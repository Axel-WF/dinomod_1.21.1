package net.axelwf.dinomod.egg;

import java.util.Locale;
import net.axelwf.dinomod.entity.Delivery;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Offspring;
import net.minecraft.util.StringRepresentable;

/**
 * What the eggs of a species are like.
 *
 * @param hatchMinutes how long they take
 * @param driest the least moisture they like, in percent
 * @param scale how big they are drawn, compared to the model of that size. For species whose babies are smaller than that
 * @param medium where their mother leaves them
 */
public record EggTraits(Size size, int hatchMinutes, float driest, float scale, Medium medium) implements Offspring {
    /** For species that have none. Only commands can make one. */
    static final EggTraits UNKNOWN = new EggTraits(Size.LARGE, 60, 40.0F);

    public EggTraits(Size size, int hatchMinutes, float driest) {
        this(size, hatchMinutes, driest, 1.0F);
    }

    public EggTraits(Size size, int hatchMinutes, float driest, float scale) {
        this(size, hatchMinutes, driest, scale, Medium.AIR);
    }

    /** Those of a turtle. Anywhere on land is fine for them, but wild ones are buried in a beach, see {@link net.axelwf.dinomod.nest.BeachNights}. */
    public EggTraits inSand() {
        return new EggTraits(size, hatchMinutes, driest, scale, Medium.SAND);
    }

    public boolean isBuried() {
        return medium == Medium.SAND;
    }

    /** Those of a fish. They never get too wet. Instead algae grow on them, which is the same number and the same sign: clean ones are at the lower end of what they like. */
    public EggTraits underWater() {
        return new EggTraits(size, hatchMinutes, driest, scale, Medium.WATER);
    }

    public boolean isAquatic() {
        return medium == Medium.WATER;
    }

    /** What every species likes, in °C. Night takes more than that, so no campfire is right all day. */
    public static final float COLDEST = 27.0F;
    public static final float HOTTEST = 33.0F;
    private static final float MOISTURE_RANGE = 30.0F;
    /** A large egg takes this long, and dries at normal speed. */
    private static final float SLOWEST = 60.0F;

    /** She rests while it hatches. */
    @Override
    public float breakMinutes() {
        return hatchMinutes;
    }

    @Override
    public int herdPoints() {
        return size.ordinal() + 1;
    }

    @Override
    public Delivery delivery(DinosaurEntity mother) {
        return new Laying(mother);
    }

    public float wettest() {
        return driest + MOISTURE_RANGE;
    }

    /** Small eggs dry faster, because they have more shell for what is inside. */
    float thirst() {
        return SLOWEST / hatchMinutes;
    }

    /** The same three as the nests. Each is a model of its own, so that the pixels stay as big as on the dinosaurs. */
    public enum Size implements StringRepresentable {
        SMALL(8, 10),
        MEDIUM(12, 15),
        LARGE(17, 22);

        private final int width;
        private final int height;

        Size(int width, int height) {
            this.width = width;
            this.height = height;
        }

        /** In pixels. */
        public int width() {
            return width;
        }

        public int height() {
            return height;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Medium {
        AIR,
        SAND,
        WATER
    }
}
