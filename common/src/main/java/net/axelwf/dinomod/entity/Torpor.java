package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.config.DinoModConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * How close a dinosaur is to passing out, and how long it stays out once it has. Players never see the number:
 * they have to read it from how the animal moves and breathes.
 */
public final class Torpor {
    /** How long it takes to get rid of the maximum. */
    private static final int RECOVERY_TICKS = 450 * 20;
    private static final int SLEEP_TICKS = 600 * 20;
    /** How long a dose keeps it from recovering while it is awake. */
    private static final int DOSE_TICKS = 100;
    /** From this share of the maximum it staggers more and more, until this other one. */
    private static final float GROGGY_FROM = 0.5F;
    private static final float GROGGY_TO = 0.9F;
    /** From this share of the maximum it runs from whoever drugged it. */
    private static final float FLEE_FROM = 0.7F;
    /** Under this share of the maximum a sleeping dinosaur starts to stir. */
    private static final float RESTLESS_UNDER = 0.25F;
    private static final int LOG_INTERVAL = 100;
    private static final String AMOUNT_TAG = "Torpor";
    private static final String KNOCKED_OUT_TAG = "KnockedOut";

    private final DinosaurEntity dinosaur;
    private final float base;
    private float amount;
    private int drainFrom;

    /** @param base torpor at which an adult passes out */
    Torpor(DinosaurEntity dinosaur, float base) {
        this.dinosaur = dinosaur;
        this.base = base;
    }

    public float amount() {
        return amount;
    }

    public float max() {
        return base * dinosaur.strength() * dinosaur.levels().factor(Stat.TORPOR);
    }

    public void set(float amount) {
        if (dinosaur.species().isTiny()) {
            return;
        }
        this.amount = Mth.clamp(amount, 0.0F, max());
        dinosaur.syncTorpor(this.amount / max());
    }

    public void add(float dose) {
        if (dinosaur.species().isTiny()) {
            return;
        }
        set(amount + dose);
        drainFrom = dinosaur.tickCount + DOSE_TICKS;
        TorporLog.report(dinosaur, "dose", Math.round(dose));
        LivingEntity attacker = dinosaur.getLastHurtByMob();
        if (!dinosaur.isKnockedOut() && amount >= max() * FLEE_FROM && attacker != null
            && dinosaur.distanceTo(attacker) > dinosaur.physique().fightDistance() * dinosaur.getScale()) {
            dinosaur.fleeFrom(attacker);
        }
    }

    void tick() {
        if (!dinosaur.isAlive() || dinosaur.action().isInvoluntary()) {
            return;
        }
        if (dinosaur.isKnockedOut()) {
            float sleepTicks = SLEEP_TICKS * DinoModConfig.get().taming().sleepTime();
            set(amount - max() / sleepTicks);
            if (amount == 0.0F) {
                dinosaur.wakeUp();
                TorporLog.report(dinosaur, "awake");
                dinosaur.taming().reset();
            } else if (dinosaur.tickCount % LOG_INTERVAL == 0) {
                TorporLog.report(dinosaur, "asleep", Mth.ceil(amount / max() * sleepTicks / 20.0F));
            }
        } else if (amount >= max()) {
            dinosaur.taming().reset();
            dinosaur.passOut();
            TorporLog.report(dinosaur, "knocked_out");
        } else if (amount > 0.0F && dinosaur.tickCount >= drainFrom) {
            set(amount - max() / RECOVERY_TICKS);
        }
    }

    /** How much an awake dinosaur staggers, from 0 to 1. */
    public static float grogginess(float share) {
        return Mth.clamp((share - GROGGY_FROM) / (GROGGY_TO - GROGGY_FROM), 0.0F, 1.0F);
    }

    /** How close a sleeping dinosaur is to waking up, from 0 to 1. */
    public static float restlessness(float share) {
        return Mth.clamp(1.0F - share / RESTLESS_UNDER, 0.0F, 1.0F);
    }

    void save(CompoundTag tag) {
        tag.putFloat(AMOUNT_TAG, amount);
        tag.putBoolean(KNOCKED_OUT_TAG, dinosaur.isKnockedOut());
    }

    void load(CompoundTag tag) {
        set(tag.getFloat(AMOUNT_TAG));
        dinosaur.setKnockedOut(tag.getBoolean(KNOCKED_OUT_TAG));
    }
}
