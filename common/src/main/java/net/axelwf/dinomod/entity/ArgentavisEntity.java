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
import net.axelwf.dinomod.entity.ai.HuntPreyGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.SnatchGoal;
import net.axelwf.dinomod.entity.ai.SoarGoal;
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

/** A giant eagle. Soars above mountains, comes down on animals and carries them off in its claws. */
public class ArgentavisEntity extends DinosaurEntity {
    private static final float SCALE = 0.7F;
    private static final float RUN_SPEED = 2.06F;
    /** Targets that do not stand taller than this are bitten at the ground. A player does not. */
    private static final float LOW_BITE_HEIGHT = 2.0F / SCALE;
    private static final HuntGoal.Reach LUNGE = new HuntGoal.Reach(3.4F, 6.0F);
    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("argentavis", 2.29F, 4.86F, 2.86F, 300.0F, 180.0F, 8.0F, 75, new EggTraits(EggTraits.Size.MEDIUM, 45, 40.0F), 15, naturalColors(),
        new Physique(0.7F, 0.6F, 2.9F, 0.25F, 0.35F, 4.0F / SCALE, 1.0F / SCALE, 26.0F / 16.0F, 0.09F, 0.0F, 60, false, new Physique.Agility(9.0F, 2.5F, 0.05F, 0.08F)), sounds(),
        new Mount("chest", new Vector3f(0.0F, 63.5F, -16.0F), 1.3F, RUN_SPEED,
            new Mount.BiteArea(0.6F / SCALE, 5.0F / SCALE, 4.0F / SCALE, 3.5F / SCALE, 1.5F / SCALE), LOW_BITE_HEIGHT, 2.2F, 9.0F / SCALE), Attacks.BITES,
        null, new Flight(new FreeMotion(16.0F, 26.0F, 4.0F, 12.0F, 18.0F, 5.0F, 95.0F, 80.0F), 45.0F,
            new Flight.Slam(8.0F, 26.0F, 3.0F), new Sound(SoundEvents.PHANTOM_FLAP, 1.4F, 0.5F)), null, null, false, hitRegions(),
        new NewbornShape.Parts(Map.of("head", 1.4F, "eye", 1.6F, "eyelid", 1.6F, "neck_lower", 0.85F, "thigh", 0.85F, "arm", 0.7F, "tail_1", 0.6F)),
        Sexes.of(Look.SAME, Look.scaled(0.92).sizes(Map.of("mane", 0.8F))));

    private static final Grasp GRASP = new Grasp(1.7F, 2.9F, 2.0F, new Grasp.Claws(2.07F, 0.63F), null);

    public ArgentavisEntity(EntityType<? extends ArgentavisEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.POLAR_BEAR_STEP, 0.4F, 1.3F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.3F, 1.0F),
            new Sound(SoundEvents.HORSE_BREATHE, 0.6F, 1.1F),
            new Sound(SoundEvents.PHANTOM_AMBIENT, 4.0F, 1.5F),
            new Sound(SoundEvents.EVOKER_FANGS_ATTACK, 0.9F, 1.4F),
            new Sound(SoundEvents.GENERIC_EAT, 1.0F, 1.0F),
            new Sound(SoundEvents.PHANTOM_HURT, 2.0F, 1.1F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 1.5F, 0.9F),
            new Sound(SoundEvents.PARROT_AMBIENT, 1.5F, 0.5F));
    }

    private static ColorPalette naturalColors() {
        return new ColorPalette(List.of(
            // Coat
            List.of(natural(WALNUT, 10), natural(BROWN, 7), natural(UMBER, 5), natural(SOOT, 3), natural(RUST, 2), natural(GREY, 2), natural(WHITE, 1)),
            // Breast, and the bands under the wings
            List.of(natural(BROWN, 10), natural(TAN, 5), natural(SAND, 4), natural(CREAM, 3), natural(GREY, 2)),
            // Long feathers of wings and tail
            List.of(natural(CHARCOAL, 10), natural(SOOT, 7), natural(UMBER, 5), natural(SLATE, 3)),
            // Mane, and the edges of the feathers
            List.of(natural(SAND, 10), natural(GOLD, 6), natural(CREAM, 5), natural(WHITE, 4), natural(RUST, 1)),
            // Eyes
            List.of(natural(AMBER, 10), natural(YELLOW, 6), natural(ORANGE, 2)),
            // Beak and feet
            List.of(natural(HONEY, 10), natural(YELLOW, 6), natural(ORANGE, 3), natural(SLATE, 1))));
    }

    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "beak", "jaw").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("neck_upper", "neck_lower", "chest", "torso", "body").forEach(bone -> regions.put(bone, HitRegion.BODY));
        regions.put("tail_1", HitRegion.TAIL);
        for (String side : List.of("left_", "right_")) {
            List.of("thigh", "shin", "metatarsus", "foot").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
            List.of("arm", "forearm", "hand").forEach(bone -> regions.put(side + bone, HitRegion.WING));
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.SCALE, SCALE)
            .add(Attributes.MAX_HEALTH, 80.0)
            .add(Attributes.MOVEMENT_SPEED, 0.176)
            .add(Attributes.ATTACK_DAMAGE, 8.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
            .add(Attributes.STEP_HEIGHT, 1.25)
            .add(Attributes.SAFE_FALL_DISTANCE, 12.0)
            .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeaveWaterGoal(this, 1.7));
        goalSelector.addGoal(2, new FlyAwayGoal(this));
        goalSelector.addGoal(3, new FleeGoal(this, RUN_SPEED));
        goalSelector.addGoal(4, new SnatchGoal(this));
        goalSelector.addGoal(5, new HuntGoal(this, RUN_SPEED, LUNGE, new HuntGoal.Reach(2.6F, 4.8F), LOW_BITE_HEIGHT, 3.0F / SCALE));
        goalSelector.addGoal(6, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(6, new ScavengeGoal(this, 1.5, LUNGE, true));
        goalSelector.addGoal(6, new ScavengeGoal(this, 1.5, LUNGE, false));
        goalSelector.addGoal(7, new FlyAfterOwnerGoal(this));
        goalSelector.addGoal(8, new FollowGoal(this));
        goalSelector.addGoal(9, new SoarGoal(this, true));
        goalSelector.addGoal(10, new StrollGoal(this, 1.0));
        goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 24.0F));
        goalSelector.addGoal(12, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new HuntPreyGoal(this));
    }

    @Override
    public Grasp grasp() {
        return GRASP;
    }

    @Override
    public int getMaxHeadYRot() {
        return 75;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }
}
