package net.axelwf.dinomod.animal;

import com.google.gson.JsonObject;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.animation.AnimalAnimator;
import net.axelwf.dinomod.animation.AnimationSet;
import net.axelwf.dinomod.animation.Move;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.animation.Proportions;
import net.axelwf.dinomod.animation.Skeleton;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedRandom;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * What all animals of a remade species share, see {@link RemadeAnimal}.
 *
 * @param walkStride blocks one walk cycle covers without the feet sliding, at scale 1
 * @param runStride the same for the run
 * @param young what its young look like
 * @param youngBody turns a pose of the adult into one of theirs. Only the thread that draws them uses it
 * @param turns the bones that turn when it looks somewhere. Their shares add up to 1
 * @param variants its coats, the most common one first
 * @param moves everything it does apart from walking around. Clients and servers exchange the position in this list
 */
public record AnimalSpecies(String name, float walkStride, float runStride, Young young, Proportions youngBody, List<AnimalAnimator.Turn> turns, List<Variant> variants, List<Move> moves,
                            Skeleton skeleton, AnimationSet animations) {
    private static final float TICKS_PER_SECOND = 20.0F;
    private static final Map<String, AnimalSpecies> KNOWN = new ConcurrentHashMap<>();

    /** Reads the model and the animations from the mod jar, because a dedicated server has no resource packs. */
    public static AnimalSpecies load(String name, float walkStride, float runStride, Young young, List<AnimalAnimator.Turn> turns, List<Variant> variants, List<Move> moves) {
        JsonObject model = DinosaurSpecies.readBundled(DinosaurSpecies.geometryPath(name));
        Skeleton skeleton = Skeleton.read(model);
        AnimationSet animations = AnimationSet.read(DinosaurSpecies.readBundled(DinosaurSpecies.animationPath(name)), skeleton);
        Proportions youngBody = new Proportions(new NewbornShape(skeleton, young.shape()));
        youngBody.set(0.0F, null);
        AnimalSpecies species = new AnimalSpecies(name, walkStride, runStride, young, youngBody, turns, variants, moves, skeleton, animations);
        KNOWN.put(name, species);
        return species;
    }

    /** Without having one of them. Null if this is not a remade animal. All of them are known once their attributes are registered. */
    public static @Nullable AnimalSpecies of(EntityType<?> type) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        return id.getNamespace().equals(DinoMod.MOD_ID) ? KNOWN.get(id.getPath()) : null;
    }

    public static Collection<AnimalSpecies> all() {
        return KNOWN.values();
    }

    /** How long a move takes, or one round of it. */
    public int ticks(Move move) {
        return Mth.ceil(animations.get(move.animation()).length() * TICKS_PER_SECOND);
    }

    public Variant randomVariant(RandomSource random) {
        return WeightedRandom.getRandomItem(random, variants).orElseThrow();
    }

    /** The picture of an adult. */
    public String texture(Variant variant) {
        return DinosaurSpecies.texturePath(variant == variants.getFirst() ? name : name + "_" + variant.name());
    }

    /** The one that all young ones share. */
    public String youngTexture() {
        return DinosaurSpecies.texturePath(name + "_" + young.name());
    }

    /**
     * @param name what its picture is called, after the name of the species. Animations that end with it are played instead of those of the adult
     * @param size compared to an adult
     * @param shape how the rest of it differs. {@code body} has to sink by as much as the legs are shorter
     */
    public record Young(String name, float size, NewbornShape.Parts shape) {
        /** How far its legs carry it in one step, compared to an adult. */
        float stride() {
            return size * shape.sizes().getOrDefault("leg", 1.0F);
        }
    }
}
