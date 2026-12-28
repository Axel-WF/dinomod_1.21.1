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
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.entity.DinosaurSounds.Sound;
import net.axelwf.dinomod.entity.Sexes.Look;
import net.axelwf.dinomod.entity.ai.AttackOnSightGoal;
import net.axelwf.dinomod.entity.ai.CruiseGoal;
import net.axelwf.dinomod.entity.ai.DuelGoal;
import net.axelwf.dinomod.entity.ai.FloatInPlaceGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.LostGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.SeaHuntGoal;
import net.axelwf.dinomod.entity.ai.SearchYoungGoal;
import net.axelwf.dinomod.entity.ai.SmellPreyGoal;
import net.axelwf.dinomod.entity.ai.StrikeFromBelowGoal;
import net.axelwf.dinomod.entity.ai.SwimAfterOwnerGoal;
import net.axelwf.dinomod.entity.ai.SwimAwayGoal;
import net.axelwf.dinomod.entity.ai.SwimForFoodGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** The king of the deep sea. Comes straight up from below, seizes his prey and shakes it. His pups live alone at the coast. */
public class MosasaurusEntity extends DinosaurEntity {
    /** How long it lasts out of the water before that starts to kill it, in ticks. */
    private static final int BREATH = 900;
    /** How far it notices players on land, and in the water or right next to it, in blocks. */
    private static final double SIGHT = 8.0;
    private static final double WATER_SIGHT = 36.0;
    /** Share of its health it gets back from a kill. */
    private static final float HEALING = 0.05F;
    /** Enough to break any boat. */
    private static final float BOAT_DAMAGE = 20.0F;
    /** One of so many grown males has scars. */
    private static final int SCARRED = 3;
    /** When she calls while she looks for her pup, and when a pup slaps the water for joy, in ticks. */
    private static final Set<Integer> CALLS = Set.of(27, 60);
    private static final Set<Integer> SLAPS = Set.of(35, 43);
    private static final float SLAP_LOUDNESS = 0.3F;
    private static final List<String> TRUNK = List.of("neck_upper", "neck_lower", "chest", "torso", "body", "hips");
    private static final List<String> TEETH = List.of("teeth_front", "teeth_low", "teeth_low_front", "teeth_up");
    /** They live alone in shallow water at the coast, and their mother only comes now and then. */
    private static final Mammal YOUNG = new Mammal(12, 25 * 20, 3, new Sound(SoundEvents.DOLPHIN_AMBIENT, 1.6F, 0.7F), new Gestation(60, 0.1F)).withVisits();
    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("mosasaurus", 0.0F, 0.0F, 13.0F, 1200.0F, 230.0F, 25.0F, 120, YOUNG, naturalColors(),
        new Physique(1.0F, 0.0F, 3.7F, 0.8F, 0.5F, 16.0F, 1.0F, 4.8F, 0.1F, 0.0F, 200, false, new Physique.Agility(4.0F, 1.0F, 0.02F, 0.05F)), sounds(),
        new Mount("torso", new Vector3f(0.0F, 89.0F, -23.0F), 0.0F, 0.0F, new Mount.BiteArea(3.0F, 14.5F, 7.0F, 6.5F, 2.0F), 0.0F, 4.0F, 19.0F), Attacks.BITES, null, null,
        new Dive(new FreeMotion(8.5F, 15.5F, 1.5F, 5.0F, 8.0F, 2.5F, 48.0F, 48.0F), 14.0F, 1.7F, 3.5F, 10.7F, 5.3F, 0.0F, 1.0F, true), null, true, hitRegions(), newborn(),
        Sexes.of(Look.SAME.sizes(Map.of("head", 1.06F, "tail_fin", 1.08F)), Look.SAME));

    private static final Grasp GRASP = new Grasp(1.7F, 2.8F, 3.0F, null, null,
        new Grasp.Jaws("head", "jaw", new Vector3f(0.0F, -4.0F, -46.0F), new Mount.BiteArea(5.5F, 14.8F, 5.0F, 7.5F, 1.0F), 12.0F, 3.6F, 0.0F, 0.0F, 24.0F, 60, null));
    /** At whoever is behind it, with its fluke. */
    private static final Mount.BiteArea BEHIND = new Mount.BiteArea(4.0F, 12.5F, 8.0F, 6.0F, 3.0F);
    private static final Blow.Ticks SLAP = new Blow.Ticks(11, 14);
    private static final List<Blow> BLOWS = List.of(
        new Blow(DinosaurAction.TAIL_WHIP_LEFT, null, SLAP, new Blow.Arc(BEHIND, -146.0F, false), 0.6F, 1.3F, 0.3F, 60),
        new Blow(DinosaurAction.TAIL_WHIP_RIGHT, null, SLAP, new Blow.Arc(BEHIND, 146.0F, true), 0.6F, 1.3F, 0.3F, 60));

    /** Only his teeth are in the flank of the other one, who swims past him to the left. */
    private static final DuelStyle DUEL = new DuelStyle(new Vec3(1.0, 0.0, 11.0), -90.0F);

    private boolean feeding;

    public MosasaurusEntity(EntityType<? extends MosasaurusEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.GUARDIAN_FLOP, 3.0F, 0.45F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.6F, 0.4F),
            new Sound(SoundEvents.HORSE_BREATHE, 1.5F, 0.4F),
            new Sound(SoundEvents.RAVAGER_ROAR, 4.0F, 0.5F),
            new Sound(SoundEvents.EVOKER_FANGS_ATTACK, 1.6F, 0.5F),
            new Sound(SoundEvents.GENERIC_EAT, 1.5F, 0.5F),
            new Sound(SoundEvents.RAVAGER_STUNNED, 3.0F, 0.45F),
            new Sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2.0F, 0.5F),
            new Sound(SoundEvents.RAVAGER_AMBIENT, 3.0F, 0.5F),
            new Sound(SoundEvents.ENDER_DRAGON_GROWL, 2.2F, 0.45F));
    }

    /** Always as a set. In this order: back, belly, speckles, saddles and mask, eyes. The last region is not on it. */
    private static ColorPalette naturalColors() {
        return ColorPalette.oneOf(List.of(
            natural(look(STEEL, GREY, ICE, SLATE, AMBER, IVORY), 30),
            natural(look(DUNE, IVORY, CREAM, UMBER, HONEY, IVORY), 18),
            natural(look(MOSS, BONE, WHEAT, FOREST, YELLOW, IVORY), 16),
            natural(look(CHARCOAL, WHITE, STEEL, BLACK, ICE, IVORY), 14),
            natural(look(CHESTNUT, WHEAT, OCHRE, SOOT, AMBER, IVORY), 12),
            natural(look(BLACK, CRIMSON, GOLD, CRIMSON, YELLOW, IVORY), 2)));
    }

    /** Its skin lies on plates around the old body, and those say where one hits it. */
    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "snout", "jaw").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("tail_1", "tail_2", "tail_3", "tail_4", "tail_5").forEach(bone -> List.of(bone, bone + "_top", bone + "_low").forEach(part -> regions.put(part, HitRegion.TAIL)));
        List.of("tail_fin", "tail_fin_lower", "tail_fin_lower_2", "tail_fin_upper", "tail_fin_upper_2").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        TRUNK.forEach(bone -> List.of(bone, bone + "_top", bone + "_low").forEach(part -> regions.put(part, HitRegion.BODY)));
        for (String side : List.of("left_", "right_")) {
            TRUNK.forEach(bone -> regions.put(side + bone + "_side", HitRegion.BODY));
            List.of("tail_1_side", "tail_2_side").forEach(bone -> regions.put(side + bone, HitRegion.TAIL));
            List.of("pectoral", "pectoral_2", "pectoral_3", "pectoral_4", "pelvic", "pelvic_2", "pelvic_3", "pelvic_4").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
        }
        return regions;
    }

    /** A round forehead, a short muzzle, a chin and round eyes, which are hidden inside the head of a grown one. */
    private static NewbornShape.Parts newborn() {
        Map<String, Float> sizes = new HashMap<>(Map.ofEntries(entry("body", 1.12F), entry("torso", 1.17F), entry("chest", 1.22F), entry("neck_lower", 1.3F), entry("neck_upper", 1.42F), entry("head", 1.8F), entry("snout", 0.72F),
            entry("jaw", 0.9F), entry("gullet", 1.46F), entry("eyelid", 1.8F), entry("brow", 0.4F), entry("eye", 0.5F), entry("baby_brow", 3.0F), entry("baby_muzzle", 2.05F), entry("baby_chin", 1.95F), entry("baby_eye", 5.5F),
            entry("baby_eyelid", 4.7F), entry("hips", 1.04F), entry("tail_1", 0.98F), entry("tail_2", 0.88F), entry("tail_3", 0.76F), entry("tail_4", 0.64F), entry("tail_5", 0.55F), entry("tail_fin", 0.66F),
            entry("pectoral", 1.38F), entry("pelvic", 1.26F)));
        TEETH.forEach(teeth -> sizes.put(teeth, 0.15F));
        return new NewbornShape.Parts(sizes, Map.ofEntries(entry("torso_low", 3.0F), entry("body_low", 3.4F), entry("baby_brow", -1.4F), entry("baby_muzzle", 3.2F), entry("baby_slope", -5.0F), entry("baby_chin", -6.8F),
                entry("baby_eye", 0.1F), entry("baby_eyelid", -0.3F)), 0.0F,
            Map.ofEntries(entry("torso", 20.0F), entry("chest", 22.0F), entry("neck_lower", 13.0F), entry("neck_upper", 11.0F), entry("head", 8.0F), entry("snout", 17.0F), entry("jaw", 13.0F), entry("brow", 9.0F), entry("baby_slope", 1.5F),
                entry("baby_muzzle", -14.0F), entry("baby_chin", -57.0F), entry("baby_eye", -2.5F), entry("baby_eyelid", -2.5F), entry("hips", -14.0F), entry("tail_1", -15.0F), entry("tail_2", -7.0F), entry("tail_3", -7.0F),
                entry("tail_4", -7.0F), entry("tail_5", -6.0F), entry("tail_fin", -5.0F)), new NewbornShape.Face(0.3F, 0.42F));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 280.0)
            .add(Attributes.MOVEMENT_SPEED, 0.2)
            .add(Attributes.ATTACK_DAMAGE, 23.0)
            .add(Attributes.ATTACK_KNOCKBACK, 1.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.STEP_HEIGHT, 1.0)
            .add(Attributes.SAFE_FALL_DISTANCE, 12.0)
            .add(Attributes.FOLLOW_RANGE, 72.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new SwimAwayGoal(this));
        goalSelector.addGoal(1, new SearchYoungGoal(this));
        goalSelector.addGoal(1, new DuelGoal(this));
        goalSelector.addGoal(2, new StrikeFromBelowGoal(this, new Vec3(0.6, 14.6, 3.8)));
        goalSelector.addGoal(3, new SeaHuntGoal(this, new HuntGoal.Reach(9.5F, 14.0F), new HuntGoal.Reach(7.0F, 11.5F)));
        goalSelector.addGoal(4, new FloatInPlaceGoal(this));
        goalSelector.addGoal(4, new SwimForFoodGoal(this));
        goalSelector.addGoal(5, new ScavengeGoal(this, 1.0, new HuntGoal.Reach(0.0F, 12.0F), false));
        goalSelector.addGoal(5, new SwimAfterOwnerGoal(this));
        goalSelector.addGoal(6, new LostGoal(this));
        // They breathe air. In the open sea that is not shown.
        goalSelector.addGoal(6, new BreatheGoal(this, true));
        goalSelector.addGoal(7, new CruiseGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new AttackOnSightGoal(this, SIGHT, WATER_SIGHT));
        targetSelector.addGoal(5, new SmellPreyGoal(this));
    }

    @Override
    public Grasp grasp() {
        return GRASP;
    }

    @Override
    public DuelStyle duelStyle() {
        return DUEL;
    }

    @Override
    public List<Blow> blows() {
        return BLOWS;
    }

    /** Nobody is attacked without having heard it before. */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        LivingEntity before = getTarget();
        super.setTarget(target);
        if (target instanceof Player && target != before && target == getTarget() && !level().isClientSide && isWildHunter()) {
            growl();
        }
    }

    /** They keep off each other, unless one of them started it. */
    @Override
    public boolean canBite(LivingEntity target) {
        return super.canBite(target) && (target.getType() != getType() || target == getTarget() || riding().rider() != null);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        breakBoat(target, BOAT_DAMAGE);
        return super.doHurtTarget(target);
    }

    /** Shakes its prey to pieces. A wild one swallows fish whole. */
    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim) {
        heal(getMaxHealth() * HEALING);
        feeding = !Food.isFish(victim);
        return super.killedEntity(level, victim) && !food().swallows(victim);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (feeding && !isActing()) {
            feeding = false;
            perform(DinosaurAction.THRASH);
        }
    }

    /** Whether it carries the scars of old fights. Always the same ones do. */
    public boolean hasScars() {
        return !isFemale() && growth().isAdult() && Math.floorMod(getUUID().hashCode(), SCARRED) == 0;
    }

    @Override
    protected void onActionTick(DinosaurAction action, int tick) {
        if (action == DinosaurAction.SEARCH && CALLS.contains(tick)) {
            play(species().sounds().roar());
        } else if (action == DinosaurAction.LEAP && SLAPS.contains(tick)) {
            splash(SLAP_LOUDNESS);
        }
    }

    @Override
    protected int takingTick() {
        return 18;
    }

    @Override
    protected float newbornSize() {
        return 0.15F;
    }

    @Override
    public int getMaxAirSupply() {
        return BREATH;
    }

    @Override
    public int getMaxHeadYRot() {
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
