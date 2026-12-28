package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.compendium.Compendiums;
import net.axelwf.dinomod.registry.ModGameRules;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

/** How far a dinosaur has grown up, and how big and strong that makes it. Only goes on while it is loaded. */
public final class Growth {
    private static final ResourceLocation MODIFIER = DinoMod.id("growth");
    /** What a newborn has of an adult's strength and stamina. */
    private static final float NEWBORN_STRENGTH = 0.1F;
    private static final float NEWBORN_STAMINA = 0.5F;
    /** What it does to its sounds. */
    private static final float NEWBORN_PITCH = 1.6F;
    private static final float NEWBORN_LOUDNESS = 0.4F;
    /** It has to get up a whole block, in blocks, or it could not follow anyone. */
    private static final double MIN_STEP = 1.0;
    /** It grows in steps this small, so nobody sees them. */
    private static final float STEP = 0.001F;
    private static final float TICKS_PER_MINUTE = 60.0F * 20.0F;
    /** How fast it grows with an empty stomach, compared to normal. */
    private static final float STARVING_SPEED = 0.5F;
    /** Ticks until it looks for room again after finding none. */
    private static final int ROOM_INTERVAL = 20;
    private static final double TINY = 1.0E-6;
    /** How much further than it grows it may step away from a wall, in case it already touches it a little. In blocks. */
    private static final double SLACK = 1.0E-3;
    private static final String TAG = "Grown";

    private final DinosaurEntity dinosaur;
    private final int minutes;
    /** What it has grown since the last step. */
    private float pending;
    private boolean hasRoom = true;
    private int nextTry;

    /** @param minutes how long it takes to grow up */
    Growth(DinosaurEntity dinosaur, int minutes) {
        this.dinosaur = dinosaur;
        this.minutes = minutes;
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

    /** False while something keeps it from growing. Only known on the server. */
    public boolean hasRoom() {
        return hasRoom;
    }

    /** Until it is grown up, rounded up, or -1 if that never happens. */
    public int minutesLeft() {
        float speed = speed();
        return speed == 0.0F ? -1 : Mth.ceil((1.0F - share()) * minutes / speed);
    }

    /** Compared to normal. */
    private float speed() {
        float speed = dinosaur.level().getGameRules().getInt(ModGameRules.GROWTH_SPEED) / 100.0F;
        return dinosaur.food().isStarving() ? speed * STARVING_SPEED : speed;
    }

    /** Runs on the server. */
    void tick() {
        if (isAdult() || !dinosaur.isAlive()) {
            return;
        }
        if (pending < STEP) {
            pending += speed() / (minutes * TICKS_PER_MINUTE);
        }
        if (pending < STEP || dinosaur.tickCount < nextTry) {
            return;
        }
        float next = Math.min(share() + pending, 1.0F);
        hasRoom = makeRoom(Mth.lerp(next, dinosaur.newbornSize(), 1.0F) / size());
        if (!hasRoom) {
            nextTry = dinosaur.tickCount + ROOM_INTERVAL;
            return;
        }
        GrowthStage before = GrowthStage.of(share());
        set(next);
        GrowthStage now = GrowthStage.of(next);
        if (now == GrowthStage.ADULT) {
            Compendiums.grownUp(dinosaur);
        }
        if (now != before && dinosaur.isTame() && dinosaur.getOwner() instanceof ServerPlayer owner) {
            owner.sendSystemMessage(Component.translatable("growth.dinomod." + now.getSerializedName(), dinosaur.getName()));
        }
    }

    /**
     * Whether it fits after growing by this factor. Steps away from walls for that, but only as far as it grows.
     * With a rider, in the air and under water it just waits, because it moves on anyway.
     */
    private boolean makeRoom(double factor) {
        AABB box = dinosaur.getBoundingBox();
        double width = box.getXsize() * factor;
        // Also while it lies on its side, or it could not get up again.
        double height = (dinosaur.isFree() ? box.getYsize() : Math.max(box.getYsize(), dinosaur.getType().getHeight() * dinosaur.getScale())) * factor;
        Vec3 bottom = box.getBottomCenter();
        AABB bigger = AABB.ofSize(bottom.add(0.0, height / 2.0, 0.0), width, height, width);
        if (dinosaur.level().noBlockCollision(dinosaur, bigger.deflate(TINY))) {
            return true;
        }
        if (dinosaur.isVehicle() || dinosaur.isFree()) {
            return false;
        }
        double reach = width - box.getXsize() + SLACK;
        Vec3 center = bigger.getCenter();
        Vec3 free = dinosaur.level().findFreePosition(dinosaur, Shapes.create(AABB.ofSize(center, reach, TINY, reach)), center, width, height, width).orElse(null);
        if (free == null) {
            return false;
        }
        dinosaur.setPos(free.x, dinosaur.getY(), free.z);
        return true;
    }

    /** Makes it younger or older. It stays as hurt, drugged, tired and hungry as it was. */
    public void set(float share) {
        pending = 0.0F;
        keepShares(() -> apply(share));
        if (!hasReached(GrowthStage.ADOLESCENT)) {
            dinosaur.ejectPassengers();
        }
        if (!hasReached(GrowthStage.JUVENILE)) {
            dinosaur.setTarget(null);
        }
    }

    /** Whatever changes its body, it stays as hurt, drugged, tired and hungry as it was. */
    void keepShares(Runnable change) {
        float health = dinosaur.getHealth() / dinosaur.getMaxHealth();
        float torpor = dinosaur.torpor().amount() / dinosaur.torpor().max();
        float stamina = dinosaur.stamina().amount() / dinosaur.stamina().max();
        float food = dinosaur.food().amount() / dinosaur.food().max();
        change.run();
        dinosaur.setHealth(health * dinosaur.getMaxHealth());
        dinosaur.torpor().set(torpor * dinosaur.torpor().max());
        dinosaur.stamina().fill(stamina);
        dinosaur.food().fill(food);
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
        dinosaur.dimorphism().apply();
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

    float size() {
        return part(dinosaur.newbornSize());
    }

    /** How fast it flies and dives compared to an adult. */
    float pace() {
        return Mth.sqrt(size());
    }

    /** What it has of an adult's strength. Everybody else asks {@link DinosaurEntity#strength}, where its sex counts as well. */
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
