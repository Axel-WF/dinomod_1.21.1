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
import net.axelwf.dinomod.entity.ai.ChargeGoal;
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.GrazeGoal;
import net.axelwf.dinomod.entity.ai.HerdGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.JoinPackGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.StrollGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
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

/** A tank with a temper. Leaves everyone alone until somebody hurts it or its herd. */
public class TriceratopsEntity extends DinosaurEntity {
    private static final float RUN_SPEED = 1.83F;
    /** What a running uppercut still reaches, in blocks. */
    private static final float LOW_ATTACK_HEIGHT = 5.0F;
    /** How far in front of his centre his beak reaches the ground. */
    private static final double MOUTH_DISTANCE = 6.0;
    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("triceratops", 4.0F, 6.0F, 4.0F, 800.0F, 180.0F, 16.0F, 120, new EggTraits(EggTraits.Size.MEDIUM, 60, 40.0F), 25, naturalColors(),
        new Physique(2.2F, 1.0F, 5.0F, 0.5F, 0.5F, 11.0F, 1.0F, 82.0F / 16.0F, 0.11F, 0.0F, 200, true, new Physique.Agility(5.0F, 1.2F, 0.025F, 0.04F)), sounds(),
        new Mount("torso", new Vector3f(0.0F, 113.0F, -2.0F), 1.2F, RUN_SPEED,
            new Mount.BiteArea(1.5F, 10.5F, 6.5F, 9.0F, 2.0F), LOW_ATTACK_HEIGHT, 3.5F, 13.0F), Attacks.UPPERCUTS, null, null, null,
        new Charge(9.0F, 14.0F, 3.0F, 2.2F, 5.0F, 30.0F, 7.5F), true, hitRegions(),
        // His shoulders are lower than his hips, so his arms are a bit shorter than his legs to keep his back level.
        new NewbornShape.Parts(Map.of("head", 1.25F, "eye", 1.6F, "eyelid", 1.6F, "frill", 0.75F, "horn", 0.35F, "nose_horn", 0.5F,
            "neck_lower", 0.85F, "thigh", 0.8F, "arm", 0.782F, "tail_1", 0.75F)),
        Sexes.of(Look.SAME, Look.scaled(0.92).sizes(Map.of("horn", 0.65F, "nose_horn", 0.8F, "frill", 0.88F))));

    public TriceratopsEntity(EntityType<? extends TriceratopsEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.HOGLIN_STEP, 1.5F, 0.55F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.6F, 0.5F),
            new Sound(SoundEvents.HORSE_BREATHE, 1.5F, 0.45F),
            new Sound(SoundEvents.RAVAGER_ROAR, 4.0F, 0.6F),
            new Sound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.45F),
            new Sound(SoundEvents.HORSE_EAT, 1.5F, 0.6F),
            new Sound(SoundEvents.RAVAGER_STUNNED, 3.0F, 0.5F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 4.0F, 0.4F),
            new Sound(SoundEvents.RAVAGER_AMBIENT, 3.0F, 0.5F));
    }

    private static ColorPalette naturalColors() {
        return new ColorPalette(List.of(
            // Upper coat
            List.of(natural(BROWN, 10), natural(OLIVE, 8), natural(SAND, 6), natural(SLATE, 5), natural(UMBER, 4), natural(MOSS, 4), natural(CHARCOAL, 2), natural(WHITE, 1)),
            // Belly, face and lower legs
            List.of(natural(CREAM, 10), natural(TAN, 8), natural(SAND, 5), natural(GREY, 4), natural(WHITE, 2)),
            // Spots
            List.of(natural(UMBER, 10), natural(RUST, 7), natural(SOOT, 6), natural(CHARCOAL, 4), natural(CREAM, 3), natural(ORANGE, 1)),
            // Front of the frill
            List.of(natural(RUST, 10), natural(ORANGE, 8), natural(AMBER, 5), natural(CRIMSON, 4), natural(TEAL, 2), natural(YELLOW, 2), natural(RED, 1), natural(BLUE, 1)),
            // Eyes
            List.of(natural(AMBER, 10), natural(YELLOW, 5), natural(GREEN, 2), natural(RED, 1)),
            // Horns, beak and claws
            List.of(natural(BONE, 10), natural(SLATE, 6), natural(CHARCOAL, 5), natural(UMBER, 3), natural(IVORY, 3))))
            .hers(4, RUST, TAN, ORANGE, SAND, AMBER, DUNE, CRIMSON, BROWN, TEAL, GREY, YELLOW, CREAM, RED, CHESTNUT, BLUE, SLATE);
    }

    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "snout", "beak", "jaw").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("neck_upper", "neck_lower", "chest", "torso", "body", "back_front", "back_rear").forEach(bone -> regions.put(bone, HitRegion.BODY));
        List.of("tail_1", "tail_2", "tail_3", "tail_4", "tail_5").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        regions.put("frill", HitRegion.FRILL);
        for (String side : List.of("left_", "right_")) {
            List.of("thigh", "shin", "metatarsus", "foot", "arm", "forearm", "hand").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
            List.of("frill", "frill_edge").forEach(bone -> regions.put(side + bone, HitRegion.FRILL));
            List.of("horn", "horn_middle", "horn_end").forEach(bone -> regions.put(side + bone, HitRegion.HORN));
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 220.0)
            .add(Attributes.MOVEMENT_SPEED, 0.23)
            .add(Attributes.ATTACK_DAMAGE, 18.0)
            .add(Attributes.ATTACK_KNOCKBACK, 1.5)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.STEP_HEIGHT, 3.0)
            .add(Attributes.SAFE_FALL_DISTANCE, 8.0)
            .add(Attributes.FOLLOW_RANGE, 56.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeaveWaterGoal(this, 1.5));
        goalSelector.addGoal(2, new FleeGoal(this, RUN_SPEED));
        goalSelector.addGoal(3, new ChargeGoal(this, RUN_SPEED, new HuntGoal.Reach(6.0F, 10.0F), new HuntGoal.Reach(4.5F, 8.5F), LOW_ATTACK_HEIGHT, 8.0F));
        goalSelector.addGoal(4, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(4, new GrazeGoal(this, MOUTH_DISTANCE, true));
        goalSelector.addGoal(4, new ScavengeGoal(this, 1.3, new HuntGoal.Reach(5.0F, 7.0F), true));
        goalSelector.addGoal(4, new ScavengeGoal(this, 1.3, new HuntGoal.Reach(5.0F, 7.0F), false));
        goalSelector.addGoal(5, new FollowGoal(this));
        goalSelector.addGoal(6, new HerdGoal(this, 1.1));
        goalSelector.addGoal(7, new GrazeGoal(this, MOUTH_DISTANCE, false));
        goalSelector.addGoal(8, new StrollGoal(this, 1.0));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 24.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new JoinPackGoal(this));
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
