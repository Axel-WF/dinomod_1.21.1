package net.axelwf.dinomod.entity;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.config.DinoModConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The points of one dinosaur: those it was born with, and those its owner gives it for the levels it has gained. They come on top of what its species,
 * its age and its sex give it. Its level is the sum of all of them. Tiny ones have none of this. Clients only know its level, its nature and how fast it is.
 */
public final class Levels {
    /** Levels it can gain, on top of what it was born with. */
    public static final int MOST_TRAINED = 50;
    /** On paper. */
    public static final int HIGHEST = Stat.values().length * Talents.MOST_BORN + Talents.MOST_MUTATED + MOST_TRAINED;
    /** On mobs from a spawner, and on animals that somebody has bred. */
    public static final String FROM_SPAWNER = "dinomod.from_spawner";
    public static final String BRED = "dinomod.bred";
    private static final int POINTS_PER_ROW = 10;
    private static final float TICKS_PER_SECOND = 20.0F;
    /** Experience for each point of health that its prey had, and what is left of that if it came out of a spawner. */
    private static final float EXPERIENCE_PER_HEALTH = 0.25F;
    private static final float FROM_SPAWNER_SHARE = 0.2F;
    /** A wild one of this level is worth twice as much as one without any points. */
    private static final float DOUBLE_WORTH = 100.0F;
    /** Ticks of work that are worth 1 experience, and the most for one task. */
    private static final float WORK_PER_EXPERIENCE = 400.0F;
    private static final float MOST_PER_TASK = 3.0F;
    private static final ResourceLocation MODIFIER = DinoMod.id("levels");
    private static final Nature[] NATURES = Nature.values();
    /** How the three things clients know fit into one number: the level, then the nature, then the points in speed. */
    private static final int LEVEL_MASK = 0x3FF;
    private static final int NATURE_SHIFT = 10;
    private static final int SPEED_SHIFT = 14;
    /** The level at which one is born that has to learn twice as much as one without points. */
    private static final float DOUBLE_COST = 100.0F;
    private static final String TAG = "Levels";
    private static final String TALENTS_TAG = "Talents";
    private static final String TRAINED_TAG = "Trained";
    private static final String TRAINING_TAG = "Training";
    private static final String EXPERIENCE_TAG = "Experience";

    private final DinosaurEntity dinosaur;
    private final Journey journey;
    private final KillingGround ground = new KillingGround();
    private Talents talents = Talents.NONE;
    /** Points its owner has given out, by stat. */
    private final int[] trained = new int[Stat.values().length];
    /** Levels it has gained. Each is worth a point. */
    private int training;
    /** Towards the next one. */
    private float experience;
    private int lastTask;

    Levels(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        this.journey = new Journey(dinosaur);
    }

    // ---- known on every side

    /** 0 for those that have none. */
    public int level() {
        return dinosaur.rank() & LEVEL_MASK;
    }

    public Nature nature() {
        return NATURES[dinosaur.rank() >> NATURE_SHIFT & 0xF];
    }

    /** How fast it swims and flies compared to one without points. */
    float pace() {
        return 1.0F + Stat.SPEED.perPoint() * (dinosaur.rank() >>> SPEED_SHIFT);
    }

    private void sync() {
        int level = Math.max(talents.total() + training, 1);
        dinosaur.syncRank(level | Nature.of(talents, stats().size()).ordinal() << NATURE_SHIFT | points(Stat.SPEED) << SPEED_SHIFT);
    }

    // ---- its points, only known on the server

    public Talents talents() {
        return talents;
    }

    public int trained(Stat stat) {
        return trained[stat.ordinal()];
    }

    public int points(Stat stat) {
        return talents.points(stat) + trained(stat);
    }

    /** What a stat is multiplied with. */
    public float factor(Stat stat) {
        return 1.0F + stat.perPoint() * points(stat);
    }

    /** Rows of its inventory that its points open. */
    int extraRows() {
        return points(Stat.CARRYING) / POINTS_PER_ROW;
    }

    /** Those its owner has not given out yet. */
    public int pointsLeft() {
        return training - Arrays.stream(trained).sum();
    }

    private Set<Stat> stats() {
        return dinosaur.species().stats();
    }

    /** Whether its owner can put a point into this one now. */
    public boolean canTrain(Stat stat) {
        return pointsLeft() > 0 && stats().contains(stat) && !isFull(stat);
    }

    /** Whether more points in there would change nothing. */
    public boolean isFull(Stat stat) {
        return switch (stat) {
            case HEALTH -> {
                Attribute health = Attributes.MAX_HEALTH.value();
                yield dinosaur.getMaxHealth() >= health.sanitizeValue(Double.MAX_VALUE);
            }
            case CARRYING -> dinosaur.species().pockets() + extraRows() * DinosaurEntity.INVENTORY_ROW >= DinosaurEntity.MOST_SLOTS;
            default -> false;
        };
    }

    /** Puts one point into a stat. For its owner. */
    public void train(Stat stat) {
        if (canTrain(stat)) {
            change(() -> trained[stat.ordinal()]++);
        }
    }

    /** What the inventory shows for a stat. Attack, speed and food in tenths. */
    public int value(Stat stat) {
        return switch (stat) {
            case HEALTH -> Math.round(dinosaur.getMaxHealth());
            case ATTACK -> (int) Math.round(dinosaur.getAttributeValue(Attributes.ATTACK_DAMAGE) * 10.0);
            case STAMINA -> Math.round(dinosaur.stamina().max());
            case SPEED -> Math.round(topSpeed() * 10.0F);
            case FOOD -> Math.round(dinosaur.food().max() * 10.0F);
            case TORPOR -> Math.round(dinosaur.torpor().max());
            case RECOVERY, WORK -> Math.round(factor(stat) * 100.0F);
            case CARRYING -> dinosaur.openSlots();
        };
    }

    /** Where it is fastest, in blocks per second. */
    private float topSpeed() {
        return dinosaur.flying().canFly() ? dinosaur.flying().motion().sprintSpeed()
            : dinosaur.diving().isAquatic() && !dinosaur.crawls() ? dinosaur.diving().motion().sprintSpeed()
            : (float) dinosaur.groundSpeed(dinosaur.runSpeed()) * TICKS_PER_SECOND;
    }

    // ---- where they come from

    /** For a wild one that nobody has seen before. */
    void roll() {
        inherit(Talents.wild(stats(), dinosaur.getRandom()));
    }

    /** What it is born with. */
    public void inherit(Talents talents) {
        if (!stats().isEmpty()) {
            change(() -> this.talents = talents);
        }
    }

    /** Somebody has won it over. Whoever has no points at all, like those from before there were levels, starts with one that its owner may give out. */
    void tamed() {
        if (!stats().isEmpty()) {
            startAtOne();
            sync();
        }
    }

    private void startAtOne() {
        if (dinosaur.isTame() && training == 0 && talents.total() == 0) {
            training = 1;
        }
    }

    /** It stays as hurt, drugged, tired and hungry as it was, and loses nothing of what it carries. */
    private void change(Runnable change) {
        dinosaur.growth().keepShares(() -> {
            change.run();
            apply();
        });
        dinosaur.fitInventory();
    }

    private void apply() {
        modify(Attributes.MAX_HEALTH, factor(Stat.HEALTH) - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        modify(Attributes.ATTACK_DAMAGE, factor(Stat.ATTACK) - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        // Vanilla squares this one.
        modify(Attributes.MOVEMENT_SPEED, Math.sqrt(factor(Stat.SPEED)) - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        sync();
    }

    private void modify(Holder<Attribute> attribute, double bonus, AttributeModifier.Operation operation) {
        AttributeInstance instance = dinosaur.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        if (bonus == 0.0) {
            instance.removeModifier(MODIFIER);
        } else {
            // Saved, because its health is loaded before its points and would be cut off at the maximum without them.
            instance.addOrReplacePermanentModifier(new AttributeModifier(MODIFIER, bonus, operation));
        }
    }

    // ---- training

    /** What a player of this level needs for the next one. */
    public static int cost(int level) {
        return level >= 30 ? 112 + (level - 30) * 9 : level >= 15 ? 37 + (level - 15) * 5 : 7 + level * 2;
    }

    public boolean isFullyTrained() {
        return training >= MOST_TRAINED;
    }

    /** Whether experience does anything for it. Not for wild ones and not for babies. */
    public boolean canLearn() {
        return dinosaur.isTame() && dinosaur.isAlive() && !stats().isEmpty() && dinosaur.growth().hasReached(GrowthStage.JUVENILE) && !isFullyTrained();
    }

    /** Experience it has towards the next level, and what that one costs: as much as for a player who has gained that many, and more for whoever was born strong. */
    public int experience() {
        return Mth.floor(experience);
    }

    public int nextCost() {
        return isFullyTrained() ? 0 : Math.round(cost(training) * (1.0F + DinoModConfig.get().levels().birthCost() * talents.total() / DOUBLE_COST));
    }

    /** From what it does itself. */
    public void learn(float amount) {
        if (amount > 0.0F && canLearn()) {
            gain(amount * DinoModConfig.get().levels().experience());
        }
    }

    /** Returns what it has no use for any more. */
    private int gain(float amount) {
        int before = training;
        experience += amount;
        while (!isFullyTrained() && experience >= nextCost()) {
            experience -= nextCost();
            training++;
        }
        int left = 0;
        if (isFullyTrained()) {
            left = Mth.floor(experience);
            experience = 0.0F;
        }
        if (training != before) {
            sync();
            dinosaur.level().playSound(null, dinosaur, SoundEvents.PLAYER_LEVELUP, dinosaur.getSoundSource(), 0.6F, 1.0F);
            if (dinosaur.getOwner() instanceof ServerPlayer owner) {
                owner.displayClientMessage(Component.translatable("levels.dinomod.reached", dinosaur.getName(), level()), true);
            }
        }
        return left;
    }

    /** Runs on the server. */
    void tick() {
        journey.tick();
    }

    /** It has finished a task at its work antenna. The longer that took, the more it is worth, so nobody can feed it with small ones. */
    public void worked() {
        learn(Math.min((dinosaur.tickCount - lastTask) / WORK_PER_EXPERIENCE, MOST_PER_TASK));
        lastTask = dinosaur.tickCount;
    }

    void killed(LivingEntity victim) {
        float worth = canLearn() ? worth(victim) : 0.0F;
        if (worth > 0.0F && !(victim instanceof DinosaurEntity)) {
            worth *= ground.next(victim.position(), dinosaur.tickCount);
        }
        learn(worth);
    }

    /** Nothing for what somebody has raised or built, for players and for the young. */
    private static float worth(LivingEntity victim) {
        if (victim instanceof Player || victim instanceof AbstractGolem || victim.getTags().contains(BRED) || victim instanceof OwnableEntity pet && pet.getOwnerUUID() != null) {
            return 0.0F;
        }
        float health;
        if (victim instanceof DinosaurEntity prey) {
            health = prey.growth().hasReached(GrowthStage.ADOLESCENT) ? prey.might().naturalHealth() * (1.0F + prey.levels().level() / DOUBLE_WORTH) : 0.0F;
        } else {
            health = victim.isBaby() ? 0.0F : victim.getMaxHealth();
        }
        return health * EXPERIENCE_PER_HEALTH * (victim.getTags().contains(FROM_SPAWNER) ? FROM_SPAWNER_SHARE : 1.0F);
    }

    /** Why it has no use for experience from its owner, or null if it does. */
    private Component refusal() {
        return Component.translatable("levels.dinomod." + (isFullyTrained() ? "finished" : "too_young"), dinosaur.getName());
    }

    /** Its owner gives it a bottle o' enchanting. It holds as much as when he throws it. */
    void drink(Player player, ItemStack bottle) {
        if (!canLearn()) {
            player.displayClientMessage(refusal(), true);
            return;
        }
        bottle.consume(1, player);
        RandomSource random = dinosaur.getRandom();
        dinosaur.level().playSound(null, dinosaur, SoundEvents.GENERIC_DRINK, dinosaur.getSoundSource(), 0.8F, 0.8F);
        dinosaur.level().playSound(null, dinosaur, SoundEvents.EXPERIENCE_ORB_PICKUP, dinosaur.getSoundSource(), 0.4F, 0.8F + random.nextFloat() * 0.4F);
        if (dinosaur.level() instanceof ServerLevel level) {
            double spread = dinosaur.getBbWidth() / 2.0;
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, dinosaur.getX(), dinosaur.getY(0.8), dinosaur.getZ(), 8, spread, dinosaur.getBbHeight() / 4.0, spread, 0.0);
        }
        gain(3 + random.nextInt(5) + random.nextInt(5));
    }

    /** What a level of this player is worth: exactly what he loses with it. */
    public static int worthOfLevel(Player player) {
        int below = player.experienceLevel - 1;
        return below < 0 ? 0 : cost(below) + Mth.floor(player.experienceProgress * (cost(below + 1) - cost(below)));
    }

    /** Whether its owner has a level to give. In creative mode he always has. */
    public static boolean canGiveLevel(Player player) {
        return player.experienceLevel > 0 || player.hasInfiniteMaterials();
    }

    /** Moves one level of its owner over. What it cannot use he gets back. */
    public void takeLevel(Player player) {
        if (!canLearn() || !canGiveLevel(player)) {
            return;
        }
        if (player.hasInfiniteMaterials()) {
            gain(nextCost());
            return;
        }
        int amount = worthOfLevel(player);
        player.giveExperienceLevels(-1);
        int left = gain(amount);
        if (left > 0) {
            player.giveExperiencePoints(left);
        }
    }

    // ---- for commands

    /** A wild one gets new points for that. A tame one keeps those it was born with, and was trained for the rest. */
    public void setLevel(int level) {
        if (stats().isEmpty()) {
            return;
        }
        if (!dinosaur.isTame()) {
            inherit(Talents.roll(Math.min(level, Talents.MOST_BORN), stats(), dinosaur.getRandom()));
            return;
        }
        change(() -> {
            training = Mth.clamp(level - talents.total(), 0, MOST_TRAINED);
            experience = 0.0F;
            for (int tooMany = Arrays.stream(trained).sum() - training; tooMany > 0; tooMany--) {
                trained[mostTrained()]--;
            }
        });
    }

    private int mostTrained() {
        int most = 0;
        for (int i = 1; i < trained.length; i++) {
            most = trained[i] > trained[most] ? i : most;
        }
        return most;
    }

    /** As far as the limits allow. Its level goes up if it needs more of them for that. Returns whether its species uses this one. */
    public boolean setPoints(Stat stat, int born, int mutated, int trainedPoints) {
        if (!stats().contains(stat)) {
            return false;
        }
        change(() -> {
            int others = Arrays.stream(trained).sum() - trained(stat);
            talents = talents.with(stat, Math.min(born, Talents.MOST_BORN), Math.min(mutated, Talents.MOST_MUTATED - talents.mutations() + talents.mutated(stat)));
            trained[stat.ordinal()] = Math.min(trainedPoints, MOST_TRAINED - others);
            training = Math.max(training, others + trained(stat));
        });
        return true;
    }

    /** Moves the points it was born with around until it has this one. Returns whether it has. */
    public boolean setNature(Nature nature) {
        List<Stat> all = List.copyOf(stats());
        if (all.isEmpty() || nature.stat() != null && !all.contains(nature.stat())) {
            return false;
        }
        Talents changed = talents;
        for (int i = 0; i < Talents.MOST_BORN && Nature.of(changed, all.size()) != nature; i++) {
            Talents now = changed;
            Stat from = all.stream().filter(stat -> stat != nature.stat() && now.born(stat) > 0).max(Comparator.comparingInt(now::points)).orElse(null);
            Stat to = nature.stat() != null ? nature.stat() : all.stream().min(Comparator.comparingInt(now::points)).orElseThrow();
            if (from != null) {
                changed = changed.with(from, changed.born(from) - 1, changed.mutated(from));
            }
            changed = changed.with(to, Math.min(changed.born(to) + 1, Talents.MOST_BORN), changed.mutated(to));
        }
        inherit(changed);
        return nature() == nature;
    }

    // ---- saving

    void save(CompoundTag tag) {
        if (stats().isEmpty()) {
            return;
        }
        CompoundTag levels = new CompoundTag();
        Talents.CODEC.encodeStart(NbtOps.INSTANCE, talents).result().ifPresent(saved -> levels.put(TALENTS_TAG, saved));
        CompoundTag points = new CompoundTag();
        for (Stat stat : Stat.values()) {
            if (trained(stat) > 0) {
                points.putInt(stat.getSerializedName(), trained(stat));
            }
        }
        levels.put(TRAINED_TAG, points);
        levels.putInt(TRAINING_TAG, training);
        levels.putFloat(EXPERIENCE_TAG, experience);
        tag.put(TAG, levels);
    }

    /** Has to run once it is known whether it is tame, and before everything whose maximum depends on its points. */
    void load(CompoundTag tag) {
        if (stats().isEmpty()) {
            return;
        }
        if (tag.contains(TAG)) {
            CompoundTag levels = tag.getCompound(TAG);
            talents = Talents.CODEC.parse(NbtOps.INSTANCE, levels.getCompound(TALENTS_TAG)).result().orElse(Talents.NONE);
            CompoundTag points = levels.getCompound(TRAINED_TAG);
            for (Stat stat : Stat.values()) {
                trained[stat.ordinal()] = points.getInt(stat.getSerializedName());
            }
            training = Mth.clamp(levels.getInt(TRAINING_TAG), 0, MOST_TRAINED);
            experience = levels.getFloat(EXPERIENCE_TAG);
        } else if (!dinosaur.isTame()) {
            // From before there were levels.
            talents = Talents.wild(stats(), dinosaur.getRandom());
        }
        startAtOne();
        apply();
    }
}
