package net.axelwf.dinomod.entity;

import static net.axelwf.dinomod.entity.ColorPalette.natural;
import static net.axelwf.dinomod.entity.DinosaurColor.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.DinosaurSounds.Sound;
import net.axelwf.dinomod.entity.Sexes.Look;
import net.axelwf.dinomod.entity.ai.AttackOnSightGoal;
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.HuntPreyGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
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

public class TyrannosaurusEntity extends DinosaurEntity {
    private static final float RUN_SPEED = 1.925F;
    /** Targets that do not stand taller than this are bitten at the ground, in blocks. */
    private static final float LOW_BITE_HEIGHT = 3.5F;
    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("tyrannosaurus", 6.653F, 10.75F, 9.6F, 900.0F, 200.0F, 20.0F, 120, new EggTraits(EggTraits.Size.LARGE, 60, 40.0F), 30, naturalColors(),
        new Physique(1.25F, 1.25F, 3.0F, 0.6F, 0.5F, 12.0F, 1.0F, 114.0F / 16.0F, 0.13F, 0.0F, 200, true, new Physique.Agility(6.0F, 1.5F, 0.025F, 0.05F)), sounds(),
        new Mount("torso", new Vector3f(0.0F, 138.93F, -26.0F), 1.2F, RUN_SPEED,
            new Mount.BiteArea(1.5F, 10.5F, 7.0F, 7.0F, 2.0F), LOW_BITE_HEIGHT, 3.5F, 14.0F), Attacks.BITES, null, null, null, null, false, hitRegions(),
        newborn(),
        Sexes.of(Look.scaled(0.9).sizes(Map.of("neck_lower", 0.95F, "head", 0.93F)), Look.SAME));

    /** Once around with his tail over the ground, every 10 seconds at most. */
    private static final Blow TAIL_SPIN = new Blow(DinosaurAction.TAIL_SPIN, null, null, new Blow.Sweep(HitRegion.TAIL), 1.0F, 1.4F, 0.42F, 200);
    private static final List<Blow> BLOWS = List.of(TAIL_SPIN);
    /** When he growls while winding up, and when he catches himself with a heavy step after it. */
    private static final int SPIN_GROWL_TICK = 2;
    private static final int SPIN_STEP_TICK = 34;
    private static final Sound GROWL = new Sound(SoundEvents.ENDER_DRAGON_GROWL, 3.0F, 1.2F);

    public TyrannosaurusEntity(EntityType<? extends TyrannosaurusEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    /** A short snout, big eyes, hardly any brows, big feet and little teeth. The spikes on the back grow with him. */
    private static NewbornShape.Parts newborn() {
        Map<String, Float> sizes = new HashMap<>(Map.of("head", 1.4F, "muzzle", 1.25F, "snout_root", 1.42F, "snout_ridge", 1.33F, "chin", 1.13F,
            "eye", 2.15F, "eyelid", 1.74F, "brow", 0.6F));
        sizes.putAll(Map.of("neck_lower", 0.85F, "thigh", 0.8F, "foot", 1.0F, "arm", 0.8F, "tail_1", 0.8F));
        // These lie inside the head of the adult. A newborn's are bigger than the head around them, so they come out: round pupils, and skin without scars.
        sizes.putAll(Map.of("young_cheek", 1.473F, "young_snout", 1.363F, "pupil", 1.82F, "pupil_front", 1.82F));
        List.of("up", "up_1", "up_2", "up_3", "up_4", "low", "low_1", "low_2", "low_3").forEach(row -> sizes.put("teeth_" + row, 0.95F));
        List.of("nape", "neck", "shoulder", "hip", "tail_1", "tail_2", "tail_3", "tail_4").forEach(row -> sizes.put("spine_" + row, 0.5F));
        // The jaw is raised into the head, so that less of it shows, and the lids leave more of the eyes free.
        return new NewbornShape.Parts(sizes, Map.of("eyelid", -1.0F, "jaw", -4.3F));
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.HOGLIN_STEP, 1.5F, 0.6F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.6F, 0.5F),
            new Sound(SoundEvents.HORSE_BREATHE, 1.5F, 0.5F),
            new Sound(SoundEvents.ENDER_DRAGON_GROWL, 4.0F, 0.8F),
            new Sound(SoundEvents.EVOKER_FANGS_ATTACK, 1.5F, 0.6F),
            new Sound(SoundEvents.GENERIC_EAT, 1.5F, 0.6F),
            new Sound(SoundEvents.RAVAGER_STUNNED, 3.0F, 0.6F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 4.0F, 0.4F),
            new Sound(SoundEvents.RAVAGER_AMBIENT, 3.0F, 0.6F));
    }

    private static ColorPalette naturalColors() {
        return new ColorPalette(List.of(
            // Upper coat
            List.of(natural(OLIVE, 10), natural(BROWN, 8), natural(SAND, 5), natural(SLATE, 5), natural(FOREST, 4), natural(RUST, 2), natural(CHARCOAL, 2), natural(WHITE, 1)),
            // Lower coat
            List.of(natural(CREAM, 10), natural(TAN, 8), natural(SAND, 6), natural(GREY, 4), natural(WHITE, 2), natural(GOLD, 1)),
            // Stripes
            List.of(natural(SOOT, 10), natural(UMBER, 8), natural(CHARCOAL, 6), natural(RUST, 3), natural(FOREST, 3), natural(ORANGE, 1), natural(WHITE, 1)),
            // Spikes and brows
            List.of(natural(BONE, 10), natural(UMBER, 6), natural(CHARCOAL, 5), natural(RUST, 3), natural(GOLD, 1), natural(RED, 1)),
            // Eyes
            List.of(natural(AMBER, 10), natural(YELLOW, 6), natural(GREEN, 3), natural(RED, 1), natural(BLUE, 1)),
            // Claws
            List.of(natural(IVORY, 12), natural(BONE, 6), natural(GREY, 3), natural(CHARCOAL, 1))))
            .his(3, SOOT, RUST, UMBER, CHESTNUT, CHARCOAL, CRIMSON, RUST, ORANGE, FOREST, TEAL, ORANGE, AMBER, WHITE, WHITE)
            .his(4, BONE, ORANGE, UMBER, RED, CHARCOAL, CORAL, RUST, AMBER, GOLD, YELLOW, RED, CRIMSON);
    }

    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "muzzle", "jaw", "chin").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("neck_upper", "neck_lower", "chest", "torso", "body").forEach(bone -> regions.put(bone, HitRegion.BODY));
        List.of("tail_1", "tail_2", "tail_3", "tail_4", "tail_5", "tail_6", "tail_tip", "tail_end").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        for (String side : List.of("left_", "right_")) {
            List.of("thigh", "shin", "metatarsus", "foot").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 200.0)
            .add(Attributes.MOVEMENT_SPEED, 0.25)
            .add(Attributes.ATTACK_DAMAGE, 20.0)
            .add(Attributes.ATTACK_KNOCKBACK, 1.5)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.STEP_HEIGHT, 3.0)
            .add(Attributes.SAFE_FALL_DISTANCE, 8.0)
            .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeaveWaterGoal(this, 1.5));
        goalSelector.addGoal(2, new FleeGoal(this, RUN_SPEED));
        goalSelector.addGoal(3, new HuntGoal(this, RUN_SPEED, new HuntGoal.Reach(7.0F, 12.0F), new HuntGoal.Reach(5.0F, 10.0F), LOW_BITE_HEIGHT, 6.5F));
        goalSelector.addGoal(4, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(4, new ScavengeGoal(this, 1.3, new HuntGoal.Reach(7.0F, 12.0F), true));
        goalSelector.addGoal(4, new ScavengeGoal(this, 1.3, new HuntGoal.Reach(7.0F, 12.0F), false));
        goalSelector.addGoal(5, new FollowGoal(this));
        goalSelector.addGoal(6, new StrollGoal(this, 1.0));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 32.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new AttackOnSightGoal(this, 20.0));
        targetSelector.addGoal(5, new HuntPreyGoal(this));
    }

    @Override
    public List<Blow> blows() {
        return BLOWS;
    }

    /** Turns once around, if he has done with the last time. */
    @Override
    protected void pounce() {
        striking().perform(TAIL_SPIN);
    }

    @Override
    protected void onActionTick(DinosaurAction action, int tick) {
        super.onActionTick(action, tick);
        if (action == DinosaurAction.TAIL_SPIN && tick == SPIN_GROWL_TICK) {
            play(GROWL);
        } else if (action == DinosaurAction.TAIL_SPIN && tick == SPIN_STEP_TICK) {
            play(species().sounds().impact());
        }
    }

    @Override
    public int getMaxHeadYRot() {
        return 45;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }
}
