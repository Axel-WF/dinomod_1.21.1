package net.axelwf.dinomod.entity;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.animation.AnimationSet;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.animation.SexShape;
import net.axelwf.dinomod.animation.Skeleton;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.axelwf.dinomod.entity.hitbox.HitboxRig;
import net.axelwf.dinomod.work.Job;
import net.minecraft.util.RandomSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * What every dinosaur of a species shares.
 *
 * @param walkStride blocks one walk cycle covers without the feet sliding, or 0 if it has no legs
 * @param runStride the same for the run
 * @param swimStride blocks one beat of the tail covers in the water, to one side and back
 * @param maxTorpor torpor at which it passes out, or 0 for the {@link #isTiny tiny} ones
 * @param maxStamina its base stamina. A second of sprinting with a rider costs 5
 * @param maxFood whole meals that fill an adult
 * @param growthMinutes how long a newborn takes to grow up
 * @param offspring how it gets its young, from eggs or alive, or null if it has none
 * @param mammal how its young are won over by hand, or null if it is no mammal
 * @param diet what it eats, and how much of it to be tamed
 * @param palette its colors in the wild
 * @param physique how big it is and what its body can do
 * @param sounds what it sounds like
 * @param mount how it carries a rider
 * @param attacks what it does on the ground when it attacks
 * @param pounce how it leaps at prey, or null if it does not
 * @param flight how it flies, or null if it does not
 * @param dive how it dives, or null if it does not
 * @param charge how it runs things over, or null if it does not
 * @param social whether it lives in packs or herds, which fight together
 * @param newborn how its babies differ from the model
 * @param sexes how males and females differ, or null if only a symbol tells them apart. Then so are the next two, which are their shapes
 * @param coat the bones of its long wool, which is gone after it has been shorn. All those whose names begin with {@code hair_}
 * @param job what it can do for a work antenna, or null. See {@link #withJob}
 * @param pockets slots of its inventory without a saddle. See {@link #withPockets}
 * @param stats what its points can go into, see {@link Levels}
 */
public record DinosaurSpecies(String name, float walkStride, float runStride, float swimStride, float maxTorpor, float maxStamina, float maxFood, int growthMinutes, @Nullable Offspring offspring, @Nullable Mammal mammal, Diet diet, ColorPalette palette,
                              Physique physique, DinosaurSounds sounds, Mount mount, Attacks attacks,
                              @Nullable Pounce pounce, @Nullable Flight flight, @Nullable Dive dive, @Nullable Charge charge, boolean social,
                              Skeleton skeleton, NewbornShape newborn, @Nullable Sexes sexes, @Nullable SexShape male, @Nullable SexShape female, HitboxRig hitboxes, AnimationSet animations, int[] coat,
                              @Nullable Job job, int pockets, Set<Stat> stats) {
    private static final Map<String, DinosaurSpecies> KNOWN = new ConcurrentHashMap<>();
    /** What a giant costs in a herd, and everybody who neither lays eggs nor is a mammal. */
    public static final int MOST_HERD_POINTS = 3;

    /**
     * Reads the model and animations from the mod jar, because a dedicated server has no resource packs.
     *
     * @param newborn how its babies differ from the model
     */
    public static DinosaurSpecies load(String name, float walkStride, float runStride, float swimStride, float maxTorpor, float maxStamina, float maxFood, int growthMinutes, @Nullable Offspring offspring, int mealsToTame, ColorPalette palette,
                                       Physique physique, DinosaurSounds sounds, Mount mount, Attacks attacks,
                                       @Nullable Pounce pounce, @Nullable Flight flight, @Nullable Dive dive, @Nullable Charge charge,
                                       boolean social, Map<String, HitRegion> regions, NewbornShape.Parts newborn) {
        return load(name, walkStride, runStride, swimStride, maxTorpor, maxStamina, maxFood, growthMinutes, offspring, null, mealsToTame, palette, physique, sounds, mount, attacks, pounce, flight, dive, charge, social, regions, newborn, null);
    }

    /** The same for one whose males and females look different. */
    public static DinosaurSpecies load(String name, float walkStride, float runStride, float swimStride, float maxTorpor, float maxStamina, float maxFood, int growthMinutes, @Nullable Offspring offspring, int mealsToTame, ColorPalette palette,
                                       Physique physique, DinosaurSounds sounds, Mount mount, Attacks attacks,
                                       @Nullable Pounce pounce, @Nullable Flight flight, @Nullable Dive dive, @Nullable Charge charge,
                                       boolean social, Map<String, HitRegion> regions, NewbornShape.Parts newborn, @Nullable Sexes sexes) {
        return load(name, walkStride, runStride, swimStride, maxTorpor, maxStamina, maxFood, growthMinutes, offspring, null, mealsToTame, palette, physique, sounds, mount, attacks, pounce, flight, dive, charge, social, regions, newborn, sexes);
    }

    /** The same for a mammal, which has neither eggs nor meals that tame it while it is knocked out. */
    public static DinosaurSpecies load(String name, float walkStride, float runStride, float swimStride, float maxTorpor, float maxStamina, float maxFood, int growthMinutes, Mammal mammal, ColorPalette palette,
                                       Physique physique, DinosaurSounds sounds, Mount mount, Attacks attacks,
                                       @Nullable Pounce pounce, @Nullable Flight flight, @Nullable Dive dive, @Nullable Charge charge,
                                       boolean social, Map<String, HitRegion> regions, NewbornShape.Parts newborn) {
        return load(name, walkStride, runStride, swimStride, maxTorpor, maxStamina, maxFood, growthMinutes, mammal, palette, physique, sounds, mount, attacks, pounce, flight, dive, charge, social, regions, newborn, null);
    }

    /** The same for one whose males and females look different. What they have in common is said here, and the rest in {@code sexes}. */
    public static DinosaurSpecies load(String name, float walkStride, float runStride, float swimStride, float maxTorpor, float maxStamina, float maxFood, int growthMinutes, Mammal mammal, ColorPalette palette,
                                       Physique physique, DinosaurSounds sounds, Mount mount, Attacks attacks,
                                       @Nullable Pounce pounce, @Nullable Flight flight, @Nullable Dive dive, @Nullable Charge charge,
                                       boolean social, Map<String, HitRegion> regions, NewbornShape.Parts newborn, @Nullable Sexes sexes) {
        return load(name, walkStride, runStride, swimStride, maxTorpor, maxStamina, maxFood, growthMinutes, mammal.gestation(), mammal, 0, palette, physique, sounds, mount, attacks, pounce, flight, dive, charge, social, regions, newborn, sexes);
    }

    private static DinosaurSpecies load(String name, float walkStride, float runStride, float swimStride, float maxTorpor, float maxStamina, float maxFood, int growthMinutes, @Nullable Offspring offspring, @Nullable Mammal mammal, int mealsToTame,
                                        ColorPalette palette, Physique physique, DinosaurSounds sounds, Mount mount, Attacks attacks,
                                        @Nullable Pounce pounce, @Nullable Flight flight, @Nullable Dive dive, @Nullable Charge charge,
                                        boolean social, Map<String, HitRegion> regions, NewbornShape.Parts newborn, @Nullable Sexes sexes) {
        Skeleton skeleton = readSkeleton(name);
        AnimationSet animations = AnimationSet.read(readBundled(animationPath(name)), skeleton);
        String free = flight != null ? "glide" : dive != null ? "dive" : animations.has("fly") ? "fly" : null;
        HitboxRig hitboxes = new HitboxRig(skeleton, animations.firstPose("sleep", skeleton), free == null ? null : animations.firstPose(free, skeleton), regions);
        DinosaurSpecies species = new DinosaurSpecies(name, walkStride, runStride, swimStride, maxTorpor, maxStamina, maxFood, growthMinutes, offspring, mammal, Diet.of(name, mealsToTame, animations.has("graze")), palette, physique, sounds, mount, attacks,
            pounce, flight, dive, charge, social, skeleton, new NewbornShape(skeleton, newborn), sexes, shape(skeleton, sexes, false), shape(skeleton, sexes, true), hitboxes, animations,
            IntStream.range(0, skeleton.bones().size()).filter(bone -> skeleton.bones().get(bone).name().startsWith("hair_")).toArray(), null, 0, Set.of());
        return species.with(null, DinosaurEntity.INVENTORY_SIZE);
    }

    /** The same, but it can do this for a work antenna. It also needs a {@link net.axelwf.dinomod.entity.ai.WorkGoal} for that. */
    public DinosaurSpecies withJob(Job job) {
        return with(job, pockets);
    }

    /** The same, but it needs a saddle or a basket to carry more than this, in slots. With 0 and nothing to put on it carries nothing at all. */
    public DinosaurSpecies withPockets(int pockets) {
        return with(job, pockets);
    }

    private DinosaurSpecies with(@Nullable Job job, int pockets) {
        DinosaurSpecies species = new DinosaurSpecies(name, walkStride, runStride, swimStride, maxTorpor, maxStamina, maxFood, growthMinutes, offspring, mammal, diet, palette, physique, sounds, mount, attacks,
            pounce, flight, dive, charge, social, skeleton, newborn, sexes, male, female, hitboxes, animations, coat, job, pockets, usefulStats(job, pockets));
        KNOWN.put(name, species);
        return species;
    }

    /** Nobody gets points for what he never does. */
    private Set<Stat> usefulStats(@Nullable Job job, int pockets) {
        if (isTiny()) {
            return Set.of();
        }
        Set<Stat> useful = EnumSet.allOf(Stat.class);
        if (attacks(false).isNone() && attacks(true).isNone()) {
            useful.remove(Stat.ATTACK);
        }
        if (mount.seats().isEmpty()) {
            useful.remove(Stat.STAMINA);
        }
        if (job == null) {
            useful.remove(Stat.WORK);
        }
        if (pockets == 0 && !wearsSaddle()) {
            useful.remove(Stat.CARRYING);
        }
        return Collections.unmodifiableSet(useful);
    }

    static Skeleton readSkeleton(String name) {
        return Skeleton.read(readBundled(geometryPath(name)));
    }

    /** Share of females among those that are born or spawn. */
    public float females() {
        return sexes == null ? Sexes.HALF : sexes.females();
    }

    /** Rolls the sex of one that nothing else decides about. */
    public boolean isBornFemale(RandomSource random) {
        return random.nextFloat() < females();
    }

    private static @Nullable SexShape shape(Skeleton skeleton, @Nullable Sexes sexes, boolean female) {
        if (sexes == null) {
            return null;
        }
        Sexes.Look look = sexes.look(female);
        return new SexShape(skeleton, look.sizes(), look.sunken(), look.hidden(), sexes.look(!female).hidden(), look.shed() == null ? List.of() : look.shed().bones());
    }

    /** Without having one of them. Null if this is not a dinosaur. All of them are known once their attributes are registered. */
    public static @Nullable DinosaurSpecies of(EntityType<?> type) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        return id.getNamespace().equals(DinoMod.MOD_ID) ? KNOWN.get(id.getPath()) : null;
    }

    /** What its eggs are like, or null if it lays none. */
    public @Nullable EggTraits eggs() {
        return offspring instanceof EggTraits eggs ? eggs : null;
    }

    /** What one of them costs in a herd: small ones 1, medium ones 2 and giants 3. */
    public int herdPoints() {
        return mammal != null ? mammal.herdPoints() : offspring != null ? offspring.herdPoints() : MOST_HERD_POINTS;
    }

    /** What males or females attack with once they are grown. */
    public Attacks attacks(boolean female) {
        Attacks own = sexes == null ? null : sexes.look(female).attacks();
        return own == null ? attacks : own;
    }

    /** Whether there is a saddle or a basket for it. */
    public boolean wearsSaddle() {
        return isBundled(saddleGeometryPath(name));
    }

    /** Whether there is a skeleton of it for the {@link net.axelwf.dinomod.zoo.SkeletonStandBlockEntity}. Without one that only shows it embalmed. */
    public boolean hasSkeleton() {
        return isBundled(skeletonGeometryPath(name)) && isBundled(skeletonTexturePath(name));
    }

    private static boolean isBundled(String asset) {
        return DinosaurSpecies.class.getResource("/assets/" + DinoMod.MOD_ID + "/" + asset) != null;
    }

    /**
     * Whether it is an insect, or hardly bigger. There are many of them, so they have none of what nobody would notice: no torpor, no hunger, no
     * orders and no place in a herd. A tame one stays where it was won over, see {@link Territory}.
     */
    public boolean isTiny() {
        return maxTorpor == 0.0F;
    }

    public boolean hasLegs() {
        return walkStride > 0.0F;
    }

    public static String geometryPath(String name) {
        return "geo/entity/" + name + ".geo.json";
    }

    public static String animationPath(String name) {
        return "animations/entity/" + name + ".animation.json";
    }

    /** The painted texture, in its natural colors. */
    public static String texturePath(String name) {
        return "textures/entity/" + name + ".png";
    }

    /** Which parts of the texture belong to which color region. */
    public static String regionMapPath(String name) {
        return "textures/entity/" + name + "_regions.png";
    }

    /** The wounds that show as it loses health. */
    public static String woundMapPath(String name) {
        return "textures/entity/" + name + "_wounds.png";
    }

    /** The saddle's model. Bones named like the dinosaur's move with them. */
    public static String saddleGeometryPath(String name) {
        return geometryPath(name + "_saddle");
    }

    public static String saddleTexturePath(String name) {
        return texturePath(name + "_saddle");
    }

    /** Its bones, or its empty shell. Those named like the dinosaur's stand like them. */
    public static String skeletonGeometryPath(String name) {
        return geometryPath(name + "_skeleton");
    }

    public static String skeletonTexturePath(String name) {
        return texturePath(name + "_skeleton");
    }

    /** The net it carries others in, open at the top. Only for those who have one. */
    public static String netGeometryPath(String name) {
        return geometryPath(name + "_net");
    }

    public static String netTexturePath(String name) {
        return texturePath(name + "_net");
    }

    /** What shines in the dark on it, painted at the same places. Not every saddle has that. */
    public static String saddleGlowPath(String name) {
        return texturePath(name + "_saddle_glow");
    }

    private static JsonObject readBundled(String asset) {
        String path = "/assets/" + DinoMod.MOD_ID + "/" + asset;
        try (InputStream stream = DinosaurSpecies.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IllegalStateException("Missing " + path);
            }
            return GsonHelper.parse(new InputStreamReader(stream, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + path, e);
        }
    }
}
