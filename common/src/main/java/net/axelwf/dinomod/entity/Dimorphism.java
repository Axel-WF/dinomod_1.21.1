package net.axelwf.dinomod.entity;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.animation.SexShape;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;

/** What being male or female changes about one dinosaur: its shape, its attributes and how it fights. Nothing for a species without {@link Sexes}. */
public final class Dimorphism {
    private static final ResourceLocation MODIFIER = DinoMod.id("sex");
    private static final String MOST_HEALTH_TAG = "MostHealth";
    /** Vanilla's. */
    private static final String HEALTH_TAG = "Health";

    private final DinosaurEntity dinosaur;
    private final @Nullable Sexes sexes;
    private final float @Nullable [] sizes;
    private final float @Nullable [] sunken;

    Dimorphism(DinosaurEntity dinosaur, DinosaurSpecies species) {
        this.dinosaur = dinosaur;
        this.sexes = species.sexes();
        this.sizes = sexes == null ? null : new float[species.skeleton().bones().size()];
        this.sunken = sexes == null ? null : new float[sizes.length];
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
        return look == null ? usual : !isArmed() ? look.shed().without() : look.attacks() == null ? usual : look.attacks();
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
        shape.fill(sizes, sunken, maturity(), dinosaur.shedding().size());
        return sizes;
    }

    /** By how many pixels each bone is lowered, or null. Filled by {@link #shape}. */
    float @Nullable [] sunken() {
        return sunken;
    }

    /** What it has of the strength of the stronger sex. */
    float strength() {
        return sexes == null ? 1.0F : (float) factor(Attributes.MAX_HEALTH);
    }

    /** The young of both have the attributes of a female, and grow into their own. */
    private double factor(Holder<Attribute> attribute) {
        return Mth.lerp(maturity(), sexes.female().attributes().getOrDefault(attribute, 1.0), look().attributes().getOrDefault(attribute, 1.0));
    }

    /** Runs on the server. */
    void apply() {
        if (sexes == null) {
            return;
        }
        Set<Holder<Attribute>> all = Stream.of(sexes.male(), sexes.female()).flatMap(look -> look.attributes().keySet().stream()).collect(Collectors.toSet());
        for (Holder<Attribute> attribute : all) {
            AttributeInstance instance = dinosaur.getAttribute(attribute);
            if (instance != null) {
                instance.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER, factor(attribute) - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }

    void save(CompoundTag tag) {
        tag.putFloat(MOST_HEALTH_TAG, dinosaur.getMaxHealth());
    }

    /** Has to run once it has its size. It stays as hurt as it was, also when its species has got other numbers since. */
    void load(CompoundTag tag) {
        if (!tag.contains(HEALTH_TAG, Tag.TAG_ANY_NUMERIC)) {
            return;
        }
        float health = tag.getFloat(HEALTH_TAG);
        float most = dinosaur.getMaxHealth();
        // Those from before this was saved had the health of the stronger sex.
        float before = tag.contains(MOST_HEALTH_TAG) ? tag.getFloat(MOST_HEALTH_TAG) : health == most ? most : most / strength();
        dinosaur.might().renew();
        most = dinosaur.getMaxHealth();
        if (before != most) {
            dinosaur.setHealth(health * most / before);
        }
    }
}
