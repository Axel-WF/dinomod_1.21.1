package net.axelwf.dinomod.entity;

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
import net.axelwf.dinomod.entity.ai.BlowGoal;
import net.axelwf.dinomod.entity.ai.BrowseGoal;
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.GrazeGoal;
import net.axelwf.dinomod.entity.ai.HerdGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.JoinPackGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.ShieldYoungGoal;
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

/** The biggest of all. Eats from treetops, minds nobody, and carries a whole base with four seats on its back. */
public class BrachiosaurusEntity extends DinosaurEntity {
    private static final float RUN_SPEED = 1.55F;
    /** What stands higher than this above its feet is out of reach of its blows. */
    private static final float BLOW_HEIGHT = 7.0F;
    private static final float BLOW_REACH = 18.0F;
    /** How far in front of its centre its mouth reaches the ground. */
    private static final double MOUTH_DISTANCE = 18.3;
    private static final HuntGoal.Reach MOUTH = new HuntGoal.Reach(16.5F, 19.5F);
    private static final int CALL_TICK = 6;
    private static final List<String> NECK = List.of("neck_lower", "neck_2", "neck_3", "neck_4", "neck_upper", "neck_6", "neck_7", "neck_8", "head");

    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("brachiosaurus", 6.25F, 8.5F, 3.5F, 1600.0F, 300.0F, 30.0F, 180, new EggTraits(EggTraits.Size.LARGE, 60, 40.0F), 35, naturalColors(),
        new Physique(4.2F, 2.0F, 7.4F, 0.6F, 0.5F, 18.0F, 4.0F, 182.0F / 16.0F, 0.08F, 0.0F, 500, true, new Physique.Agility(2.0F, 0.3F, 0.008F, 0.02F)), sounds(),
        new Mount("torso", List.of(seat(23, -28), seat(-23, -28), seat(23, -4), seat(-23, -4)), 1.15F, RUN_SPEED,
            new Mount.BiteArea(9.0F, 18.5F, 20.0F, 6.0F, 2.0F), BLOW_HEIGHT, 6.0F, 16.0F),
        new Attacks(DinosaurAction.NECK_SWEEP_LEFT, DinosaurAction.NECK_SWEEP_LEFT, DinosaurAction.NECK_SWEEP_LEFT, 0.0F, null), null, null, null, null, true, hitRegions(),
        new NewbornShape.Parts(Map.of("head", 2.3F, "eye", 3.0F, "eyelid", 3.0F, "neck_lower", 0.62F, "thigh", 0.66F, "arm", 0.706F, "hand", 0.8F, "foot", 0.8F, "tail_1", 0.62F)),
        Sexes.of(Look.SAME, Look.scaled(0.95).sizes(Map.of("crest", 0.8F))));

    private static final Browse BROWSE = Browse.of(SPECIES, NECK, new Vector3f(0.0F, -8.0F, -42.0F), 10.0F, 5);

    private static final Mount.BiteArea IN_FRONT = SPECIES.mount().bite();
    private static final Mount.BiteArea BEHIND = new Mount.BiteArea(6.5F, 16.0F, 17.0F, 5.0F, 2.0F);
    /** When its long tail comes around. */
    private static final Blow.Ticks SWEEP = new Blow.Ticks(14, 19);
    private static final List<Blow> BLOWS = List.of(
        new Blow(DinosaurAction.NECK_SWEEP_LEFT, new Blow.Arc(IN_FRONT, 0.0F, false), 1.0F, 1.6F, 0.55F),
        new Blow(DinosaurAction.NECK_SWEEP_RIGHT, new Blow.Arc(IN_FRONT, 0.0F, true), 1.0F, 1.6F, 0.55F),
        new Blow(DinosaurAction.TAIL_WHIP_LEFT, SWEEP, new Blow.Arc(BEHIND, 180.0F, false), 1.0F, 1.8F, 0.5F),
        new Blow(DinosaurAction.TAIL_WHIP_RIGHT, SWEEP, new Blow.Arc(BEHIND, 180.0F, true), 1.0F, 1.8F, 0.5F),
        new Blow(DinosaurAction.QUAKE, DinosaurAction.QUAKE_RIDDEN, null, new Blow.Ring(3.6F, 4.0F, 8.5F, 4.0F), 1.5F, 0.9F, 0.9F));

    private static final List<String> EMBERS = List.of("station_furnace");
    private static final List<Station> STATIONS = List.of(
        new Station(Station.Kind.CHEST, new Vector3f(-17.0F, 81.0F, 23.0F), new Vector3f(28.0F, 14.0F, 13.0F)),
        new Station(Station.Kind.CRAFTING, new Vector3f(-24.0F, 81.0F, 7.0F), new Vector3f(14.0F, 14.0F, 14.0F)),
        new Station(Station.Kind.FURNACE, new Vector3f(-24.0F, 81.0F, -8.5F), new Vector3f(14.0F, 14.0F, 14.0F), new Vector3f(-25.0F, 103.0F, -8.0F)),
        new Station(Station.Kind.BED, new Vector3f(24.0F, 79.0F, 13.0F), new Vector3f(14.0F, 10.0F, 29.0F), new Vector3f(24.0F, 83.0F, -1.0F)));

    public BrachiosaurusEntity(EntityType<? extends BrachiosaurusEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    /** @param left of its middle, in pixels like the other one */
    private static Vector3f seat(float left, float behind) {
        return new Vector3f(-left, 218.0F, behind);
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 1.2F, 0.5F),
            new Sound(SoundEvents.GENERIC_SWIM, 1.0F, 0.4F),
            new Sound(SoundEvents.HORSE_BREATHE, 2.0F, 0.3F),
            new Sound(SoundEvents.RAVAGER_STUNNED, 5.0F, 0.5F),
            new Sound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 0.5F),
            new Sound(SoundEvents.HORSE_EAT, 2.0F, 0.5F),
            new Sound(SoundEvents.RAVAGER_STUNNED, 4.0F, 0.5F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 5.0F, 0.5F),
            new Sound(SoundEvents.RAVAGER_AMBIENT, 4.0F, 0.5F),
            new Sound(SoundEvents.RAVAGER_AMBIENT, 4.0F, 0.6F));
    }

    /** Slate blue and grey, some of them brown or olive, and seldom pale. In this order: coat, underside, blotches, crest and the ring around the eyes, eyes, claws and teeth. */
    private static ColorPalette naturalColors() {
        return ColorPalette.oneOf(List.of(
            natural(look(STEEL, ASH, SLATE, TEAL, AMBER, BONE), 10),
            natural(look(BROWN, TAN, WALNUT, ORANGE, AMBER, BONE), 5),
            natural(look(SLATE, GREY, CHARCOAL, TEAL, AMBER, BONE), 4),
            natural(look(OLIVE, CREAM, BASALT, GOLD, AMBER, BONE), 4),
            natural(look(DUNE, IVORY, TAN, TEAL, HONEY, CREAM), 1)))
            .hers(4, TEAL, BASALT, ORANGE, CHESTNUT, GOLD, SAND);
    }

    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "crest", "jaw", "neck_7", "neck_8").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("neck_lower", "neck_2", "neck_3", "neck_4", "neck_upper", "neck_6", "chest", "torso", "body", "withers", "back_front", "back_rear", "rump", "belly", "belly_hips",
            "left_flank", "right_flank").forEach(bone -> regions.put(bone, HitRegion.BODY));
        IntStream.rangeClosed(1, 9).forEach(i -> regions.put("tail_" + i, HitRegion.TAIL));
        for (String side : List.of("left_", "right_")) {
            List.of("arm", "forearm", "hand", "thigh", "shin", "metatarsus", "foot").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 420.0)
            .add(Attributes.MOVEMENT_SPEED, 0.226)
            .add(Attributes.ATTACK_DAMAGE, 24.0)
            .add(Attributes.ATTACK_KNOCKBACK, 2.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.STEP_HEIGHT, 3.0)
            .add(Attributes.SAFE_FALL_DISTANCE, 12.0)
            .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeaveWaterGoal(this, 1.3));
        goalSelector.addGoal(2, new ShieldYoungGoal(this, RUN_SPEED, 2));
        goalSelector.addGoal(3, new FleeGoal(this, RUN_SPEED));
        goalSelector.addGoal(4, new BlowGoal(this, RUN_SPEED, BLOW_REACH, BLOW_HEIGHT));
        goalSelector.addGoal(5, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(5, new BrowseGoal(this, true));
        goalSelector.addGoal(5, new ScavengeGoal(this, 1.2, MOUTH, true));
        goalSelector.addGoal(5, new ScavengeGoal(this, 1.2, MOUTH, false));
        goalSelector.addGoal(6, new GrazeGoal(this, MOUTH_DISTANCE, true));
        goalSelector.addGoal(6, new FollowGoal(this));
        goalSelector.addGoal(7, new BrowseGoal(this, false));
        goalSelector.addGoal(8, new HerdGoal(this, 1.0));
        goalSelector.addGoal(9, new GrazeGoal(this, MOUTH_DISTANCE, false));
        goalSelector.addGoal(10, new StrollGoal(this, 1.0));
        goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 32.0F));
        goalSelector.addGoal(12, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new JoinPackGoal(this));
    }

    @Override
    protected List<String> neckBones() {
        return NECK;
    }

    @Override
    public Browse browse() {
        return BROWSE;
    }

    @Override
    public List<Blow> blows() {
        return BLOWS;
    }

    @Override
    protected List<Station> saddleStations() {
        return STATIONS;
    }

    @Override
    public List<String> saddleEmbers() {
        return EMBERS;
    }

    /** Oaks, birches and dark oaks, but not the giants among the spruces and jungle trees. */
    @Override
    public int tramples() {
        return 48;
    }

    @Override
    protected float newbornSize() {
        return 0.14F;
    }

    @Override
    protected float bellyHeight() {
        return 4.5F;
    }

    /** Its rider makes the ground shake. */
    @Override
    protected void pounce() {
        striking().stomp();
    }

    /** The young ones in the wild leave fighting to their parents. */
    @Override
    public boolean isTimid() {
        return super.isTimid() || !isTame() && !growth().hasReached(GrowthStage.ADOLESCENT);
    }

    /** Its eyes are far above its box, where a trunk next to its neck would count as a wall that it is stuck in. */
    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    protected boolean warnsAt(int tick) {
        return tick == CALL_TICK;
    }

    @Override
    public int getMaxHeadYRot() {
        return 70;
    }

    @Override
    public int getMaxHeadXRot() {
        return 35;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }
}
