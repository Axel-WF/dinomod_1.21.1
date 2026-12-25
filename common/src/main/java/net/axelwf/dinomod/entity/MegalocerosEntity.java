package net.axelwf.dinomod.entity;

import static net.axelwf.dinomod.entity.ColorPalette.look;
import static net.axelwf.dinomod.entity.ColorPalette.natural;
import static net.axelwf.dinomod.entity.DinosaurColor.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.entity.DinosaurSounds.Sound;
import net.axelwf.dinomod.entity.ai.AlarmGoal;
import net.axelwf.dinomod.entity.ai.ChargeGoal;
import net.axelwf.dinomod.entity.ai.DefendYoungGoal;
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.GrazeGoal;
import net.axelwf.dinomod.entity.ai.HerdGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.LostGoal;
import net.axelwf.dinomod.entity.ai.PlayGoal;
import net.axelwf.dinomod.entity.ai.RearguardGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.SparGoal;
import net.axelwf.dinomod.entity.ai.StrollGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.axelwf.dinomod.registry.ModItems;
import net.minecraft.sounds.SoundEvents;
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
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** A shy deer as big as a horse. Its herd runs from everybody, and the stag covers them with his antlers, which he sheds and grows again. The best mount for long ways. */
public class MegalocerosEntity extends DinosaurEntity {
    /** The scale of a stag. The model is bigger than the animal, so lengths that were picked in the world are divided by this. */
    private static final float SCALE = 0.7F;
    private static final double HIND_SCALE = 0.62 / SCALE;
    private static final float RUN_SPEED = 2.42F;
    /** What an attack on the run still reaches, in blocks. */
    private static final float LOW_ATTACK_HEIGHT = 2.6F / SCALE;
    /** How high its hoofs and the tips of the lowered antlers hit. */
    private static final float ATTACK_HEIGHT = 2.5F;
    /** How far in front of its centre its lips reach the ground. */
    private static final double MOUTH_DISTANCE = 4.0;
    private static final HuntGoal.Reach MOUTH = new HuntGoal.Reach(3.2F, 4.8F);
    /** How close somebody may come to a stag that covers his herd, in blocks. */
    private static final double TOO_CLOSE = 8.0;
    /** Two stags stand this far beside their line, so that their antlers lock. */
    private static final double ANTLERS_BESIDE = 5.0 / 16.0;
    /** With a rider the antlers must not swing around into his face, in degrees. */
    private static final int HEAD_TURN = 60;
    private static final int RIDDEN_HEAD_TURN = 35;
    private static final int SNORT_TICK = 6;
    /** When a hoof comes down while it threatens somebody. */
    private static final List<Integer> STAMP_TICKS = List.of(8, 18);
    /** When the antlers of two stags meet, and how often they creak after that. */
    private static final int CLASH_TICK = 16;
    private static final int SPAR_TICKS = 14;
    private static final Sound CLASH = new Sound(SoundEvents.SKELETON_HURT, 1.6F, 0.6F);
    private static final int GAME_DAY = 24000;
    private static final Mammal MAMMAL = new Mammal(6, 2 * 60 * 20, 2, new Sound(SoundEvents.GOAT_AMBIENT, 1.2F, 1.3F), new Gestation(45, 0.05F));
    /** The hind and a stag without antlers rear up and kick with their front hoofs. */
    private static final Attacks KICKS = new Attacks(DinosaurAction.STOMP, DinosaurAction.STOMP, DinosaurAction.STOMP, 0.3F, null);
    private static final Sexes SEXES = new Sexes(
        new Sexes.Look(Map.of(), 1.0F, List.of(), Map.of(), Attacks.UPPERCUTS, true,
            new Shed(List.of("antler_right_", "antler_left_"), 3 * GAME_DAY, GAME_DAY, () -> ModItems.MEGALOCEROS_ANTLER.get(),
                List.of(new Vector3f(-30.0F, 6.0F, -52.0F), new Vector3f(30.0F, 5.0F, -65.0F)), KICKS)),
        // Smaller, but a little faster and with more breath.
        new Sexes.Look(Map.of(Attributes.SCALE, HIND_SCALE, Attributes.MAX_HEALTH, 0.85, Attributes.ATTACK_DAMAGE, 0.7, Attributes.MOVEMENT_SPEED, 1.015), 1.25F,
            List.of("antler", "mane_"), Map.of("neck_lower", 0.96F, "neck_upper", 0.94F, "head", 0.92F, "ear", 1.16F, "eye", 1.08F, "eyelid", 1.08F), KICKS, false, null),
        0.6F);
    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("megaloceros", 3.4F, 13.0F, 2.6F, 260.0F, 300.0F, 10.0F, 75, MAMMAL, naturalColors(),
        new Physique(1.7F, 1.0F, 1.8F, 0.25F, 0.6F, 4.0F / SCALE, 1.1F / SCALE, 62.0F / 16.0F, 0.09F, 3.1F / SCALE, 80, false, new Physique.Agility(9.0F, 2.6F, 0.05F, 0.075F)), sounds(),
        new Mount("torso", new Vector3f(0.0F, 69.8F, 10.0F), 1.3F, RUN_SPEED,
            new Mount.BiteArea(0.8F / SCALE, 4.6F / SCALE, 4.0F / SCALE, 4.0F / SCALE, 1.5F / SCALE), LOW_ATTACK_HEIGHT, 2.2F, 8.0F / SCALE), Attacks.UPPERCUTS, null, null, null,
        new Charge(13.0F, 15.0F, 2.5F, 3.0F, 4.0F, 20.0F, 7.3F), true, hitRegions(),
        // Legs as long as those of a grown one look much too long on a calf.
        new NewbornShape.Parts(Map.of("head", 1.5F, "ear", 2.4F, "eye", 2.7F, "eyelid", 2.7F, "neck_lower", 0.84F, "tail_1", 0.8F)), SEXES);

    public MegalocerosEntity(EntityType<? extends MegalocerosEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.HORSE_STEP, 0.6F, 0.8F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.4F, 0.9F),
            new Sound(SoundEvents.HORSE_BREATHE, 0.9F, 0.9F),
            new Sound(SoundEvents.CAMEL_AMBIENT, 4.0F, 0.6F),
            new Sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.3F, 0.75F),
            new Sound(SoundEvents.HORSE_EAT, 0.9F, 0.95F),
            new Sound(SoundEvents.CAMEL_HURT, 2.0F, 0.7F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 2.0F, 0.75F),
            new Sound(SoundEvents.CAMEL_AMBIENT, 1.8F, 0.8F),
            new Sound(SoundEvents.HORSE_BREATHE, 2.5F, 0.6F));
    }

    /** Red-brown like chestnuts, brown, rust or dark, and seldom white. In this order: coat, pale parts, dark parts, mane, eyes, hoofs. */
    private static ColorPalette naturalColors() {
        return ColorPalette.oneOf(List.of(
            natural(look(CHESTNUT, DUNE, UMBER, DUNE, WALNUT, CHARCOAL), 45),
            natural(look(BROWN, TAN, UMBER, TAN, WALNUT, CHARCOAL), 25),
            natural(look(RUST, DUNE, UMBER, DUNE, WALNUT, CHARCOAL), 15),
            natural(look(BASALT, ASH, UMBER, DUNE, WALNUT, CHARCOAL), 12),
            natural(look(IVORY, WHITE, DUNE, WHITE, WALNUT, BASALT), 3)));
    }

    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "jaw").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("chest", "torso", "body", "neck_lower", "neck_upper").forEach(bone -> regions.put(bone, HitRegion.BODY));
        List.of("tail_1", "tail_2", "tail_3").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        for (String side : List.of("left", "right")) {
            List.of("arm", "forearm", "hand", "pastern", "thigh", "shin", "metatarsus", "foot").forEach(bone -> regions.put(side + "_" + bone, HitRegion.LEG));
            // Without the thin tips. The third one only holds others together.
            List.of("1", "2", "tine_1", "tine_1_low", "tine_2", "tine_2_low", "tine_2_high", "tine_3", "tine_3_low", "tine_3_high", "tine_4", "tine_4_low", "tine_4_high", "tine_5", "tine_5_low", "brow")
                .forEach(bone -> regions.put("antler_" + side + "_" + bone, HitRegion.HORN));
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.SCALE, SCALE)
            .add(Attributes.MAX_HEALTH, 95.0)
            .add(Attributes.MOVEMENT_SPEED, 0.22)
            .add(Attributes.ATTACK_DAMAGE, 11.0)
            .add(Attributes.ATTACK_KNOCKBACK, 1.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
            .add(Attributes.STEP_HEIGHT, 1.25)
            // Lands softly, and so does whoever rides it.
            .add(Attributes.SAFE_FALL_DISTANCE, 9.0)
            .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new AlarmGoal(this, () -> !isTame() && !handFeeding().isAlone(), new AlarmGoal.Shyness(24.0, 14.0, 6.0)));
        goalSelector.addGoal(2, new LeaveWaterGoal(this, 1.7));
        goalSelector.addGoal(3, new RearguardGoal(this, RUN_SPEED, TOO_CLOSE, this::isGrownStag));
        goalSelector.addGoal(4, new FleeGoal(this, RUN_SPEED, true));
        goalSelector.addGoal(5, new ChargeGoal(this, RUN_SPEED, new HuntGoal.Reach(2.6F, 5.0F), new HuntGoal.Reach(2.4F, 5.0F), LOW_ATTACK_HEIGHT, 4.0F));
        goalSelector.addGoal(6, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(6, new LostGoal(this));
        goalSelector.addGoal(6, new PlayGoal(this, DinosaurAction.LEAP));
        goalSelector.addGoal(6, new GrazeGoal(this, MOUTH_DISTANCE, true, true));
        goalSelector.addGoal(6, new ScavengeGoal(this, 1.5, MOUTH, true));
        goalSelector.addGoal(6, new ScavengeGoal(this, 1.5, MOUTH, false));
        goalSelector.addGoal(7, new SparGoal(this, 1.2, ANTLERS_BESIDE, other -> other instanceof MegalocerosEntity stag && stag.isGrownStag()));
        goalSelector.addGoal(8, new FollowGoal(this));
        goalSelector.addGoal(9, new HerdGoal(this, 1.2));
        goalSelector.addGoal(10, new GrazeGoal(this, MOUTH_DISTANCE, false, true));
        goalSelector.addGoal(11, new StrollGoal(this, 1.0));
        goalSelector.addGoal(12, new LookAtPlayerGoal(this, Player.class, 24.0F));
        goalSelector.addGoal(13, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return isTame() && super.canUse();
            }
        });
        targetSelector.addGoal(4, new DefendYoungGoal(this));
    }

    private boolean isGrownStag() {
        return !isFemale() && dimorphism().isArmed();
    }

    /** Whether it still has the white spots of the first months. */
    public boolean hasSpots() {
        return dimorphism().maturity() == 0.0F;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !isTame() && !isKnockedOut() && getTarget() == null && source.getEntity() instanceof LivingEntity attacker) {
            AlarmGoal.raise(this, attacker, DinosaurAction.WARN);
        }
        return hurt;
    }

    /** They run, and only the stag stays. */
    @Override
    public boolean defendsMates() {
        return false;
    }

    /** Neither hoofs nor antlers come down from above, so it goes for the legs of a giant. */
    @Override
    public Vec3 placeToStrike(LivingEntity target) {
        return placeToStrikeLow(target, ATTACK_HEIGHT);
    }

    /** With antlers the key makes him charge as long as it is held. Without them, and for a hind, it kicks. */
    @Override
    protected void pounce() {
        if (!charging().canCharge()) {
            perform(DinosaurAction.STOMP);
        }
    }

    /** Whoever rides it does not feel a landing that is soft enough for its legs. */
    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return distance > getAttributeValue(Attributes.SAFE_FALL_DISTANCE) && super.causeFallDamage(distance, multiplier, source);
    }

    @Override
    protected boolean warnsAt(int tick) {
        return tick == SNORT_TICK;
    }

    @Override
    protected void onActionTick(DinosaurAction action, int tick) {
        if (action == DinosaurAction.STAMP && STAMP_TICKS.contains(tick)) {
            slap(2.0F);
        } else if (action == DinosaurAction.SPAR_START && tick == CLASH_TICK || action == DinosaurAction.SPAR && tick % SPAR_TICKS == 0) {
            play(CLASH);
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
