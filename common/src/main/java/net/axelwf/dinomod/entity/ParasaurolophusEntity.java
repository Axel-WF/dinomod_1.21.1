package net.axelwf.dinomod.entity;

import static net.axelwf.dinomod.entity.ColorPalette.natural;
import static net.axelwf.dinomod.entity.DinosaurColor.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.DinosaurSounds.Sound;
import net.axelwf.dinomod.entity.Sexes.Look;
import net.axelwf.dinomod.entity.ai.AlarmGoal;
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.GrazeGoal;
import net.axelwf.dinomod.entity.ai.HerdGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.StrollGoal;
import net.axelwf.dinomod.entity.ai.WorkGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.axelwf.dinomod.work.Job;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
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

/** A messenger, not a fighter. Runs from every hunter it notices and calls the whole herd along. A tame one warns its owner. */
public class ParasaurolophusEntity extends DinosaurEntity {
    /** Its normal scale. The model is bigger than the animal, so lengths that were picked in the world are divided by this. */
    private static final float SCALE = 0.7F;
    /** A bit faster than a Tyrannosaurus, and a lot slower than a Utahraptor. */
    private static final float RUN_SPEED = 2.43F;
    /** Which goat horn it sounds like. */
    private static final int CALL_VARIANT = 5;
    private static final float LOW_ATTACK_HEIGHT = 2.2F / SCALE;
    /** How far in front of his centre his bill reaches the ground. */
    private static final double MOUTH_DISTANCE = 4.0;
    private static final Job JOB = Job.digging("parasaurolophus", MOUTH_DISTANCE);
    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("parasaurolophus", 3.25F, 8.2F, 3.6F, 200.0F, 220.0F, 10.0F, 45, new EggTraits(EggTraits.Size.MEDIUM, 30, 40.0F), 12, naturalColors(),
        new Physique(1.7F, 1.0F, 3.4F, 0.3F, 0.35F, 4.0F / SCALE, 1.1F / SCALE, 60.0F / 16.0F, 0.1F, 0.0F, 100, false, new Physique.Agility(8.0F, 2.2F, 0.05F, 0.07F)), sounds(),
        new Mount("torso", new Vector3f(0.0F, 76.3F, 1.0F), 1.3F, RUN_SPEED,
            new Mount.BiteArea(0.6F / SCALE, 4.6F / SCALE, 3.5F / SCALE, 3.5F / SCALE, 1.5F / SCALE), LOW_ATTACK_HEIGHT, 2.8F, 7.5F / SCALE),
        Attacks.stomps(new Mount.BiteArea(1.5F / SCALE, 6.2F / SCALE, 5.0F / SCALE, 2.5F / SCALE, 1.5F / SCALE)), null, null, null, null, true, hitRegions(),
        // His shoulders are lower than his hips, so his arms are a bit shorter than his legs to keep his back level.
        new NewbornShape.Parts(Map.of("head", 1.4F, "eye", 1.75F, "eyelid", 1.75F, "crest_1", 1.2F, "crest_2", 1.0F, "crest_3", 0.55F,
            "neck_lower", 0.85F, "thigh", 0.8F, "arm", 0.762F, "tail_1", 0.75F)),
        Sexes.of(Look.SAME, Look.scaled(0.93).without("crest_4").sizes(Map.of("crest_3", 0.8F))));

    public ParasaurolophusEntity(EntityType<? extends ParasaurolophusEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.HOGLIN_STEP, 0.7F, 1.0F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.5F, 0.75F),
            new Sound(SoundEvents.HORSE_BREATHE, 1.0F, 0.7F),
            new Sound(SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(CALL_VARIANT).value(), 4.0F, 0.7F),
            new Sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 0.65F),
            new Sound(SoundEvents.HORSE_EAT, 1.0F, 0.8F),
            new Sound(SoundEvents.CAMEL_HURT, 2.0F, 0.6F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 2.5F, 0.6F),
            new Sound(SoundEvents.CAMEL_AMBIENT, 2.0F, 0.6F),
            new Sound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 3.0F, 1.2F));
    }

    private static ColorPalette naturalColors() {
        return new ColorPalette(List.of(
            // Upper coat
            List.of(natural(MOSS, 10), natural(FOREST, 7), natural(OLIVE, 7), natural(BROWN, 6), natural(SAND, 5), natural(SLATE, 4), natural(TEAL, 1), natural(WHITE, 1)),
            // Belly and lower face
            List.of(natural(CREAM, 10), natural(TAN, 7), natural(SAND, 5), natural(GREY, 3), natural(WHITE, 2)),
            // Back, stripes and spots
            List.of(natural(UMBER, 10), natural(RUST, 6), natural(SOOT, 6), natural(CHARCOAL, 5), natural(BROWN, 4), natural(CRIMSON, 1)),
            // Crest and comb
            List.of(natural(ORANGE, 10), natural(RUST, 7), natural(RED, 6), natural(GOLD, 4), natural(CRIMSON, 3), natural(TEAL, 2), natural(BLUE, 1)),
            // Eyes
            List.of(natural(AMBER, 10), natural(YELLOW, 6), natural(GREEN, 2), natural(RED, 1)),
            // Bill and hooves
            List.of(natural(CHARCOAL, 10), natural(SLATE, 6), natural(UMBER, 5), natural(BONE, 2))))
            .hers(4, ORANGE, CHESTNUT, RUST, WALNUT, RED, BROWN, GOLD, OLIVE, CRIMSON, UMBER, TEAL, SLATE, BLUE, GREY);
    }

    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "muzzle", "beak", "jaw").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("neck_upper", "neck_lower", "chest", "torso", "body", "rump").forEach(bone -> regions.put(bone, HitRegion.BODY));
        List.of("tail_1", "tail_2", "tail_3", "tail_4", "tail_5", "tail_6").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        // A hollow tube of bone. Hitting it hurts less than hitting the skull.
        List.of("crest_1", "crest_2", "crest_3", "crest_4", "crest_5", "crest_6").forEach(bone -> regions.put(bone, HitRegion.HORN));
        for (String side : List.of("left_", "right_")) {
            List.of("thigh", "shin", "metatarsus", "foot", "arm", "forearm", "hand").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.SCALE, SCALE)
            .add(Attributes.MAX_HEALTH, 90.0)
            .add(Attributes.MOVEMENT_SPEED, 0.2)
            .add(Attributes.ATTACK_DAMAGE, 5.0)
            .add(Attributes.ATTACK_KNOCKBACK, 1.2)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
            .add(Attributes.STEP_HEIGHT, 1.25)
            .add(Attributes.SAFE_FALL_DISTANCE, 6.0)
            .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new AlarmGoal(this));
        goalSelector.addGoal(2, new LeaveWaterGoal(this, 1.7));
        goalSelector.addGoal(3, new FleeGoal(this, RUN_SPEED));
        goalSelector.addGoal(4, new HuntGoal(this, RUN_SPEED, new HuntGoal.Reach(2.2F, 4.2F), new HuntGoal.Reach(2.2F, 4.2F), LOW_ATTACK_HEIGHT, 3.0F));
        goalSelector.addGoal(5, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(5, new GrazeGoal(this, MOUTH_DISTANCE, true));
        goalSelector.addGoal(5, new ScavengeGoal(this, 1.5, new HuntGoal.Reach(3.0F, 5.0F), true));
        goalSelector.addGoal(5, new ScavengeGoal(this, 1.5, new HuntGoal.Reach(3.0F, 5.0F), false));
        goalSelector.addGoal(6, new FollowGoal(this));
        goalSelector.addGoal(6, new WorkGoal(this, JOB));
        goalSelector.addGoal(7, new HerdGoal(this, 1.2));
        goalSelector.addGoal(8, new GrazeGoal(this, MOUTH_DISTANCE, false));
        goalSelector.addGoal(9, new StrollGoal(this, 1.0));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 24.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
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
    public Job job() {
        return JOB;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !isTame() && !isKnockedOut() && source.getEntity() instanceof LivingEntity attacker) {
            AlarmGoal.raise(this, attacker, DinosaurAction.WARN);
        }
        return hurt;
    }

    /** They all run away instead. */
    @Override
    public boolean defendsMates() {
        return false;
    }

    @Override
    public int getMaxHeadYRot() {
        return 55;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }
}
