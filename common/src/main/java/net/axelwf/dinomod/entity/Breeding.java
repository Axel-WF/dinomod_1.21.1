package net.axelwf.dinomod.entity;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import net.axelwf.dinomod.compendium.Compendiums;
import net.axelwf.dinomod.config.DinoModConfig;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.axelwf.dinomod.family.Origin;
import net.axelwf.dinomod.registry.ModGameRules;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Its breed mode, which its owner turns on and off. A tame pair that has it on and is close together gets a young one: out of an egg, or she
 * carries it, see {@link Offspring}. Then she needs a break. Only known on the server.
 */
public final class Breeding {
    private static final int INTERVAL = 10;
    /** How long the two look at each other. */
    private static final int COURTING_TICKS = 200;
    /** Room between the two, in blocks. */
    private static final double CLOSE = 8.0;
    /** How far from its mother a baby still knows where she is, in blocks. */
    private static final double MOTHER_DISTANCE = 48.0;
    /** How much more she eats while she carries somebody. */
    private static final float APPETITE = 1.5F;
    private static final float MUTATION_CHANCE = 0.05F;
    private static final float TICKS_PER_MINUTE = 1200.0F;
    private static final String TAG = "Breeding";
    private static final String ACTIVE_TAG = "Active";
    private static final String BREAK_TAG = "Break";
    /** How much more often a mutation happens when one of the two has had an Amber Deinocroton. */
    private static final float AMBER = 2.0F;
    private static final String MOTHER_TAG = "Mother";
    private static final String ORIGIN_TAG = "Origin";
    private static final String ENRICHED_TAG = "Enriched";

    private final DinosaurEntity dinosaur;
    private final @Nullable Offspring offspring;
    private final @Nullable Delivery delivery;
    private boolean active;
    /** Ticks until she is ready again. */
    private float pause;
    private int courting;
    /** Whether there was no place for the last egg. */
    private boolean cramped;
    private @Nullable UUID mother;
    /** Null if it was not bred, or before anybody wrote that down. */
    private @Nullable Origin origin;
    /** Whether it has had an Amber Deinocroton since its last young ones. */
    private boolean enriched;

    /** @param offspring how it gets its young, or null if it has none */
    Breeding(DinosaurEntity dinosaur, @Nullable Offspring offspring) {
        this.dinosaur = dinosaur;
        this.offspring = offspring;
        this.delivery = offspring == null ? null : offspring.delivery(dinosaur);
    }

    /** Whether its owner can turn on its breed mode. */
    public boolean isPossible() {
        return offspring != null && dinosaur.isTame() && dinosaur.isAlive();
    }

    public boolean isActive() {
        return active;
    }

    public void toggle() {
        active = !active;
    }

    /** Whether she waits for her young. */
    public boolean isCarrying() {
        return delivery != null && delivery.isUnderway();
    }

    /** How fast she gets hungry, compared to normal. */
    float appetite() {
        return isCarrying() ? APPETITE : 1.0F;
    }

    /** Until her young ones are there, or until she is ready again, rounded up. */
    public int minutesLeft() {
        return isCarrying() ? Mth.ceil(delivery.minutesLeft()) : Mth.ceil(pause / (TICKS_PER_MINUTE * speed()));
    }

    private float speed() {
        return dinosaur.level().getGameRules().getInt(ModGameRules.BREEDING_SPEED) / 100.0F;
    }

    public Status status() {
        if (isCarrying()) {
            return delivery.status();
        }
        Status obstacle = obstacle();
        return obstacle != null ? obstacle : findMate() == null ? Status.ALONE : cramped ? Status.NO_ROOM : Status.COURTING;
    }

    /** What keeps it from breeding, apart from having nobody for it. */
    private @Nullable Status obstacle() {
        if (!active) {
            return Status.OFF;
        }
        if (!dinosaur.growth().isAdult()) {
            return Status.YOUNG;
        }
        if (pause > 0.0F) {
            return Status.RESTING;
        }
        if (dinosaur.food().isHungry()) {
            return Status.HUNGRY;
        }
        boolean busy = dinosaur.isKnockedOut() || dinosaur.isFree() && !dinosaur.diving().isAquatic() && !dinosaur.flitting().canFly() || dinosaur.isVehicle() || dinosaur.isPassenger() || dinosaur.getTarget() != null || dinosaur.threat() != null;
        return busy ? Status.BUSY : null;
    }

    private boolean isReady() {
        return isPossible() && !isCarrying() && obstacle() == null;
    }

    private @Nullable DinosaurEntity findMate() {
        return ((DinosaurTracker) dinosaur.level()).dinomod$dinosaurs().stream()
            .filter(other -> other.getType() == dinosaur.getType() && other.isFemale() != dinosaur.isFemale() && !other.isRemoved()
                && other.partBounds().intersects(dinosaur.partBounds().inflate(CLOSE)) && other.breeding().isReady())
            .min(Comparator.comparingDouble(dinosaur::distanceToSqr)).orElse(null);
    }

    /** Runs on the server. She does it for both. */
    void tick() {
        if (pause > 0.0F) {
            pause = Math.max(pause - speed(), 0.0F);
        }
        if (delivery == null || dinosaur.tickCount % INTERVAL != 0 || !dinosaur.isAlive()) {
            return;
        }
        ServerLevel level = (ServerLevel) dinosaur.level();
        if (delivery.isUnderway()) {
            if (delivery.advance(level, INTERVAL)) {
                Compendiums.bred(dinosaur);
                rest();
            }
            return;
        }
        if (!active) {
            return;
        }
        DinosaurEntity father = dinosaur.isFemale() && isReady() ? findMate() : null;
        if (father == null) {
            courting = 0;
            return;
        }
        admire(father);
        father.breeding().admire(dinosaur);
        courting += INTERVAL;
        if (courting >= COURTING_TICKS) {
            courting = 0;
            cramped = !delivery.begin(level, Stream.generate(() -> conceive(father)).limit(delivery.litter(dinosaur.getRandom())).toList());
            if (!cramped) {
                enriched = false;
                father.breeding().enriched = false;
            }
            if (!cramped && !delivery.isUnderway()) {
                Compendiums.bred(dinosaur);
                rest();
            }
        }
    }

    /** Gives it an Amber Deinocroton, for the next young ones it has a part in. */
    void enrich(Player player, ItemStack stack) {
        boolean ready = isPossible() && dinosaur.growth().isAdult();
        player.displayClientMessage(ready ? Component.translatable(enriched ? "breeding.dinomod.amber.enough" : "breeding.dinomod.amber", dinosaur.getName()) : Component.translatable("breeding.dinomod.amber.no"), true);
        if (ready && !enriched) {
            enriched = true;
            stack.consume(1, player);
            dinosaur.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 0.8F);
            showHearts();
        }
    }

    private void rest() {
        pause = offspring.breakMinutes() * TICKS_PER_MINUTE;
    }

    private void admire(DinosaurEntity mate) {
        if (dinosaur.getNavigation().isDone()) {
            dinosaur.getLookControl().setLookAt(mate, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
        }
        showHearts();
    }

    private void showHearts() {
        if (dinosaur.level() instanceof ServerLevel level) {
            dinosaur.parts().stream().filter(part -> part.region() == HitRegion.HEAD).findFirst().ifPresent(head -> {
                double spread = head.getBbWidth() / 2.0;
                level.sendParticles(ParticleTypes.HEART, head.getX(), head.getY(1.0), head.getZ(), 1, spread, spread / 2.0, spread, 0.0);
            });
        }
    }

    private Delivery.Child conceive(DinosaurEntity father) {
        DinosaurEgg genes = DinosaurEgg.of(dinosaur, father, dinosaur.getRandom());
        float chance = MUTATION_CHANCE * DinoModConfig.get().breeding().mutations() * (enriched || father.breeding().enriched ? AMBER : 1.0F);
        boolean mutated = genes.mayMutate() && dinosaur.getRandom().nextFloat() < chance;
        return new Delivery.Child(mutated ? genes.mutated(dinosaur.getRandom()) : genes, mutated);
    }

    /** For commands: makes her carry young ones like from the wild, if she does not already, and sets how far they are, from 0 to 1. Returns whether that is possible. */
    public boolean expect(float share) {
        if (delivery == null || offspring instanceof EggTraits || !dinosaur.isFemale() || !dinosaur.growth().isAdult() || !dinosaur.isAlive() || !(dinosaur.level() instanceof ServerLevel level)) {
            return false;
        }
        if (!delivery.isUnderway()) {
            delivery.begin(level, Stream.generate(() -> new Delivery.Child(DinosaurEgg.natural(dinosaur.getType(), dinosaur.getRandom()), false)).limit(delivery.litter(dinosaur.getRandom())).toList());
        }
        delivery.skipTo(share);
        return true;
    }

    // ---- as a child

    /** Its line. */
    public Optional<Origin> origin() {
        return Optional.ofNullable(origin);
    }

    public void setOrigin(@Nullable Origin origin) {
        this.origin = origin;
    }

    /** Those she carries, or nobody. */
    public List<DinosaurEgg> expected() {
        return delivery == null ? List.of() : delivery.children();
    }

    /** How far they are, from 0 to 1. */
    public float progress() {
        return delivery == null ? 0.0F : delivery.progress();
    }

    void setMother(DinosaurEntity mother) {
        this.mother = mother.getUUID();
    }

    /** The mother it follows as long as it is a baby. Null if it is older, has hatched from an egg, or she is not here. */
    public @Nullable DinosaurEntity mother() {
        if (mother == null) {
            return null;
        }
        if (dinosaur.growth().hasReached(GrowthStage.JUVENILE)) {
            mother = null;
            return null;
        }
        return dinosaur.level() instanceof ServerLevel level && level.getEntity(mother) instanceof DinosaurEntity here && here.isAlive() && here.closerThan(dinosaur, MOTHER_DISTANCE) ? here : null;
    }

    void save(CompoundTag tag) {
        if (active || pause > 0.0F || mother != null || origin != null || enriched || isCarrying()) {
            CompoundTag breeding = new CompoundTag();
            breeding.putBoolean(ACTIVE_TAG, active);
            breeding.putFloat(BREAK_TAG, pause);
            breeding.putBoolean(ENRICHED_TAG, enriched);
            if (mother != null) {
                breeding.putUUID(MOTHER_TAG, mother);
            }
            if (origin != null) {
                breeding.put(ORIGIN_TAG, Origin.CODEC.encodeStart(NbtOps.INSTANCE, origin).getOrThrow());
            }
            if (delivery != null) {
                delivery.save(breeding);
            }
            tag.put(TAG, breeding);
        }
    }

    void load(CompoundTag tag) {
        CompoundTag breeding = tag.getCompound(TAG);
        active = breeding.getBoolean(ACTIVE_TAG);
        pause = breeding.getFloat(BREAK_TAG);
        enriched = breeding.getBoolean(ENRICHED_TAG);
        mother = breeding.hasUUID(MOTHER_TAG) ? breeding.getUUID(MOTHER_TAG) : null;
        origin = breeding.contains(ORIGIN_TAG) ? Origin.CODEC.parse(NbtOps.INSTANCE, breeding.get(ORIGIN_TAG)).result().orElse(null) : null;
        if (delivery != null) {
            delivery.load(breeding);
        }
    }

    /** For its owner, who wants to know why there is no young one. */
    public enum Status {
        OFF,
        YOUNG,
        RESTING,
        HUNGRY,
        /** Knocked out, fighting, fleeing, flying, diving if it does not live in the water, or carrying somebody around. */
        BUSY,
        /** Nobody around who is ready too. */
        ALONE,
        NO_ROOM,
        COURTING,
        CARRYING,
        /** The same, but it does not go on while her stomach is empty. */
        STARVING,
        /** It is time, but there is no room, or she does not hold still. */
        DUE
    }
}
