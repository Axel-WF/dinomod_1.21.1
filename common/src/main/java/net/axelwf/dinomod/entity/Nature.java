package net.axelwf.dinomod.entity;

import java.util.List;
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

    /** Its best stat has to have this many points at least, and this share of all of them unless it has many. */
    private static final int LEAST = 10;
    private static final float SHARE = 0.25F;
    private static final int MANY = 40;
    /** Who gives the name when several are equally best. */
    private static final List<Nature> ORDER = List.of(VIOLENT, TOUGH, SWIFT, TIRELESS, RESILIENT, STUBBORN, DILIGENT, STURDY, GLUTTON);

    private final String name;
    private final @Nullable Stat stat;

    Nature(String name, @Nullable Stat stat) {
        this.name = name;
        this.stat = stat;
    }

    /**
     * When a few stats are equally best it is that of the first one in {@link #ORDER}, but not when that is half of them.
     *
     * @param stats how many its species has
     */
    public static Nature of(Talents talents, int stats) {
        Nature nature = BALANCED;
        int most = LEAST - 1;
        int equal = 0;
        for (Nature other : ORDER) {
            int points = talents.points(other.stat);
            if (points > most) {
                nature = other;
                most = points;
                equal = 1;
            } else if (points == most) {
                equal++;
            }
        }
        boolean standsOut = most >= talents.total() * SHARE || most >= MANY;
        return standsOut && equal * 2 < stats ? nature : BALANCED;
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
