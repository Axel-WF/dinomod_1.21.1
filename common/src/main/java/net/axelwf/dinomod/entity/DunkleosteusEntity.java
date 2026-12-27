package net.axelwf.dinomod.entity;

import static java.util.Map.entry;
import static net.axelwf.dinomod.entity.ColorPalette.look;
import static net.axelwf.dinomod.entity.ColorPalette.natural;
import static net.axelwf.dinomod.entity.DinosaurColor.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.DinosaurSounds.Sound;
import net.axelwf.dinomod.entity.Sexes.Look;
import net.axelwf.dinomod.entity.ai.CircleNestGoal;
import net.axelwf.dinomod.entity.ai.FloatInPlaceGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.SeaHuntGoal;
import net.axelwf.dinomod.entity.ai.ShoalGoal;
import net.axelwf.dinomod.entity.ai.SmellPreyGoal;
import net.axelwf.dinomod.entity.ai.SwimAfterOwnerGoal;
import net.axelwf.dinomod.entity.ai.SwimAwayGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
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

/** The armored fish, slow and heavy, with blades instead of teeth. Its eggs lie in a nest on the bottom of the sea, and both parents guard them. */
public class DunkleosteusEntity extends DinosaurEntity {
    /** The model is bigger than the animal, so lengths that were picked in the world are divided by this. */
    private static final float SCALE = 0.7F;
    /** How long it lasts out of the water before that starts to kill it, in ticks. */
    private static final int BREATH = 700;
    /** When it claps its blades together to threaten somebody, in ticks. */
    private static final int CLACK_TICK = 42;
    private static final Sound CLACK = new Sound(SoundEvents.EVOKER_FANGS_ATTACK, 3.0F, 0.5F);
    private static final Sound CLACK_ECHO = new Sound(SoundEvents.SHIELD_BLOCK, 2.0F, 0.6F);
    /** From here on it has been bitten often enough to have scars, as a share of an adult. */
    private static final float SCARRED = 0.7F;
    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("dunkleosteus", 0.0F, 0.0F, 11.0F, 750.0F, 200.0F, 14.0F, 90,
        new EggTraits(EggTraits.Size.MEDIUM, 45, 40.0F).underWater(), 0, naturalColors(),
        new Physique(1.0F, 0.0F, 4.6F, 0.6F, 0.5F, 7.0F / SCALE, 1.0F, 3.5F, 0.1F, 0.0F, 140, false, new Physique.Agility(3.0F, 0.7F, 0.02F, 0.04F)), sounds(),
        new Mount("chest", new Vector3f(0.0F, 72.6F, -13.0F), 0.0F, 0.0F, new Mount.BiteArea(2.0F, 9.5F, 5.0F, 4.5F, 1.5F), 0.0F, 3.0F, 13.0F), Attacks.BITES, null, null,
        new Dive(new FreeMotion(5.5F, 11.0F, 1.5F, 4.0F, 7.0F, 2.0F, 42.0F, 38.0F), 12.0F, 0.4F, 2.5F, 4.75F, 5.85F, 0.0F, 1.0F, true, 4.0F), null, true, hitRegions(), newborn(),
        Sexes.of(Look.scaled(0.91).sizes(Map.of("dorsal_fin", 1.12F)), Look.SAME));

    public DunkleosteusEntity(EntityType<? extends DunkleosteusEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.GUARDIAN_FLOP, 2.6F, 0.5F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.6F, 0.45F),
            new Sound(SoundEvents.HORSE_BREATHE, 1.3F, 0.4F),
            new Sound(SoundEvents.ELDER_GUARDIAN_AMBIENT, 1.6F, 0.6F),
            new Sound(SoundEvents.EVOKER_FANGS_ATTACK, 1.8F, 0.6F),
            new Sound(SoundEvents.TURTLE_EGG_CRACK, 1.5F, 0.5F),
            new Sound(SoundEvents.GUARDIAN_DEATH, 2.5F, 0.5F),
            new Sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.8F, 0.55F),
            new Sound(SoundEvents.GUARDIAN_AMBIENT, 2.0F, 0.5F));
    }

    /** Always as a set. In this order: flank, belly, dark back and tips of the fins, armor, eyes. The last region is not on it. */
    private static ColorPalette naturalColors() {
        return ColorPalette.oneOf(List.of(
            natural(look(SLATE, ASH, CHARCOAL, CHESTNUT, AMBER, IVORY), 10),
            natural(look(STEEL, WHITE, NAVY, WALNUT, YELLOW, IVORY), 5),
            natural(look(BASALT, BONE, SOOT, BROWN, AMBER, IVORY), 4),
            natural(look(SWAMP, CREAM, FOREST, TAN, GOLD, IVORY), 3),
            natural(look(GREY, ASH, SLATE, BASALT, HONEY, IVORY), 3),
            natural(look(CHARCOAL, GREY, BLACK, BONE, RED, IVORY), 1)));
    }

    /** Its armor takes half of everything, and only covers the front half. Small plates that others cover have no box of their own. */
    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "snout", "jaw", "jaw_tip").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("armor_back", "armor_back_front", "armor_belly", "armor_belly_front", "armor_skull", "armor_skull_front").forEach(bone -> regions.put(bone, HitRegion.FRILL));
        List.of("neck_lower", "neck_upper", "chest", "chest_low", "torso", "torso_top", "torso_low", "body", "body_top", "body_low", "dorsal_fin").forEach(bone -> regions.put(bone, HitRegion.BODY));
        IntStream.rangeClosed(1, 5).forEach(i -> regions.put("tail_" + i, HitRegion.TAIL));
        List.of("tail_1_top", "tail_1_low", "tail_2_top", "tail_2_low", "tail_fin_upper", "tail_fin_upper_2", "tail_fin_lower").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        for (String side : List.of("left_", "right_")) {
            List.of("armor_side", "armor_plates", "armor_cheek").forEach(bone -> regions.put(side + bone, HitRegion.FRILL));
            List.of("torso_side", "body_side").forEach(bone -> regions.put(side + bone, HitRegion.BODY));
            List.of("pectoral", "pectoral_2", "pectoral_3", "pelvic").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
        }
        return regions;
    }

    /** All head and eyes, with a thin tail. The trunk gets rounder. */
    private static NewbornShape.Parts newborn() {
        return new NewbornShape.Parts(
            Map.ofEntries(entry("torso", 1.07F), entry("chest", 1.18F), entry("neck_lower", 1.22F), entry("neck_upper", 1.32F), entry("head", 1.62F), entry("eye_ring", 2.9F), entry("eye", 3.0F), entry("eyelid", 3.0F),
                entry("jaw", 1.46F), entry("armor_brow", 1.05F), entry("blade_up", 0.86F), entry("blade_low", 0.8F), entry("tail_1", 0.9F), entry("tail_2", 0.74F), entry("tail_3", 0.6F), entry("tail_4", 0.5F), entry("tail_5", 0.44F),
                entry("tail_fin_upper", 0.5F), entry("tail_fin_lower", 0.54F), entry("dorsal_fin", 0.56F), entry("pectoral", 1.18F), entry("pectoral_2", 0.8F), entry("pectoral_3", 0.62F), entry("pectoral_4", 0.5F), entry("pelvic", 0.55F), entry("anal_fin", 0.5F)),
            Map.of("armor_brow", -5.0F, "jaw", -4.5F));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.SCALE, SCALE)
            .add(Attributes.MAX_HEALTH, 170.0)
            .add(Attributes.MOVEMENT_SPEED, 0.2)
            .add(Attributes.ATTACK_DAMAGE, 20.0)
            .add(Attributes.ATTACK_KNOCKBACK, 0.8)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.STEP_HEIGHT, 1.0)
            .add(Attributes.SAFE_FALL_DISTANCE, 12.0)
            .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new SwimAwayGoal(this));
        goalSelector.addGoal(1, new SeaHuntGoal(this, new HuntGoal.Reach(4.0F, 8.5F), new HuntGoal.Reach(1.0F, 5.5F)));
        goalSelector.addGoal(2, new FloatInPlaceGoal(this));
        goalSelector.addGoal(3, new CircleNestGoal(this));
        goalSelector.addGoal(4, new ScavengeGoal(this, 1.0, new HuntGoal.Reach(0.0F, 5.5F), false));
        goalSelector.addGoal(4, new SwimAfterOwnerGoal(this));
        goalSelector.addGoal(5, new ShoalGoal(this, false, false));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new SmellPreyGoal(this));
    }

    @Override
    protected List<String> neckBones() {
        return List.of("chest", "head");
    }

    /** Whether the scratches of old fights show on its armor. */
    public boolean hasScars() {
        return growth().share() >= SCARRED;
    }

    @Override
    protected void onActionTick(DinosaurAction action, int tick) {
        if (action == DinosaurAction.ROAR && tick == CLACK_TICK) {
            play(CLACK);
            play(CLACK_ECHO);
        }
    }

    /** A wild one swallows its fish whole. */
    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim) {
        return super.killedEntity(level, victim) && !food().swallows(victim);
    }

    @Override
    protected float newbornSize() {
        return 0.24F;
    }

    @Override
    public int getMaxAirSupply() {
        return BREATH;
    }

    /** The armor opens when its neck bends further than that. */
    @Override
    public int getMaxHeadYRot() {
        return 25;
    }

    @Override
    public int getMaxHeadXRot() {
        return 20;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }
}
