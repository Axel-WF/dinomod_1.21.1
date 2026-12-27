package net.axelwf.dinomod.entity;

import static java.util.Map.entry;
import static net.axelwf.dinomod.entity.ColorPalette.look;
import static net.axelwf.dinomod.entity.ColorPalette.natural;
import static net.axelwf.dinomod.entity.DinosaurColor.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.DinosaurSounds.Sound;
import net.axelwf.dinomod.entity.Sexes.Look;
import net.axelwf.dinomod.entity.ai.BreatheGoal;
import net.axelwf.dinomod.entity.ai.FleeGoal;
import net.axelwf.dinomod.entity.ai.FloatInPlaceGoal;
import net.axelwf.dinomod.entity.ai.FollowGoal;
import net.axelwf.dinomod.entity.ai.Haunt;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.ai.NestAshoreGoal;
import net.axelwf.dinomod.entity.ai.NightRestGoal;
import net.axelwf.dinomod.entity.ai.PlayGoal;
import net.axelwf.dinomod.entity.ai.ReturnToWaterGoal;
import net.axelwf.dinomod.entity.ai.RunToSeaGoal;
import net.axelwf.dinomod.entity.ai.ScavengeGoal;
import net.axelwf.dinomod.entity.ai.ShoalGoal;
import net.axelwf.dinomod.entity.ai.SipGoal;
import net.axelwf.dinomod.entity.ai.StrollGoal;
import net.axelwf.dinomod.entity.ai.StumbleGoal;
import net.axelwf.dinomod.entity.ai.SwimAfterOwnerGoal;
import net.axelwf.dinomod.entity.ai.SwimAwayGoal;
import net.axelwf.dinomod.entity.ai.SwimHuntGoal;
import net.axelwf.dinomod.entity.ai.WarnOffGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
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
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The largest turtle of all time. Flies slowly through the sea, bites nobody who leaves her alone, and carries a whole island on her shell. */
public class ArchelonEntity extends DinosaurEntity implements BeachNester {
    /** That of a female. The model is bigger than the animal, so lengths that were picked in the world are divided by this. */
    private static final float SCALE = 0.77F;
    private static final double MALE_SCALE = 0.7 / SCALE;
    private static final float RUN_SPEED = 1.5F;
    /** A young one on its way from the nest to the sea. */
    private static final double SCURRY_SPEED = 2.6;
    /** Targets standing higher than this above her feet are out of reach. Her only bite gets everybody else. */
    private static final float BITE_HEIGHT = 3.0F;
    private static final HuntGoal.Reach BITE = new HuntGoal.Reach(4.6F, 8.0F);
    /** How far she goes after somebody, from her body to his, in blocks. */
    private static final double SELF_DEFENSE = 8.0;
    /** Ashore she warns whoever is this close to her body, and bites him if he is that close after so many warnings, in blocks. */
    private static final double PRIVACY = 7.0;
    private static final double TOO_CLOSE = 3.0;
    private static final int WARNINGS = 2;
    /** Who only stands there and watches hears no more than that from her for so long, in ticks, so that she gets on with her work. */
    private static final int WARN_PAUSE = 600;
    /** How far from the water a wild one stays without a reason, in blocks. */
    private static final double SHORE = 0.0;
    /** She hisses with her beak open. */
    private static final int HISS_TICK = 11;
    /** When sand flies in each turn of an animation, in ticks, and how long that is. */
    private static final int DIG_LENGTH = 72;
    private static final int DIG_LEFT_TICK = 4;
    private static final int DIG_RIGHT_TICK = 40;
    private static final int LAY_LENGTH = 100;
    private static final List<Integer> EGG_TICKS = List.of(18, 68);
    private static final int COVER_LENGTH = 64;
    private static final List<Integer> COVER_TICKS = List.of(12, 26, 42);
    private static final int PANT_TICK = 26;
    /** Where her hind flippers are, behind and beside the middle of her body, in blocks at scale 1. */
    private static final double FLIPPERS_BEHIND = 3.2;
    private static final double FLIPPERS_ASIDE = 2.6;
    private static final int SAND = 14;
    private static final int LANTERN_LIGHT = 12;
    /** How long barnacles take to grow on a tame one after it has grown up. Three days in the game. */
    private static final int BARNACLE_TICKS = 3 * Visit.DAY;
    private static final String BARNACLES_TAG = "Barnacles";
    private static final Sound EGG = new Sound(SoundEvents.TURTLE_LAY_EGG, 1.4F, 0.6F);
    private static final Sound DIGGING = new Sound(SoundEvents.SAND_BREAK, 1.6F, 0.6F);
    private static final Sound PANTING = new Sound(SoundEvents.HORSE_BREATHE, 2.0F, 0.45F);
    private static final EntityDataAccessor<Boolean> BARNACLES = SynchedEntityData.defineId(ArchelonEntity.class, EntityDataSerializers.BOOLEAN);

    public static final DinosaurSpecies SPECIES = DinosaurSpecies.load("archelon", 2.625F, 2.57F, 10.0F, 500.0F, 300.0F, 14.0F, 90, new EggTraits(EggTraits.Size.MEDIUM, 45, 25.0F, 0.75F).inSand(), 0, naturalColors(),
        new Physique(3.0F, 0.3F, 2.6F, 0.4F, 0.5F, 6.0F, 1.0F, 2.0F, 0.55F, 0.0F, 120, false, new Physique.Agility(2.5F, 0.4F, 0.01F, 0.02F)), sounds(),
        new Mount("shell", new Vector3f(0.0F, 57.0F, -14.0F), 1.25F, 1.6F, new Mount.BiteArea(3.5F, 8.4F, 4.0F, 3.0F, 1.5F), 0.0F, 4.6F, 12.0F),
        // Not BITES, or every plant eater would run from her.
        new Attacks(DinosaurAction.BITE, DinosaurAction.BITE, DinosaurAction.BITE, 0.0F, null), null, null,
        new Dive(new FreeMotion(3.2F, 5.6F, 1.0F, 2.0F, 3.0F, 1.2F, 45.0F, 30.0F), 10.0F, 0.06F, 1.3F, 6.85F, 3.1F, 2.0F, 1.0F, false), null, false, hitRegions(), newborn(),
        // The males have long tails and are a bit smaller.
        Sexes.of(Look.scaled(MALE_SCALE).sizes(Map.of("tail_1", 1.65F)), Look.SAME).withWarmFemales());

    private static final List<Station> STATIONS = List.of(new Station(Station.Kind.CHEST, new Vector3f(0.0F, 41.4F, 12.9F), new Vector3f(20.4F, 18.6F, 18.2F)));

    /** Null while the goals are made. */
    private Landfall landfall;
    /** How long it has been grown up, in ticks. Only counted until barnacles grow on it. */
    private int grownFor;

    public ArchelonEntity(EntityType<? extends ArchelonEntity> type, Level level) {
        super(type, level, SPECIES);
    }

    /** Round and smooth, with a big head. The ribs come out of the shell as it grows. */
    private static NewbornShape.Parts newborn() {
        Map<String, Float> sizes = new HashMap<>(Map.ofEntries(entry("neck_lower", 0.95F), entry("neck_upper", 0.95F), entry("head", 1.9F), entry("skull_top", 1.95F), entry("skull_crown", 2.25F),
            entry("skull_rear", 2.0F), entry("muzzle", 1.55F), entry("beak", 1.2F), entry("jaw_beak", 1.25F), entry("jaw", 1.6F), entry("eye", 2.75F), entry("eyelid", 2.75F), entry("brow", 0.85F),
            entry("pouch", 1.2F), entry("baby_cheek", 2.95F), entry("baby_shell", 2.0F), entry("pectoral", 1.2F), entry("pelvic", 1.05F), entry("tail_1", 0.7F)));
        Map<String, Float> sunken = new HashMap<>(Map.of("brow", 2.5F, "skull_crown", -0.8F));
        IntStream.rangeClosed(1, 8).forEach(plate -> {
            sizes.put("keel_" + plate, 0.62F);
            sunken.put("keel_" + plate, 0.6F);
        });
        IntStream.rangeClosed(1, 9).forEach(rib -> {
            sunken.put("rib_" + rib + "_1", 2.6F);
            sunken.put("rib_" + rib + "_2", 2.6F);
        });
        return new NewbornShape.Parts(sizes, sunken);
    }

    private static DinosaurSounds sounds() {
        return new DinosaurSounds(
            new Sound(SoundEvents.TURTLE_SHAMBLE, 1.6F, 0.5F),
            new Sound(SoundEvents.GENERIC_SWIM, 0.4F, 0.5F),
            new Sound(SoundEvents.HORSE_BREATHE, 1.3F, 0.45F),
            new Sound(SoundEvents.TURTLE_AMBIENT_LAND, 3.5F, 0.45F),
            new Sound(SoundEvents.EVOKER_FANGS_ATTACK, 1.2F, 0.7F),
            new Sound(SoundEvents.GENERIC_EAT, 1.2F, 0.7F),
            new Sound(SoundEvents.TURTLE_DEATH, 2.5F, 0.5F),
            new Sound(SoundEvents.HOSTILE_BIG_FALL, 3.0F, 0.5F),
            new Sound(SoundEvents.TURTLE_AMBIENT_LAND, 2.5F, 0.5F),
            new Sound(SoundEvents.CAT_HISS, 2.5F, 0.55F));
    }

    /** Always as a set. In this order: skin, belly and spots, shell, rim and ridge, eyes, beak. */
    private static ColorPalette naturalColors() {
        return ColorPalette.oneOf(List.of(
            natural(look(MOSS, CREAM, WALNUT, TAN, AMBER, OCHRE), 10),
            natural(look(ABYSS, CREAM, WALNUT, DUNE, AMBER, OCHRE), 7),
            natural(look(SWAMP, BONE, CHESTNUT, WHEAT, AMBER, HONEY), 5),
            natural(look(BASALT, BONE, UMBER, TAN, HONEY, WHEAT), 4),
            natural(look(CHARCOAL, WHITE, CHARCOAL, SLATE, AMBER, BASALT), 2),
            natural(look(ROSE, WHITE, CREAM, IVORY, RED, CORAL), 1)));
    }

    /** The boxes of a few ribs cover the whole shell. */
    private static Map<String, HitRegion> hitRegions() {
        Map<String, HitRegion> regions = new HashMap<>();
        List.of("head", "muzzle", "beak", "beak_side", "jaw").forEach(bone -> regions.put(bone, HitRegion.HEAD));
        List.of("neck_lower", "neck_upper", "chest", "belly").forEach(bone -> regions.put(bone, HitRegion.BODY));
        List.of("skin_middle_2", "skin_middle_3", "skin_middle_4", "skin_middle_5").forEach(bone -> regions.put(bone, HitRegion.CARAPACE));
        List.of("tail_1", "tail_2").forEach(bone -> regions.put(bone, HitRegion.TAIL));
        for (String side : List.of("left_", "right_")) {
            List.of("skin_front_2", "skin_2_1", "skin_2_2", "skin_4_1", "skin_4_2", "skin_6_1", "skin_6_2", "skin_rear_1", "skin_rear_2", "rim_4", "rim_6", "rim_8").forEach(bone -> regions.put(side + bone, HitRegion.CARAPACE));
            List.of("pectoral", "pectoral_2", "pectoral_3", "pelvic", "pelvic_2").forEach(bone -> regions.put(side + bone, HitRegion.LEG));
        }
        return regions;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.SCALE, SCALE)
            .add(Attributes.MAX_HEALTH, 160.0)
            .add(Attributes.MOVEMENT_SPEED, 0.13)
            .add(Attributes.ATTACK_DAMAGE, 11.0)
            .add(Attributes.ATTACK_KNOCKBACK, 1.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.STEP_HEIGHT, 1.1)
            .add(Attributes.SAFE_FALL_DISTANCE, 6.0)
            .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        Haunt haunt = new Haunt(this);
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SwimAwayGoal(this));
        goalSelector.addGoal(1, new FleeGoal(this, RUN_SPEED));
        goalSelector.addGoal(2, new SwimHuntGoal(this, RUN_SPEED, BITE, BITE, new HuntGoal.Reach(4.6F, 7.6F), BITE_HEIGHT, BITE_HEIGHT));
        goalSelector.addGoal(3, new FloatInPlaceGoal(this));
        goalSelector.addGoal(3, new StumbleGoal(this, GrowthStage.JUVENILE));
        goalSelector.addGoal(4, new NestAshoreGoal(this, landfall()));
        goalSelector.addGoal(4, new RunToSeaGoal(this, landfall(), SCURRY_SPEED));
        goalSelector.addGoal(5, new ReturnToWaterGoal(this, haunt, RUN_SPEED, SHORE));
        goalSelector.addGoal(6, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(6, new ScavengeGoal(this, 1.2, BITE, true));
        goalSelector.addGoal(6, new ScavengeGoal(this, 1.2, BITE, false));
        goalSelector.addGoal(7, new SwimAfterOwnerGoal(this));
        goalSelector.addGoal(8, new FollowGoal(this));
        goalSelector.addGoal(9, new NightRestGoal(this));
        goalSelector.addGoal(9, new PlayGoal(this, DinosaurAction.LEAP));
        goalSelector.addGoal(9, new SipGoal(this, 120));
        goalSelector.addGoal(10, new BreatheGoal(this));
        goalSelector.addGoal(11, new ShoalGoal(this, false, false));
        goalSelector.addGoal(12, new StrollGoal(this, 1.0));
        goalSelector.addGoal(13, new LookAtPlayerGoal(this, Player.class, 16.0F));
        goalSelector.addGoal(14, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new WarnOffGoal(this, PRIVACY, TOO_CLOSE, WARNINGS, WARN_PAUSE, () -> landfall().isAshore()));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BARNACLES, false);
    }

    @Override
    public Landfall landfall() {
        // The goals ask for it before anything here is set.
        if (landfall == null) {
            landfall = new Landfall(this);
        }
        return landfall;
    }

    /** Whether barnacles and algae grow on its shell. Known on every side. */
    public boolean hasBarnacles() {
        return entityData.get(BARNACLES) && growth().isAdult();
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && !entityData.get(BARNACLES) && growth().isAdult()) {
            // Nobody knows how old a wild one is.
            entityData.set(BARNACLES, !isTame() || ++grownFor >= BARNACLE_TICKS);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        landfall().save(tag);
        tag.putInt(BARNACLES_TAG, entityData.get(BARNACLES) ? BARNACLE_TICKS : grownFor);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        landfall().load(tag);
        grownFor = tag.getInt(BARNACLES_TAG);
        entityData.set(BARNACLES, grownFor >= BARNACLE_TICKS);
    }

    @Override
    protected List<Station> saddleStations() {
        return STATIONS;
    }

    @Override
    public String saddleLid() {
        return "chest_lid";
    }

    @Override
    public int saddleLight() {
        return LANTERN_LIGHT;
    }

    /** She slides along without a sound, in the water as well as on the sand. */
    @Override
    public float quietness() {
        return 0.8F;
    }

    @Override
    protected float newbornSize() {
        return 0.15F;
    }

    /** A wild one lets go of whoever gets away from it. */
    @Override
    public boolean canAttack(LivingEntity target) {
        return super.canAttack(target) && (isTame() || isBeside(target));
    }

    /** From skin to skin. */
    private boolean isBeside(LivingEntity target) {
        Vec3 own = closestPoint(target.position());
        return closestPoint(target, own).closerThan(own, SELF_DEFENSE);
    }

    @Override
    public boolean defendsMates() {
        return false;
    }

    @Override
    protected boolean warnsAt(int tick) {
        return tick == HISS_TICK;
    }

    @Override
    protected void onActionTick(DinosaurAction action, int tick) {
        switch (action) {
            case DIG -> {
                int moment = tick % DIG_LENGTH;
                if (moment == DIG_LEFT_TICK || moment == DIG_RIGHT_TICK) {
                    throwSand(moment == DIG_RIGHT_TICK ? 1.0 : -1.0);
                }
            }
            case LAY -> {
                if (EGG_TICKS.contains(tick % LAY_LENGTH)) {
                    play(EGG);
                }
                if (isTame() && tick >= LAY_LENGTH) {
                    stopIdling();
                }
            }
            case COVER -> {
                int moment = COVER_TICKS.indexOf(tick % COVER_LENGTH);
                if (moment >= 0) {
                    throwSand(moment == 0 ? 1.0 : -1.0);
                }
            }
            case PANT -> {
                if (tick == PANT_TICK) {
                    play(PANTING);
                }
            }
            default -> {
            }
        }
    }

    /** @param side of the flipper that does it, 1 for its right and -1 for its left */
    private void throwSand(double side) {
        play(DIGGING);
        if (level() instanceof ServerLevel level && !getBlockStateOn().isAir()) {
            Vec3 forward = forward();
            Vec3 right = new Vec3(-forward.z, 0.0, forward.x).scale(side);
            Vec3 place = position().subtract(forward.scale(FLIPPERS_BEHIND * getScale())).add(right.scale(FLIPPERS_ASIDE * getScale()));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn()), place.x, place.y + 0.3, place.z, SAND, 0.5, 0.2, 0.5, 0.25);
        }
    }

    @Override
    public int getMaxHeadYRot() {
        return 30;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }
}
