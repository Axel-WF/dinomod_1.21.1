package net.axelwf.dinomod.entity;

import java.util.Arrays;
import java.util.Comparator;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

/** A name for what a dinosaur was born to be. It changes nothing, and it is never saved, because its {@link Talents} already tell. Pictures of them are in this order. */
public enum Nature implements StringRepresentable {
    TOUGH("tough", Stat.HEALTH),
    VIOLENT("violent", Stat.ATTACK),
    TIRELESS("tireless", Stat.STAMINA),
    SWIFT("swift", Stat.SPEED),
    GLUTTON("glutton", Stat.FOOD),
    STUBBORN("stubborn", Stat.TORPOR),
    RESILIENT("resilient", Stat.RECOVERY),
    STURDY("sturdy", Stat.CARRYING),
    DILIGENT("diligent", Stat.WORK),
    /** Best at nothing in particular. */
    BALANCED("balanced", null);

    /** Its best stat has to have this share of all its points, or this many. */
    private static final float SHARE = 0.25F;
    private static final int MANY = 40;

    private final String name;
    private final @Nullable Stat stat;

    Nature(String name, @Nullable Stat stat) {
        this.name = name;
        this.stat = stat;
    }

    public static Nature of(Talents talents) {
        // The first one if two are just as good.
        Stat best = Arrays.stream(Stat.values()).max(Comparator.comparingInt(talents::points).thenComparing(Comparator.reverseOrder())).orElseThrow();
        int points = talents.points(best);
        return points > 0 && (points >= talents.total() * SHARE || points >= MANY) ? values()[best.ordinal()] : BALANCED;
    }

    /** What it is best at, or null if that is nothing in particular. */
    public @Nullable Stat stat() {
        return stat;
    }

    public Component title() {
        return Component.translatable("nature.dinomod." + name);
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
