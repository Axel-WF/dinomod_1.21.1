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
import net.axelwf.dinomod.entity.ai.HerdGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.HuntPreyGoal;
import net.axelwf.dinomod.entity.ai.JoinPackGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.PackHuntGoal;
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

public class UtahraptorEntity extends DinosaurEntity {
    /** Its normal scale. The model is bigger than the animal, so lengths that were picked in the world are divided by this. */
    private static final float SCALE = 0.7F;
    private static final float RUN_SPEED = 2.12F;
    /** Targets that do not stand taller than this are bitten at the ground. A player does not. */
    private static final float LOW_BITE_HEIGHT = 2.2F / SCALE;
    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("utahraptor", 3.6F, 7.5F, 5.0F, 250.0F, 150.0F, 6.0F, 45, new EggTraits(EggTraits.Size.SMALL, 30, 25.0F), 10, naturalColors(),
        new Physique(0.5F, 0.8F, 1.7F, 0.25F, 0.35F, 5.0F / SCALE, 1.1F / SCALE, 41.0F / 16.0F, 0.09F, 2.5F / SCALE, 60, false, new Physique.Agility(10.0F, 3.0F, 0.06F, 0.09F)), sounds(),
        new Mount("torso", new Vector3f(0.0F, 49.5F, -9.0F), 1.2F, RUN_SPEED,
            new Mount.BiteArea(0.6F / SCALE, 5.6F / SCALE, 4.0F / SCALE, 3.5F / SCALE, 1.5F / SCALE), LOW_BITE_HEIGHT, 2.0F, 6.5F / SCALE), Attacks.BITES,
        new Pounce(4.0F / SCALE, 10.0F / SCALE, 3.1F / SCALE, 4.0F, 1.2F), null, null, null, true, hitRegions(),
        newborn(),
        Sexes.of(Look.SAME.sizes(Map.of("crest", 1.3F, "mane_upper", 1.2F, "mane_lower", 1.15F, "tail_fan", 1.2F)), Look.SAME));

    /** Lets its prey lie under its feet, and bites it three times. */
    private static final Hold HOLD = new Hold(1.41F / SCALE, 2.21F / SCALE, 1.2F, 8.0F, 60, List.of(14, 30, 46), 2.0F, true);

    public UtahraptorEntity(EntityType<? extends UtahraptorEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    /** A big head with big eyes, but a short snout and hardly any brow, or it looks angry. */
    private static NewbornShape.Parts newborn() {
        return new NewbornShape.Parts(
            Map.ofEntries(Map.entry("head", 1.45F), Map.entry("eye", 1.85F), Map.entry("eyelid", 1.85F), Map.entry("brow", 0.62F), Map.entry("muzzle_core", 1.2F), Map.entry("muzzle", 1.2F),
                Map.entry("snout", 1.28F), Map.entry("jaw", 1.27F), Map.entry("crest", 0.7F), Map.entry("mane_upper", 0.6F), Map.entry("mane_lower", 0.6F), Map.entry("neck_lower", 0.85F),
                Map.entry("thigh", 0.8F), Map.entry("arm", 0.8F), Map.entry("wing", 0.5F), Map.entry("wing_hand", 0.5F), Map.entry("tail_1", 0.75F)),
            Map.of("snout", 0.5F, "brow", 0.4F));
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.POLAR_BEAR_STEP, 0.5F, 1.35F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.3F, 1.0F),
            new Sound(SoundEvents.HORSE_BREATHE, 0.7F, 1.05F),
            new Sound(SoundEvents.RAVAGER_ROAR, 3.0F, 1.85F),
            new Sound(SoundEvents.EVOKER_FANGS_ATTACK, 1.0F, 1.35F),
            new Sound(SoundEvents.GENERIC_EAT, 1.0F, 1.1F),
            new Sound(SoundEvents.RAVAGER_STUNNED, 2.0F, 1.35F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 1.5F, 0.85F),
            new Sound(SoundEvents.RAVAGER_AMBIENT, 2.0F, 1.45F));
    }

    private static ColorPalette naturalColors() {
        return new ColorPalette(List.of(
            // Upper coat
            List.of(natural(BROWN, 10), natural(SAND, 8), natural(FOREST, 6), natural(SLATE, 5), natural(UMBER, 4), natural(CHARCOAL, 2), natural(ORANGE, 1)),
            // Lower coat
            List.of(natural(CREAM, 10), natural(TAN, 8), natural(GREY, 4), natural(WHITE, 2)),
            // Stripes
            List.of(natural(UMBER, 10), natural(SOOT, 7), natural(CHARCOAL, 6), natural(BROWN, 4), natural(WHITE, 1)),
            // Feathers
            List.of(natural(CHARCOAL, 10), natural(UMBER, 8), natural(MOSS, 5), natural(SOOT, 5), natural(RUST, 4), natural(WHITE, 2), natural(RED, 1)),
            // Eyes
            List.of(natural(AMBER, 10), natural(YELLOW, 7), natural(GREEN, 2), natural(RED, 1)),
            // Claws and teeth
            List.of(natural(CHARCOAL, 8), natural(BONE, 8), natural(IVORY, 6), natural(GREY, 4))))
            .his(4, CHARCOAL, TEAL, UMBER, ORANGE, MOSS, GOLD, SOOT, BLUE, RUST, CORAL, WHITE, YELLOW, RED, CRIMSON);
    }

    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "muzzle_core", "jaw").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("neck_upper", "neck_lower", "chest", "torso", "body").forEach(bone -> regions.put(bone, HitRegion.BODY));
        List.of("tail_1", "tail_2", "tail_3", "tail_4", "tail_5", "tail_6").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        for (String side : List.of("left_", "right_")) {
            List.of("thigh", "shin", "metatarsus", "foot").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.SCALE, SCALE)
            .add(Attributes.MAX_HEALTH, 50.0)
            .add(Attributes.MOVEMENT_SPEED, 0.2635)
            .add(Attributes.ATTACK_DAMAGE, 6.0)
            .add(Attributes.STEP_HEIGHT, 1.25)
            .add(Attributes.SAFE_FALL_DISTANCE, 6.0)
            .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeaveWaterGoal(this, 1.7));
        goalSelector.addGoal(2, new FleeGoal(this, RUN_SPEED));
        goalSelector.addGoal(3, new PackHuntGoal(this, RUN_SPEED, new HuntGoal.Reach(3.3F, 6.2F), new HuntGoal.Reach(2.6F, 4.7F), LOW_BITE_HEIGHT, 3.0F, 12.0));
        goalSelector.addGoal(4, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(4, new ScavengeGoal(this, 1.5, new HuntGoal.Reach(3.3F, 6.2F), true));
        goalSelector.addGoal(4, new ScavengeGoal(this, 1.5, new HuntGoal.Reach(3.3F, 6.2F), false));
        goalSelector.addGoal(5, new FollowGoal(this));
        goalSelector.addGoal(6, new HerdGoal(this, 1.2));
        goalSelector.addGoal(7, new StrollGoal(this, 1.0));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 24.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new JoinPackGoal(this));
        targetSelector.addGoal(5, new AttackOnSightGoal(this, 24.0));
        targetSelector.addGoal(6, new HuntPreyGoal(this));
    }

    @Override
    public Hold hold() {
        return HOLD;
    }

    @Override
    public int getMaxHeadYRot() {
        return 70;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }
}
