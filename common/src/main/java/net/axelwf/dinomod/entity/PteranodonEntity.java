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
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FlyAfterOwnerGoal;
import net.axelwf.dinomod.entity.ai.FlyAwayGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.SoarGoal;
import net.axelwf.dinomod.entity.ai.StrollGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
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

/** A fish eater that flies, and walks on its folded wings. Wild ones escape from whatever hurts them, tame ones fight for their owner. */
public class PteranodonEntity extends DinosaurEntity {
    private static final float RUN_SPEED = 2.06F;
    /** Targets that do not stand taller than this are bitten at the ground. A player does not. */
    private static final float LOW_BITE_HEIGHT = 2.0F;
    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("pteranodon", 2.0F, 4.0F, 2.4F, 170.0F, 100.0F, 5.0F, 45, new EggTraits(EggTraits.Size.SMALL, 30, 60.0F), 10, naturalColors(),
        new Physique(1.2F, 0.5F, 1.2F, 0.2F, 0.35F, 4.0F, 1.0F, 23.0F / 16.0F, 0.09F, 0.0F, 40, false, new Physique.Agility(9.0F, 2.5F, 0.05F, 0.08F)), sounds(),
        new Mount("torso", new Vector3f(0.0F, 33.33F, 0.46F), 1.2F, RUN_SPEED,
            new Mount.BiteArea(0.6F, 6.0F, 4.0F, 3.5F, 1.5F), LOW_BITE_HEIGHT, 2.2F, 7.5F), Attacks.BITES,
        null, new Flight(new FreeMotion(14.0F, 24.0F, 4.0F, 14.0F, 20.0F, 8.0F, 130.0F, 110.0F), 40.0F,
            new Flight.Slam(6.0F, 20.0F, 3.0F), new Sound(SoundEvents.PHANTOM_FLAP, 1.0F, 0.75F)), null, null, false, hitRegions(),
        newborn(),
        Sexes.of(Look.scaled(1.05), Look.scaled(0.85).without("crest_tip").sizes(Map.of("crest", 0.6F))));

    public PteranodonEntity(EntityType<? extends PteranodonEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    private static NewbornShape.Parts newborn() {
        return new NewbornShape.Parts(Map.ofEntries(
            Map.entry("head", 1.5F), Map.entry("eye", 2.05F), Map.entry("eyelid", 2.05F), Map.entry("crest", 0.42F),
            // A short beak. Both halves shrink around the same place, so it still closes.
            Map.entry("snout", 0.88F), Map.entry("jaw_front", 0.88F), Map.entry("tongue", 0.88F),
            Map.entry("neck_lower", 0.85F), Map.entry("thigh", 0.8F),
            // He walks on his wings as well. They are longer than his legs, so they shrink less to keep his back level.
            Map.entry("arm", 0.844F), Map.entry("tail_1", 0.75F)));
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.POLAR_BEAR_STEP, 0.3F, 1.6F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.25F, 1.2F),
            new Sound(SoundEvents.HORSE_BREATHE, 0.5F, 1.3F),
            new Sound(SoundEvents.PHANTOM_DEATH, 3.0F, 0.7F),
            new Sound(SoundEvents.EVOKER_FANGS_ATTACK, 0.8F, 1.6F),
            new Sound(SoundEvents.GENERIC_EAT, 1.0F, 1.2F),
            new Sound(SoundEvents.PHANTOM_HURT, 2.0F, 0.6F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 1.2F, 1.0F),
            new Sound(SoundEvents.PHANTOM_AMBIENT, 2.0F, 0.7F));
    }

    private static ColorPalette naturalColors() {
        return new ColorPalette(List.of(
            // Upper coat
            List.of(natural(OLIVE, 10), natural(BROWN, 8), natural(SLATE, 6), natural(SAND, 5), natural(CHARCOAL, 4), natural(MOSS, 3), natural(WHITE, 1)),
            // Lower coat
            List.of(natural(CREAM, 10), natural(SAND, 7), natural(WHITE, 5), natural(GREY, 4)),
            // Markings
            List.of(natural(SOOT, 10), natural(UMBER, 8), natural(CHARCOAL, 7), natural(BROWN, 2)),
            // Wing skin
            List.of(natural(TAN, 10), natural(RUST, 7), natural(GREY, 5), natural(SLATE, 4), natural(CRIMSON, 1)),
            // Eyes
            List.of(natural(AMBER, 10), natural(YELLOW, 7), natural(RED, 2), natural(BLUE, 1)),
            // Crest
            List.of(natural(ORANGE, 10), natural(RED, 6), natural(GOLD, 6), natural(RUST, 5), natural(BLUE, 1))))
            .hers(6, ORANGE, CHESTNUT, RED, WALNUT, GOLD, TAN, RUST, UMBER, BLUE, SLATE);
    }

    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "snout", "beak", "jaw", "jaw_front").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("neck_upper", "neck_lower", "breast", "chest", "keel", "torso", "belly", "body").forEach(bone -> regions.put(bone, HitRegion.BODY));
        List.of("tail_1", "tail_2").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        for (String side : List.of("left_", "right_")) {
            List.of("thigh", "shin", "metatarsus", "foot").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
            List.of("arm", "forearm", "hand", "finger_1", "finger_2", "finger_3").forEach(bone -> regions.put(side + bone, HitRegion.WING));
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 40.0)
            .add(Attributes.MOVEMENT_SPEED, 0.205)
            .add(Attributes.ATTACK_DAMAGE, 5.0)
            .add(Attributes.STEP_HEIGHT, 1.25)
            .add(Attributes.SAFE_FALL_DISTANCE, 10.0)
            .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeaveWaterGoal(this, 1.7));
        goalSelector.addGoal(2, new FlyAwayGoal(this));
        goalSelector.addGoal(3, new FleeGoal(this, RUN_SPEED));
        goalSelector.addGoal(4, new HuntGoal(this, RUN_SPEED, new HuntGoal.Reach(3.2F, 5.8F), new HuntGoal.Reach(2.2F, 4.4F), LOW_BITE_HEIGHT, 3.0F));
        goalSelector.addGoal(5, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(5, new ScavengeGoal(this, 1.5, new HuntGoal.Reach(3.2F, 5.8F), true));
        goalSelector.addGoal(5, new ScavengeGoal(this, 1.5, new HuntGoal.Reach(3.2F, 5.8F), false));
        goalSelector.addGoal(6, new FlyAfterOwnerGoal(this));
        goalSelector.addGoal(7, new FollowGoal(this));
        goalSelector.addGoal(8, new SoarGoal(this, false));
        goalSelector.addGoal(9, new StrollGoal(this, 1.0));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 16.0F));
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
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !isTame() && !isKnockedOut() && source.getEntity() instanceof LivingEntity attacker) {
            fleeFrom(attacker);
        }
        return hurt;
    }

    @Override
    public int getMaxHeadYRot() {
        return 70;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }
}
