package net.axelwf.dinomod.entity;

import static net.axelwf.dinomod.entity.ColorPalette.natural;
import static net.axelwf.dinomod.entity.DinosaurColor.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.DinosaurSounds.Sound;
import net.axelwf.dinomod.entity.Sexes.Look;
import net.axelwf.dinomod.entity.ai.AlarmGoal;
import net.axelwf.dinomod.entity.ai.AttackOnSightGoal;
import net.axelwf.dinomod.entity.ai.CollectGoal;
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.HerdGoal;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.HuntPreyGoal;
import net.axelwf.dinomod.entity.ai.JoinPackGoal;
import net.axelwf.dinomod.entity.ai.LeaveWaterGoal;
import net.axelwf.dinomod.entity.ai.PackHuntGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.ShyGoal;
import net.axelwf.dinomod.entity.ai.StrollGoal;
import net.axelwf.dinomod.entity.ai.WorkGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.axelwf.dinomod.registry.ModTags;
import net.axelwf.dinomod.work.Job;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.random.WeightedEntry;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/** A thief that is only brave in a swarm. A tame one collects what lies around, and sits on the shoulder of its owner. */
public class CompsognathusEntity extends DinosaurEntity {
    /** Its normal scale. The model is bigger than the animal, so lengths that were picked in the world are divided by this. */
    private static final float SCALE = 0.5F;
    /** A bit faster than a player who sprints, and slower than one who jumps as well. */
    private static final float RUN_SPEED = 2.04F;
    private static final float LOW_BITE_HEIGHT = 0.55F / SCALE;
    /** How far in front of its centre its mouth reaches the ground. */
    private static final double MOUTH_DISTANCE = 1.6;
    /** What it hunts is not taller than this, in blocks. */
    private static final float PREY_HEIGHT = 0.75F;
    /** This many of them count as company. */
    private static final int COMPANY = 3;
    private static final int SLOTS_WITHOUT_BASKET = 9;
    private static final Set<Integer> CHIRPS = Set.of(5, 11);
    private static final List<String> BASKET_LOAD = List.of("basket_bone", "basket_coin");
    private static final HuntGoal.Reach BITE = new HuntGoal.Reach(1.0F, 2.3F);
    private static final HuntGoal.Reach SNAP = new HuntGoal.Reach(0.8F, 1.8F);

    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("compsognathus", 1.3F, 3.2F, 1.6F, 25.0F, 100.0F, 1.0F, 30, new EggTraits(EggTraits.Size.SMALL, 20, 45.0F, 0.55F), 0, naturalColors(),
        new Physique(0.15F, 0.35F, 0.46F, 0.15F, 0.4F, 2.0F / SCALE, 0.3F / SCALE, 14.0F / 16.0F, 0.12F, 1.4F / SCALE, 8, false, new Physique.Agility(18.0F, 6.0F, 0.1F, 0.15F)), sounds(),
        new Mount("torso", List.of(), 1.2F, RUN_SPEED, new Mount.BiteArea(0.0F, 2.3F, 1.5F, 1.5F, 0.5F), LOW_BITE_HEIGHT, 1.0F, 4.0F / SCALE), Attacks.BITES,
        new Pounce(1.0F / SCALE, 4.0F / SCALE, 1.5F / SCALE, 2.0F, 1.3F), null, null, null, true, hitRegions(),
        new NewbornShape.Parts(Map.of("head", 1.6F, "eye", 2.1F, "eyelid", 2.1F, "neck_lower", 0.8F, "thigh", 0.75F, "arm", 0.8F, "tail_1", 0.6F)),
        Sexes.of(Look.SAME, Look.scaled(0.92)));

    private static final Steal STEAL = new Steal(COMPANY, 4, 45 * 20, 30 * 20, new Vector3f(0.0F, -2.5F, -14.5F), new Vector3f(84.0F, 0.0F, 40.0F), 0.55F / SCALE);
    private static final Perch PERCH = new Perch(0.447, 1.4375, 0.031, 0.11);
    private static final Job JOB = Job.collecting(MOUTH_DISTANCE, 64);

    public CompsognathusEntity(EntityType<? extends CompsognathusEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.CHICKEN_STEP, 0.3F, 1.3F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.1F, 1.7F),
            new Sound(SoundEvents.FOX_SLEEP, 0.4F, 1.6F),
            new Sound(SoundEvents.FOX_SCREECH, 0.7F, 1.8F),
            new Sound(SoundEvents.FOX_BITE, 0.6F, 1.6F),
            new Sound(SoundEvents.GENERIC_EAT, 0.4F, 1.6F),
            new Sound(SoundEvents.CHICKEN_HURT, 0.8F, 0.8F),
            new Sound(SoundEvents.GENERIC_SMALL_FALL, 0.8F, 1.2F),
            new Sound(SoundEvents.CHICKEN_AMBIENT, 0.7F, 1.6F),
            new Sound(SoundEvents.CHICKEN_HURT, 1.2F, 1.9F));
    }

    /** Brown with an orange patch, grey, or olive. Some of the colors would hide the patch, so not all of them go together. */
    private static ColorPalette naturalColors() {
        return ColorPalette.oneOf(List.of(
            natural(look(List.of(natural(WALNUT, 10), natural(UMBER, 5), natural(BROWN, 4), natural(CHARCOAL, 2)),
                List.of(natural(ORANGE, 10), natural(GOLD, 2), natural(TEAL, 2))), 60),
            natural(look(List.of(natural(GREY, 6), natural(SLATE, 4)),
                List.of(natural(ORANGE, 6), natural(RUST, 5), natural(TEAL, 2), natural(GOLD, 1))), 22),
            natural(look(List.of(natural(OLIVE, 5), natural(SAND, 4)),
                List.of(natural(RUST, 8), natural(ORANGE, 4), natural(TEAL, 1))), 18)))
            .hers(4, ORANGE, CHESTNUT, GOLD, SAND, TEAL, SLATE, RUST, WALNUT);
    }

    private static ColorPalette look(List<WeightedEntry.Wrapper<DinosaurColor>> coat, List<WeightedEntry.Wrapper<DinosaurColor>> patch) {
        return new ColorPalette(List.of(coat,
            // Face and belly
            List.of(natural(WHITE, 8), natural(CREAM, 5), natural(ASH, 3)),
            // Mask, tip of the tail and fringe
            List.of(natural(CHARCOAL, 8), natural(SOOT, 4), natural(BLACK, 3), natural(UMBER, 3)),
            patch,
            // Eyes
            List.of(natural(AMBER, 10), natural(YELLOW, 6), natural(ORANGE, 4)),
            // Snout, legs and claws
            List.of(natural(BASALT, 8), natural(SLATE, 5), natural(CHARCOAL, 4), natural(UMBER, 2))));
    }

    /** Only a few, because it is tiny and comes in swarms. */
    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "snout").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("neck_bend", "chest", "torso").forEach(bone -> regions.put(bone, HitRegion.BODY));
        List.of("tail_1", "tail_3", "tail_5").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        List.of("left_shin", "right_shin").forEach(bone -> regions.put(bone, HitRegion.LEG));
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.SCALE, SCALE)
            .add(Attributes.MAX_HEALTH, 8.0)
            .add(Attributes.MOVEMENT_SPEED, 0.18)
            .add(Attributes.ATTACK_DAMAGE, 2.0)
            .add(Attributes.STEP_HEIGHT, 1.1)
            // Too light to get hurt.
            .add(Attributes.FALL_DAMAGE_MULTIPLIER, 0.0)
            .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new AlarmGoal(this, () -> !isTame() || perching().isActive()));
        goalSelector.addGoal(1, new ShyGoal(this, COMPANY, 10.0));
        goalSelector.addGoal(2, new LeaveWaterGoal(this, 1.7));
        goalSelector.addGoal(3, new FleeGoal(this, RUN_SPEED));
        goalSelector.addGoal(4, new PackHuntGoal(this, RUN_SPEED, BITE, SNAP, LOW_BITE_HEIGHT, 2.0F, 8.0));
        goalSelector.addGoal(5, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(5, new ScavengeGoal(this, 1.5, BITE, true));
        goalSelector.addGoal(5, new ScavengeGoal(this, 1.5, BITE, false));
        goalSelector.addGoal(6, new CollectGoal(this, MOUTH_DISTANCE));
        goalSelector.addGoal(7, new FollowGoal(this));
        goalSelector.addGoal(7, new WorkGoal(this, JOB));
        goalSelector.addGoal(8, new HerdGoal(this, 1.2));
        goalSelector.addGoal(9, new StrollGoal(this, 1.0));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new JoinPackGoal(this));
        targetSelector.addGoal(2, new AttackOnSightGoal(this, 16.0));
        targetSelector.addGoal(3, new HuntPreyGoal(this));
    }

    /** By itself it only goes for players it dares to or who are at its nest, and for the smallest animals, or those that let anybody come close. */
    @Override
    public boolean canAttack(LivingEntity target) {
        return super.canAttack(target)
            && (isTame() || (target instanceof Player player ? stealing().wants(player) || stealing().dares(player) || nesting().defendsAgainst(player) : target.getBbHeight() <= PREY_HEIGHT || target.getType().is(ModTags.EASY_PREY)));
    }

    /** The whole swarm runs, unless whoever did that is nearly done for. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !isTame() && !isKnockedOut() && source.getEntity() instanceof LivingEntity attacker && !(attacker instanceof Player player && (stealing().dares(player) || nesting().defendsAgainst(player)))) {
            AlarmGoal.raise(this, attacker, DinosaurAction.WARN);
        }
        return hurt;
    }

    /** Two of them would not stop anybody. */
    @Override
    public NestDefence nestDefence() {
        return NestDefence.EVERYBODY;
    }

    /** They all run away instead. */
    @Override
    public boolean defendsMates() {
        return false;
    }

    @Override
    public Steal steal() {
        return STEAL;
    }

    @Override
    public Perch perch() {
        return PERCH;
    }

    @Override
    public Job job() {
        return JOB;
    }

    @Override
    protected int slotsWithoutSaddle() {
        return SLOTS_WITHOUT_BASKET;
    }

    @Override
    public List<String> saddleLoad() {
        return BASKET_LOAD;
    }

    @Override
    protected boolean warnsAt(int tick) {
        return CHIRPS.contains(tick);
    }

    @Override
    public int getMaxHeadYRot() {
        return 80;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }
}
