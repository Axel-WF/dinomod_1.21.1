package net.axelwf.dinomod.entity;

import static net.axelwf.dinomod.entity.ColorPalette.natural;
import static net.axelwf.dinomod.entity.DinosaurColor.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.entity.DinosaurSounds.Sound;
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.GrabGoal;
import net.axelwf.dinomod.entity.ai.GrazeGoal;
import net.axelwf.dinomod.entity.ai.HerdGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.JoinPackGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.LostGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.ShieldYoungGoal;
import net.axelwf.dinomod.entity.ai.StrollGoal;
import net.axelwf.dinomod.entity.ai.WorkGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.axelwf.dinomod.work.Job;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Slow, huge and peaceful, until somebody hurts it or its herd. Throws people around with its trunk, carries two riders, brings wood and gives wool. */
public class MammothEntity extends DinosaurEntity {
    private static final float RUN_SPEED = 1.8F;
    /** What an uppercut on the run still reaches, in blocks. */
    private static final float LOW_ATTACK_HEIGHT = 5.0F;
    private static final float TUSK_HEIGHT = 2.5F;
    /** How far in front of its centre the trunk touches the ground when it eats. */
    private static final double MOUTH_DISTANCE = 4.4;
    private static final HuntGoal.Reach MOUTH = new HuntGoal.Reach(3.6F, 5.2F);
    /** Ticks between two times that it grabs somebody. */
    private static final int GRAB_INTERVAL = 200;
    private static final int LEAST_WOOL = 8;
    private static final int MOST_WOOL = 12;
    private static final int TRUMPET_TICK = 6;
    private static final Mammal MAMMAL = new Mammal(8, 2 * 60 * 20, 3, new Sound(SoundEvents.DONKEY_AMBIENT, 1.5F, 0.9F), new Gestation(60, 0.02F));

    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("mammoth", 3.5F, 5.0F, 2.5F, 850.0F, 200.0F, 18.0F, 120, MAMMAL, naturalColors(),
        // Between its tusks there is room for more than two people, so they reach further than they are thick.
        new Physique(1.7F, 0.9F, 3.1F, 0.5F, 1.2F, 11.0F, 1.0F, 78.0F / 16.0F, 0.1F, 0.0F, 200, true, new Physique.Agility(4.5F, 1.0F, 0.022F, 0.035F)), sounds(),
        new Mount("torso", List.of(new Vector3f(0.0F, 91.7F, -9.0F), new Vector3f(0.0F, 91.7F, 13.0F)), 1.35F, RUN_SPEED,
            new Mount.BiteArea(2.0F, 9.0F, 5.5F, 8.0F, 2.0F), LOW_ATTACK_HEIGHT, 3.2F, 14.0F), Attacks.UPPERCUTS, null, null, null, null, true, hitRegions(),
        new NewbornShape.Parts(Map.ofEntries(Map.entry("head", 1.55F), Map.entry("eye", 2.9F), Map.entry("eyelid", 2.9F), Map.entry("ear", 2.1F), Map.entry("neck_lower", 0.85F),
            Map.entry("trunk_1", 0.85F), Map.entry("tusk_1", 0.3F), Map.entry("thigh", 0.74F), Map.entry("arm", 0.763F), Map.entry("tail_1", 0.65F), Map.entry("hair_belly", 0.75F))));

    private static final Grasp GRASP = new Grasp(1.0F, 2.0F, 2.0F, null,
        new Grasp.Trunk("trunk_6", new Vector3f(-7.1F, -6.0F, 2.5F), 5.0F, 1.0F, 20, 5 * 20, 12.0F, 1.2F, 0.7F));
    private static final Job JOB = Job.felling(6.0, new Haul("trunk_6", new Vector3f(0.0F, -4.1F, 11.7F), new Vector3f(-8.0F, 0.0F, 0.0F), 52.0F, 9.0F));
    /** The long coat. Without it the short one below shows. */
    private static final int[] WOOL = IntStream.range(0, SPECIES.skeleton().bones().size())
        .filter(bone -> SPECIES.skeleton().bones().get(bone).name().startsWith("hair_")).toArray();

    private final Harvest harvest = new Harvest(Items.SHEARS, () -> new ItemStack(Items.BROWN_WOOL, random.nextIntBetweenInclusive(LEAST_WOOL, MOST_WOOL)), 20 * 60 * 20, SoundEvents.SHEEP_SHEAR, true);

    public MammothEntity(EntityType<? extends MammothEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.HOGLIN_STEP, 1.5F, 0.5F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.6F, 0.5F),
            new Sound(SoundEvents.HORSE_BREATHE, 1.5F, 0.4F),
            new Sound(SoundEvents.DONKEY_ANGRY, 4.0F, 0.55F),
            new Sound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.45F),
            new Sound(SoundEvents.HORSE_EAT, 1.5F, 0.55F),
            new Sound(SoundEvents.RAVAGER_STUNNED, 3.0F, 0.5F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 4.0F, 0.4F),
            new Sound(SoundEvents.RAVAGER_AMBIENT, 3.0F, 0.5F),
            new Sound(SoundEvents.DONKEY_AMBIENT, 3.0F, 0.6F));
    }

    /** Nearly always brown, some of them red or dark, and seldom pale. */
    private static ColorPalette naturalColors() {
        return ColorPalette.oneOf(List.of(
            natural(look(BROWN, TAN, UMBER, UMBER, AMBER, CREAM), 45),
            natural(look(RUST, TAN, UMBER, UMBER, AMBER, CREAM), 25),
            natural(look(UMBER, TAN, BLACK, BLACK, AMBER, CREAM), 22),
            natural(look(TAN, CREAM, BROWN, BROWN, AMBER, CREAM), 8)));
    }

    /** Coat, inner legs and shorn skin, dark strands, mane, eyes, and toenails. */
    private static ColorPalette look(DinosaurColor... colors) {
        return new ColorPalette(List.of(colors).stream().map(color -> List.of(natural(color, 1))).toList());
    }

    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "face", "jaw", "topknot").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        IntStream.rangeClosed(1, 9).forEach(i -> regions.put("trunk_" + i, HitRegion.HEAD));
        List.of("chest", "torso", "body", "hump", "rump", "belly", "neck_lower", "neck_upper").forEach(bone -> regions.put(bone, HitRegion.BODY));
        IntStream.rangeClosed(1, 4).forEach(i -> regions.put("tail_" + i, HitRegion.TAIL));
        for (String side : List.of("left_", "right_")) {
            List.of("arm", "forearm", "hand", "thigh", "shin", "metatarsus", "foot").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
            IntStream.rangeClosed(1, 8).forEach(i -> regions.put(side + "tusk_" + i, HitRegion.HORN));
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 260.0)
            .add(Attributes.MOVEMENT_SPEED, 0.21)
            .add(Attributes.ATTACK_DAMAGE, 18.0)
            .add(Attributes.ATTACK_KNOCKBACK, 1.5)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.STEP_HEIGHT, 3.0)
            .add(Attributes.SAFE_FALL_DISTANCE, 8.0)
            .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeaveWaterGoal(this, 1.5));
        goalSelector.addGoal(2, new ShieldYoungGoal(this, RUN_SPEED, 2));
        goalSelector.addGoal(3, new FleeGoal(this, RUN_SPEED));
        goalSelector.addGoal(4, new GrabGoal(this, RUN_SPEED, new HuntGoal.Reach(4.5F, 8.0F), new HuntGoal.Reach(4.0F, 7.5F), LOW_ATTACK_HEIGHT, 6.0F, new HuntGoal.Reach(4.0F, 6.0F), GRAB_INTERVAL));
        goalSelector.addGoal(5, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(5, new LostGoal(this));
        goalSelector.addGoal(5, new GrazeGoal(this, MOUTH_DISTANCE, true, true));
        goalSelector.addGoal(5, new ScavengeGoal(this, 1.3, MOUTH, true));
        goalSelector.addGoal(5, new ScavengeGoal(this, 1.3, MOUTH, false));
        goalSelector.addGoal(6, new WorkGoal(this, JOB));
        goalSelector.addGoal(6, new FollowGoal(this));
        goalSelector.addGoal(7, new HerdGoal(this, 1.0));
        goalSelector.addGoal(8, new GrazeGoal(this, MOUTH_DISTANCE, false, true));
        goalSelector.addGoal(9, new StrollGoal(this, 1.0));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 24.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new JoinPackGoal(this));
    }

    /** The tusks sweep up from the ground, so he goes for the legs of a giant and not for its head high above. */
    @Override
    public Vec3 placeToStrike(LivingEntity target) {
        return placeToStrikeLow(target, TUSK_HEIGHT);
    }

    @Override
    public Grasp grasp() {
        return GRASP;
    }

    @Override
    public Job job() {
        return JOB;
    }

    @Override
    public Harvest harvest() {
        return harvest;
    }

    @Override
    protected void adjust(Pose pose, float partialTick) {
        if (harvesting().isEmpty()) {
            for (int bone : WOOL) {
                pose.resize(bone, 0.0F);
            }
        }
    }

    @Override
    protected boolean warnsAt(int tick) {
        return tick == TRUMPET_TICK;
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
