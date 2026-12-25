package net.axelwf.dinomod.entity;

import static net.axelwf.dinomod.entity.ColorPalette.look;
import static net.axelwf.dinomod.entity.ColorPalette.natural;
import static net.axelwf.dinomod.entity.DinosaurColor.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.DinosaurSounds.Sound;
import net.axelwf.dinomod.entity.ai.ChargeGoal;
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.GrazeGoal;
import net.axelwf.dinomod.entity.ai.HerdGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.JoinPackGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.PlayGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.ShakeTreeGoal;
import net.axelwf.dinomod.entity.ai.SparGoal;
import net.axelwf.dinomod.entity.ai.StrollGoal;
import net.axelwf.dinomod.entity.ai.WarnOffGoal;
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
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Small, hot-headed, and with a skull like a hammer. Whoever it hits is dizzy, and dinosaurs pass out sooner or later. Shakes trees, too. */
public class PachycephalosaurusEntity extends DinosaurEntity {
    /** The scale of a male. The model is bigger than the animal, so lengths that were picked in the world are divided by this. */
    private static final float SCALE = 0.7F;
    private static final double FEMALE_SCALE = 0.65 / SCALE;
    private static final float RUN_SPEED = 2.3F;
    /** What a headbutt on the run still reaches, in blocks. */
    private static final float LOW_ATTACK_HEIGHT = 2.4F / SCALE;
    /** How high its head comes in, in blocks at scale 1. */
    private static final float ATTACK_HEIGHT = 1.9F;
    /** How far in front of its centre its beak reaches the ground. */
    private static final double MOUTH_DISTANCE = 3.8;
    private static final HuntGoal.Reach MOUTH = new HuntGoal.Reach(3.0F, 4.6F);
    /** Closer than this it warns, and closer than that it has had enough, in blocks from its body. */
    private static final double WARNS_AT = 9.0;
    private static final double TOO_CLOSE = 5.5;
    private static final int PATIENCE = 2;
    /** It gets going faster than bigger ones. */
    private static final double RUN_UP = 8.5;
    /** With a rider its head must not swing around into his lap, in degrees. */
    private static final int HEAD_TURN = 60;
    private static final int RIDDEN_HEAD_TURN = 35;
    private static final Set<Integer> SNORT_TICKS = Set.of(5, 10, 15);
    /** When it barks for the second time, and stamps. */
    private static final int SECOND_BARK_TICK = 18;
    /** When the domes of two males meet: once in the run-up, and once in every round of pushing. */
    private static final int CRASH_TICK = 16;
    private static final int PUSH_CRASH_TICK = 39;
    private static final int PUSH_TICKS = 56;
    private static final Sound CRACK = new Sound(SoundEvents.GOAT_RAM_IMPACT, 1.6F, 0.65F);
    private static final Concussion CONCUSSION = new Concussion(6.0F, 50);
    private static final Shake SHAKE = new Shake(DinosaurAction.RAM_TREE, 6.5, 10);
    private static final Attacks HEADBUTTS = Attacks.headbutts(0.35F);
    private static final Mount.BiteArea BESIDE = new Mount.BiteArea(1.0F, 6.0F, 4.5F, 4.6F, 1.5F);
    private static final List<Blow> SIDE_BUTTS = List.of(
        new Blow(DinosaurAction.SIDE_BUTT_LEFT, new Blow.Arc(BESIDE, -45.0F, false), 1.0F, 0.9F, 0.35F),
        new Blow(DinosaurAction.SIDE_BUTT_RIGHT, new Blow.Arc(BESIDE, 45.0F, true), 1.0F, 0.9F, 0.35F));
    /** Knobs and spikes on both sides of the skull. The side is in the middle of their names, so each has to be there. */
    private static final List<String> SPIKES = List.of("spike_armor_right_1", "spike_armor_right_2", "spike_armor_right_3", "spike_armor_right_4",
        "spike_armor_left_1", "spike_armor_left_2", "spike_armor_left_3", "spike_armor_left_4");
    private static final float SMALL_SPIKES = 0.55F;
    private static final Sexes SEXES = new Sexes(
        new Sexes.Look(Map.of(), 1.0F, List.of(), Map.of(), HEADBUTTS, true, null),
        // Without the dome she does not run into anybody, but her skull is still hard enough.
        new Sexes.Look(Map.of(Attributes.SCALE, FEMALE_SCALE, Attributes.MAX_HEALTH, 0.9, Attributes.ATTACK_DAMAGE, 0.85), 1.1F,
            List.of("dome_male"), withSpikes(Map.of("head", 0.95F)), HEADBUTTS, false, null),
        0.6F);
    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("pachycephalosaurus", 2.5F, 6.6F, 2.0F, 240.0F, 180.0F, 8.0F, 45, new EggTraits(EggTraits.Size.SMALL, 30, 40.0F), 10, naturalColors(),
        new Physique(0.85F, 0.8F, 2.75F, 0.25F, 0.35F, 5.0F / SCALE, 1.1F / SCALE, 43.0F / 16.0F, 0.09F, 1.8F / SCALE, 70, false, new Physique.Agility(10.0F, 2.8F, 0.055F, 0.085F)), sounds(),
        new Mount("torso", new Vector3f(0.0F, 61.71F, -9.0F), 1.3F, RUN_SPEED,
            new Mount.BiteArea(0.6F / SCALE, 5.0F / SCALE, 3.2F / SCALE, 3.3F / SCALE, 1.5F / SCALE), LOW_ATTACK_HEIGHT, 2.0F, 6.5F / SCALE), HEADBUTTS, null, null, null,
        new Charge(5.0F, 12.0F, 1.6F, 3.5F, 3.0F, 13.0F, 4.9F), true, hitRegions(),
        new NewbornShape.Parts(withSpikes(Map.of("head", 1.35F, "eye", 1.7F, "eyelid", 1.7F, "neck_lower", 0.85F, "thigh", 0.82F, "arm", 0.8F, "tail_1", 0.78F))), SEXES);

    public PachycephalosaurusEntity(EntityType<? extends PachycephalosaurusEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    private static Map<String, Float> withSpikes(Map<String, Float> others) {
        Map<String, Float> sizes = new HashMap<>(others);
        SPIKES.forEach(spike -> sizes.put(spike, SMALL_SPIKES));
        return sizes;
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.HOGLIN_STEP, 0.6F, 1.15F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.4F, 0.9F),
            new Sound(SoundEvents.HORSE_BREATHE, 0.8F, 0.95F),
            new Sound(SoundEvents.HOGLIN_ANGRY, 2.5F, 1.15F),
            new Sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.7F),
            new Sound(SoundEvents.HORSE_EAT, 0.9F, 0.95F),
            new Sound(SoundEvents.HOGLIN_HURT, 2.0F, 0.85F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 2.0F, 0.8F),
            new Sound(SoundEvents.HOGLIN_AMBIENT, 2.0F, 1.0F),
            new Sound(SoundEvents.HORSE_BREATHE, 2.5F, 0.6F));
    }

    /** Nearly half of them green like ferns, the others sandy, grey-blue or mossy, and seldom black with red. In this order: coat, belly and throat, back and bands, ring of the dome, eyes, beak and claws. */
    private static ColorPalette naturalColors() {
        return ColorPalette.oneOf(List.of(
            natural(look(FERN, CREAM, CHESTNUT, RED, AMBER, BROWN), 45),
            natural(look(FAWN, CREAM, UMBER, ORANGE, AMBER, WALNUT), 25),
            natural(look(STEEL, ASH, NAVY, YELLOW, GOLD, BASALT), 15),
            natural(look(MOSS, CREAM, RUST, ORANGE, AMBER, BROWN), 11),
            natural(look(CHARCOAL, BASALT, BLACK, RED, YELLOW, BASALT), 4)));
    }

    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "jaw").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("chest", "torso", "body", "neck_lower", "neck_upper").forEach(bone -> regions.put(bone, HitRegion.BODY));
        List.of("tail_1", "tail_2", "tail_3", "tail_4", "tail_5").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        regions.put("dome_male", HitRegion.HORN);
        for (String side : List.of("left_", "right_")) {
            List.of("thigh", "shin", "metatarsus", "foot", "arm", "forearm").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.SCALE, SCALE)
            .add(Attributes.MAX_HEALTH, 65.0)
            .add(Attributes.MOVEMENT_SPEED, 0.21)
            .add(Attributes.ATTACK_DAMAGE, 6.0)
            .add(Attributes.ATTACK_KNOCKBACK, 2.5)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
            .add(Attributes.STEP_HEIGHT, 1.25)
            .add(Attributes.SAFE_FALL_DISTANCE, 6.0)
            .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeaveWaterGoal(this, 1.7));
        goalSelector.addGoal(2, new FleeGoal(this, RUN_SPEED));
        goalSelector.addGoal(3, new ChargeGoal(this, RUN_SPEED, new HuntGoal.Reach(3.4F, 6.2F), new HuntGoal.Reach(2.6F, 5.4F), LOW_ATTACK_HEIGHT, 3.6F, RUN_UP));
        goalSelector.addGoal(4, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(4, new PlayGoal(this, DinosaurAction.LEAP));
        goalSelector.addGoal(4, new GrazeGoal(this, MOUTH_DISTANCE, true));
        goalSelector.addGoal(4, new ScavengeGoal(this, 1.5, MOUTH, true));
        goalSelector.addGoal(4, new ScavengeGoal(this, 1.5, MOUTH, false));
        goalSelector.addGoal(5, new SparGoal(this, 1.2, 0.0, PachycephalosaurusEntity::isGrownMale));
        goalSelector.addGoal(6, new FollowGoal(this));
        goalSelector.addGoal(7, new ShakeTreeGoal(this, SHAKE.reach()));
        goalSelector.addGoal(8, new HerdGoal(this, 1.2));
        goalSelector.addGoal(9, new GrazeGoal(this, MOUTH_DISTANCE, false));
        goalSelector.addGoal(10, new StrollGoal(this, 1.0));
        goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 20.0F));
        goalSelector.addGoal(12, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new JoinPackGoal(this));
        targetSelector.addGoal(5, new WarnOffGoal(this, WARNS_AT, TOO_CLOSE, PATIENCE));
    }

    /** Whether his dome is all there. */
    private static boolean isGrownMale(DinosaurEntity dinosaur) {
        return !dinosaur.isFemale() && dinosaur.dimorphism().maturity() == 1.0F;
    }

    @Override
    public Concussion concussion() {
        return CONCUSSION;
    }

    @Override
    public Shake shake() {
        return SHAKE;
    }

    @Override
    public List<Blow> blows() {
        return SIDE_BUTTS;
    }

    /** It hits with its head down, so it goes for the legs of a giant. */
    @Override
    public Vec3 placeToStrike(LivingEntity target) {
        return placeToStrikeLow(target, ATTACK_HEIGHT);
    }

    /** With a dome the key makes him charge as long as it is held. She and the young swing their heads. */
    @Override
    protected void pounce() {
        if (!charging().canCharge()) {
            perform(DinosaurAction.HEADBUTT);
        }
    }

    @Override
    protected void afterStrike(LivingEntity target) {
        play(CRACK);
    }

    @Override
    protected boolean warnsAt(int tick) {
        return SNORT_TICKS.contains(tick);
    }

    @Override
    protected void onActionTick(DinosaurAction action, int tick) {
        if (action == DinosaurAction.ROAR && tick == SECOND_BARK_TICK) {
            play(SPECIES.sounds().roar());
            slap(2.0F);
        } else if (action == DinosaurAction.SPAR_START && tick == CRASH_TICK || action == DinosaurAction.SPAR && tick % PUSH_TICKS == PUSH_CRASH_TICK) {
            play(CRACK);
        }
    }

    @Override
    public int getMaxHeadYRot() {
        return riding().rider() == null ? HEAD_TURN : RIDDEN_HEAD_TURN;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }
}
