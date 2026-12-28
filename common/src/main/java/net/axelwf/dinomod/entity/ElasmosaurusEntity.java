package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.entity.ai.BreatheGoal;
import static java.util.Map.entry;
import static net.axelwf.dinomod.entity.ColorPalette.look;
import static net.axelwf.dinomod.entity.ColorPalette.natural;
import static net.axelwf.dinomod.entity.DinosaurColor.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.entity.DinosaurSounds.Sound;
import net.axelwf.dinomod.entity.Sexes.Look;
import net.axelwf.dinomod.entity.ai.DefendYoungGoal;
import net.axelwf.dinomod.entity.ai.FloatInPlaceGoal;
import net.axelwf.dinomod.entity.ai.GuardYoungGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.LeapTogetherGoal;
import net.axelwf.dinomod.entity.ai.LostGoal;
import net.axelwf.dinomod.entity.ai.PlayGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.SeaHuntGoal;
import net.axelwf.dinomod.entity.ai.ShoalGoal;
import net.axelwf.dinomod.entity.ai.SmellPreyGoal;
import net.axelwf.dinomod.entity.ai.SwimAfterOwnerGoal;
import net.axelwf.dinomod.entity.ai.SwimAwayGoal;
import net.axelwf.dinomod.entity.ai.SwimForFoodGoal;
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

/** The gentle giant of the sea, whose neck is longer than the rest of it. It snaps fish out of their shoals, and lets nobody near its calf. */
public class ElasmosaurusEntity extends DinosaurEntity {
    /** How long it lasts out of the water before that starts to kill it, in ticks. */
    private static final int BREATH = 900;
    private static final List<String> NECK = Stream.concat(Stream.concat(Stream.of("neck_lower"), IntStream.rangeClosed(2, 11).mapToObj(i -> "neck_" + i)), Stream.of("neck_upper")).toList();
    private static final Set<Integer> CALLS = Set.of(10, 25);
    /** When the calf slaps the water for joy, in ticks. */
    private static final Set<Integer> SLAPS = Set.of(22, 31, 40);
    private static final float SLAP_LOUDNESS = 0.3F;
    /** How close to its calf somebody may come before it warns, and before it attacks if he stays, in blocks. */
    private static final double WARNS = 16.0;
    private static final double TOO_CLOSE = 8.0;
    private static final Mammal YOUNG = new Mammal(8, 15 * 20, 3, new Sound(SoundEvents.DOLPHIN_AMBIENT, 1.4F, 1.1F), new Gestation(60, 0.05F));
    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("elasmosaurus", 0.0F, 0.0F, 9.0F, 900.0F, 240.0F, 20.0F, 100, YOUNG, naturalColors(),
        new Physique(1.0F, 0.0F, 2.1F, 0.6F, 0.7F, 12.0F, 1.0F, 1.8F, 0.1F, 0.0F, 160, false, new Physique.Agility(3.0F, 0.7F, 0.02F, 0.04F)), sounds(),
        new Mount("torso", new Vector3f(0.0F, 37.6F, -1.0F), 0.0F, 0.0F, new Mount.BiteArea(5.0F, 17.0F, 6.0F, 4.0F, 2.0F), 0.0F, 3.0F, 17.0F), Attacks.NIPS, null, null,
        new Dive(new FreeMotion(6.0F, 11.0F, 1.5F, 4.0F, 6.0F, 2.0F, 45.0F, 40.0F), 13.0F, 0.2F, 1.1F, 5.0F, 2.1F, 0.0F, 1.0F, true, 5.0F), null, true, hitRegions(), newborn(),
        Sexes.of(Look.SAME, Look.scaled(0.92).sizes(Map.of("tail_fin_upper", 0.75F))));

    /** At whoever is beside it, far in front of its flippers. */
    private static final Mount.BiteArea ASIDE = new Mount.BiteArea(5.0F, 12.5F, 7.0F, 4.5F, 2.5F);
    private static final float ASIDE_ANGLE = 40.0F;
    /** Ticks until it can do that again to the same side. */
    private static final int SNAP_PAUSE = 50;
    private static final List<Blow> BLOWS = List.of(
        new Blow(DinosaurAction.SNAP_LEFT, null, null, new Blow.Arc(ASIDE, -ASIDE_ANGLE, false), 0.75F, 0.7F, 0.15F, SNAP_PAUSE),
        new Blow(DinosaurAction.SNAP_RIGHT, null, null, new Blow.Arc(ASIDE, ASIDE_ANGLE, true), 0.75F, 0.7F, 0.15F, SNAP_PAUSE));

    public ElasmosaurusEntity(EntityType<? extends ElasmosaurusEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.GUARDIAN_FLOP, 2.4F, 0.55F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.6F, 0.5F),
            new Sound(SoundEvents.HORSE_BREATHE, 1.4F, 0.45F),
            new Sound(SoundEvents.RAVAGER_STUNNED, 3.5F, 0.75F),
            new Sound(SoundEvents.EVOKER_FANGS_ATTACK, 1.2F, 0.8F),
            new Sound(SoundEvents.DOLPHIN_EAT, 1.5F, 0.6F),
            new Sound(SoundEvents.DOLPHIN_DEATH, 2.5F, 0.5F),
            new Sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.7F, 0.6F),
            new Sound(SoundEvents.DOLPHIN_AMBIENT, 2.5F, 0.5F),
            new Sound(SoundEvents.DOLPHIN_AMBIENT, 3.5F, 0.55F));
    }

    /** Always as a set. In this order: back, belly, bands of the neck, mask and tail fin, eyes. The last region is not on it. */
    private static ColorPalette naturalColors() {
        return ColorPalette.oneOf(List.of(
            natural(look(STEEL, WHITE, ICE, ABYSS, AMBER, IVORY), 30),
            natural(look(ABYSS, CREAM, WHEAT, SOOT, AMBER, IVORY), 25),
            natural(look(NAVY, WHITE, STEEL, BLACK, YELLOW, IVORY), 20),
            natural(look(BASALT, WHEAT, DUNE, UMBER, AMBER, IVORY), 14),
            natural(look(CHARCOAL, ASH, STEEL, BLACK, HONEY, IVORY), 9),
            natural(look(ASH, WHITE, SLATE, CORAL, ICE, IVORY), 2)));
    }

    /** Without the plates on its back and belly, which stand out by no more than 3 pixels. */
    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "snout", "jaw").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        NECK.forEach(bone -> regions.put(bone, HitRegion.BODY));
        List.of("chest", "torso", "body").forEach(bone -> regions.put(bone, HitRegion.BODY));
        IntStream.rangeClosed(1, 5).forEach(i -> regions.put("tail_" + i, HitRegion.TAIL));
        List.of("tail_fin_upper", "tail_fin_lower").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        for (String side : List.of("left_", "right_")) {
            List.of("flank", "flank_front", "flank_rear").forEach(bone -> regions.put(side + bone, HitRegion.BODY));
            List.of("pectoral", "pectoral_2", "pectoral_3", "pectoral_4", "pelvic", "pelvic_2", "pelvic_3", "pelvic_4").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
        }
        return regions;
    }

    /** A short thick neck and a round head. The round eyes and the forehead are hidden inside the head of a grown one. */
    private static NewbornShape.Parts newborn() {
        Map<String, Float> sizes = new HashMap<>(Map.ofEntries(entry("neck_lower", 0.98F), entry("neck_2", 0.97F), entry("neck_3", 0.96F), entry("neck_4", 0.95F), entry("neck_5", 0.94F), entry("neck_6", 0.93F),
            entry("neck_7", 0.93F), entry("neck_8", 0.93F), entry("neck_9", 0.94F), entry("neck_10", 0.96F), entry("neck_11", 0.98F), entry("neck_upper", 1.0F),
            entry("head", 2.15F), entry("baby_brow", 3.3F), entry("baby_bridge", 3.2F), entry("baby_eye", 3.3F), entry("eye", 0.6F), entry("eyelid", 3.5F),
            entry("brow", 0.8F), entry("brow_front", 0.8F), entry("muzzle", 1.75F), entry("jaw", 1.75F), entry("tail_1", 0.7F), entry("pectoral", 1.15F), entry("pelvic", 1.12F)));
        List.of("teeth_low_1", "teeth_low_2", "teeth_low_2_tip", "teeth_low_3", "teeth_low_4", "teeth_low_4_tip", "teeth_low_5", "teeth_low_5_tip", "teeth_up_1", "teeth_up_2", "teeth_up_2_tip", "teeth_up_3", "teeth_up_3_tip", "teeth_up_4", "teeth_up_5", "teeth_up_5_tip", "teeth_up_6", "teeth_up_6_tip", "teeth_up_7").forEach(teeth -> sizes.put(teeth, 0.3F));
        Map<String, Float> pulled = NECK.stream().skip(1).collect(Collectors.toMap(bone -> bone, bone -> 9.8F));
        pulled.put("head", 7.0F);
        return new NewbornShape.Parts(sizes, Map.of("belly", 4.0F, "belly_front", 3.4F, "belly_rear", 3.0F, "belly_breast", 1.8F, "belly_hip", 1.2F), 0.0F, pulled);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 240.0)
            .add(Attributes.MOVEMENT_SPEED, 0.2)
            .add(Attributes.ATTACK_DAMAGE, 16.0)
            .add(Attributes.ATTACK_KNOCKBACK, 0.8)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.STEP_HEIGHT, 1.0)
            .add(Attributes.SAFE_FALL_DISTANCE, 12.0)
            .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new SwimAwayGoal(this));
        goalSelector.addGoal(1, new GuardYoungGoal(this, WARNS, TOO_CLOSE));
        goalSelector.addGoal(2, new SeaHuntGoal(this, new HuntGoal.Reach(13.0F, 18.0F), new HuntGoal.Reach(11.5F, 16.0F)));
        goalSelector.addGoal(3, new FloatInPlaceGoal(this));
        goalSelector.addGoal(3, new SwimForFoodGoal(this));
        goalSelector.addGoal(4, new ScavengeGoal(this, 1.0, new HuntGoal.Reach(0.0F, 16.0F), false));
        goalSelector.addGoal(4, new SwimAfterOwnerGoal(this));
        goalSelector.addGoal(5, new LostGoal(this));
        goalSelector.addGoal(5, new PlayGoal(this, DinosaurAction.LEAP));
        goalSelector.addGoal(6, new LeapTogetherGoal(this, 4));
        // They breathe air. In the open sea that is not shown.
        goalSelector.addGoal(6, new BreatheGoal(this, true));
        goalSelector.addGoal(7, new ShoalGoal(this, false, false));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new DefendYoungGoal(this));
        targetSelector.addGoal(5, new SmellPreyGoal(this, true));
    }

    @Override
    protected List<String> neckBones() {
        return NECK;
    }

    @Override
    public List<Blow> blows() {
        return BLOWS;
    }

    /** A wild one swallows its fish whole. */
    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim) {
        return super.killedEntity(level, victim) && !food().swallows(victim);
    }

    @Override
    protected boolean warnsAt(int tick) {
        return CALLS.contains(tick);
    }

    @Override
    protected int takingTick() {
        return 18;
    }

    @Override
    protected void onActionTick(DinosaurAction action, int tick) {
        if (action == DinosaurAction.LEAP && SLAPS.contains(tick)) {
            splash(SLAP_LOUDNESS);
        }
    }

    @Override
    protected float newbornSize() {
        return 0.16F;
    }

    @Override
    public int getMaxAirSupply() {
        return BREATH;
    }

    @Override
    public int getMaxHeadYRot() {
        return 50;
    }

    @Override
    public int getMaxHeadXRot() {
        return 35;
    }

    /** Its eyes are far in front of its box, where a wall next to its neck would count as one that it is stuck in. */
    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }
}
