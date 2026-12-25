package net.axelwf.dinomod.entity;

import static net.axelwf.dinomod.entity.ColorPalette.natural;
import static net.axelwf.dinomod.entity.DinosaurColor.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.DinosaurSounds.Sound;
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FlyAfterOwnerGoal;
import net.axelwf.dinomod.entity.ai.FlyAwayGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.GrabGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.PeckGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.ShyGoal;
import net.axelwf.dinomod.entity.ai.SmallPreyGoal;
import net.axelwf.dinomod.entity.ai.SoarGoal;
import net.axelwf.dinomod.entity.ai.StrollGoal;
import net.axelwf.dinomod.entity.ai.WarnOffGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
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

/** As tall as a giraffe, and the biggest thing that ever flew. Stalks through open land like a stork and swallows whatever is small enough. A tame one carries three riders, and other dinosaurs in a net. */
public class QuetzalcoatlusEntity extends DinosaurEntity {
    private static final float RUN_SPEED = 1.9F;
    /** Targets that do not stand taller than this are bitten at the ground. A player does not. */
    private static final float LOW_BITE_HEIGHT = 2.2F;
    private static final float HIGHEST_BITE = 9.0F;
    private static final HuntGoal.Reach STAB = new HuntGoal.Reach(6.0F, 9.0F);
    private static final HuntGoal.Reach SNAP = new HuntGoal.Reach(5.5F, 8.5F);
    /** Where something has to be to be taken from the ground, and somebody who stands there. */
    private static final HuntGoal.Reach PECK = new HuntGoal.Reach(5.9F, 7.7F);
    private static final HuntGoal.Reach GRAB = new HuntGoal.Reach(5.9F, 8.3F);
    private static final int GRAB_INTERVAL = 100;
    /** How close somebody gets until it rattles its beak at him, and until it has had enough. From its body, in blocks. */
    private static final double PERSONAL_SPACE = 7.0;
    private static final double TOO_CLOSE = 3.5;
    /** How close it lets those come who are taller than itself. */
    private static final double GIANTS = 16.0;
    /** Whoever has this many times as much body is nothing to fight with. */
    private static final float MUCH_BIGGER = 1.5F;
    private static final int RATTLE_TICK = 5;
    /** The male has a tall red crest. The female is smaller. */
    private static final Sexes SEXES = new Sexes(
        new Sexes.Look(Map.of(), 1.0F, List.of("hen_"), Map.of(), Attacks.BITES, false, null),
        new Sexes.Look(Map.of(Attributes.SCALE, 0.9, Attributes.MAX_HEALTH, 0.9, Attributes.ATTACK_DAMAGE, 0.9), 1.1F, List.of("crest"), Map.of("neck_lower", 0.97F, "head", 0.95F), Attacks.BITES, false, null),
        0.5F);
    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("quetzalcoatlus", 3.75F, 8.0F, 2.4F, 900.0F, 400.0F, 14.0F, 100, new EggTraits(EggTraits.Size.LARGE, 60, 40.0F), 25, naturalColors(),
        new Physique(1.7F, 1.0F, 2.2F, 0.25F, 0.5F, 4.5F, 1.5F, 56.0F / 16.0F, 0.13F, 0.0F, 90, false, new Physique.Agility(6.0F, 1.6F, 0.03F, 0.06F)), sounds(),
        new Mount("chest", List.of(new Vector3f(0.0F, 64.06F, -32.5F), new Vector3f(0.0F, 65.04F, -15.34F), new Vector3f(0.0F, 63.62F, 0.08F)), 1.25F, RUN_SPEED,
            new Mount.BiteArea(2.5F, 9.8F, 4.5F, 5.0F, 2.0F), LOW_BITE_HEIGHT, 3.2F, 16.0F, List.of("neck_lower", "chest", "torso")), Attacks.BITES,
        null, new Flight(new FreeMotion(12.0F, 20.0F, 2.0F, 6.0F, 9.0F, 2.5F, 55.0F, 45.0F), 34.0F,
            new Flight.Slam(6.0F, 18.0F, 4.0F), new Sound(SoundEvents.ENDER_DRAGON_FLAP, 1.2F, 0.7F), new Flight.Glider(3.0F, 11.0F, 6.0F, 4.0F)), null, null, false, hitRegions(),
        new NewbornShape.Parts(Map.of("head", 1.45F, "snout", 0.75F, "jaw_front", 0.75F, "eye", 2.0F, "eyelid", 2.0F, "crest", 0.7F, "neck_lower", 0.85F, "thigh", 0.8F, "arm", 0.854F, "tail_1", 0.85F)), SEXES);

    private static final Grasp GRASP = new Grasp(1.0F, 2.1F, 2.0F, null,
        new Grasp.Trunk("head", "jaw", new Vector3f(0.0F, -3.0F, -50.0F), 7.4F, 1.0F, 20, 60, 12.0F, 0.95F, 0.45F), null,
        new Grasp.Sling(2.0F, 160.0F, 3, 2.2F, 0.35F, 1.0F, List.of(new Grasp.Rope("chest", new Vector3f(-9.0F, -9.0F, -2.0F)), new Grasp.Rope("chest", new Vector3f(9.0F, -9.0F, -2.0F)),
            new Grasp.Rope("left_foot", new Vector3f(0.0F, -2.0F, 0.0F)), new Grasp.Rope("right_foot", new Vector3f(0.0F, -2.0F, 0.0F)))));
    /** Chickens, rabbits, fish, and dinosaurs that have just hatched. */
    private static final Gulp GULP = new Gulp(0.36F, 12, 12, 1.7F, new Vector3f(0.0F, -2.2F, -60.0F));
    private static final List<Blow> BLOWS = List.of(new Blow(DinosaurAction.WING_BLOW, new Blow.Arc(new Mount.BiteArea(-1.0F, 3.8F, 6.0F, 3.0F, 1.5F), 0.0F, false), 0.5F, 1.1F, 0.4F));

    /** Behind the sun on its saddle. From the joint of the chest, like everything on a saddle. */
    private static final List<Station> STATIONS = List.of(new Station(Station.Kind.CHEST, new Vector3f(0.0F, 14.9F, 29.3F), new Vector3f(17.0F, 11.0F, 12.0F)));

    public QuetzalcoatlusEntity(EntityType<? extends QuetzalcoatlusEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    /** Deep croaks, and the clatter of a beak as long as a man. */
    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.CAMEL_STEP, 0.9F, 0.7F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.5F, 0.6F),
            new Sound(SoundEvents.HORSE_BREATHE, 1.2F, 0.6F),
            new Sound(SoundEvents.RAVAGER_AMBIENT, 4.0F, 1.3F),
            new Sound(SoundEvents.SKELETON_HURT, 1.4F, 0.6F),
            new Sound(SoundEvents.GENERIC_EAT, 1.3F, 0.7F),
            new Sound(SoundEvents.PHANTOM_DEATH, 2.5F, 0.6F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 2.5F, 0.6F),
            new Sound(SoundEvents.PHANTOM_AMBIENT, 2.0F, 0.6F),
            new Sound(SoundEvents.SKELETON_STEP, 3.0F, 0.6F));
    }

    /** Golden like dry grass, dark brown, or grey, and seldom white. The first one is the most common. */
    private static ColorPalette naturalColors() {
        return ColorPalette.oneOf(List.of(
            natural(look(OCHRE, WHEAT, WALNUT, DUNE, BLUE, RED), 50),
            natural(look(BROWN, TAN, UMBER, TAN, SLATE, ORANGE), 27),
            natural(look(GREY, ASH, CHARCOAL, ASH, TEAL, NAVY), 18),
            natural(look(WHITE, IVORY, BLACK, ASH, CHARCOAL, RED), 5)));
    }

    /** Coat, belly and beak, dark skin and wing tips, wing skin, face, and crest and pouch. */
    private static ColorPalette look(DinosaurColor... colors) {
        return new ColorPalette(List.of(colors).stream().map(color -> List.of(natural(color, 1))).toList());
    }

    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "snout", "jaw", "jaw_front").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("neck_lower", "neck_2", "neck_3", "neck_4", "neck_upper", "chest", "breast", "torso", "body").forEach(bone -> regions.put(bone, HitRegion.BODY));
        regions.put("tail_1", HitRegion.TAIL);
        for (String side : List.of("left_", "right_")) {
            List.of("thigh", "shin", "metatarsus", "foot").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
            List.of("arm", "forearm", "hand", "finger_1", "finger_2").forEach(bone -> regions.put(side + bone, HitRegion.WING));
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 220.0)
            .add(Attributes.MOVEMENT_SPEED, 0.2)
            .add(Attributes.ATTACK_DAMAGE, 13.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.7)
            .add(Attributes.STEP_HEIGHT, 2.1)
            .add(Attributes.SAFE_FALL_DISTANCE, 14.0)
            .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LeaveWaterGoal(this, 1.5));
        goalSelector.addGoal(2, new ShyGoal(this, Integer.MAX_VALUE, GIANTS));
        goalSelector.addGoal(3, new FlyAwayGoal(this));
        goalSelector.addGoal(4, new FleeGoal(this, RUN_SPEED));
        goalSelector.addGoal(5, new PeckGoal(this, 1.2, PECK, LOW_BITE_HEIGHT, HIGHEST_BITE));
        goalSelector.addGoal(6, new GrabGoal(this, RUN_SPEED, STAB, SNAP, LOW_BITE_HEIGHT, HIGHEST_BITE, GRAB, GRAB_INTERVAL, true));
        goalSelector.addGoal(7, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(7, new ScavengeGoal(this, 1.2, PECK, true));
        goalSelector.addGoal(7, new ScavengeGoal(this, 1.2, PECK, false));
        goalSelector.addGoal(8, new FlyAfterOwnerGoal(this));
        goalSelector.addGoal(9, new FollowGoal(this));
        goalSelector.addGoal(10, new SoarGoal(this, false));
        goalSelector.addGoal(11, new StrollGoal(this, 1.0));
        goalSelector.addGoal(12, new LookAtPlayerGoal(this, Player.class, 32.0F));
        goalSelector.addGoal(13, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new SmallPreyGoal(this));
        targetSelector.addGoal(5, new WarnOffGoal(this, PERSONAL_SPACE, TOO_CLOSE));
    }

    @Override
    protected List<String> neckBones() {
        return List.of("neck_lower", "neck_2", "neck_3", "neck_4", "neck_upper", "head");
    }

    @Override
    public Grasp grasp() {
        return GRASP;
    }

    @Override
    public Gulp gulp() {
        return GULP;
    }

    @Override
    protected List<Station> saddleStations() {
        return STATIONS;
    }

    @Override
    public List<Blow> blows() {
        return BLOWS;
    }

    /** It is tall, but light and slow. From somebody much bigger it flies away. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && !isKnockedOut() && source.getEntity() instanceof DinosaurEntity attacker && Slinging.bulk(attacker) > Slinging.bulk(this) * MUCH_BIGGER) {
            fleeFrom(attacker);
        }
        return hurt;
    }

    @Override
    protected boolean warnsAt(int tick) {
        return tick >= RATTLE_TICK && tick < 4 * RATTLE_TICK && tick % 2 == 1;
    }

    /** A newborn stands as high as a child. */
    @Override
    protected float newbornSize() {
        return 0.16F;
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
