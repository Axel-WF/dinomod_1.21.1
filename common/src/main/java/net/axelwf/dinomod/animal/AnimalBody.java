package net.axelwf.dinomod.animal;

import net.axelwf.dinomod.animation.AnimalAnimator;
import net.axelwf.dinomod.animation.AnimationSet;
import net.axelwf.dinomod.animation.Move;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.entity.Visit;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What a {@link RemadeAnimal} has on top of the vanilla animal it extends: what it is doing, its coat, and whether it goes away by itself. */
public final class AnimalBody {
    private static final String VARIANT_TAG = "Variant";
    /** Changes whenever a move starts, so that clients also notice the same one twice in a row. */
    private static final byte AGAIN = 0x40;

    private final Animal animal;
    private final RemadeAnimal remade;
    private final AnimalSpecies species;
    private final EntityDataAccessor<Byte> moveData;
    private final EntityDataAccessor<Byte> variantData;
    private final Visit visit;
    /** Null on the server. */
    private final @Nullable AnimalAnimator animator;
    private @Nullable Move move;
    private int ticks;
    private @Nullable Move asked;

    /**
     * @param move the position of what it does in the list of its species, from 1 on
     * @param variant the position of its coat
     */
    public <T extends Animal & RemadeAnimal> AnimalBody(T animal, AnimalSpecies species, EntityDataAccessor<Byte> move, EntityDataAccessor<Byte> variant) {
        this.animal = animal;
        this.remade = animal;
        this.species = species;
        this.moveData = move;
        this.variantData = variant;
        this.visit = new Visit(animal);
        this.animator = animal.level().isClientSide ? new AnimalAnimator(species.skeleton(), species.animations(), species.walkStride(), species.runStride(), species.turns()) : null;
    }

    /** Runs before anything else of the animal is there. */
    public static void define(SynchedEntityData.Builder data, EntityDataAccessor<Byte> move, EntityDataAccessor<Byte> variant) {
        data.define(move, (byte) 0);
        data.define(variant, (byte) 0);
    }

    public AnimalSpecies species() {
        return species;
    }

    public Visit visit() {
        return visit;
    }

    /** Starts a move from the beginning. Only goals do that, and whoever starts one ends it. */
    public void play(Move next) {
        int again = animal.getEntityData().get(moveData) & AGAIN ^ AGAIN;
        animal.getEntityData().set(moveData, (byte) (species.moves().indexOf(next) + 1 | again));
    }

    /** Ends this move, if it is still doing that. */
    public void stop(Move ending) {
        if (is(ending)) {
            animal.getEntityData().set(moveData, (byte) (animal.getEntityData().get(moveData) & AGAIN));
        }
    }

    public boolean is(Move other) {
        return move == other;
    }

    /** For how long it has been doing its move. */
    public int ticks() {
        return ticks;
    }

    /** Lets it do something as soon as it can, for commands. Returns false if its species does not know that move. */
    public boolean ask(String wanted) {
        asked = species.moves().stream().filter(known -> known.animation().equals(wanted)).findFirst().orElse(null);
        return asked != null;
    }

    /** What somebody wants to see, or null. It is only told once. */
    public @Nullable Move takeAsked() {
        Move wanted = asked;
        asked = null;
        return wanted;
    }

    public Variant variant() {
        return species.variants().get(Mth.clamp(animal.getEntityData().get(variantData), 0, species.variants().size() - 1));
    }

    public void setVariant(Variant variant) {
        animal.getEntityData().set(variantData, (byte) species.variants().indexOf(variant));
    }

    /** That of one of its parents. */
    public void inherit(RandomSource random, RemadeAnimal mother, RemadeAnimal father) {
        setVariant((random.nextBoolean() ? mother : father).body().variant());
    }

    /** Has to run whenever synced data changes. */
    public void onData(EntityDataAccessor<?> data) {
        if (data.equals(moveData)) {
            int number = animal.getEntityData().get(moveData) & ~AGAIN;
            move = number == 0 || number > species.moves().size() ? null : species.moves().get(number - 1);
            ticks = 0;
            if (animator != null) {
                animator.play(move);
            }
        }
    }

    /** Has to run on both sides, after the animal has moved. */
    public void tick() {
        if (move != null) {
            remade.onMoveTick(move, ++ticks);
        }
        if (animator != null) {
            Vec3 way = new Vec3(animal.getX() - animal.xo, animal.getY() - animal.yo, animal.getZ() - animal.zo);
            float distance = (float) way.horizontalDistance();
            boolean back = way.dot(Vec3.directionFromRotation(0.0F, animal.yBodyRot)) < 0.0;
            float size = animal.getScale() * (animal.isBaby() ? species.young().stride() : 1.0F);
            animator.tick((back ? -distance : distance) / size, !animal.onGround() && !animal.isInWater() && !animal.isPassenger() && way.y < 0.0);
            return;
        }
        // Whoever got to know a player stays.
        if (visit.isActive() && (animal.isLeashed() || animal.isInLove() || animal.hurtTime > 0 && animal.getLastHurtByMob() instanceof Player)) {
            visit.end();
        }
        visit.tick();
    }

    void pose(Pose pose, AnimationSet animations, float partialTick, float headYaw, float headPitch) {
        animator.pose(pose, animations, animal.tickCount + animal.getId() * 37L % 160L, partialTick, headYaw, headPitch, animal.isBaby() ? "_" + species.young().name() : "");
        if (animal.isBaby()) {
            species.youngBody().apply(pose, 0.0F);
        }
    }

    public void save(CompoundTag tag) {
        tag.putString(VARIANT_TAG, variant().name());
        visit.save(tag);
    }

    public void load(CompoundTag tag) {
        String name = tag.getString(VARIANT_TAG);
        species.variants().stream().filter(variant -> variant.name().equals(name)).findFirst().ifPresent(this::setVariant);
        visit.load(tag);
    }
}
