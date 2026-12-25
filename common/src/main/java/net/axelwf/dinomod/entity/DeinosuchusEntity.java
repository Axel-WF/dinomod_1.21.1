package net.axelwf.dinomod.entity;

import static net.axelwf.dinomod.entity.ColorPalette.natural;
import static net.axelwf.dinomod.entity.DinosaurColor.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.DinosaurSounds.Sound;
import net.axelwf.dinomod.entity.ai.AmbushGoal;
import net.axelwf.dinomod.entity.ai.AttackOnSightGoal;
import net.axelwf.dinomod.entity.ai.BaskGoal;
import net.axelwf.dinomod.entity.ai.DrownGoal;
import net.axelwf.dinomod.entity.ai.FishGoal;
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FloatInPlaceGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.GuardNestGoal;
import net.axelwf.dinomod.entity.ai.Haunt;
import net.axelwf.dinomod.entity.ai.HauntWaterGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.HuntPreyGoal;
import net.axelwf.dinomod.entity.ai.LungeGoal;
import net.axelwf.dinomod.entity.ai.ReturnToWaterGoal;
import net.axelwf.dinomod.entity.ai.RivalGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.Shore;
import net.axelwf.dinomod.entity.ai.ShoreStrollGoal;
import net.axelwf.dinomod.entity.ai.SwimAfterOwnerGoal;
import net.axelwf.dinomod.entity.ai.WarnOffGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.minecraft.server.level.ServerLevel;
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

/** A giant crocodile. Lies in the water with nothing but its eyes out, throws itself at whoever comes to the bank, drags him in and rolls with him. */
public class DeinosuchusEntity extends DinosaurEntity {
    private static final float SCALE = 1.2F;
    /** For a moment on land, and what is left after that. In the water it keeps the first one. */
    private static final float RUN_SPEED = 2.1F;
    private static final double TIRED_SPEED = 1.3;
    private static final int BURST_TICKS = 60;
    private static final int BREATHER_TICKS = 160;
    private static final int ATTACK_PAUSE = 14;
    private static final int ATTACK_PAUSE_ON_LAND = 32;
    /** With a rider. Slow on land, but the water carries it. */
    private static final float RIDDEN_SPEED = 1.75F;
    /** Targets that do not stand taller than this are bitten at the ground. A player does not. */
    private static final float LOW_BITE_HEIGHT = 2.2F / SCALE;
    private static final HuntGoal.Reach BITE = new HuntGoal.Reach(5.0F, 9.0F);
    /** How far it notices players, in blocks. The second one is for those in the water or right next to it. */
    private static final double SIGHT = 16.0;
    private static final double WATER_SIGHT = 28.0;
    private static final double WATERSIDE = 6.0;
    /** How close a Spinosaurus gets. */
    private static final double RIVAL_DISTANCE = 26.0;
    /** How far from the water it hunts, and how far it strolls. In blocks. */
    private static final double HUNTING_GROUND = 14.0;
    private static final double SHORE = 10.0;
    /** Whoever is this close to it gets bitten all the same. */
    private static final double SELF_DEFENSE = 8.0;
    /** From how far away others notice it while only its eyes are out, compared to anybody else. */
    private static final float SUNKEN = 0.3F;
    /** When it hisses in a warning. */
    private static final int HISS_TICK = 9;

    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("deinosuchus", 3.3F, 4.4F, 8.0F, 1100.0F, 200.0F, 20.0F, 120, new EggTraits(EggTraits.Size.LARGE, 60, 60.0F), 30, naturalColors(),
        new Physique(2.9F, 0.9F, 2.8F, 0.6F, 0.4F, 12.0F, 1.0F, 56.0F / 16.0F, 0.5F, 0.0F, 200, true, new Physique.Agility(4.5F, 1.1F, 0.04F, 0.05F)), sounds(),
        new Mount("torso", new Vector3f(0.0F, 56.5F, -8.0F), 1.15F, RIDDEN_SPEED,
            new Mount.BiteArea(4.5F, 10.0F, 5.0F, 5.0F, 1.5F), LOW_BITE_HEIGHT, 3.8F, 15.0F),
        Attacks.BITES, null, null,
        new Dive(new FreeMotion(10.0F, 16.0F, 3.0F, 6.0F, 9.0F, 4.0F, 65.0F, 45.0F), 10.0F, 0.8F, 2.0F, 8.2F, 3.6F, 3.0F, 1.15F, false), null, false, hitRegions(), newborn());

    private static final Grasp GRASP = new Grasp(1.2F / SCALE, 2.25F / SCALE, 5.0F, null, null,
        new Grasp.Jaws("head", "jaw", new Vector3f(0.0F, -4.9F, -71.5F), new Mount.BiteArea(5.2F, 9.4F, 3.2F, 4.6F, 1.0F), 8.0F, 2.5F, 1.5F, 5.0F, 14.0F, 400,
            new DeathRoll(2, 4, 6.0F, 2.0F, 2.0F, 3.0F, 2.6F, 4.0F, List.of(DinosaurAction.SNAP_LEFT, DinosaurAction.SNAP_RIGHT))));
    /** To both sides with its jaws, and with its tail to whoever is behind it. */
    private static final Mount.BiteArea BESIDE = new Mount.BiteArea(3.0F, 8.5F, 4.5F, 3.6F, 0.5F);
    private static final Mount.BiteArea BEHIND = new Mount.BiteArea(3.0F, 10.5F, 7.0F, 2.5F, 0.5F);
    private static final List<Blow> BLOWS = List.of(
        new Blow(DinosaurAction.SNAP_LEFT, new Blow.Arc(BESIDE, -48.0F, false), 1.0F, 0.75F, 0.4F),
        new Blow(DinosaurAction.SNAP_RIGHT, new Blow.Arc(BESIDE, 48.0F, true), 1.0F, 0.75F, 0.4F),
        new Blow(DinosaurAction.TAIL_WHIP_LEFT, new Blow.Arc(BEHIND, -142.0F, false), 1.0F, 0.75F, 0.4F),
        new Blow(DinosaurAction.TAIL_WHIP_RIGHT, new Blow.Arc(BEHIND, 142.0F, true), 1.0F, 0.75F, 0.4F));
    private static final Hide HIDE = new Hide(7.0, null, null, new Hide.Lurk(120, 12.0, 2.4F));

    public DeinosuchusEntity(EntityType<? extends DeinosuchusEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    /** All head and eyes, with a short snout, a short tail, and hardly any plates and teeth yet. */
    private static NewbornShape.Parts newborn() {
        Map<String, Float> sizes = new HashMap<>(Map.of("thigh", 0.8F, "arm", 0.79F, "tail_1", 0.55F));
        sizes.putAll(Map.of("head", 1.6F, "cheek", 1.3F, "brow", 2.2F, "brow_ridge", 1.6F, "brow_front", 1.0F, "brow_back", 1.7F, "eye", 3.7F, "eyelid", 3.7F));
        sizes.putAll(Map.of("snout", 1.1F, "upper_jaw", 1.05F, "nose", 1.1F, "jaw", 1.48F, "jaw_side", 1.2F, "jaw_front", 1.03F));
        sizes.putAll(Map.of("fang", 0.45F, "nose_fang", 0.45F, "jaw_fang", 0.4F, "jaw_teeth", 0.6F));
        List.of("neck", "neck_side", "front_1", "front_2", "middle_1", "middle_2", "middle_3", "rear_1", "rear_2").forEach(plate -> sizes.put("armor_" + plate, 0.5F));
        IntStream.rangeClosed(1, 10).forEach(plate -> sizes.put("armor_tail_" + plate, 0.5F));
        return new NewbornShape.Parts(sizes, Map.of("head", -10.0F), 0.0F);
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.HOGLIN_STEP, 1.2F, 0.5F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.5F, 0.4F),
            new Sound(SoundEvents.HORSE_BREATHE, 1.5F, 0.45F),
            new Sound(SoundEvents.RAVAGER_ROAR, 4.0F, 0.42F),
            new Sound(SoundEvents.EVOKER_FANGS_ATTACK, 1.6F, 0.55F),
            new Sound(SoundEvents.GENERIC_EAT, 1.5F, 0.6F),
            new Sound(SoundEvents.RAVAGER_STUNNED, 3.0F, 0.5F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 4.0F, 0.4F),
            new Sound(SoundEvents.RAVAGER_AMBIENT, 3.0F, 0.45F),
            new Sound(SoundEvents.CAT_HISS, 3.0F, 0.5F));
    }

    /** Half of them like the mud, some greener, some nearly black, and seldom pale. */
    private static ColorPalette naturalColors() {
        return ColorPalette.oneOf(List.of(
            natural(look(SWAMP, BONE, SOOT, SOOT, AMBER, CHARCOAL), 50),
            natural(look(OLIVE, SAND, UMBER, UMBER, AMBER, CHARCOAL), 22),
            natural(look(MOSS, BONE, SOOT, SOOT, AMBER, CHARCOAL), 13),
            natural(look(BASALT, GREY, CHARCOAL, CHARCOAL, GOLD, BLACK), 12),
            natural(look(SAND, CREAM, WALNUT, OLIVE, ORANGE, UMBER), 3)));
    }

    /** Upper coat, belly, bands, plates, eyes, and claws. */
    private static ColorPalette look(DinosaurColor... colors) {
        return new ColorPalette(List.of(colors).stream().map(color -> List.of(natural(color, 1))).toList());
    }

    /** The plates cover its back and nothing else, so it is open from the side and from below. Those on the tail are only for show. */
    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "snout", "upper_jaw", "nose", "jaw", "jaw_front", "jaw_line").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("neck_upper", "neck_lower", "throat", "chest", "torso", "body", "belly", "keel").forEach(bone -> regions.put(bone, HitRegion.BODY));
        // The ridge that carries the plates is higher than some of them.
        List.of("back_front", "back_rear").forEach(bone -> regions.put(bone, HitRegion.PLATE));
        IntStream.rangeClosed(1, 10).forEach(i -> regions.put("tail_" + i, HitRegion.TAIL));
        for (String side : List.of("left_", "right_")) {
            List.of("arm", "forearm", "hand", "thigh", "shin", "metatarsus", "foot").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
            List.of("neck", "neck_side", "front_1", "front_2", "middle_1", "middle_2", "middle_3", "rear_1", "rear_2").forEach(plate -> regions.put(side + "armor_" + plate, HitRegion.PLATE));
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.SCALE, SCALE)
            .add(Attributes.MAX_HEALTH, 300.0)
            .add(Attributes.MOVEMENT_SPEED, 0.2)
            .add(Attributes.ATTACK_DAMAGE, 18.5)
            .add(Attributes.ATTACK_KNOCKBACK, 1.5)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.STEP_HEIGHT, 2.5)
            .add(Attributes.SAFE_FALL_DISTANCE, 8.0)
            .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        Haunt haunt = new Haunt(this);
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new DrownGoal(this));
        goalSelector.addGoal(2, new AmbushGoal(this));
        goalSelector.addGoal(3, new LungeGoal(this, RUN_SPEED, BITE, new HuntGoal.Reach(4.2F, 7.8F), new HuntGoal.Reach(4.0F, 7.8F), LOW_BITE_HEIGHT, 4.0F, TIRED_SPEED, BURST_TICKS, BREATHER_TICKS, ATTACK_PAUSE, ATTACK_PAUSE_ON_LAND));
        goalSelector.addGoal(4, new ReturnToWaterGoal(this, haunt, RUN_SPEED, SHORE));
        goalSelector.addGoal(5, new FleeGoal(this, RUN_SPEED));
        goalSelector.addGoal(6, new FloatInPlaceGoal(this));
        goalSelector.addGoal(7, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(7, new ScavengeGoal(this, 1.3, BITE, true));
        goalSelector.addGoal(7, new ScavengeGoal(this, 1.3, BITE, false));
        goalSelector.addGoal(8, new SwimAfterOwnerGoal(this));
        goalSelector.addGoal(9, new FollowGoal(this));
        goalSelector.addGoal(10, new BaskGoal(this));
        goalSelector.addGoal(11, new HauntWaterGoal(this, haunt));
        goalSelector.addGoal(12, new ShoreStrollGoal(this, 1.0, haunt));
        goalSelector.addGoal(13, new LookAtPlayerGoal(this, Player.class, 24.0F));
        goalSelector.addGoal(14, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(2, new RivalGoal(this, RIVAL_DISTANCE));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new GuardNestGoal(this));
        targetSelector.addGoal(5, new AttackOnSightGoal(this, SIGHT, WATER_SIGHT, WATERSIDE));
        targetSelector.addGoal(6, new FishGoal(this));
        targetSelector.addGoal(7, new HuntPreyGoal(this));
        targetSelector.addGoal(8, new WarnOffGoal(this, 7.0, 2.5));
    }

    @Override
    public Grasp grasp() {
        return GRASP;
    }

    @Override
    public List<Blow> blows() {
        return BLOWS;
    }

    /** A bit more than 2 blocks long, instead of 6. */
    @Override
    protected float newbornSize() {
        return 0.1F;
    }

    @Override
    public Hide hide() {
        return HIDE;
    }

    /** Only while the water covers it. */
    @Override
    public float quietness() {
        return diving().isSwimming() ? SUNKEN : 1.0F;
    }

    @Override
    protected boolean warnsAt(int tick) {
        return tick == HISS_TICK;
    }

    /** A wild one leaves whoever has made it away from the water alone. */
    @Override
    public boolean canAttack(LivingEntity target) {
        return super.canAttack(target) && (isTame() || isBeside(target) || Shore.isNear(level(), target.position(), HUNTING_GROUND));
    }

    /** From skin to skin, because both can be long. */
    private boolean isBeside(LivingEntity target) {
        Vec3 own = closestPoint(target.position());
        return closestPoint(target, own).closerThan(own, SELF_DEFENSE);
    }

    /** Several of them share the same water. Left alone, they snap past each other there. */
    @Override
    public boolean canBite(LivingEntity target) {
        return super.canBite(target) && (target.getType() != getType() || target == getTarget() || riding().rider() != null);
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim) {
        return super.killedEntity(level, victim) && !food().swallows(victim);
    }

    @Override
    public int getMaxHeadYRot() {
        return 35;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }
}
