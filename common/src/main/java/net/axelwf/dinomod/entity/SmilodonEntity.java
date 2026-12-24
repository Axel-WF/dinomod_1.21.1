package net.axelwf.dinomod.entity;

import static net.axelwf.dinomod.entity.ColorPalette.natural;
import static net.axelwf.dinomod.entity.DinosaurColor.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.entity.DinosaurSounds.Sound;
import net.axelwf.dinomod.entity.ai.AttackOnSightGoal;
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.HerdGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.HuntPreyGoal;
import net.axelwf.dinomod.entity.ai.JoinPackGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.LostGoal;
import net.axelwf.dinomod.entity.ai.PackHuntGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.StalkGoal;
import net.axelwf.dinomod.entity.ai.StrollGoal;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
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

/** Sneaks up on its prey, leaps at it and holds it down for a single bite with its long teeth. Fights with its right paw. Nobody hears it walk. */
public class SmilodonEntity extends DinosaurEntity {
    /** Its normal scale. The model is bigger than the animal, so lengths that were picked in the world are divided by this. */
    private static final float SCALE = 0.7F;
    private static final float RUN_SPEED = 2.55F;
    /** Targets that do not stand taller than this are hit at the ground. A sheep does. */
    private static final float LOW_SWIPE_HEIGHT = 1.0F / SCALE;
    private static final HuntGoal.Reach SWIPE = new HuntGoal.Reach(2.5F, 3.9F);
    /** How high its paw swings. */
    private static final float PAW_HEIGHT = 2.0F;
    /** When it snarls while it holds its prey, and when the teeth go in. */
    private static final List<Integer> SNARLS = List.of(14, 30);
    private static final int BITE = 46;
    private static final int GROWL_TICK = 4;
    /** How many wounds the long teeth leave at once, see {@link Bleeding}. */
    private static final int DEEP = 2;
    private static final Sound PAW = new Sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.75F);
    private static final Mammal MAMMAL = new Mammal(5, 2 * 60 * 20, 2, new Sound(SoundEvents.CAT_BEG_FOR_FOOD, 1.5F, 0.8F));

    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("smilodon", 3.0F, 14.0F, 3.0F, 300.0F, 80.0F, 8.0F, 60, MAMMAL, naturalColors(),
        new Physique(1.3F, 0.9F, 1.56F, 0.25F, 0.35F, 5.0F / SCALE, 1.1F / SCALE, 46.0F / 16.0F, 0.09F, 2.5F / SCALE, 60, false, new Physique.Agility(11.0F, 3.2F, 0.065F, 0.09F)), sounds(),
        new Mount("torso", new Vector3f(0.0F, 51.91F, 8.6F), 1.32F, RUN_SPEED,
            new Mount.BiteArea(0.6F / SCALE, 4.2F / SCALE, 3.6F / SCALE, 3.0F / SCALE, 1.5F / SCALE), LOW_SWIPE_HEIGHT, 2.0F, 6.5F / SCALE), Attacks.BITES,
        new Pounce(3.5F / SCALE, 9.0F / SCALE, 3.1F / SCALE, 4.0F, 2.6F), null, null, null, true, hitRegions(),
        // All head and paws. The arms are a bit shorter than the legs, because the paws make up for it.
        new NewbornShape.Parts(Map.of("head", 1.6F, "eye", 2.1F, "eyelid", 2.1F, "saber", 0.8F, "neck_lower", 0.85F, "thigh", 0.72F, "foot", 1.1F, "arm", 0.675F, "hand", 1.1F, "tail_1", 0.65F)));

    private static final Hold HOLD = new Hold(1.41F / SCALE, 2.21F / SCALE, 2.6F, 10.0F, 60, List.of(BITE), 10.0F, true);
    private static final Hide HIDE = new Hide(6.5, null, new Hide.Stalk(100, 2.5F));
    private static final int RIGHT_PAW = SPECIES.skeleton().index("right_hand");

    public SmilodonEntity(EntityType<? extends SmilodonEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.POLAR_BEAR_STEP, 0.2F, 1.2F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.3F, 1.0F),
            new Sound(SoundEvents.HORSE_BREATHE, 0.8F, 0.95F),
            new Sound(SoundEvents.RAVAGER_ROAR, 3.0F, 1.5F),
            new Sound(SoundEvents.EVOKER_FANGS_ATTACK, 1.2F, 1.1F),
            new Sound(SoundEvents.GENERIC_EAT, 1.0F, 0.95F),
            new Sound(SoundEvents.RAVAGER_STUNNED, 2.0F, 1.2F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 1.8F, 0.8F),
            new Sound(SoundEvents.POLAR_BEAR_AMBIENT, 1.8F, 0.8F),
            new Sound(SoundEvents.POLAR_BEAR_WARNING, 1.7F, 0.7F));
    }

    /** Fawn, grey, red-brown, sandy, and seldom white like snow or nearly black. */
    private static ColorPalette naturalColors() {
        return ColorPalette.oneOf(List.of(
            natural(look(FAWN, IVORY, UMBER, BROWN, AMBER, CREAM), 45),
            natural(look(GREY, WHITE, CHARCOAL, SLATE, YELLOW, IVORY), 20),
            natural(look(BROWN, CREAM, UMBER, WALNUT, AMBER, CREAM), 16),
            natural(look(SAND, IVORY, UMBER, BROWN, AMBER, CREAM), 10),
            natural(look(WHITE, WHITE, GREY, ASH, ICE, IVORY), 5),
            natural(look(CHARCOAL, SLATE, BLACK, BLACK, GOLD, BONE), 4)));
    }

    /** Coat, belly, spots, mane, eyes, and teeth and claws. */
    private static ColorPalette look(DinosaurColor... colors) {
        return new ColorPalette(List.of(colors).stream().map(color -> List.of(natural(color, 1))).toList());
    }

    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "jaw").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("chest", "torso", "body", "neck_lower", "neck_upper").forEach(bone -> regions.put(bone, HitRegion.BODY));
        List.of("tail_1", "tail_3", "tail_5", "tail_7").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        for (String side : List.of("left_", "right_")) {
            List.of("saber", "saber_middle", "saber_tip").forEach(bone -> regions.put(side + bone, HitRegion.HORN));
            List.of("arm", "forearm", "hand", "thigh", "shin", "metatarsus", "foot").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.SCALE, SCALE)
            .add(Attributes.MAX_HEALTH, 95.0)
            .add(Attributes.MOVEMENT_SPEED, 0.22)
            .add(Attributes.ATTACK_DAMAGE, 10.0)
            .add(Attributes.ATTACK_KNOCKBACK, 0.6)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
            // Runs up mountains without having to jump.
            .add(Attributes.STEP_HEIGHT, 2.0)
            .add(Attributes.SAFE_FALL_DISTANCE, 10.0)
            .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeaveWaterGoal(this, 1.8));
        goalSelector.addGoal(2, new FleeGoal(this, RUN_SPEED));
        goalSelector.addGoal(3, new StalkGoal(this));
        goalSelector.addGoal(4, new PackHuntGoal(this, RUN_SPEED, SWIPE, new HuntGoal.Reach(2.3F, 4.3F), LOW_SWIPE_HEIGHT, 3.2F, 12.0));
        goalSelector.addGoal(5, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(5, new LostGoal(this));
        goalSelector.addGoal(6, new ScavengeGoal(this, 1.7, SWIPE, true));
        goalSelector.addGoal(6, new ScavengeGoal(this, 1.7, SWIPE, false));
        goalSelector.addGoal(7, new FollowGoal(this));
        goalSelector.addGoal(8, new HerdGoal(this, 1.2));
        goalSelector.addGoal(9, new StrollGoal(this, 1.0));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 24.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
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
    public Hide hide() {
        return HIDE;
    }

    @Override
    public float quietness() {
        return 0.5F;
    }

    /** Standing it swipes with its right front paw. Only on the run it uses its teeth. */
    @Override
    protected boolean strikesWith(DinosaurAction action, DinosaurPart part) {
        return isSwipe(action) ? part.bone() == RIGHT_PAW : super.strikesWith(action, part);
    }

    /** Its paw does not get up to the chest of a giant, so it goes for the legs. */
    @Override
    public Vec3 placeToStrike(LivingEntity target) {
        Vec3 paw = position().add(0.0, PAW_HEIGHT * getScale(), 0.0);
        return target instanceof DinosaurEntity giant ? giant.closestPointBelow(paw) : closestPoint(target, paw);
    }

    private static boolean isSwipe(DinosaurAction action) {
        return action == DinosaurAction.BITE || action == DinosaurAction.BITE_LOW;
    }

    @Override
    void playBiteSound() {
        if (isSwipe(action())) {
            play(PAW);
        } else {
            super.playBiteSound();
        }
    }

    @Override
    protected boolean warnsAt(int tick) {
        return tick == GROWL_TICK;
    }

    @Override
    protected void onActionTick(DinosaurAction action, int tick) {
        if (action == DinosaurAction.PIN && SNARLS.contains(tick)) {
            play(SPECIES.sounds().warning());
        }
    }

    /** The long teeth go deep: into what it holds, and in the leap into what is too big for that. */
    @Override
    protected void afterStrike(LivingEntity target) {
        if (action() == DinosaurAction.PIN || action() == DinosaurAction.LAND) {
            Bleeding.wound(target, this, DEEP);
        }
    }

    @Override
    public int getMaxHeadYRot() {
        return 65;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }
}
