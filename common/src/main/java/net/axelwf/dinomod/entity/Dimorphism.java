package net.axelwf.dinomod.entity;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.animation.SexShape;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.jetbrains.annotations.Nullable;

/** What being male or female changes about one dinosaur: its shape, its attributes and how it fights. Nothing for a species without {@link Sexes}. */
public final class Dimorphism {
    private static final ResourceLocation MODIFIER = DinoMod.id("sex");

    private final DinosaurEntity dinosaur;
    private final @Nullable Sexes sexes;
    private final float @Nullable [] sizes;

    Dimorphism(DinosaurEntity dinosaur, DinosaurSpecies species) {
        this.dinosaur = dinosaur;
        this.sexes = species.sexes();
        this.sizes = sexes == null ? null : new float[species.skeleton().bones().size()];
    }

    /** Whether anybody can see what it is once it is grown. */
    public boolean isVisible() {
        return sexes != null;
    }

    private @Nullable Sexes.Look look() {
        return sexes == null ? null : sexes.look(dinosaur.isFemale());
    }

    @Nullable Shed shed() {
        Sexes.Look look = look();
        return look == null ? null : look.shed();
    }

    /** From 0, when both sexes look alike, to 1. */
    public float maturity() {
        return sexes == null ? 1.0F : Mth.clamp((dinosaur.grownShare() - sexes.matures()) / (1.0F - sexes.matures()), 0.0F, 1.0F);
    }

    /** Whether it has everything its sex fights with. */
    public boolean isArmed() {
        return shed() == null || maturity() == 1.0F && dinosaur.shedding().isWhole();
    }

    Attacks attacks(Attacks usual) {
        Sexes.Look look = look();
        return look == null ? usual : isArmed() ? look.attacks() : look.shed().without();
    }

    boolean charges() {
        Sexes.Look look = look();
        return look == null || look.charges() && isArmed();
    }

    /** Compared to its species. */
    float endurance() {
        Sexes.Look look = look();
        return look == null ? 1.0F : Mth.lerp(maturity(), sexes.female().endurance(), look.endurance());
    }

    /** Size of each bone compared to the model, or null if it looks like that. Runs on every side after anything about it has changed. */
    float @Nullable [] shape() {
        if (sizes == null) {
            return null;
        }
        SexShape shape = dinosaur.isFemale() ? dinosaur.species().female() : dinosaur.species().male();
        shape.fill(sizes, maturity(), dinosaur.shedding().size());
        return sizes;
    }

    /** The young of both have the attributes of a female, and grow into their own. Runs on the server. */
    void apply() {
        if (sexes == null) {
            return;
        }
        Map<Holder<Attribute>, Double> own = look().attributes();
        Map<Holder<Attribute>, Double> young = sexes.female().attributes();
        Set<Holder<Attribute>> all = Stream.of(sexes.male(), sexes.female()).flatMap(look -> look.attributes().keySet().stream()).collect(Collectors.toSet());
        for (Holder<Attribute> attribute : all) {
            AttributeInstance instance = dinosaur.getAttribute(attribute);
            if (instance != null) {
                double factor = Mth.lerp(maturity(), young.getOrDefault(attribute, 1.0), own.getOrDefault(attribute, 1.0));
                instance.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER, factor - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }
}
