package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.entity.ai.BreatheGoal;
import static java.util.Map.entry;
import static net.axelwf.dinomod.entity.ColorPalette.look;
import static net.axelwf.dinomod.entity.ColorPalette.natural;
import static net.axelwf.dinomod.entity.DinosaurColor.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.entity.DinosaurSounds.Sound;
import net.axelwf.dinomod.entity.Sexes.Look;
import net.axelwf.dinomod.entity.ai.AlarmGoal;
import net.axelwf.dinomod.entity.ai.FloatInPlaceGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.LeapTogetherGoal;
import net.axelwf.dinomod.entity.ai.LostGoal;
import net.axelwf.dinomod.entity.ai.PlayGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.SeaHuntGoal;
import net.axelwf.dinomod.entity.ai.ShoalGoal;
import net.axelwf.dinomod.entity.ai.SwimAfterOwnerGoal;
import net.axelwf.dinomod.entity.ai.SwimAwayGoal;
import net.axelwf.dinomod.entity.ai.SwimForFoodGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/** The dolphin of its time, and the first mount for the sea. Its group leaps out of the water, hurts nobody, and lets the young eat from a hand. */
public class IchthyosaurusEntity extends DinosaurEntity {
    /** The model is bigger than the animal, so lengths that were picked in the world are divided by this. */
    private static final float SCALE = 0.7F;
    /** How long it lasts out of the water before that starts to kill it, in ticks. */
    private static final int BREATH = 600;
    /** How close somebody may rush in before the whole group flees, in blocks. Nobody else worries them. */
    private static final AlarmGoal.Shyness SHYNESS = new AlarmGoal.Shyness(5.0, 0.0, 0.0);
    /** The clicks after its whistle, in ticks. */
    private static final List<Integer> CLICKS = List.of(22, 32, 41);
    private static final Sound CLICK = new Sound(SoundEvents.DOLPHIN_AMBIENT_WATER, 1.6F, 0.9F);
    private static final Mammal YOUNG = new Mammal(5, 12 * 20, 2, new Sound(SoundEvents.DOLPHIN_AMBIENT, 1.2F, 1.2F), new Gestation(30, 0.2F)).trusting();
    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("ichthyosaurus", 0.0F, 0.0F, 5.5F / SCALE, 280.0F, 260.0F, 8.0F, 60, YOUNG, naturalColors(),
        new Physique(1.0F, 0.0F, 1.7F, 0.3F, 0.45F, 4.0F / SCALE, 1.0F, 1.7F, 0.1F, 0.0F, 70, false, new Physique.Agility(7.0F, 1.6F, 0.04F, 0.06F)), sounds(),
        new Mount("torso", new Vector3f(0.0F, 34.0F, -5.0F), 0.0F, 0.0F, new Mount.BiteArea(1.0F, 6.4F, 3.4F, 3.0F, 1.0F), 0.0F, 1.6F, 8.0F), Attacks.NIPS, null, null,
        new Dive(new FreeMotion(7.0F, 13.0F, 1.5F, 7.0F, 9.0F, 2.5F, 95.0F, 80.0F), 5.5F / SCALE, 0.35F, 1.2F, 3.65F, 2.8F, 0.0F, 1.0F, true, 8.0F), null, true, hitRegions(),
        new NewbornShape.Parts(
            Map.ofEntries(entry("neck_lower", 1.08F), entry("neck_lower_top", 1.0F), entry("neck_lower_low", 1.0F), entry("neck_upper", 1.0F), entry("head", 1.55F), entry("skull_top", 1.2F),
                entry("baby_brow", 1.75F), entry("baby_cheek", 1.75F), entry("muzzle", 0.96F), entry("snout", 1.0F), entry("jaw", 0.98F), entry("jaw_rear", 1.3F), entry("eye", 1.7F), entry("eyelid", 1.5F),
                entry("chest_low", 1.1F), entry("torso_low", 1.14F), entry("body_low", 1.1F), entry("tail_1", 0.88F), entry("tail_2", 0.76F), entry("tail_3", 0.64F), entry("tail_4", 0.56F),
                entry("tail_fin_upper", 0.6F), entry("tail_fin_lower", 0.54F), entry("dorsal_fin", 0.62F), entry("pectoral", 0.8F), entry("pelvic", 0.62F)),
            Map.of("snout", -0.9F, "skull_top", 1.4F, "chest_low", 1.0F, "torso_low", 1.5F, "body_low", 1.2F)),
        // The fins of the males are higher.
        Sexes.of(Look.SAME.sizes(Map.of("dorsal_fin", 1.45F, "tail_fin_upper", 1.25F)), Look.SAME));

    public IchthyosaurusEntity(EntityType<? extends IchthyosaurusEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.GUARDIAN_FLOP, 1.6F, 0.8F),
            new Sound(SoundEvents.DOLPHIN_SWIM, 0.7F, 0.8F),
            new Sound(SoundEvents.HORSE_BREATHE, 0.9F, 0.8F),
            new Sound(SoundEvents.DOLPHIN_PLAY, 2.5F, 0.75F),
            new Sound(SoundEvents.DOLPHIN_ATTACK, 1.2F, 0.7F),
            new Sound(SoundEvents.DOLPHIN_EAT, 1.2F, 0.8F),
            new Sound(SoundEvents.DOLPHIN_DEATH, 1.6F, 0.7F),
            new Sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.2F, 0.8F),
            new Sound(SoundEvents.DOLPHIN_AMBIENT, 1.6F, 0.75F));
    }

    /** Always as a set. In this order: coat, belly, dark back, stripe and edges of the fins, eyes. The last region is not on it. */
    private static ColorPalette naturalColors() {
        return ColorPalette.oneOf(List.of(
            natural(look(TEAL, WHITE, ABYSS, ICE, AMBER, IVORY), 10),
            natural(look(ABYSS, WHITE, NAVY, ICE, AMBER, IVORY), 7),
            natural(look(STEEL, WHITE, ABYSS, ICE, AMBER, IVORY), 5),
            natural(look(SLATE, ASH, NAVY, ICE, HONEY, IVORY), 3),
            natural(look(TEAL, CREAM, NAVY, IVORY, AMBER, IVORY), 3),
            natural(look(ROSE, WHITE, PINK, IVORY, AMBER, IVORY), 1)));
    }

    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "muzzle", "jaw").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        for (String part : List.of("neck_lower", "chest", "torso", "body")) {
            List.of(part, part + "_top", part + "_low", "right_" + part + "_side", "left_" + part + "_side").forEach(bone -> regions.put(bone, HitRegion.BODY));
        }
        List.of("neck_upper", "dorsal_fin").forEach(bone -> regions.put(bone, HitRegion.BODY));
        IntStream.rangeClosed(1, 5).forEach(i -> regions.put("tail_" + i, HitRegion.TAIL));
        List.of("tail_fin_upper", "tail_fin_upper_2", "tail_fin_lower", "tail_fin_lower_2").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        for (String side : List.of("left_", "right_")) {
            List.of("pectoral", "pectoral_2", "pectoral_3", "pelvic", "pelvic_2").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.SCALE, SCALE)
            .add(Attributes.MAX_HEALTH, 70.0)
            .add(Attributes.MOVEMENT_SPEED, 0.2)
            .add(Attributes.ATTACK_DAMAGE, 7.0)
            .add(Attributes.ATTACK_KNOCKBACK, 0.5)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
            .add(Attributes.STEP_HEIGHT, 1.0)
            .add(Attributes.SAFE_FALL_DISTANCE, 12.0)
            .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new SwimAwayGoal(this));
        goalSelector.addGoal(1, new AlarmGoal(this, () -> true, SHYNESS));
        goalSelector.addGoal(2, new SeaHuntGoal(this, new HuntGoal.Reach(3.4F, 6.0F), new HuntGoal.Reach(2.4F, 4.4F)));
        goalSelector.addGoal(3, new FloatInPlaceGoal(this));
        goalSelector.addGoal(3, new SwimForFoodGoal(this));
        goalSelector.addGoal(4, new ScavengeGoal(this, 1.0, new HuntGoal.Reach(0.0F, 5.0F), false));
        goalSelector.addGoal(4, new SwimAfterOwnerGoal(this));
        goalSelector.addGoal(5, new LostGoal(this));
        goalSelector.addGoal(5, new PlayGoal(this, DinosaurAction.LEAP));
        goalSelector.addGoal(6, new LeapTogetherGoal(this));
        // They breathe air. In the open sea that is not shown.
        goalSelector.addGoal(6, new BreatheGoal(this, true));
        goalSelector.addGoal(7, new ShoalGoal(this, false, false));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return isTame() && super.canUse();
            }
        });
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !isTame() && !isKnockedOut() && source.getEntity() instanceof LivingEntity attacker) {
            AlarmGoal.raise(this, attacker, DinosaurAction.WARN);
        }
        return hurt;
    }

    /** They all get away together instead. */
    @Override
    public boolean defendsMates() {
        return false;
    }

    @Override
    protected void onActionTick(DinosaurAction action, int tick) {
        if (action == DinosaurAction.ROAR && CLICKS.contains(tick)) {
            play(CLICK);
        }
    }

    @Override
    protected float newbornSize() {
        return 0.28F;
    }

    @Override
    public int getMaxAirSupply() {
        return BREATH;
    }

    @Override
    public int getMaxHeadYRot() {
        return 30;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }
}
