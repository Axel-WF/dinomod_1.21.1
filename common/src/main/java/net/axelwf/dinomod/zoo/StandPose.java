package net.axelwf.dinomod.zoo;

import java.util.List;
import java.util.Locale;
import net.axelwf.dinomod.animation.AnimationSet;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

/** How somebody stands on a {@link SkeletonStandBlockEntity}: one moment of the animations of its species. Nobody has all of them. */
public enum StandPose implements StringRepresentable {
    STANDING,
    WALKING,
    RUNNING,
    SWIMMING,
    FLYING,
    ROARING,
    ATTACKING,
    SLEEPING;

    /** How much of a roar is over when it is loudest. */
    private static final float LOUDEST = 0.4F;
    /** Seconds after a roar or an attack. */
    private static final float REST = 3.0F;
    private static final float TICKS_PER_SECOND = 20.0F;
    private static final StandPose[] ALL = values();

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Whether its feet carry it, or its body when it lies down. */
    public boolean isGrounded() {
        return this != SWIMMING && this != FLYING;
    }

    public boolean suits(Exhibit exhibit) {
        return animation(exhibit) != null;
    }

    /** The one it has before anybody chooses. */
    public static StandPose usual(Exhibit exhibit, boolean hanging) {
        return hanging ? FLYING : STANDING.suits(exhibit) ? STANDING : STANDING.next(exhibit, 1);
    }

    /** @param step 1 for the next one it has, or -1 for the one before */
    public StandPose next(Exhibit exhibit, int step) {
        StandPose next = this;
        do {
            next = ALL[Math.floorMod(next.ordinal() + step, ALL.length)];
        } while (next != this && !next.suits(exhibit));
        return next;
    }

    static StandPose byId(int id) {
        return ALL[Math.floorMod(id, ALL.length)];
    }

    private @Nullable String animation(Exhibit exhibit) {
        DinosaurSpecies species = exhibit.species();
        return switch (this) {
            case STANDING -> find(species, "idle");
            case WALKING -> find(species, "walk");
            case RUNNING -> find(species, "run");
            // Flyers have one of that name as well, for falling on their prey.
            case SWIMMING -> species.dive() == null ? null : find(species, "dive");
            case FLYING -> find(species, "glide", "fly");
            case ROARING -> find(species, "roar");
            case ATTACKING -> find(species, species.attacks(exhibit.female()).high().animation());
            // The other one is for those that are knocked out.
            case SLEEPING -> find(species, "roost", "sleep");
        };
    }

    private static @Nullable String find(DinosaurSpecies species, String... names) {
        for (String name : names) {
            if (species.animations().has(name)) {
                return name;
            }
        }
        return null;
    }

    /** Of an adult that looks like the model. It has to suit it. */
    public Pose of(Exhibit exhibit) {
        DinosaurSpecies species = exhibit.species();
        AnimationSet animations = species.animations();
        String animation = animation(exhibit);
        float time = switch (this) {
            case WALKING, RUNNING -> animations.longestStride(animation, species.newborn());
            case ROARING -> animations.get(animation).length() * LOUDEST;
            // Right before it hits.
            case ATTACKING -> species.attacks(exhibit.female()).high().firstBiteTick() / TICKS_PER_SECOND;
            default -> 0.0F;
        };
        return at(exhibit, animation, time);
    }

    /** The same, but for one that moves. It starts again and again, and rests for a while after a roar or an attack. */
    public Pose moving(Exhibit exhibit, float seconds) {
        String animation = animation(exhibit);
        float length = exhibit.species().animations().get(animation).length();
        if (this != ROARING && this != ATTACKING) {
            return at(exhibit, animation, length == 0.0F ? 0.0F : seconds % length);
        }
        float time = seconds % (length + REST);
        return time > length && STANDING.suits(exhibit) ? STANDING.moving(exhibit, time - length) : at(exhibit, animation, Math.min(time, length));
    }

    private Pose at(Exhibit exhibit, String animation, float time) {
        DinosaurSpecies species = exhibit.species();
        // What it does right now only moves a part of its body.
        String rest = this == WALKING || this == RUNNING ? null : this == SWIMMING ? "dive_idle" : find(species, "idle", "dive_idle");
        return species.animations().still(rest == null ? List.of(animation) : List.of(rest, animation), time, species.skeleton());
    }
}
