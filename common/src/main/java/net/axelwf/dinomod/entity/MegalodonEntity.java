package net.axelwf.dinomod.entity;

import static java.util.Map.entry;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The ruler of the sea. Never leaves the water, and dies when it has to. */
public class MegalodonEntity extends DinosaurEntity {
    /** How long it lasts out of the water before that starts to kill it, in ticks. */
    private static final int BREATH = 600;
    /** How far it notices players on land, and in the water or right next to it, in blocks. */
    private static final double SIGHT = 8.0;
    private static final double WATER_SIGHT = 40.0;
    /** Share of its health it gets back from a kill. */
    private static final float HEALING = 0.05F;
    /** Enough to break any boat. */
    private static final float BOAT_DAMAGE = 20.0F;
    private static final List<String> TEETH = List.of("up_teeth_1", "up_teeth_corner_1", "up_teeth_side_1", "up_teeth_2", "up_teeth_corner_2", "up_teeth_side_2", "low_teeth_1", "low_teeth_corner_1", "low_teeth_side_1", "low_teeth_2", "low_teeth_corner_2", "low_teeth_side_2");
    /** When she calls while she looks for her pup, and when a pup slaps the water for joy, in ticks. */
    private static final int CALL_TICK = 51;
    private static final Set<Integer> SLAPS = Set.of(22, 31, 40);
    private static final float SLAP_LOUDNESS = 0.3F;
    /** From here on it has marks of its prey at its snout, as a share of an adult. One of so many grown males has scars. */
    private static final float SCRATCHED = 0.7F;
    private static final int SCARRED = 3;
    /** They live alone in shallow water at the coast, and their mother only comes now and then. */
    private static final Mammal YOUNG = new Mammal(12, 25 * 20, 3, new Sound(SoundEvents.ELDER_GUARDIAN_AMBIENT, 1.6F, 1.7F), new Gestation(60, 0.1F)).withVisits();
    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("megalodon", 0.0F, 0.0F, 13.0F, 1100.0F, 220.0F, 25.0F, 120, YOUNG, naturalColors(),
        new Physique(1.0F, 0.0F, 5.9F, 0.9F, 0.5F, 16.0F, 1.0F, 4.5F, 0.1F, 0.0F, 200, false, new Physique.Agility(4.0F, 1.0F, 0.02F, 0.05F)), sounds(),
        new Mount("chest_top", new Vector3f(0.0F, 85.3F, -46.0F), 0.0F, 0.0F, new Mount.BiteArea(3.0F, 15.0F, 8.0F, 6.0F, 2.0F), 0.0F, 4.0F, 19.0F), Attacks.BITES, null, null,
        new Dive(new FreeMotion(9.0F, 15.0F, 1.5F, 5.0F, 8.0F, 2.5F, 50.0F, 45.0F), 15.0F, 0.0F, 3.1F, 10.6F, 8.2F, 0.0F, 1.0F, true), null, true, hitRegions(),
        newborn(),
        Sexes.of(Look.scaled(0.85), Look.SAME));

    /** Only his teeth are in the flank of the other one, who swims past him to the left. */
    private static final DuelStyle DUEL = new DuelStyle(new Vec3(0.0, -1.0, 11.5), -90.0F);

    private boolean feeding;

    public MegalodonEntity(EntityType<? extends MegalodonEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.GUARDIAN_FLOP, 3.0F, 0.5F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.6F, 0.4F),
            new Sound(SoundEvents.HORSE_BREATHE, 1.5F, 0.4F),
            new Sound(SoundEvents.ELDER_GUARDIAN_AMBIENT, 4.0F, 0.5F),
            new Sound(SoundEvents.EVOKER_FANGS_ATTACK, 1.6F, 0.55F),
            new Sound(SoundEvents.GENERIC_EAT, 1.5F, 0.5F),
            new Sound(SoundEvents.ELDER_GUARDIAN_HURT, 3.0F, 0.5F),
            new Sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2.0F, 0.5F),
            new Sound(SoundEvents.ELDER_GUARDIAN_AMBIENT, 3.0F, 0.7F));
    }

    private static ColorPalette naturalColors() {
        return new ColorPalette(List.of(
            // Back
            List.of(natural(STEEL, 12), natural(SLATE, 7), natural(GREY, 6), natural(BROWN, 4), natural(NAVY, 4), natural(CHARCOAL, 2), natural(TEAL, 1), natural(WHITE, 1)),
            // Belly
            List.of(natural(WHITE, 10), natural(CREAM, 6), natural(GREY, 3), natural(BONE, 3)),
            // Stripes and fin tips
            List.of(natural(CHARCOAL, 10), natural(SOOT, 7), natural(BLACK, 5), natural(NAVY, 4), natural(UMBER, 3), natural(GREY, 1)),
            // Fins
            List.of(natural(STEEL, 12), natural(SLATE, 7), natural(GREY, 6), natural(NAVY, 4), natural(BROWN, 3), natural(CHARCOAL, 2)),
            // Eyes
            List.of(natural(NAVY, 10), natural(BLACK, 8), natural(AMBER, 2), natural(RED, 1)),
            // Teeth
            List.of(natural(IVORY, 10), natural(BONE, 6), natural(CREAM, 3))));
    }

    /** Its skin lies on plates of their own around the old body. Small ones that others cover have no box of their own. */
    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "snout", "jaw", "head_top", "snout_top", "jaw_front").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("neck_upper", "neck_lower", "chest", "torso", "body", "body_low", "torso_low", "chest_low", "body_top", "torso_top", "chest_top", "dorsal_fin", "neck_upper_top", "neck_upper_low", "neck_lower_top", "neck_lower_low")
            .forEach(bone -> regions.put(bone, HitRegion.BODY));
        List.of("tail_1", "tail_2", "tail_3", "tail_4", "tail_5", "tail_1_top", "tail_1_low", "tail_2_top", "tail_2_low", "tail_fin_upper", "tail_fin_upper_2", "tail_fin_lower").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        for (String side : List.of("left_", "right_")) {
            List.of("head_side", "snout_side", "jaw_side").forEach(bone -> regions.put(side + bone, HitRegion.HEAD));
            List.of("neck_upper_side", "neck_lower_side", "chest_side", "chest_upper", "chest_lower", "torso_side", "torso_upper", "torso_lower", "body_side", "body_upper", "body_lower").forEach(bone -> regions.put(side + bone, HitRegion.BODY));
            List.of("tail_1_side", "tail_2_side").forEach(bone -> regions.put(side + bone, HitRegion.TAIL));
            List.of("pectoral", "pectoral_2").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
        }
        return regions;
    }

    /** Short and round, with a big head and big eyes. */
    private static NewbornShape.Parts newborn() {
        Map<String, Float> sizes = new HashMap<>(Map.ofEntries(entry("body", 1.1F), entry("torso", 1.16F), entry("chest", 1.22F), entry("neck_lower", 1.3F), entry("neck_upper", 1.42F), entry("head", 1.68F),
            entry("snout", 1.6F), entry("jaw_upper", 1.6F), entry("jaw", 1.6F), entry("eye", 3.9F), entry("eyelid", 3.85F), entry("tail_1", 1.08F),
            entry("tail_2", 0.96F), entry("tail_3", 0.78F), entry("tail_4", 0.6F), entry("tail_5", 0.54F), entry("tail_fin_upper", 0.74F), entry("tail_fin_lower", 0.78F),
            entry("dorsal_fin", 0.72F), entry("dorsal_fin_3", 0.78F), entry("pectoral", 1.3F), entry("pelvic", 1.05F)));
        TEETH.forEach(teeth -> sizes.put(teeth, 0.78F));
        return new NewbornShape.Parts(sizes, Map.of("eye", 3.0F, "eyelid", -2.4F, "body_low", 2.0F, "torso_low", 3.0F, "chest_low", 2.0F), 0.0F,
            Map.ofEntries(entry("torso", 23.0F), entry("chest", 26.0F), entry("neck_lower", 6.0F), entry("neck_upper", 4.0F), entry("head", 11.0F), entry("snout", 7.0F),
                entry("jaw_upper", 3.0F), entry("jaw", 2.0F), entry("tail_1", -26.0F), entry("tail_2", -12.0F), entry("tail_3", -9.0F), entry("tail_4", -7.0F)));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 260.0)
            .add(Attributes.MOVEMENT_SPEED, 0.2)
            .add(Attributes.ATTACK_DAMAGE, 24.0)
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
        goalSelector.addGoal(2, new SeaHuntGoal(this, new HuntGoal.Reach(10.0F, 14.5F), new HuntGoal.Reach(7.5F, 12.0F)));
        goalSelector.addGoal(3, new FloatInPlaceGoal(this));
        goalSelector.addGoal(3, new SwimForFoodGoal(this));
        goalSelector.addGoal(4, new ScavengeGoal(this, 1.0, new HuntGoal.Reach(0.0F, 12.0F), false));
        goalSelector.addGoal(4, new SwimAfterOwnerGoal(this));
        goalSelector.addGoal(5, new LostGoal(this));
        goalSelector.addGoal(6, new CruiseGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new AttackOnSightGoal(this, SIGHT, WATER_SIGHT));
        targetSelector.addGoal(5, new SmellPreyGoal(this));
    }

    /** Whether prey has left marks at its snout. */
    public boolean hasScratches() {
        return growth().share() >= SCRATCHED;
    }

    /** Whether it carries the scars of old fights. Always the same ones do. */
    public boolean hasScars() {
        return !isFemale() && growth().isAdult() && Math.floorMod(getUUID().hashCode(), SCARRED) == 0;
    }

    @Override
    protected void onActionTick(DinosaurAction action, int tick) {
        if (action == DinosaurAction.SEARCH && tick == CALL_TICK) {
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
        return 0.16F;
    }

    @Override
    public int getMaxAirSupply() {
        return BREATH;
    }

    @Override
    public DuelStyle duelStyle() {
        return DUEL;
    }

    /** They keep off each other, unless one of them started it. */
    @Override
    public boolean canBite(LivingEntity target) {
        return super.canBite(target) && (target.getType() != getType() || target == getTarget() || riding().rider() != null);
    }

    /** Boats do not save anyone from it. */
    @Override
    public boolean doHurtTarget(Entity target) {
        breakBoat(target, BOAT_DAMAGE);
        return super.doHurtTarget(target);
    }

    /** Shakes its prey to pieces. A wild one swallows fish whole. */
    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim) {
        heal(getMaxHealth() * HEALING);
        if (!Food.isFish(victim)) {
            feeding = true;
        } else if (!isTame()) {
            chew(new ItemStack(Items.COD));
            super.killedEntity(level, victim);
            return false;
        }
        return super.killedEntity(level, victim);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (feeding && !isActing()) {
            feeding = false;
            perform(DinosaurAction.THRASH);
        }
    }

    @Override
    public int getMaxHeadYRot() {
        return 30;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }
}
