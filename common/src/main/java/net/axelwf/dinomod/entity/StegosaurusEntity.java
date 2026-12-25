package net.axelwf.dinomod.entity;

import static net.axelwf.dinomod.entity.ColorPalette.natural;
import static net.axelwf.dinomod.entity.DinosaurColor.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.DinosaurSounds.Sound;
import net.axelwf.dinomod.entity.Sexes.Look;
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.GrazeGoal;
import net.axelwf.dinomod.entity.ai.HerdGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.JoinPackGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.StrollGoal;
import net.axelwf.dinomod.entity.ai.TailFightGoal;
import net.axelwf.dinomod.entity.ai.WarnOffGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/** A calm giant that lives in small groups. Its plates light up when it is annoyed, and arrows bounce off them. The spikes on its tail go through armor. */
public class StegosaurusEntity extends DinosaurEntity {
    private static final float RUN_SPEED = 1.77F;
    /** How far in front of its centre its beak reaches the ground. */
    private static final double MOUTH_DISTANCE = 6.4;
    private static final HuntGoal.Reach MOUTH = new HuntGoal.Reach(5.5F, 7.5F);
    /** How high its spikes reach, in blocks. */
    private static final float HIT_HEIGHT = 3.5F;
    private static final int SLOWED_TICKS = 60;
    private static final AttributeModifier PIERCED = new AttributeModifier(DinoMod.id("pierced"), -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    private static final int PLATES = 4;
    /** How much the plates glow when it is annoyed. */
    private static final float GLOW = 0.5F;
    private static final float LIGHT_UP_SPEED = 0.1F;
    private static final float CALM_DOWN_SPEED = 0.02F;
    /** How much of that comes and goes while it warns, and how fast. */
    private static final float PULSE = 0.8F;
    private static final float PULSE_SPEED = 0.7F;
    private static final float LEAN_SPEED = 0.1F;

    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("stegosaurus", 3.0F, 5.0F, 3.0F, 650.0F, 160.0F, 15.0F, 120, new EggTraits(EggTraits.Size.MEDIUM, 60, 40.0F), 20, naturalColors(),
        new Physique(2.4F, 1.0F, 4.9F, 0.35F, 0.35F, 10.0F, 1.0F, 68.0F / 16.0F, 0.1F, 0.0F, 200, true, new Physique.Agility(6.0F, 1.4F, 0.02F, 0.04F)), sounds(),
        new Mount("torso", new Vector3f(0.0F, 105.9F, 8.0F), 1.3F, RUN_SPEED, new Mount.BiteArea(1.0F, 9.5F, 9.0F, HIT_HEIGHT, 2.0F), HIT_HEIGHT, 3.5F, 13.0F),
        Attacks.spins(new Mount.BiteArea(2.0F, 9.5F, 9.0F, HIT_HEIGHT, 2.0F)), null, null, null, null, true, hitRegions(), newborn(),
        Sexes.of(Look.SAME, Look.scaled(0.93).sizes(smallPlates())));

    /** The two plates next to the rider, and how far they lean aside for him: in radians, on top of the animations. */
    private static final int FRONT_PLATE = SPECIES.skeleton().index("armor_plate_11");
    private static final int REAR_PLATE = SPECIES.skeleton().index("armor_plate_12");
    private static final Vector3f FRONT_LEAN = new Vector3f(-1.96F, -8.56F, 25.71F).mul(Mth.DEG_TO_RAD);
    private static final Vector3f REAR_LEAN = new Vector3f(-0.53F, 2.22F, -26.92F).mul(Mth.DEG_TO_RAD);

    private float alarm;
    private float alarmO;
    private float lean;
    private float leanO;

    public StegosaurusEntity(EntityType<? extends StegosaurusEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    /** Newborns have only stubs of plates and spikes. */
    private static NewbornShape.Parts newborn() {
        // Its shoulders are much lower than its hips, so its arms are a lot shorter than its legs to keep its back as it is.
        Map<String, Float> sizes = new HashMap<>(Map.of("head", 1.45F, "eye", 1.8F, "eyelid", 1.8F, "neck_lower", 0.85F, "thigh", 0.8F, "arm", 0.698F, "tail_1", 0.75F,
            "armor_spike_1", 0.45F, "armor_spike_2", 0.45F));
        for (int plate = 1; plate <= 17; plate++) {
            sizes.put("armor_plate_" + plate, 0.45F);
        }
        return new NewbornShape.Parts(sizes, Map.of(), 0.8F);
    }

    /** Of a female. The plates run along the middle of its back, so their names say no side. */
    private static Map<String, Float> smallPlates() {
        Map<String, Float> sizes = new HashMap<>(Map.of("armor_spike_1", 0.85F, "armor_spike_2", 0.85F));
        IntStream.rangeClosed(1, 17).forEach(plate -> sizes.put("armor_plate_" + plate, 0.78F));
        return sizes;
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.HOGLIN_STEP, 1.3F, 0.55F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.6F, 0.5F),
            new Sound(SoundEvents.HORSE_BREATHE, 1.5F, 0.45F),
            new Sound(SoundEvents.COW_AMBIENT, 4.0F, 0.5F),
            new Sound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.5F, 0.5F),
            new Sound(SoundEvents.HORSE_EAT, 1.5F, 0.6F),
            new Sound(SoundEvents.COW_HURT, 3.0F, 0.5F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 4.0F, 0.4F),
            new Sound(SoundEvents.COW_AMBIENT, 2.5F, 0.6F),
            new Sound(SoundEvents.COW_HURT, 2.5F, 0.55F));
    }

    private static ColorPalette naturalColors() {
        return new ColorPalette(List.of(
            // Upper coat
            List.of(natural(OLIVE, 10), natural(MOSS, 6), natural(SAND, 5), natural(BROWN, 5), natural(FOREST, 3), natural(GREY, 3), natural(SLATE, 2), natural(CHARCOAL, 1)),
            // Belly, lower face and inner legs
            List.of(natural(CREAM, 10), natural(TAN, 6), natural(SAND, 4), natural(GREY, 2), natural(WHITE, 1)),
            // Stripes, and the feet of the plates
            List.of(natural(SOOT, 10), natural(UMBER, 7), natural(CHARCOAL, 5), natural(RUST, 2)),
            // Plates
            List.of(natural(CORAL, 10), natural(ORANGE, 6), natural(RED, 4), natural(AMBER, 3), natural(CRIMSON, 3), natural(TEAL, 1), natural(YELLOW, 1)),
            // Eyes
            List.of(natural(AMBER, 10), natural(YELLOW, 5), natural(GREEN, 2)),
            // Beak, claws and spikes
            List.of(natural(BONE, 10), natural(IVORY, 5), natural(CREAM, 4), natural(SLATE, 2))))
            .hers(4, CORAL, CHESTNUT, ORANGE, TAN, RED, BROWN, AMBER, SAND, CRIMSON, WALNUT, TEAL, SLATE, YELLOW, CREAM);
    }

    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "muzzle", "jaw").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("neck_upper", "neck_lower", "chest", "torso", "body", "back_front", "back_mid", "back_top", "back_hips", "rump").forEach(bone -> regions.put(bone, HitRegion.BODY));
        List.of("tail_1", "tail_2", "tail_3", "tail_4", "tail_5", "tail_6").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        // Only the big ones. The small ones on the neck and tail would hardly catch an arrow.
        for (int plate = 8; plate <= 15; plate++) {
            regions.put("armor_plate_" + plate, HitRegion.PLATE);
        }
        for (String side : List.of("left_", "right_")) {
            List.of("thigh", "shin", "metatarsus", "foot", "arm", "forearm", "hand").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
            List.of("armor_spike_1", "armor_spike_2").forEach(bone -> regions.put(side + bone, HitRegion.TAIL));
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 190.0)
            .add(Attributes.ARMOR, 3.0)
            .add(Attributes.ARMOR_TOUGHNESS, 3.0)
            .add(Attributes.MOVEMENT_SPEED, 0.209)
            .add(Attributes.ATTACK_DAMAGE, 14.0)
            .add(Attributes.ATTACK_KNOCKBACK, 1.5)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.STEP_HEIGHT, 2.0)
            .add(Attributes.SAFE_FALL_DISTANCE, 6.0)
            // It is too slow to go after anyone for long.
            .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeaveWaterGoal(this, 1.5));
        goalSelector.addGoal(2, new FleeGoal(this, RUN_SPEED));
        goalSelector.addGoal(3, new TailFightGoal(this, RUN_SPEED, new HuntGoal.Reach(3.0F, 8.5F), HIT_HEIGHT));
        goalSelector.addGoal(4, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(4, new GrazeGoal(this, MOUTH_DISTANCE, true));
        goalSelector.addGoal(4, new ScavengeGoal(this, 1.3, MOUTH, true));
        goalSelector.addGoal(4, new ScavengeGoal(this, 1.3, MOUTH, false));
        goalSelector.addGoal(5, new FollowGoal(this));
        goalSelector.addGoal(6, new HerdGoal(this, 1.1));
        goalSelector.addGoal(7, new GrazeGoal(this, MOUTH_DISTANCE, false));
        goalSelector.addGoal(8, new StrollGoal(this, 1.0));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 20.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new JoinPackGoal(this));
        targetSelector.addGoal(5, new WarnOffGoal(this, 6.0, 2.5));
    }

    @Override
    public void tick() {
        leanO = lean;
        lean = Mth.approach(lean, isVehicle() ? 1.0F : 0.0F, LEAN_SPEED);
        alarmO = alarm;
        alarm = isAlarmed() ? Math.min(alarm + LIGHT_UP_SPEED, 1.0F) : Math.max(alarm - CALM_DOWN_SPEED, 0.0F);
        super.tick();
    }

    private boolean isAlarmed() {
        return isAlive() && !isKnockedOut() && (action() == DinosaurAction.WARN || action() == DinosaurAction.ROAR || action().isWhip() || isAggressive() || hurtTime > 0);
    }

    /** Blood shoots into its plates when it is annoyed. */
    @Override
    public float glow(int region, float partialTick) {
        if (region != PLATES) {
            return 0.0F;
        }
        float glow = Mth.lerp(partialTick, alarmO, alarm) * GLOW;
        return action() == DinosaurAction.WARN ? glow * (1.0F - PULSE * (0.5F + 0.5F * Mth.cos((actionTicks() + partialTick) * PULSE_SPEED))) : glow;
    }

    /** Makes room for its rider. */
    @Override
    protected void adjust(Pose pose, float partialTick) {
        float weight = Mth.lerp(partialTick, leanO, lean);
        if (weight > 0.0F) {
            weight = weight * weight * (3.0F - 2.0F * weight);
            pose.rotate(FRONT_PLATE, FRONT_LEAN.x * weight, FRONT_LEAN.y * weight, FRONT_LEAN.z * weight);
            pose.rotate(REAR_PLATE, REAR_LEAN.x * weight, REAR_LEAN.y * weight, REAR_LEAN.z * weight);
        }
    }

    /** Its spikes ignore half of the armor. */
    @Override
    public boolean doHurtTarget(Entity target) {
        if (!(target instanceof LivingEntity victim)) {
            return super.doHurtTarget(target);
        }
        pierce(victim, Attributes.ARMOR, true);
        pierce(victim, Attributes.ARMOR_TOUGHNESS, true);
        try {
            return super.doHurtTarget(target);
        } finally {
            pierce(victim, Attributes.ARMOR, false);
            pierce(victim, Attributes.ARMOR_TOUGHNESS, false);
        }
    }

    private static void pierce(LivingEntity victim, Holder<Attribute> protection, boolean pierced) {
        AttributeInstance instance = victim.getAttribute(protection);
        if (instance == null) {
            return;
        }
        if (pierced) {
            instance.addOrUpdateTransientModifier(PIERCED);
        } else {
            instance.removeModifier(PIERCED.id());
        }
    }

    @Override
    protected void afterStrike(LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOWED_TICKS, 1), this);
    }

    @Override
    public int getMaxHeadYRot() {
        return 40;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }
}
