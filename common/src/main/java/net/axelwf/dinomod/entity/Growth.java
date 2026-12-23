package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.DinoMod;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** How far a dinosaur has grown up, and how big and strong that makes it. */
public final class Growth {
    private static final ResourceLocation MODIFIER = DinoMod.id("growth");
    /** What a newborn has of an adult's size, strength and stamina. */
    private static final float NEWBORN_SIZE = 0.25F;
    private static final float NEWBORN_STRENGTH = 0.1F;
    private static final float NEWBORN_STAMINA = 0.5F;
    /** What it does to its sounds. */
    private static final float NEWBORN_PITCH = 1.6F;
    private static final float NEWBORN_LOUDNESS = 0.4F;
    /** It has to get up a whole block, in blocks, or it could not follow anyone. */
    private static final double MIN_STEP = 1.0;
    private static final String TAG = "Grown";

    private final DinosaurEntity dinosaur;

    Growth(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** From 0 for a newborn to 1 for an adult. Known on every side. */
    public float share() {
        return dinosaur.grownShare();
    }

    public boolean isAdult() {
        return hasReached(GrowthStage.ADULT);
    }

    /** Whether it is old enough for what this stage can do. */
    public boolean hasReached(GrowthStage stage) {
        return share() >= stage.start();
    }

    /** Makes it younger or older. It stays as hurt, drugged, tired and hungry as it was. */
    public void set(float share) {
        float health = dinosaur.getHealth() / dinosaur.getMaxHealth();
        float torpor = dinosaur.torpor().amount() / dinosaur.torpor().max();
        float stamina = dinosaur.stamina().share();
        float food = dinosaur.food().amount() / dinosaur.food().max();
        apply(share);
        dinosaur.setHealth(health * dinosaur.getMaxHealth());
        dinosaur.torpor().set(torpor * dinosaur.torpor().max());
        dinosaur.stamina().fill(stamina);
        dinosaur.food().fill(food);
        if (!hasReached(GrowthStage.ADOLESCENT)) {
            dinosaur.ejectPassengers();
        }
        if (!hasReached(GrowthStage.JUVENILE)) {
            dinosaur.setTarget(null);
        }
    }

    private void apply(float share) {
        dinosaur.syncGrown(Mth.clamp(share, 0.0F, 1.0F));
        float size = size();
        multiply(Attributes.SCALE, size);
        multiply(Attributes.MAX_HEALTH, strength());
        multiply(Attributes.ATTACK_DAMAGE, strength());
        multiply(Attributes.ATTACK_KNOCKBACK, strength());
        multiply(Attributes.KNOCKBACK_RESISTANCE, strength());
        // Animals of the same shape run as fast as the square root of their leg length, and vanilla squares this value again.
        multiply(Attributes.MOVEMENT_SPEED, Math.sqrt(Math.sqrt(size * dinosaur.legSize())));
        multiply(Attributes.STEP_HEIGHT, Math.max(size, Math.min(MIN_STEP / dinosaur.getAttributeBaseValue(Attributes.STEP_HEIGHT), 1.0)));
        // Vanilla only does this at the end of the next tick. Until then a newborn could suffocate under a low roof.
        dinosaur.refreshDimensions();
    }

    private void multiply(Holder<Attribute> attribute, double factor) {
        AttributeInstance instance = dinosaur.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        if (factor == 1.0) {
            instance.removeModifier(MODIFIER);
        } else {
            instance.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER, factor - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private float part(float newborn) {
        return Mth.lerp(share(), newborn, 1.0F);
    }

    private float size() {
        return part(NEWBORN_SIZE);
    }

    /** How fast it flies and dives compared to an adult. */
    float pace() {
        return Mth.sqrt(size());
    }

    /** What it has of an adult's health, damage, stomach and resistance to torpor. */
    float strength() {
        return part(NEWBORN_STRENGTH);
    }

    /** How much higher and quieter it sounds. */
    float pitch() {
        return part(NEWBORN_PITCH);
    }

    float loudness() {
        return part(NEWBORN_LOUDNESS);
    }

    /** The same for stamina. */
    float endurance() {
        return part(NEWBORN_STAMINA);
    }

    void save(CompoundTag tag) {
        tag.putFloat(TAG, share());
    }

    /** Everything whose maximum depends on this has to be loaded later. */
    void load(CompoundTag tag) {
        // Dinosaurs from before they could grow are adults.
        apply(tag.contains(TAG) ? tag.getFloat(TAG) : 1.0F);
    }
}
