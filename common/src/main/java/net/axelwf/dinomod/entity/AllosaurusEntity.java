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
import net.axelwf.dinomod.entity.ai.AttackOnSightGoal;
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.HerdGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.HuntPreyGoal;
import net.axelwf.dinomod.entity.ai.JoinPackGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.PackHuntGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.StrollGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.minecraft.sounds.SoundEvents;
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

/** Hunts big prey in small packs. Swings its upper jaw like an axe, and what it bites keeps bleeding. */
public class AllosaurusEntity extends DinosaurEntity {
    private static final float RUN_SPEED = 2.08F;
    /** Targets that do not stand taller than this are bitten at the ground. */
    private static final float LOW_BITE_HEIGHT = 2.5F;
    private static final HuntGoal.Reach LUNGE = new HuntGoal.Reach(5.5F, 9.8F);
    /** How far from its prey it circles while others bite. */
    private static final double RING = 15.0;
    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("allosaurus", 4.75F, 9.0F, 6.0F, 450.0F, 190.0F, 12.0F, 90, new EggTraits(EggTraits.Size.MEDIUM, 45, 40.0F), 18, naturalColors(),
        new Physique(1.0F, 1.1F, 2.4F, 0.45F, 0.45F, 10.0F, 1.0F, 68.0F / 16.0F, 0.12F, 0.0F, 140, true, new Physique.Agility(8.0F, 2.2F, 0.04F, 0.065F)), sounds(),
        new Mount("torso", new Vector3f(0.0F, 90.0F, -18.0F), 1.2F, RUN_SPEED,
            new Mount.BiteArea(1.2F, 9.8F, 6.0F, 6.5F, 2.0F), LOW_BITE_HEIGHT, 3.0F, 11.0F), Attacks.BITES, null, null, null, null, true, hitRegions(),
        new NewbornShape.Parts(Map.of("head", 1.4F, "eye", 1.75F, "eyelid", 1.75F, "horn", 0.6F, "neck_lower", 0.85F, "thigh", 0.8F, "arm", 0.8F, "tail_1", 0.75F)),
        Sexes.of(Look.SAME, Look.scaled(0.95).sizes(Map.of("horn", 0.65F))));

    public AllosaurusEntity(EntityType<? extends AllosaurusEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.POLAR_BEAR_STEP, 1.0F, 0.7F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.5F, 0.7F),
            new Sound(SoundEvents.HORSE_BREATHE, 1.1F, 0.7F),
            new Sound(SoundEvents.RAVAGER_ROAR, 3.5F, 1.2F),
            new Sound(SoundEvents.EVOKER_FANGS_ATTACK, 1.5F, 0.8F),
            new Sound(SoundEvents.GENERIC_EAT, 1.2F, 0.75F),
            new Sound(SoundEvents.RAVAGER_STUNNED, 2.5F, 0.95F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 3.0F, 0.6F),
            new Sound(SoundEvents.RAVAGER_AMBIENT, 2.5F, 1.0F));
    }

    private static ColorPalette naturalColors() {
        return new ColorPalette(List.of(
            // Upper coat
            List.of(natural(DUNE, 10), natural(SAND, 6), natural(TAN, 5), natural(BROWN, 5), natural(OLIVE, 4), natural(GREY, 3), natural(SLATE, 2), natural(CHARCOAL, 1)),
            // Lower coat, and the light rings at the end of the tail
            List.of(natural(ASH, 10), natural(CREAM, 7), natural(WHITE, 4), natural(TAN, 2)),
            // Stripes
            List.of(natural(CHARCOAL, 10), natural(SOOT, 7), natural(UMBER, 6), natural(RUST, 2), natural(BLACK, 2)),
            // Horns over the eyes
            List.of(natural(RUST, 10), natural(CRIMSON, 5), natural(ORANGE, 4), natural(UMBER, 3), natural(TEAL, 1), natural(GOLD, 1)),
            // Eyes
            List.of(natural(AMBER, 10), natural(YELLOW, 6), natural(GREEN, 2), natural(RED, 1)),
            // Claws and teeth
            List.of(natural(CHARCOAL, 10), natural(SLATE, 5), natural(BONE, 5), natural(IVORY, 3))))
            .hers(4, RUST, BROWN, CRIMSON, WALNUT, ORANGE, TAN, UMBER, UMBER, TEAL, SLATE, GOLD, SAND);
    }

    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "jaw").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("neck_upper", "neck_lower", "chest", "torso", "body").forEach(bone -> regions.put(bone, HitRegion.BODY));
        List.of("tail_1", "tail_2", "tail_3", "tail_4", "tail_5", "tail_6", "tail_7").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        for (String side : List.of("left_", "right_")) {
            List.of("thigh", "shin", "metatarsus", "foot").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 120.0)
            .add(Attributes.MOVEMENT_SPEED, 0.2455)
            .add(Attributes.ATTACK_DAMAGE, 10.0)
            .add(Attributes.ATTACK_KNOCKBACK, 0.8)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
            .add(Attributes.STEP_HEIGHT, 2.0)
            .add(Attributes.SAFE_FALL_DISTANCE, 7.0)
            .add(Attributes.FOLLOW_RANGE, 56.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeaveWaterGoal(this, 1.6));
        goalSelector.addGoal(2, new FleeGoal(this, RUN_SPEED));
        goalSelector.addGoal(3, new PackHuntGoal(this, RUN_SPEED, LUNGE, new HuntGoal.Reach(4.5F, 8.0F), LOW_BITE_HEIGHT, 5.5F, RING));
        goalSelector.addGoal(4, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(4, new ScavengeGoal(this, 1.4, LUNGE, true));
        goalSelector.addGoal(4, new ScavengeGoal(this, 1.4, LUNGE, false));
        goalSelector.addGoal(5, new FollowGoal(this));
        goalSelector.addGoal(6, new HerdGoal(this, 1.15));
        goalSelector.addGoal(7, new StrollGoal(this, 1.0));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 28.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new JoinPackGoal(this));
        targetSelector.addGoal(5, new AttackOnSightGoal(this, 24.0));
        targetSelector.addGoal(6, new HuntPreyGoal(this));
    }

    /** The young ones bite, but not deep enough for that. */
    @Override
    protected void afterStrike(LivingEntity target) {
        if (growth().hasReached(GrowthStage.ADOLESCENT)) {
            Bleeding.wound(target, this);
        }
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
