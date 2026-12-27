package net.axelwf.dinomod.entity;

import java.util.EnumSet;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.Map;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.animation.Skeleton;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.Nullable;

/**
 * The numbers of an animal that has no abilities of its own: it lives in its land, flees or fights back, and can be tamed and bred. All of them
 * are in {@link SimpleAnimals}, and {@link SimpleAnimalEntity} is the body of each. Its files in the data folder are written by
 * {@code world/simple_animals.py} in the tools folder.
 *
 * @param taming how it is won over by hand
 * @param fight how it hits back, or null if it runs
 * @param harvest what a tame one gives, or null
 * @param habits what it does that most others do not
 */
public record SimpleAnimal(DinosaurSpecies species, Box box, Life life, HandTaming taming, Voice voice, SpawnEgg spawnEgg, @Nullable Fight fight, @Nullable Harvest harvest, Habits habits) {
    /** Those that are at least as wide as this are seen from further away, in blocks. */
    private static final float BIG = 1.0F;
    /** Slots of those that can wear a saddle, while they do not. */
    private static final int POCKETS = 9;

    public String name() {
        return species.name();
    }

    /** From how far away players see it, in chunks. */
    public int trackingRange() {
        return species.isTiny() || isSmallSwimmer() ? 4 : box.width * box.scale < BIG ? 6 : 10;
    }

    /** One of a shoal, or as small as that. */
    public boolean isSmallSwimmer() {
        return species.dive() != null && box.width * box.scale < BIG;
    }

    public AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
            .add(Attributes.SCALE, box.scale)
            .add(Attributes.MAX_HEALTH, life.health)
            .add(Attributes.MOVEMENT_SPEED, life.speed)
            .add(Attributes.ATTACK_DAMAGE, fight == null ? 0.0 : fight.damage)
            .add(Attributes.ATTACK_KNOCKBACK, fight == null ? 0.0 : 0.5)
            .add(Attributes.STEP_HEIGHT, 1.1)
            .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    /**
     * Its box for standing and moving, in blocks at scale 1.
     *
     * @param scale its normal scale. The models are bigger than the animals
     * @param name how high above its feet the name is
     */
    public record Box(float scale, float width, float height, float eyes, float name) {
    }

    /** @param newborn size of a newborn, compared to an adult */
    public record Life(double health, double speed, float run, float newborn) {
    }

    /** @param pitch of all three */
    public record Voice(SoundEvent ambient, SoundEvent hurt, SoundEvent death, float pitch) {
    }

    public record SpawnEgg(int shell, int spots) {
    }

    /**
     * @param reach how far away whoever it hits may be, at scale 1
     * @param height how high it hits, at scale 1
     */
    public record Fight(double damage, HuntGoal.Reach reach, float height) {
    }

    /** What only some of them do. */
    public enum Habit {
        /** It walks on the ground of the water. */
        CRAWLS,
        /** It swims close to the ground. */
        STAYS_DEEP,
        /** It rolls up, or pulls everything into its shell, instead of running. */
        SHELTERS,
        /** They walk behind each other. */
        MARCHES,
        /** Its body follows its head around every curve, in segments called {@code tail_*}. */
        WINDS,
        /** It leaves a cloud of ink behind when it gets away. */
        INKS,
        /** It lives in the water, and lies in the sun at the shore. */
        BASKS,
        /** Now and then it jumps out of the water. */
        SKIPS
    }

    /**
     * @param flit how it flies, or null
     * @param lantern what glows on it, or null
     */
    public record Habits(Set<Habit> all, @Nullable Flit flit, @Nullable Lantern lantern) {
        public boolean has(Habit habit) {
            return all.contains(habit);
        }
    }

    /**
     * It pulses softly by night, each one at its own time, and has a halo around it.
     *
     * @param region the color region that glows
     * @param bone the middle of the halo
     * @param halo how wide that is, in blocks
     * @param period ticks from one pulse to the next. For each one it is a little different
     */
    public record Lantern(int region, String bone, float halo, int period) {
        /** Shares of the time of a pulse: it is bright from the first to the second, and dark from the third on. */
        private static final float BRIGHT = 0.18F;
        private static final float FADES = 0.66F;
        private static final float DARK = 0.88F;
        private static final float LEAST = 0.1F;
        /** Spreads numbers that follow each other evenly between 0 and 1. */
        private static final double GOLDEN = 0.618034;
        private static final double SILVER = 0.414214;
        private static final double VARIATION = 0.3;

        /** From 0 to 1. */
        float brightness(DinosaurEntity dinosaur, float partialTick) {
            if (!Flit.isNight(dinosaur.level())) {
                return 0.0F;
            }
            double own = period * (1.0 + VARIATION * Mth.frac(dinosaur.getId() * SILVER));
            float part = (float) Mth.frac((dinosaur.level().getGameTime() + partialTick) / own + dinosaur.getId() * GOLDEN);
            float light = part < BRIGHT ? part / BRIGHT : 1.0F - Mth.clamp((part - FADES) / (DARK - FADES), 0.0F, 1.0F);
            return Mth.lerp(light * light * (3.0F - 2.0F * light), LEAST, 1.0F);
        }
    }

    /** All of it is needed, unless it says otherwise. */
    static final class Builder {
        /** Water does not get so deep that it would keep somebody from walking on its ground. */
        private static final float DEEPEST = 1000.0F;
        /** What all models call these bones. */
        private static final Map<HitRegion, List<String>> BONES = Map.of(
            HitRegion.HEAD, List.of("head", "jaw"),
            HitRegion.BODY, List.of("chest", "torso", "body", "neck_*"),
            HitRegion.TAIL, List.of("tail_*"),
            HitRegion.LEG, List.of("arm", "forearm", "hand", "pastern", "thigh", "shin", "metatarsus", "foot"));

        private final String name;
        private final float scale;
        private final Map<HitRegion, List<String>> hits = new EnumMap<>(HitRegion.class);
        private Box box;
        private float walkStride;
        private float runStride;
        private float swimStride;
        private double speed;
        private float run;
        private Physique.Agility agility;
        private float hipRadius;
        private float lyingHeight;
        private float swimDepth;
        private float jumpHeight;
        private double health;
        private float torpor;
        private float stamina = 100.0F;
        private float food;
        private int growthMinutes;
        private float newbornSize;
        private NewbornShape.Parts newborn;
        private Offspring offspring;
        private int meals;
        private int pause;
        private ColorPalette palette;
        private @Nullable Sexes sexes;
        private DinosaurSounds sounds;
        private Voice voice;
        private SpawnEgg spawnEgg;
        private Attacks attacks = Attacks.NONE;
        private @Nullable Fight fight;
        private @Nullable Mount mount;
        private @Nullable Harvest harvest;
        private @Nullable Dive dive;
        private final Set<Habit> habits = EnumSet.noneOf(Habit.class);
        private @Nullable Flit flit;
        private @Nullable Lantern lantern;

        Builder(String name, float scale) {
            this.name = name;
            this.scale = scale;
            BONES.forEach(this::hits);
        }

        Builder box(float width, float height, float eyes, float nameTag) {
            box = new Box(scale, width, height, eyes, nameTag);
            return this;
        }

        /** Blocks one cycle of each animation covers, at scale 1. */
        Builder strides(float walk, float run, float swim) {
            walkStride = walk;
            runStride = run;
            swimStride = swim;
            return this;
        }

        /**
         * @param speed the attribute
         * @param run how many times faster it runs
         * @param turn degrees per tick
         */
        Builder moves(double speed, float run, float turn) {
            this.speed = speed;
            this.run = run;
            agility = new Physique.Agility(turn, turn * 0.3F, 0.05F, 0.075F);
            return this;
        }

        /** Only if it jumps, in blocks at scale 1. That takes the animations {@code jump} and {@code jump_land}. */
        Builder jumps(float height) {
            jumpHeight = height;
            return this;
        }

        /** See {@link Physique}. The water line is in pixels. */
        Builder body(float hipRadius, float lyingHeight, float waterLine) {
            this.hipRadius = hipRadius;
            this.lyingHeight = lyingHeight;
            swimDepth = waterLine / 16.0F;
            return this;
        }

        /** @param food whole meals that fill it */
        Builder life(double health, float torpor, float food) {
            this.health = health;
            this.torpor = torpor;
            this.food = food;
            return this;
        }

        Builder young(Offspring offspring, int growthMinutes, float size, NewbornShape.Parts shape) {
            this.offspring = offspring;
            this.growthMinutes = growthMinutes;
            newbornSize = size;
            newborn = shape;
            return this;
        }

        /** @param pause seconds it chews after each meal */
        Builder trusts(int meals, int pause) {
            this.meals = meals;
            this.pause = pause;
            return this;
        }

        Builder colors(ColorPalette palette) {
            this.palette = palette;
            return this;
        }

        /** Only if males and females differ in more than the symbol. */
        Builder sexes(Sexes sexes) {
            this.sexes = sexes;
            return this;
        }

        /** Bones that others do not have, without {@code left_} and {@code right_}. One that ends with a * stands for all that start like that. */
        Builder hits(HitRegion region, String... bones) {
            hits(region, List.of(bones));
            return this;
        }

        private void hits(HitRegion region, List<String> bones) {
            hits.computeIfAbsent(region, known -> new ArrayList<>()).addAll(bones);
        }

        Builder sounds(DinosaurSounds sounds, Voice voice) {
            this.sounds = sounds;
            this.voice = voice;
            return this;
        }

        /** For small ones, who only need a step and a voice of their own. */
        Builder sounds(SoundEvent step, Voice voice) {
            float pitch = voice.pitch;
            return sounds(new DinosaurSounds(
                new DinosaurSounds.Sound(step, 0.15F, 1.2F),
                new DinosaurSounds.Sound(SoundEvents.GENERIC_SWIM, 0.1F, 1.4F),
                new DinosaurSounds.Sound(SoundEvents.FOX_SLEEP, 0.4F, 1.1F),
                new DinosaurSounds.Sound(voice.ambient, 0.9F, pitch),
                new DinosaurSounds.Sound(SoundEvents.FOX_BITE, 0.6F, pitch),
                new DinosaurSounds.Sound(SoundEvents.GENERIC_EAT, 0.3F, 1.3F),
                new DinosaurSounds.Sound(voice.hurt, 0.7F, pitch * 0.9F),
                new DinosaurSounds.Sound(SoundEvents.GENERIC_SMALL_FALL, 0.6F, 0.9F),
                new DinosaurSounds.Sound(voice.ambient, 0.6F, pitch),
                new DinosaurSounds.Sound(voice.hurt, 0.8F, pitch)), voice);
        }

        Builder spawnEgg(int shell, int spots) {
            spawnEgg = new SpawnEgg(shell, spots);
            return this;
        }

        /** Only if it hits back. Otherwise it runs. */
        Builder fights(Attacks attacks, Fight fight) {
            this.attacks = attacks;
            this.fight = fight;
            return this;
        }

        /** Only if somebody rides it. Then it also needs a saddle. */
        Builder carries(Mount mount, float stamina) {
            this.mount = mount;
            this.stamina = stamina;
            return this;
        }

        /** Only if it lives in the water. Then it takes the animations {@code dive} and {@code dive_idle}, and the entity type tag {@code can_breathe_under_water}. */
        Builder dives(Dive dive) {
            this.dive = dive;
            return this;
        }

        /** Only if a tame one gives something again and again. */
        Builder gives(Harvest harvest) {
            this.harvest = harvest;
            return this;
        }

        /** Only if it flies, see {@link Flit}. */
        Builder flits(Flit flit) {
            this.flit = flit;
            return this;
        }

        /** Only with {@link #dives}: it walks on the ground of the water with {@code walk}, {@code run} and {@code idle}, and only swims to get away. */
        Builder crawls() {
            habits.add(Habit.CRAWLS);
            return this;
        }

        /** Only with {@link #dives}: it swims close to the ground. */
        Builder staysDeep() {
            habits.add(Habit.STAYS_DEEP);
            return this;
        }

        /** It does not run, but rolls up or pulls everything in, see {@link Sheltering}. Takes the animations {@code hide_start}, {@code hide} and {@code hide_end}. */
        Builder shelters() {
            habits.add(Habit.SHELTERS);
            return this;
        }

        /** They walk in a line. */
        Builder marches() {
            habits.add(Habit.MARCHES);
            return this;
        }

        /** Its body follows its head around every curve, for long ones with segments. */
        Builder winds() {
            habits.add(Habit.WINDS);
            return this;
        }

        /** Only with {@link #dives}, and with the animation {@code sunbathe}: it comes ashore to lie in the sun. */
        Builder basks() {
            habits.add(Habit.BASKS);
            return this;
        }

        /** Only with {@link #dives}: now and then one of a shoal close to the surface jumps out of the water. */
        Builder skips() {
            habits.add(Habit.SKIPS);
            return this;
        }

        /** It leaves a cloud of ink behind when something hurts it. */
        Builder inks() {
            habits.add(Habit.INKS);
            return this;
        }

        /** Something on it glows by night. */
        Builder glows(Lantern lantern) {
            this.lantern = lantern;
            return this;
        }

        /** For insects and whoever is hardly bigger, instead of {@link #life}. See {@link DinosaurSpecies#isTiny}. */
        Builder tiny(double health) {
            return life(health, 0.0F, 1.0F);
        }

        SimpleAnimal build() {
            Physique physique = new Physique(hipRadius, box.height * 0.3F, lyingHeight, box.width * 0.2F, 0.4F, 2.0F / scale, habits.contains(Habit.CRAWLS) ? DEEPEST : box.height * 0.4F, swimDepth, 0.11F, jumpHeight,
                Mth.ceil(30.0F * box.width * scale), false, agility);
            DinosaurSpecies species = DinosaurSpecies.load(name, walkStride, runStride, swimStride, torpor, stamina, food, growthMinutes, offspring, 0, palette, physique, sounds,
                mount == null ? Mount.none("body", run) : mount, attacks, null, null, dive, null, true, regions(), newborn, sexes).withPockets(mount == null ? 0 : POCKETS);
            HandTaming taming = new HandTaming(meals, pause * 20, true, true, new DinosaurSounds.Sound(voice.ambient, 0.8F, voice.pitch * 1.4F));
            return new SimpleAnimal(species, box, new Life(health, speed, run, newbornSize), taming, voice, spawnEgg, fight, harvest, new Habits(habits, flit, lantern));
        }

        private Map<String, HitRegion> regions() {
            Map<String, HitRegion> regions = new HashMap<>();
            for (Skeleton.Bone bone : DinosaurSpecies.readSkeleton(name).bones()) {
                String plain = bone.name().replaceFirst("^(left|right)_", "");
                if (bone.cubes().stream().allMatch(Skeleton.Cube::isFlat)) {
                    continue;
                }
                hits.forEach((region, wanted) -> {
                    if (wanted.stream().anyMatch(pattern -> pattern.endsWith("*") ? plain.startsWith(pattern.substring(0, pattern.length() - 1)) : plain.equals(pattern))) {
                        regions.put(bone.name(), region);
                    }
                });
            }
            return regions;
        }
    }
}
