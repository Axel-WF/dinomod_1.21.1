package net.axelwf.dinomod.entity;

import static net.axelwf.dinomod.entity.ColorPalette.natural;
import static net.axelwf.dinomod.entity.DinosaurColor.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.DinosaurSounds.Sound;
import net.axelwf.dinomod.entity.ai.AttackOnSightGoal;
import net.axelwf.dinomod.entity.ai.BurrowGoal;
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.HuntPreyGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.SeizeGoal;
import net.axelwf.dinomod.entity.ai.StrollGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.axelwf.dinomod.registry.ModItems;
import net.axelwf.dinomod.registry.ModTags;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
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
import net.minecraft.world.level.LightLayer;
import org.joml.Vector3f;

/** A scorpion that lies buried in the sand by day. Holds small prey with its claws and stings it, and puts big dinosaurs to sleep, one sting after the other. */
public class PulmonoscorpiusEntity extends DinosaurEntity {
    private static final float SCALE = 0.7F;
    private static final float RUN_SPEED = 2.0F;
    /** Targets that do not stand taller than this are hit at the ground. A player does. */
    private static final float LOW_BITE_HEIGHT = 1.2F / SCALE;
    private static final HuntGoal.Reach LUNGE = new HuntGoal.Reach(2.2F, 4.7F);
    private static final int SHEEN = 3;
    /** How much the plates shine when it is completely dark. */
    private static final float GLOW = 0.3F;
    private static final int BRIGHTEST = 15;

    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("pulmonoscorpius", 1.375F, 1.625F, 1.7F, 220.0F, 150.0F, 5.0F, 45, new EggTraits(EggTraits.Size.SMALL, 30, 25.0F), 0, naturalColors(),
        new Physique(3.2F, 1.5F, 1.2F, 0.2F, 0.35F, 4.0F / SCALE, 0.7F / SCALE, 19.0F / 16.0F, 0.09F, 0.0F, 50, false, new Physique.Agility(10.0F, 3.5F, 0.06F, 0.1F)), sounds(),
        new Mount("body", new Vector3f(0.0F, 23.71F, -2.0F), 1.3F, RUN_SPEED,
            new Mount.BiteArea(0.4F / SCALE, 4.0F / SCALE, 3.2F / SCALE, 3.0F / SCALE, 1.5F / SCALE), LOW_BITE_HEIGHT, 3.2F, 6.5F / SCALE), Attacks.BITES,
        null, null, null, null, false, hitRegions(), newborn());

    /** Stands its prey in front of it and stings it twice. */
    private static final Hold HOLD = new Hold(1.0F / SCALE, 2.0F / SCALE, 3.25F, 10.0F, 60, List.of(24, 44), 7.0F, false);
    private static final Sting STING = new Sting("stinger_tip", 2.0F, 60.0F);
    private static final Harvest HARVEST = new Harvest(Items.GLASS_BOTTLE, () -> new ItemStack(ModItems.VENOM.get()), 10 * 60 * 20, SoundEvents.BOTTLE_FILL);
    /** Only the tail still shows. */
    private static final Hide HIDE = new Hide(5.0, new Hide.Burrow(ModTags.SCORPIONS_DIG_INTO, 43.0F / 16.0F), null);

    public PulmonoscorpiusEntity(EntityType<? extends PulmonoscorpiusEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    /** All claws and eyes. Both sit higher, or they would be in the ground on legs that short. */
    private static NewbornShape.Parts newborn() {
        Map<String, Float> sizes = new HashMap<>(Map.of("head", 1.75F, "eye_1", 2.4F, "eye_2", 2.4F, "eye_3", 2.4F, "eyelid_1", 2.4F, "fang", 1.0F, "claw", 1.3F,
            "claw_spikes", 0.5F, "claw_arm_spike", 0.4F, "tail_1", 0.5F));
        sizes.put("stinger", 0.6F);
        for (int leg = 1; leg <= 4; leg++) {
            sizes.put("leg_" + leg, 0.7F);
        }
        return new NewbornShape.Parts(sizes, Map.of("claw_arm", -7.0F, "head", -4.0F));
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.SPIDER_STEP, 0.5F, 0.5F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.3F, 1.0F),
            new Sound(SoundEvents.SILVERFISH_AMBIENT, 0.3F, 0.5F),
            new Sound(SoundEvents.SILVERFISH_DEATH, 2.5F, 0.5F),
            new Sound(SoundEvents.EVOKER_FANGS_ATTACK, 0.9F, 1.3F),
            new Sound(SoundEvents.GENERIC_EAT, 0.8F, 1.2F),
            new Sound(SoundEvents.SPIDER_DEATH, 1.5F, 0.45F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 0.9F, 1.1F),
            new Sound(SoundEvents.SILVERFISH_AMBIENT, 1.5F, 0.5F));
    }

    /** Night blue, pale sand in about one of four, brown in one of seven, and seldom black with red. */
    private static ColorPalette naturalColors() {
        return ColorPalette.oneOf(List.of(
            natural(look(NAVY, SLATE, TEAL, CRIMSON, ICE, BONE), 60),
            natural(look(CREAM, IVORY, RUST, BROWN, ICE, CREAM), 22),
            natural(look(BROWN, TAN, AMBER, BLACK, ICE, CREAM), 14),
            natural(look(CHARCOAL, BASALT, RED, CRIMSON, RED, ASH), 4)));
    }

    /** Armor, underside, sheen, bands, eyes, and claws with the needle. */
    private static ColorPalette look(DinosaurColor... colors) {
        return new ColorPalette(List.of(colors).stream().map(color -> List.of(natural(color, 1))).toList());
    }

    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "left_fang", "right_fang").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("body", "abdomen_2", "abdomen_4").forEach(bone -> regions.put(bone, HitRegion.BODY));
        List.of("tail_1", "tail_2", "tail_3", "tail_4", "tail_5", "stinger").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        for (String side : List.of("left_", "right_")) {
            List.of("claw_forearm", "claw", "claw_finger", "claw_fixed").forEach(bone -> regions.put(side + bone, HitRegion.HORN));
            for (int leg = 1; leg <= 4; leg++) {
                regions.put(side + "leg_" + leg, HitRegion.LEG);
                regions.put(side + "leg_" + leg + "_shin", HitRegion.LEG);
            }
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.SCALE, SCALE)
            .add(Attributes.MAX_HEALTH, 60.0)
            .add(Attributes.ARMOR, 8.0)
            .add(Attributes.ARMOR_TOUGHNESS, 2.0)
            .add(Attributes.MOVEMENT_SPEED, 0.18)
            .add(Attributes.ATTACK_DAMAGE, 6.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.3)
            .add(Attributes.STEP_HEIGHT, 1.25)
            .add(Attributes.SAFE_FALL_DISTANCE, 8.0)
            .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeaveWaterGoal(this, 1.7));
        goalSelector.addGoal(2, new FleeGoal(this, RUN_SPEED));
        goalSelector.addGoal(3, new SeizeGoal(this, RUN_SPEED, LUNGE, new HuntGoal.Reach(1.6F, 3.8F), LOW_BITE_HEIGHT, 2.5F / SCALE,
            new HuntGoal.Reach(1.5F, 4.2F), new HuntGoal.Reach(2.2F, 5.0F)));
        goalSelector.addGoal(4, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(4, new BurrowGoal(this, 1.2));
        goalSelector.addGoal(5, new ScavengeGoal(this, 1.5, LUNGE, true));
        goalSelector.addGoal(5, new ScavengeGoal(this, 1.5, LUNGE, false));
        goalSelector.addGoal(6, new FollowGoal(this));
        goalSelector.addGoal(7, new StrollGoal(this, 1.0));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new AttackOnSightGoal(this, 16.0));
        targetSelector.addGoal(5, new HuntPreyGoal(this));
    }

    @Override
    public Hold hold() {
        return HOLD;
    }

    @Override
    public Sting sting() {
        return STING;
    }

    @Override
    public Hide hide() {
        return HIDE;
    }

    @Override
    public Harvest harvest() {
        return HARVEST;
    }

    /** Its rider aims the needle. */
    @Override
    protected void pounce() {
        stinging().start();
    }

    /** What it holds gets the needle as well. */
    @Override
    protected void afterStrike(LivingEntity target) {
        if (action() == DinosaurAction.PIN) {
            stinging().inject(target, 1.0F);
        }
    }

    /** A tame one lets those sleep that it has put to sleep. */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !(isTame() && target instanceof DinosaurEntity other && other.isKnockedOut()) && super.canAttack(target);
    }

    /** Like real scorpions, but in their own color. The darker it is, the more. */
    @Override
    public float glow(int region, float partialTick) {
        if (region != SHEEN || !isAlive() || isKnockedOut()) {
            return 0.0F;
        }
        // The light that players see, which vanilla only works out for the server.
        float day = Mth.clamp(Mth.cos(level().getTimeOfDay(partialTick) * Mth.TWO_PI) * 2.0F + 0.5F, 0.0F, 1.0F);
        float light = Math.max(level().getBrightness(LightLayer.SKY, blockPosition()) * day, level().getBrightness(LightLayer.BLOCK, blockPosition()));
        return GLOW * (1.0F - light / BRIGHTEST);
    }

    @Override
    public int getMaxHeadYRot() {
        return 25;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }
}
