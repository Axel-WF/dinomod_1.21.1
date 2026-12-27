package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.config.DinoModConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** What sprinting with a rider costs, on the ground, in the water and in the air. Every second costs the same, so a bigger pool lasts longer. */
public final class Stamina {
    private static final float TICKS_PER_SECOND = 20.0F;
    /** Points per second of sprinting. */
    private static final float SPRINT_COST = 5.0F;
    /** Times that while charging. */
    private static final float CHARGE_EFFORT = 2.0F;
    /** Seconds from empty to full while it stands, walks or swims without hurrying, and while it hovers. */
    private static final float REST_TIME = 10.0F;
    private static final float HOVER_REST_TIME = 25.0F;
    /** Once it is out of breath it needs this share of its maximum to sprint again. */
    private static final float SECOND_WIND = 0.25F;
    /** Slower than this it is not really running, in blocks per tick. */
    private static final double MIN_RUN = 0.075;
    private static final String TAG = "Stamina";

    private final DinosaurEntity dinosaur;
    private final float base;
    private float amount;
    private boolean exhausted;

    /** @param base the maximum of its species */
    Stamina(DinosaurEntity dinosaur, float base) {
        this.dinosaur = dinosaur;
        this.base = base;
        this.amount = base;
    }

    public float amount() {
        return amount;
    }

    /** The most this one can have. */
    public float max() {
        return base * dinosaur.growth().endurance() * dinosaur.dimorphism().endurance() * dinosaur.levels().factor(Stat.STAMINA);
    }

    /** From 0 to 1. */
    public float share() {
        return dinosaur.staminaShare();
    }

    /** Whether it has to catch its breath before it can sprint again. */
    public boolean isExhausted() {
        return exhausted;
    }

    /** Runs on both sides, after everything has moved. */
    void tick(Vec3 moved) {
        exhausted = share() <= 0.0F || exhausted && share() < SECOND_WIND;
        if (dinosaur.level().isClientSide) {
            return;
        }
        DinoModConfig.Stamina config = DinoModConfig.get().stamina();
        boolean airborne = dinosaur.isAirborne() && dinosaur.flying().canFly();
        boolean hurrying = airborne ? dinosaur.flying().isHurrying(moved) : dinosaur.isDiving() ? dinosaur.diving().isHurrying(moved) : moved.horizontalDistance() > MIN_RUN;
        boolean charging = dinosaur.charging().isActive() && dinosaur.riding().rider() != null;
        boolean rolling = dinosaur.rolling().isActive() && dinosaur.riding().rider() != null;
        if (charging || rolling || dinosaur.riding().isSprinting() && hurrying) {
            set(amount - SPRINT_COST * config.sprintCost() * (charging ? CHARGE_EFFORT : 1.0F) * dinosaur.slinging().effort() / TICKS_PER_SECOND);
        } else if (airborne && dinosaur.flying().isHovering(moved) && dinosaur.flying().hoverCost() > 0.0F) {
            set(amount - dinosaur.flying().hoverCost() * config.sprintCost() / TICKS_PER_SECOND);
        } else if (!airborne || dinosaur.flying().isHovering(moved)) {
            set(amount + max() * config.recovery() * dinosaur.levels().factor(Stat.RECOVERY) / (airborne ? HOVER_REST_TIME : REST_TIME) / TICKS_PER_SECOND);
        }
    }

    /** @param share of the maximum */
    void fill(float share) {
        set(share * max());
    }

    private void set(float amount) {
        this.amount = Mth.clamp(amount, 0.0F, max());
        dinosaur.syncStamina(this.amount / max());
    }

    void save(CompoundTag tag) {
        tag.putFloat(TAG, amount);
    }

    void load(CompoundTag tag) {
        if (tag.contains(TAG)) {
            set(tag.getFloat(TAG));
        }
    }
}
