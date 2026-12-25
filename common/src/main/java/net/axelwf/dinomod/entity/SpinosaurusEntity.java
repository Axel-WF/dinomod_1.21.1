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
import net.axelwf.dinomod.entity.ai.FishGoal;
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FloatInPlaceGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.Haunt;
import net.axelwf.dinomod.entity.ai.HauntWaterGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.HuntPreyGoal;
import net.axelwf.dinomod.entity.ai.RivalGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.ShoreStrollGoal;
import net.axelwf.dinomod.entity.ai.SwimAfterOwnerGoal;
import net.axelwf.dinomod.entity.ai.SwimHuntGoal;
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
import org.joml.Vector3f;

/** A river boss: walks like a rex, and swims and dives like a giant crocodile. */
public class SpinosaurusEntity extends DinosaurEntity {
    private static final float RUN_SPEED = 1.81F;
    /** Targets that do not stand taller than this are bitten at the ground, in blocks. */
    private static final float LOW_BITE_HEIGHT = 3.5F;
    /** How far it notices players, in blocks. The second one is for those in the water or right next to it. */
    private static final double SIGHT = 16.0;
    private static final double WATER_SIGHT = 28.0;
    /** How close a Deinosuchus gets. */
    private static final double RIVAL_DISTANCE = 26.0;
    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("spinosaurus", 6.25F, 10.2F, 18.0F, 850.0F, 180.0F, 18.0F, 120, new EggTraits(EggTraits.Size.LARGE, 60, 60.0F), 25, naturalColors(),
        new Physique(1.2F, 1.25F, 3.0F, 0.5F, 0.5F, 14.0F, 1.0F, 117.0F / 16.0F, 0.25F, 0.0F, 200, true, new Physique.Agility(5.0F, 1.3F, 0.025F, 0.05F)), sounds(),
        new Mount("chest", new Vector3f(0.0F, 131.5F, -71.0F), 1.2F, RUN_SPEED,
            new Mount.BiteArea(3.0F, 14.5F, 7.0F, 8.5F, 2.0F), LOW_BITE_HEIGHT, 3.5F, 16.0F), Attacks.BITES, null, null,
        new Dive(new FreeMotion(8.0F, 12.0F, 3.0F, 5.0F, 9.0F, 4.0F, 70.0F, 45.0F), 18.0F, 4.0F, 6.0F, 13.5F, 11.8F, 3.4F, 1.35F, false), null, false, hitRegions(),
        new NewbornShape.Parts(
            Map.of("head", 1.4F, "eye", 1.75F, "eyelid", 1.75F, "crest", 0.7F, "neck_lower", 0.85F, "thigh", 0.8F, "arm", 0.8F, "tail_1", 0.75F),
            Map.of("sail_chest", 26.0F, "sail_torso", 28.0F, "sail_body", 26.0F, "sail_tail", 20.0F, "fin_1", 14.0F, "fin_2", 4.0F)),
        Sexes.of(Look.SAME, Look.scaled(0.95).sizes(Map.of("crest", 0.7F))
            .sunken(Map.of("sail_chest", 20.0F, "sail_torso", 20.0F, "sail_body", 20.0F, "sail_tail", 16.0F, "fin_1", 14.0F, "fin_2", 4.0F))));

    public SpinosaurusEntity(EntityType<? extends SpinosaurusEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.HOGLIN_STEP, 1.4F, 0.65F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.6F, 0.45F),
            new Sound(SoundEvents.HORSE_BREATHE, 1.5F, 0.55F),
            new Sound(SoundEvents.RAVAGER_ROAR, 4.0F, 0.55F),
            new Sound(SoundEvents.EVOKER_FANGS_ATTACK, 1.4F, 0.75F),
            new Sound(SoundEvents.GENERIC_EAT, 1.5F, 0.7F),
            new Sound(SoundEvents.RAVAGER_STUNNED, 3.0F, 0.7F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 4.0F, 0.45F),
            new Sound(SoundEvents.RAVAGER_AMBIENT, 3.0F, 0.7F));
    }

    private static ColorPalette naturalColors() {
        return new ColorPalette(List.of(
            // Upper coat
            List.of(natural(GREY, 10), natural(SLATE, 8), natural(MOSS, 7), natural(SAND, 5), natural(FOREST, 5), natural(BROWN, 4), natural(CHARCOAL, 2)),
            // Lower coat
            List.of(natural(CREAM, 10), natural(GREY, 6), natural(TAN, 6), natural(BONE, 4), natural(WHITE, 1)),
            // Bands
            List.of(natural(CHARCOAL, 10), natural(SOOT, 9), natural(UMBER, 5), natural(BROWN, 3), natural(WHITE, 1)),
            // Sail and fins
            List.of(natural(ORANGE, 10), natural(RUST, 8), natural(UMBER, 4), natural(RED, 3), natural(CRIMSON, 2), natural(TEAL, 1)),
            // Eyes
            List.of(natural(YELLOW, 10), natural(AMBER, 7), natural(GREEN, 5), natural(RED, 1)),
            // Claws and teeth
            List.of(natural(BONE, 10), natural(IVORY, 8), natural(GREY, 2))))
            .hers(4, ORANGE, WALNUT, RUST, CHESTNUT, UMBER, UMBER, RED, BROWN, CRIMSON, BASALT, TEAL, SLATE);
    }

    /** The sail counts as body. Its boxes are as thin as it is long, so there is nothing to hit beside it. */
    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "nose", "jaw").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("neck_upper", "neck_lower", "chest", "torso", "body", "belly", "sail_chest", "sail_torso", "sail_body", "sail_tail").forEach(bone -> regions.put(bone, HitRegion.BODY));
        List.of("tail_1", "tail_2", "tail_3", "tail_4", "tail_5", "tail_6", "tail_7").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        for (String side : List.of("left_", "right_")) {
            List.of("thigh", "shin", "metatarsus", "foot", "arm", "forearm").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 190.0)
            .add(Attributes.MOVEMENT_SPEED, 0.245)
            .add(Attributes.ATTACK_DAMAGE, 17.0)
            .add(Attributes.ATTACK_KNOCKBACK, 1.5)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.STEP_HEIGHT, 3.0)
            .add(Attributes.SAFE_FALL_DISTANCE, 8.0)
            .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void registerGoals() {
        Haunt haunt = new Haunt(this);
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FleeGoal(this, RUN_SPEED));
        goalSelector.addGoal(2, new SwimHuntGoal(this, RUN_SPEED, new HuntGoal.Reach(9.0F, 14.5F), new HuntGoal.Reach(7.5F, 12.5F), new HuntGoal.Reach(8.0F, 13.0F), LOW_BITE_HEIGHT, 6.0F));
        goalSelector.addGoal(3, new FloatInPlaceGoal(this));
        goalSelector.addGoal(4, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(4, new ScavengeGoal(this, 1.3, new HuntGoal.Reach(9.0F, 14.5F), true));
        goalSelector.addGoal(4, new ScavengeGoal(this, 1.3, new HuntGoal.Reach(9.0F, 14.5F), false));
        goalSelector.addGoal(5, new SwimAfterOwnerGoal(this));
        goalSelector.addGoal(6, new FollowGoal(this));
        goalSelector.addGoal(7, new HauntWaterGoal(this, haunt));
        goalSelector.addGoal(8, new ShoreStrollGoal(this, 1.0, haunt));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 32.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(2, new RivalGoal(this, RIVAL_DISTANCE));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new AttackOnSightGoal(this, SIGHT, WATER_SIGHT));
        targetSelector.addGoal(5, new FishGoal(this));
        targetSelector.addGoal(6, new HuntPreyGoal(this));
    }

    /** Several of them often share the same water. Left alone, they snap past each other there, or every fish would end in a fight. */
    @Override
    public boolean canBite(LivingEntity target) {
        return super.canBite(target) && (target.getType() != getType() || target == getTarget() || riding().rider() != null);
    }

    /** A wild one swallows its fish whole. */
    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim) {
        return super.killedEntity(level, victim) && !food().swallows(victim);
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
