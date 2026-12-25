package net.axelwf.dinomod.entity;

import static net.axelwf.dinomod.entity.ColorPalette.look;
import static net.axelwf.dinomod.entity.ColorPalette.natural;
import static net.axelwf.dinomod.entity.DinosaurColor.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.entity.DinosaurSounds.Sound;
import net.axelwf.dinomod.entity.Sexes.Look;
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.GrazeGoal;
import net.axelwf.dinomod.entity.ai.HerdGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.JoinPackGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.LostGoal;
import net.axelwf.dinomod.entity.ai.PlayGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.StrollGoal;
import net.axelwf.dinomod.entity.ai.TailFightGoal;
import net.axelwf.dinomod.entity.ai.TakeCoverGoal;
import net.axelwf.dinomod.entity.ai.WorkGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.axelwf.dinomod.work.Job;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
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
import net.minecraft.world.level.block.Block;
import org.joml.Vector3f;

/** An armadillo as long as four blocks, and the first miner. Hits small enemies with the club on its tail, and rolls away from big ones as a ball. */
public class DoedicurusEntity extends DinosaurEntity {
    /** Its normal scale. The model is bigger than the animal, so lengths that were picked in the world are divided by this. */
    private static final float SCALE = 0.7F;
    private static final float RUN_SPEED = 1.65F;
    /** How high its club reaches. */
    private static final float HIT_HEIGHT = 1.6F / SCALE;
    /** How far in front of its centre its mouth reaches the ground. */
    private static final double MOUTH_DISTANCE = 2.1;
    private static final HuntGoal.Reach MOUTH = new HuntGoal.Reach(1.6F, 2.8F);
    /** Width times width times height of whoever it hides from, in cubic blocks. An iron golem has 5. */
    private static final float TOO_BIG = 5.5F;
    private static final int LIGHT = 15;
    private static final Mammal MAMMAL = new Mammal(10, 2 * 60 * 20, 1, new Sound(SoundEvents.SNIFFER_IDLE, 1.2F, 1.7F), new Gestation(30, 0.15F));

    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("doedicurus", 1.4F, 2.3F, 2.2F, 200.0F, 140.0F, 9.0F, 45, MAMMAL, naturalColors(),
        new Physique(0.75F, 0.7F, 2.1F, 0.2F, 0.3F, 4.0F / SCALE, 0.7F, 16.0F / 16.0F, 0.11F, 0.0F, 40, false, new Physique.Agility(11.0F, 3.0F, 0.04F, 0.06F)), sounds(),
        new Mount("shell", new Vector3f(0.0F, 39.17F, 4.5F), 1.07F, RUN_SPEED, new Mount.BiteArea(0.6F, 4.2F, 4.0F, HIT_HEIGHT, 1.2F), HIT_HEIGHT, 1.8F, 5.5F / SCALE),
        Attacks.spins(new Mount.BiteArea(0.8F, 4.2F, 4.0F, HIT_HEIGHT, 1.2F)), null, null, null, null, true, hitRegions(),
        newborn(),
        Sexes.of(Look.SAME, Look.scaled(0.93).sizes(Map.of("tail_club", 0.75F))));

    /** From its middle to where the club hits somebody beside it. */
    private static final Mount.BiteArea BESIDE = new Mount.BiteArea(0.6F, 3.4F, 4.6F, HIT_HEIGHT, 1.2F);
    private static final List<Blow> BLOWS = List.of(
        new Blow(DinosaurAction.TAIL_WHIP_LEFT, new Blow.Arc(BESIDE, -90.0F, false), 1.0F, 0.7F, 0.3F),
        new Blow(DinosaurAction.TAIL_WHIP_RIGHT, new Blow.Arc(BESIDE, 90.0F, true), 1.0F, 0.7F, 0.3F));
    private static final Roll ROLL = new Roll(9.03F, 46.0F / 16.0F, 14.0F, 1.0F, 5.0F, new Sound(SoundEvents.DEEPSLATE_STEP, 1.0F, 0.5F));
    private static final Mine MINE = new Mine(blocks("doedicurus_mines"), blocks("doedicurus_clears"), 1.6 / SCALE + 0.7, List.of(
        new Mine.Swing(DinosaurAction.MINE_LOW, List.of(8, 14, 20, 26), -1, 0, 5),
        new Mine.Swing(DinosaurAction.MINE_MID, List.of(12, 18, 24, 30), 1, 1, 5),
        new Mine.Swing(DinosaurAction.MINE_HIGH, List.of(14, 20, 26, 32), 2, 2, 5),
        new Mine.Swing(DinosaurAction.MINE_CLUB, List.of(19), 0, 1, 1)));
    private static final Job JOB = Job.mining(MINE);
    private static final List<String> STOWED = List.of("pack", "pack_rear");

    public DoedicurusEntity(EntityType<? extends DoedicurusEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    /** Huge head and ears, and knobs instead of spikes. */
    private static NewbornShape.Parts newborn() {
        Map<String, Float> sizes = new HashMap<>(Map.of("head", 1.42F, "eye", 1.85F, "eyelid", 1.85F, "ear", 1.6F, "neck_lower", 0.9F, "thigh", 0.82F, "arm", 0.82F, "tail_1", 0.72F, "tail_club", 0.6F));
        List.of("spike_end", "spike_top", "spike_low", "spike_1", "spike_2", "spike_3", "spike_4").forEach(spike -> sizes.put(spike, 0.35F));
        List.of("finger_inner_claw", "finger_middle_claw", "finger_outer_claw").forEach(claw -> sizes.put(claw, 0.8F));
        return new NewbornShape.Parts(sizes, Map.of(), 0.8F);
    }

    private static TagKey<Block> blocks(String name) {
        return TagKey.create(Registries.BLOCK, DinoMod.id(name));
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.HOGLIN_STEP, 0.5F, 1.0F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.4F, 0.9F),
            new Sound(SoundEvents.HORSE_BREATHE, 0.9F, 0.8F),
            new Sound(SoundEvents.SNIFFER_HURT, 2.5F, 0.6F),
            new Sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.3F, 0.7F),
            new Sound(SoundEvents.HORSE_EAT, 0.9F, 0.9F),
            new Sound(SoundEvents.SNIFFER_HURT, 1.8F, 0.8F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 1.8F, 0.8F),
            new Sound(SoundEvents.SNIFFER_SNIFFING, 1.5F, 0.8F),
            new Sound(SoundEvents.SNIFFER_IDLE, 1.6F, 0.7F));
    }

    /** Sandy brown like dry grass, grey, red-brown, and seldom pale. In this order: shell, skin, horn, spikes, eyes, claws. */
    private static ColorPalette naturalColors() {
        return ColorPalette.oneOf(List.of(
            natural(look(CARAMEL, BROWN, UMBER, DUNE, UMBER, DUNE), 50),
            natural(look(GREY, BASALT, CHARCOAL, ASH, UMBER, ASH), 27),
            natural(look(CHESTNUT, WALNUT, UMBER, DUNE, UMBER, DUNE), 20),
            natural(look(IVORY, DUNE, WALNUT, WHITE, UMBER, IVORY), 3)));
    }

    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "jaw").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("chest", "neck_lower").forEach(bone -> regions.put(bone, HitRegion.BODY));
        List.of("shell", "shell_1", "shell_2", "shell_3", "shell_4", "shell_rear_1", "shell_rear_2", "shell_rear_3", "right_flank", "left_flank", "right_flank_mid", "left_flank_mid").forEach(bone -> regions.put(bone, HitRegion.SHELL));
        List.of("tail_1", "tail_2", "tail_3", "tail_4", "tail_5", "tail_club").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        for (String side : List.of("left_", "right_")) {
            List.of("arm", "forearm", "hand", "thigh", "shin", "metatarsus", "foot").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.SCALE, SCALE)
            .add(Attributes.MAX_HEALTH, 60.0)
            .add(Attributes.ARMOR, 6.0)
            .add(Attributes.ARMOR_TOUGHNESS, 4.0)
            .add(Attributes.MOVEMENT_SPEED, 0.173)
            .add(Attributes.ATTACK_DAMAGE, 6.0)
            .add(Attributes.ATTACK_KNOCKBACK, 1.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
            // Has to get out of its own pits.
            .add(Attributes.STEP_HEIGHT, 1.25)
            .add(Attributes.SAFE_FALL_DISTANCE, 5.0)
            .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeaveWaterGoal(this, 1.5));
        goalSelector.addGoal(2, new TakeCoverGoal(this));
        goalSelector.addGoal(3, new FleeGoal(this, RUN_SPEED));
        goalSelector.addGoal(4, new TailFightGoal(this, RUN_SPEED, new HuntGoal.Reach(1.2F, 3.8F), HIT_HEIGHT));
        goalSelector.addGoal(5, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(5, new LostGoal(this));
        goalSelector.addGoal(5, new PlayGoal(this, DinosaurAction.SOMERSAULT));
        goalSelector.addGoal(5, new GrazeGoal(this, MOUTH_DISTANCE, true));
        goalSelector.addGoal(5, new ScavengeGoal(this, 1.4, MOUTH, true));
        goalSelector.addGoal(5, new ScavengeGoal(this, 1.4, MOUTH, false));
        goalSelector.addGoal(6, new WorkGoal(this, JOB));
        goalSelector.addGoal(6, new FollowGoal(this));
        goalSelector.addGoal(7, new HerdGoal(this, 1.2));
        goalSelector.addGoal(8, new GrazeGoal(this, MOUTH_DISTANCE, false));
        goalSelector.addGoal(9, new StrollGoal(this, 1.0));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 16.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new JoinPackGoal(this));
    }

    @Override
    public Job job() {
        return JOB;
    }

    @Override
    public Mine mine() {
        return MINE;
    }

    @Override
    public Roll roll() {
        return ROLL;
    }

    @Override
    public List<Blow> blows() {
        return BLOWS;
    }

    @Override
    public boolean isTooBig(LivingEntity other) {
        return Ramming.bulk(other) > TOO_BIG;
    }

    /** Not against those that hunt it, so to them it is prey like any other. */
    @Override
    public boolean defendsMates() {
        return false;
    }

    @Override
    public List<String> saddleStowed() {
        return STOWED;
    }

    @Override
    public int saddleLight() {
        return LIGHT;
    }

    /** Its young ones are born big, compared to those that hatch. */
    @Override
    protected float newbornSize() {
        return 0.43F;
    }

    /** A ball lands softly, and so does whoever stands on it. */
    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return !rolling().isBall() && super.causeFallDamage(distance, multiplier, source);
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
