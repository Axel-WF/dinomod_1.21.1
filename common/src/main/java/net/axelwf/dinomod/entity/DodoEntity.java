package net.axelwf.dinomod.entity;

import static net.axelwf.dinomod.entity.ColorPalette.natural;
import static net.axelwf.dinomod.entity.DinosaurColor.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.DinosaurSounds.Sound;
import net.axelwf.dinomod.entity.Sexes.Look;
import net.axelwf.dinomod.entity.ai.CirclingPanicGoal;
import net.axelwf.dinomod.entity.ai.CuriousGoal;
import net.axelwf.dinomod.entity.ai.ComeForFoodGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.GawkGoal;
import net.axelwf.dinomod.entity.ai.HerdGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.NightRestGoal;
import net.axelwf.dinomod.entity.ai.PeckGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.SitDownGoal;
import net.axelwf.dinomod.entity.ai.StrollGoal;
import net.axelwf.dinomod.entity.ai.StumbleGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.axelwf.dinomod.registry.ModItems;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Dumb, trusting and clumsy: he is afraid of nobody, not even of who is about to eat him. He has taken the place of the chicken. */
public class DodoEntity extends DinosaurEntity {
    /** His normal scale. The model is bigger than the animal, so lengths that were picked in the world are divided by this. */
    private static final float SCALE = 0.7F;
    /** Compared to how fast he walks. Any faster and his legs would be a blur. */
    private static final float RUN_SPEED = 1.6F;
    private static final double HURRY = 1.25;
    private static final int POCKETS = 9;
    /** When his belly or his feet touch the ground in his actions, in ticks. */
    private static final int CRASH = 10;
    private static final int DANCE_ROUND = 24;
    private static final Set<Integer> HOPS = Set.of(10, 22);
    private static final int STARE_SOUND = 9;
    /** How far in front of him his beak and his belly get, in blocks at scale 1. */
    private static final double PECK_REACH = 0.8 / SCALE;
    private static final double CRASH_REACH = 1.2 / SCALE;
    private static final HuntGoal.Reach PECK = new HuntGoal.Reach(0.6F, 1.5F);

    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("dodo", 1.0F, 1.43F, 1.2F, 20.0F, 60.0F, 1.0F, 20, new EggTraits(EggTraits.Size.SMALL, 15, 45.0F, 0.7F), 0, naturalColors(),
        new Physique(0.21F, 0.35F, 0.92F, 0.15F, 0.4F, 0.0F, 0.35F / SCALE, 10.0F / 16.0F, 0.12F, 0.0F, 8, false, new Physique.Agility(14.0F, 5.0F, 0.1F, 0.15F)), sounds(),
        Mount.none("body", RUN_SPEED), Attacks.NONE, null, null, null, null, true, hitRegions(),
        new NewbornShape.Parts(Map.of("head", 1.5F, "eye", 1.62F, "eyelid", 1.62F, "beak", 1.15F, "jaw", 1.15F, "neck_lower", 0.8F, "wing", 0.75F, "thigh", 0.8F, "tail", 0.5F)),
        Sexes.of(Look.SAME, Look.scaled(0.92).sizes(Map.of("beak", 0.85F, "jaw", 0.85F, "tail", 0.75F))));

    private static final HandTaming HAND_TAMING = new HandTaming(3, 20 * 20, true, true, new Sound(SoundEvents.CHICKEN_AMBIENT, 0.8F, 1.1F));
    private static final FoodEggs FOOD_EGGS = new FoodEggs(ModItems.DODO_EGG, 5 * 60 * 20, 10 * 60 * 20, SoundEvents.CHICKEN_EGG);

    public DodoEntity(EntityType<? extends DodoEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    /** A small one would hardly be seen in the grass. */
    @Override
    protected float newbornSize() {
        return 0.45F;
    }

    /** Those of a chicken that is much too big. */
    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.CHICKEN_STEP, 0.2F, 0.7F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.1F, 1.4F),
            new Sound(SoundEvents.FOX_SLEEP, 0.5F, 0.9F),
            new Sound(SoundEvents.PARROT_AMBIENT, 0.8F, 0.6F),
            new Sound(SoundEvents.CHICKEN_STEP, 0.4F, 0.6F),
            new Sound(SoundEvents.CHICKEN_STEP, 0.4F, 0.6F),
            new Sound(SoundEvents.CHICKEN_HURT, 0.8F, 0.6F),
            new Sound(SoundEvents.GENERIC_SMALL_FALL, 0.8F, 0.8F),
            new Sound(SoundEvents.CHICKEN_AMBIENT, 0.7F, 0.6F),
            new Sound(SoundEvents.CHICKEN_HURT, 1.0F, 0.6F));
    }

    /** Brown or grey, and seldom white. */
    private static ColorPalette naturalColors() {
        return ColorPalette.oneOf(List.of(natural(look(TAN, IVORY, BROWN, HONEY), 60), natural(look(GREY, WHITE, BASALT, HONEY), 37), natural(look(IVORY, WHITE, IVORY, AMBER), 3)));
    }

    /** @param horn beak and legs */
    private static ColorPalette look(DinosaurColor plumage, DinosaurColor belly, DinosaurColor pattern, DinosaurColor horn) {
        return new ColorPalette(Stream.of(plumage, belly, pattern, horn, IVORY).map(color -> List.of(natural(color, 1))).toList());
    }

    /** Only a few, because he is small and there are many of him. */
    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "beak_tip").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("neck_upper", "chest", "body", "rump").forEach(bone -> regions.put(bone, HitRegion.BODY));
        List.of("left_shin", "right_shin").forEach(bone -> regions.put(bone, HitRegion.LEG));
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.SCALE, SCALE)
            .add(Attributes.MAX_HEALTH, 6.0)
            .add(Attributes.MOVEMENT_SPEED, 0.163)
            .add(Attributes.ATTACK_DAMAGE, 0.0)
            .add(Attributes.STEP_HEIGHT, 1.1)
            // He flutters down.
            .add(Attributes.FALL_DAMAGE_MULTIPLIER, 0.0);
    }

    /** Whoever comes first may interrupt the others. Nobody wakes him for a hunter or for seeds. */
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new StumbleGoal(this));
        goalSelector.addGoal(2, new CirclingPanicGoal(this, RUN_SPEED));
        goalSelector.addGoal(2, new LeaveWaterGoal(this, HURRY));
        goalSelector.addGoal(3, new NightRestGoal(this));
        goalSelector.addGoal(4, new GawkGoal(this));
        goalSelector.addGoal(5, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(5, new ScavengeGoal(this, HURRY, PECK, true));
        goalSelector.addGoal(5, new ScavengeGoal(this, HURRY, PECK, false));
        goalSelector.addGoal(6, new ComeForFoodGoal(this, HURRY));
        goalSelector.addGoal(7, new FollowGoal(this));
        goalSelector.addGoal(8, new CuriousGoal(this, HURRY));
        goalSelector.addGoal(9, new SitDownGoal(this));
        goalSelector.addGoal(9, new PeckGoal(this, 12));
        goalSelector.addGoal(10, new HerdGoal(this, 1.0));
        goalSelector.addGoal(11, new StrollGoal(this, 1.0));
        goalSelector.addGoal(12, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(13, new RandomLookAroundGoal(this));
    }

    @Override
    protected HandTaming handTaming() {
        return HAND_TAMING;
    }

    @Override
    public FoodEggs foodEggs() {
        return FOOD_EGGS;
    }

    @Override
    public NestDefence nestDefence() {
        return NestDefence.STARE;
    }

    /** He does not even help himself. */
    @Override
    public boolean defendsMates() {
        return false;
    }

    @Override
    protected int slotsWithoutSaddle() {
        return POCKETS;
    }

    @Override
    protected void onActionTick(DinosaurAction action, int tick) {
        if (action == DinosaurAction.TRIP && tick == CRASH) {
            play(SPECIES.sounds().impact());
            playSound(SoundEvents.CHICKEN_HURT, 0.6F, getVoicePitch());
            throwDirt(CRASH_REACH, 14);
        } else if (isPecking(action) && isMouthDown()) {
            throwDirt(PECK_REACH, 3);
        } else if (action == DinosaurAction.DANCE && HOPS.contains(tick % DANCE_ROUND)) {
            playSound(SoundEvents.CHICKEN_STEP, 0.3F, 0.7F);
            if (random.nextInt(3) == 0) {
                playSound(SoundEvents.PARROT_AMBIENT, 0.7F, getVoicePitch());
            }
        } else if (action == DinosaurAction.STARE && tick == STARE_SOUND) {
            playSound(SoundEvents.PARROT_AMBIENT, 0.6F, getVoicePitch() * 0.8F);
        }
    }

    private static boolean isPecking(DinosaurAction action) {
        return action == DinosaurAction.GRAZE || action == DinosaurAction.PICK_UP;
    }

    /** Bits of the ground in front of him. */
    private void throwDirt(double reach, int amount) {
        Vec3 place = position().add(forward().scale(reach * getScale()));
        BlockState ground = getBlockStateOn();
        if (level() instanceof ServerLevel level && ground.getRenderShape() != RenderShape.INVISIBLE) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), place.x, getY() + 0.05, place.z, amount, 0.12, 0.02, 0.12, 0.05);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isKnockedOut() ? null : action() == DinosaurAction.ROOST ? SoundEvents.FOX_SLEEP : SoundEvents.CHICKEN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.CHICKEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CHICKEN_DEATH;
    }

    /** A young one sounds higher, but not as high as a chicken. */
    @Override
    public float getVoicePitch() {
        return (random.nextFloat() - random.nextFloat()) * 0.12F + (growth().hasReached(GrowthStage.ADOLESCENT) ? 0.65F : 1.15F);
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
