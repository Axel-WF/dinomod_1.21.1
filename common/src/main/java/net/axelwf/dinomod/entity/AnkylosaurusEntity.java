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
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.GrazeGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.StrollGoal;
import net.axelwf.dinomod.entity.ai.TailFightGoal;
import net.axelwf.dinomod.entity.ai.WarnOffGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** A calm loner in armor. Slow, but quick to turn, and it hits with the club on its tail. Warns before it does. */
public class AnkylosaurusEntity extends DinosaurEntity {
    private static final float RUN_SPEED = 1.9F;
    /** How far in front of his centre his beak reaches the ground. */
    private static final double MOUTH_DISTANCE = 5.5;
    private static final HuntGoal.Reach MOUTH = new HuntGoal.Reach(4.5F, 6.5F);
    /** How high its club reaches, in blocks. */
    private static final float HIT_HEIGHT = 4.0F;
    /** When the club comes down after a spin and in a roar. */
    private static final int SPIN_IMPACT_TICK = 15;
    private static final int ROAR_IMPACT_TICK = 36;
    private static final Sound CLUB_IMPACT = new Sound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.5F, 0.6F);
    private static final int CLUB_DUST = 40;
    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("ankylosaurus", 2.75F, 5.0F, 3.0F, 700.0F, 160.0F, 16.0F, 120, new EggTraits(EggTraits.Size.MEDIUM, 60, 40.0F), 20, naturalColors(),
        new Physique(2.7F, 1.0F, 3.3F, 0.45F, 0.35F, 9.0F, 1.0F, 58.0F / 16.0F, 0.09F, 0.0F, 180, true, new Physique.Agility(10.0F, 2.0F, 0.02F, 0.04F)), sounds(),
        new Mount("torso", new Vector3f(0.0F, 80.0F, 0.0F), 1.3F, RUN_SPEED, new Mount.BiteArea(1.0F, 9.5F, 8.0F, HIT_HEIGHT, 2.0F), HIT_HEIGHT, 3.5F, 11.0F),
        Attacks.spins(new Mount.BiteArea(2.0F, 9.5F, 8.0F, HIT_HEIGHT, 2.0F)), null, null, null, null, false, hitRegions(), newborn(),
        Sexes.of(Look.SAME, Look.scaled(0.93).sizes(Map.of("tail_club", 0.72F))));

    private final int club = SPECIES.skeleton().index("tail_club");

    public AnkylosaurusEntity(EntityType<? extends AnkylosaurusEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    /** Newborns are nearly smooth. The spikes and the club grow with them. */
    private static NewbornShape.Parts newborn() {
        // His shoulders are lower than his hips, so his arms are a bit shorter than his legs to keep his back level.
        Map<String, Float> sizes = new HashMap<>(Map.of("head", 1.45F, "eye", 1.85F, "eyelid", 1.85F, "horn", 0.6F, "cheek", 0.75F,
            "neck_lower", 0.85F, "thigh", 0.8F, "arm", 0.787F, "tail_1", 0.75F, "tail_club", 0.55F));
        List.of("neck", "neck_side", "front_1", "front_2", "front_3", "middle_1", "middle_2", "middle_3", "middle_4", "rear_1", "rear_2", "rear_3", "rump")
            .forEach(spike -> sizes.put("armor_" + spike, 0.5F));
        List.of("tail_1", "tail_2", "tail_3", "tail_side_1", "tail_side_2", "tail_side_3").forEach(spike -> sizes.put("armor_" + spike, 0.45F));
        // The grown one already carries his head low. Without this a newborn would drag his through the grass.
        return new NewbornShape.Parts(sizes, Map.of(), 0.8F);
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.HOGLIN_STEP, 1.2F, 0.6F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.6F, 0.5F),
            new Sound(SoundEvents.HORSE_BREATHE, 1.5F, 0.4F),
            new Sound(SoundEvents.HOGLIN_ANGRY, 4.0F, 0.45F),
            new Sound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.5F, 0.4F),
            new Sound(SoundEvents.HORSE_EAT, 1.5F, 0.55F),
            new Sound(SoundEvents.HOGLIN_HURT, 3.0F, 0.45F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 4.0F, 0.4F),
            new Sound(SoundEvents.HOGLIN_AMBIENT, 3.0F, 0.45F),
            new Sound(SoundEvents.HOGLIN_AMBIENT, 2.5F, 0.55F));
    }

    private static ColorPalette naturalColors() {
        return new ColorPalette(List.of(
            // Upper coat
            List.of(natural(SAND, 10), natural(BROWN, 8), natural(OLIVE, 6), natural(GREY, 5), natural(MOSS, 4), natural(SLATE, 3), natural(CHARCOAL, 2), natural(WHITE, 1)),
            // Belly, lower face and inner legs
            List.of(natural(TAN, 10), natural(CREAM, 7), natural(SAND, 5), natural(GREY, 4), natural(WHITE, 1)),
            // Head shield and rings on the tail
            List.of(natural(RUST, 10), natural(UMBER, 7), natural(ORANGE, 4), natural(CRIMSON, 4), natural(CHARCOAL, 4), natural(TEAL, 1)),
            // Spikes, horns and club
            List.of(natural(BONE, 10), natural(IVORY, 6), natural(CREAM, 5), natural(GREY, 4), natural(SLATE, 2)),
            // Eyes
            List.of(natural(AMBER, 10), natural(YELLOW, 6), natural(GREEN, 2), natural(RED, 1)),
            // Beak and claws
            List.of(natural(CHARCOAL, 10), natural(SLATE, 6), natural(UMBER, 5), natural(BONE, 2))));
    }

    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "muzzle", "beak", "jaw").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("neck_upper", "neck_lower", "chest", "torso", "body", "back_front", "back_rear", "rump", "belly").forEach(bone -> regions.put(bone, HitRegion.BODY));
        List.of("tail_1", "tail_2", "tail_3", "tail_4", "tail_5", "tail_club").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        for (String side : List.of("left_", "right_")) {
            List.of("thigh", "shin", "metatarsus", "foot", "arm", "forearm", "hand").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 200.0)
            .add(Attributes.ARMOR, 10.0)
            .add(Attributes.ARMOR_TOUGHNESS, 8.0)
            .add(Attributes.MOVEMENT_SPEED, 0.2)
            .add(Attributes.ATTACK_DAMAGE, 20.0)
            .add(Attributes.ATTACK_KNOCKBACK, 3.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.STEP_HEIGHT, 2.0)
            .add(Attributes.SAFE_FALL_DISTANCE, 6.0)
            // He is too slow to go after anyone for long.
            .add(Attributes.FOLLOW_RANGE, 24.0);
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
        goalSelector.addGoal(6, new GrazeGoal(this, MOUTH_DISTANCE, false));
        goalSelector.addGoal(7, new StrollGoal(this, 1.0));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 20.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new WarnOffGoal(this, 6.0, 2.5));
    }

    @Override
    protected void onActionTick(DinosaurAction action, int tick) {
        if (action == DinosaurAction.SPIN && tick == SPIN_IMPACT_TICK || action == DinosaurAction.ROAR && tick == ROAR_IMPACT_TICK) {
            play(CLUB_IMPACT);
            if (level() instanceof ServerLevel serverLevel && !getBlockStateOn().isAir()) {
                Vec3 place = joint(club);
                serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn()), place.x, getY() + 0.2, place.z, CLUB_DUST, 0.8, 0.1, 0.8, 0.2);
            }
        }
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
