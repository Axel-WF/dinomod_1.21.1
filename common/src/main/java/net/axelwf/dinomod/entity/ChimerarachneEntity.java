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
import net.axelwf.dinomod.entity.ai.FeelStepsGoal;
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.HuntPreyGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.LurkGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.SnareGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.axelwf.dinomod.entity.projectile.SilkBall;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** A spider with a whip for a tail. Stays in the dark, feels steps instead of looking around, and slows its prey down with silk before it bites. */
public class ChimerarachneEntity extends DinosaurEntity {
    private static final float SCALE = 0.7F;
    private static final float RUN_SPEED = 2.0F;
    /** Targets that do not stand taller than this are bitten at the ground. A player does. */
    private static final float LOW_BITE_HEIGHT = 1.2F / SCALE;
    private static final HuntGoal.Reach LUNGE = new HuntGoal.Reach(1.5F, 3.5F);
    private static final int EYES = 5;
    /** They shine in the dark while it is awake. */
    private static final float GLOW = 0.8F;
    /** When the silk leaves its body: with the abdomen bent over its back, and with somebody sitting there. */
    private static final int SILK_TICK = 10;
    private static final int SILK_RUN_TICK = 8;
    /** Ticks between two shots of a rider. */
    private static final int SILK_INTERVAL = 40;
    private static final double SILK_RANGE = 32.0;

    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("chimerarachne", 2.5F, 4.0F, 2.5F, 180.0F, 140.0F, 5.0F, 45, new EggTraits(EggTraits.Size.SMALL, 30, 45.0F), 10, naturalColors(),
        new Physique(2.4F, 1.5F, 1.2F, 0.2F, 0.35F, 4.0F / SCALE, 0.7F / SCALE, 20.0F / 16.0F, 0.09F, 2.5F / SCALE, 40, false, new Physique.Agility(12.0F, 4.0F, 0.08F, 0.12F)), sounds(),
        new Mount("body", new Vector3f(0.0F, 22.71F, 2.5F), 1.3F, RUN_SPEED,
            new Mount.BiteArea(0.4F / SCALE, 3.2F / SCALE, 3.0F / SCALE, 2.5F / SCALE, 1.5F / SCALE), LOW_BITE_HEIGHT, 2.8F, 6.0F / SCALE), Attacks.BITES,
        // Too light to hold anything down, so it bites once and lets go.
        new Pounce(3.0F / SCALE, 9.0F / SCALE, 3.0F / SCALE, 5.0F, 1.2F), null, null, null, false, hitRegions(), newborn(),
        Sexes.of(Look.scaled(0.85).sizes(Map.of("palp", 1.25F)), Look.SAME));

    private static final int LEFT_SPINNERET = SPECIES.skeleton().index("left_spinneret_1");
    private static final int RIGHT_SPINNERET = SPECIES.skeleton().index("right_spinneret_1");

    private int silkReadyAt;

    public ChimerarachneEntity(EntityType<? extends ChimerarachneEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    private static NewbornShape.Parts newborn() {
        Map<String, Float> sizes = new HashMap<>(Map.of("head", 1.4F, "eye_1", 1.9F, "eye_2", 1.9F, "eye_3", 1.9F, "fang", 0.75F, "palp", 0.8F, "abdomen_1", 1.1F, "tail_1", 0.6F));
        for (int leg = 1; leg <= 4; leg++) {
            sizes.put("leg_" + leg, 0.85F);
        }
        return new NewbornShape.Parts(sizes);
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.SPIDER_STEP, 0.4F, 0.7F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.3F, 1.1F),
            new Sound(SoundEvents.SPIDER_AMBIENT, 0.3F, 0.5F),
            new Sound(SoundEvents.SPIDER_AMBIENT, 2.5F, 0.45F),
            new Sound(SoundEvents.EVOKER_FANGS_ATTACK, 0.8F, 1.6F),
            new Sound(SoundEvents.GENERIC_EAT, 0.8F, 1.3F),
            new Sound(SoundEvents.SPIDER_DEATH, 1.5F, 0.6F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 0.8F, 1.3F),
            new Sound(SoundEvents.SPIDER_AMBIENT, 1.5F, 0.7F));
    }

    /** Dark grey, blue-green in one of four, and seldom amber. */
    private static ColorPalette naturalColors() {
        return ColorPalette.oneOf(List.of(
            natural(look(BASALT, SLATE, BLACK, SLATE), 70),
            natural(look(ABYSS, SLATE, BLACK, FOREST), 25),
            natural(look(SAND, OLIVE, UMBER, BONE), 5)));
    }

    /** Armor, underside, pattern, bands, eyes, and fangs with claws. */
    private static ColorPalette look(DinosaurColor armor, DinosaurColor underside, DinosaurColor pattern, DinosaurColor bands) {
        return new ColorPalette(List.of(
            List.of(natural(armor, 1)), List.of(natural(underside, 1)), List.of(natural(pattern, 1)), List.of(natural(bands, 1)),
            List.of(natural(ICE, 19), natural(RED, 1)),
            List.of(natural(SLATE, 1))));
    }

    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "left_fang", "right_fang", "left_fang_tip", "right_fang_tip").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("body", "abdomen_2", "abdomen_4").forEach(bone -> regions.put(bone, HitRegion.BODY));
        List.of("tail_2", "tail_4", "tail_6", "tail_8").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        for (String side : List.of("left_leg_", "right_leg_")) {
            for (int leg = 1; leg <= 4; leg++) {
                regions.put(side + leg, HitRegion.LEG);
                regions.put(side + leg + "_shin", HitRegion.LEG);
            }
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.SCALE, SCALE)
            .add(Attributes.MAX_HEALTH, 50.0)
            .add(Attributes.ARMOR, 4.0)
            .add(Attributes.MOVEMENT_SPEED, 0.2013)
            .add(Attributes.ATTACK_DAMAGE, 6.0)
            .add(Attributes.STEP_HEIGHT, 1.25)
            .add(Attributes.SAFE_FALL_DISTANCE, 12.0)
            .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeaveWaterGoal(this, 1.7));
        goalSelector.addGoal(2, new FleeGoal(this, RUN_SPEED));
        goalSelector.addGoal(3, new SnareGoal(this, RUN_SPEED, LUNGE, new HuntGoal.Reach(0.9F, 2.6F), LOW_BITE_HEIGHT, 2.0F / SCALE));
        goalSelector.addGoal(4, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(4, new ScavengeGoal(this, 1.5, LUNGE, true));
        goalSelector.addGoal(4, new ScavengeGoal(this, 1.5, LUNGE, false));
        goalSelector.addGoal(5, new FollowGoal(this));
        goalSelector.addGoal(6, new LurkGoal(this, 1.0));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new FeelStepsGoal(this, 20.0));
        targetSelector.addGoal(5, new HuntPreyGoal(this));
    }

    /** Its rider aims the silk. Jumping has a key of its own. */
    @Override
    protected void pounce() {
        if (tickCount >= silkReadyAt && perform(DinosaurAction.SILK_RUN)) {
            silkReadyAt = tickCount + SILK_INTERVAL;
        }
    }

    @Override
    protected void onActionTick(DinosaurAction action, int tick) {
        if (action == DinosaurAction.SILK && tick == SILK_TICK || action == DinosaurAction.SILK_RUN && tick == SILK_RUN_TICK) {
            shootSilk();
        }
    }

    private void shootSilk() {
        Vec3 origin = joint(LEFT_SPINNERET).lerp(joint(RIGHT_SPINNERET), 0.5);
        // In a low cave its abdomen is in the ceiling.
        HitResult ceiling = level().clip(new ClipContext(getEyePosition(), origin, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (ceiling.getType() != HitResult.Type.MISS) {
            origin = getEyePosition();
        }
        SilkBall silk = new SilkBall(level(), this, origin);
        Player rider = riding().rider();
        LivingEntity target = getTarget();
        if (rider != null) {
            Vec3 eyes = rider.getEyePosition();
            Vec3 end = eyes.add(rider.getLookAngle().scale(SILK_RANGE));
            silk.aim(level().clip(new ClipContext(eyes, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, rider)).getLocation(), Vec3.ZERO);
        } else if (target != null) {
            silk.aim(target.getBoundingBox().getCenter(), velocityOf(target));
        } else {
            silk.aim(origin.add(forward().scale(SILK_RANGE / 2.0)), Vec3.ZERO);
        }
        level().addFreshEntity(silk);
        play(new Sound(SoundEvents.LLAMA_SPIT, 1.0F, 0.6F));
    }

    /** Level with the ground. Only players report how fast they really move. */
    private static Vec3 velocityOf(LivingEntity target) {
        Vec3 movement = target instanceof Player ? target.getKnownMovement() : target.position().subtract(target.xo, target.yo, target.zo);
        return movement.multiply(1.0, 0.0, 1.0);
    }

    @Override
    public float glow(int region, float partialTick) {
        return region == EYES && isAlive() && !isKnockedOut() ? GLOW : 0.0F;
    }

    /** It lives in them. */
    @Override
    public void makeStuckInBlock(BlockState state, Vec3 factor) {
        if (!state.is(Blocks.COBWEB)) {
            super.makeStuckInBlock(state, factor);
        }
    }

    @Override
    public int getMaxHeadYRot() {
        return 25;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }
}
