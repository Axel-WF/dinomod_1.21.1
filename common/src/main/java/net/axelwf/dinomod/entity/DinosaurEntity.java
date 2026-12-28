package net.axelwf.dinomod.entity;

import dev.architectury.registry.menu.MenuRegistry;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.animation.Animation;
import net.axelwf.dinomod.animation.AnimationSet;
import net.axelwf.dinomod.animation.Attitude;
import net.axelwf.dinomod.animation.DinosaurAnimator;
import net.axelwf.dinomod.animation.FootPlanter;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.animation.Proportions;
import net.axelwf.dinomod.config.DinoModConfig;
import net.axelwf.dinomod.entity.ai.DinosaurMoveControl;
import net.axelwf.dinomod.entity.ai.DinosaurNavigation;
import net.axelwf.dinomod.entity.ai.GuardNestGoal;
import net.axelwf.dinomod.entity.ai.HerdGuardGoal;
import net.axelwf.dinomod.entity.ai.HerdHomeGoal;
import net.axelwf.dinomod.entity.ai.HerdTargetGoal;
import net.axelwf.dinomod.entity.ai.Herding;
import net.axelwf.dinomod.entity.ai.HomeGoal;
import net.axelwf.dinomod.entity.ai.Pack;
import net.axelwf.dinomod.entity.ai.PaddockHomeGoal;
import net.axelwf.dinomod.entity.ai.SearchGoal;
import net.axelwf.dinomod.entity.ai.TreeBreaker;
import net.axelwf.dinomod.entity.ai.TroughGoal;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.axelwf.dinomod.entity.hitbox.HitboxRig;
import net.axelwf.dinomod.inventory.DinosaurMenu;
import net.axelwf.dinomod.mixin.EntityAccessor;
import net.axelwf.dinomod.registry.ModItems;
import net.axelwf.dinomod.registry.ModTags;
import net.axelwf.dinomod.remains.Remains;
import net.axelwf.dinomod.roster.OwnedDinosaurs;
import net.axelwf.dinomod.work.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Base for every dinosaur. The entity's own box only handles movement and collision;
 * attacks, projectiles, potions and clicks land on its {@link DinosaurPart}s, which follow the animation.
 */
public abstract class DinosaurEntity extends TamableAnimal implements HasCustomInventoryScreen {
    /** Slots of its inventory without any points for it, in a row, and the most there can be. See {@link Stat#CARRYING}. */
    public static final int INVENTORY_SIZE = 27;
    public static final int INVENTORY_ROW = 9;
    public static final int MOST_SLOTS = 54;
    /** Ticks between two full poses of a calm one on the server, with a player within that many blocks and without, and how far it may turn until then, in degrees. */
    /** How often a tame one says what it is like, for the list of its owner. In ticks. */
    private static final int REPORT_INTERVAL = 200;
    private static final int CALM_POSE_INTERVAL = 4;
    private static final int LONELY_POSE_INTERVAL = 20;
    private static final double LONELY_DISTANCE = 32.0;
    private static final float CALM_TURN = 5.0F;
    /** Small ones may turn further, as long as their ends do not get further away than this, in blocks. */
    private static final float UNNOTICED_SWING = 0.15F;
    /** Odd, because vanilla looks for new goals only in every second tick of the server. */
    private static final int UNSEEN_PACE = 15;
    /** Ticks after which one that somebody has seen finds out that nobody does any more. The other way round it is at once, that many blocks before they do. */
    private static final int UNSEEN_LOOK_INTERVAL = 20;
    private static final double UNSEEN_MARGIN = 24.0;
    private static final List<String> NECK_BONES = List.of("neck_lower", "neck_upper", "head");
    private static final EntityDataAccessor<Byte> ACTION = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> KNOCKED_OUT = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BOOLEAN);
    /** Share of the maximum in percent, only for how it moves and breathes. */
    private static final EntityDataAccessor<Byte> TORPOR = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BYTE);
    /** One byte per color region: 0 for the default, or the position of a color plus one. */
    private static final EntityDataAccessor<Long> COLORS = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> SADDLED = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BOOLEAN);
    /** Id of whatever it holds down, or {@link #NO_PREY}. */
    private static final EntityDataAccessor<Integer> PREY = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.INT);
    private static final int NO_PREY = -1;
    private static final EntityDataAccessor<Boolean> AIRBORNE = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BOOLEAN);
    /** In percent. */
    private static final EntityDataAccessor<Byte> STAMINA = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BYTE);
    /** In percent. */
    private static final EntityDataAccessor<Byte> FOOD = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DIVING = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CHARGING = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BOOLEAN);
    /** From 0 for a newborn to 1 for an adult. */
    private static final EntityDataAccessor<Float> GROWN = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> CARCASS = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BOOLEAN);
    /** Whether game rules and config let it break trees. A rider's game moves it, and only the server knows those. */
    private static final EntityDataAccessor<Boolean> MAY_BREAK_TREES = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BOOLEAN);
    /** Whether it lies in wait, see {@link Hiding}. */
    private static final EntityDataAccessor<Boolean> HIDDEN = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BOOLEAN);
    /** Whether there is nothing to get from it right now, see {@link Harvesting}. */
    private static final EntityDataAccessor<Boolean> HARVESTED = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BOOLEAN);
    /** Whether there is anything in its inventory, see {@link #saddleLoad}. */
    private static final EntityDataAccessor<Boolean> PACKED = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BOOLEAN);
    /** Id of the player whose shoulder it sits on, see {@link Perching}. */
    private static final EntityDataAccessor<Integer> HOST = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.INT);
    /** What it has in its mouth, see {@link Stealing}. */
    private static final EntityDataAccessor<ItemStack> LOOT = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> FEMALE = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BOOLEAN);
    /** Who sits where, if there is more than one seat, see {@link Riding}. */
    private static final EntityDataAccessor<CompoundTag> SEATING = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.COMPOUND_TAG);
    /** Id of the player it holds with its trunk, see {@link Grasping}. */
    private static final EntityDataAccessor<Integer> CARRIED = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.INT);
    /** The log it carries home, see {@link Haul}. */
    private static final EntityDataAccessor<ItemStack> HAUL = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.ITEM_STACK);
    /** How far what it has shed is grown back, in percent, see {@link Shedding}. */
    private static final EntityDataAccessor<Byte> SHED = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BYTE);
    /** How it throws itself at prey: how much further than in the animation, and how many blocks up. See {@link Lunging}. */
    private static final EntityDataAccessor<Vector3f> AIM = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.VECTOR3);
    /** How far down its neck bends for leaves, in degrees, see {@link Browsing}. */
    private static final EntityDataAccessor<Float> BEND = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.FLOAT);
    /** Whether the furnace on its saddle burns, see {@link Stations}. */
    private static final EntityDataAccessor<Boolean> SMELTING = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BOOLEAN);
    /** Whether somebody looks into the chest on its saddle, see {@link Stations}. */
    private static final EntityDataAccessor<Boolean> CHEST_OPEN = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BOOLEAN);
    /** Its level, its nature and its points in speed, see {@link Levels}. */
    private static final EntityDataAccessor<Integer> RANK = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.INT);
    private static final String FEMALE_TAG = "Female";
    private static final DinosaurColor[] ALL_COLORS = DinosaurColor.values();
    private static final String COLORS_TAG = "Colors";
    private static final DinosaurAction[] ACTIONS = DinosaurAction.values();
    /** Vanilla ground movement: a mob's speed squared, times this, is blocks per tick. */
    private static final double GROUND_SPEED_FACTOR = 2.16;
    private static final float BLOCKS_PER_PIXEL = 1.0F / 16.0F;
    private static final float TICKS_PER_SECOND = 20.0F;
    private static final double BUOYANCY = 0.15;
    /** Blocks per tick by which those sink that walk on the ground of the water. */
    private static final double CRAWLER_SINK = 0.1;
    /** Share of its speed the water takes each tick at the surface. */
    private static final double WATER_DRAG = 0.09;
    /** Share of its body under water when it floats unconscious, for species at home in the water. */
    private static final float LIMP_DEPTH = 0.75F;
    /** Share of its speed that the ground takes each tick, on top of what the air takes. */
    private static final double GROUND_GRIP = 0.6;
    /** Times its speed, this is just enough to keep up its running speed against the air. */
    private static final float AIR_ACCELERATION = 0.198F;
    /** How much lower than its highest jump a ledge has to be, in blocks. */
    private static final float JUMP_MARGIN = 0.25F;
    /** Blocks per tick, out of the water over a steep bank. */
    private static final double CLIMB_SPEED = 0.35;
    /** Highest bank it climbs, in blocks above the water. That is 2 whole blocks, because water ends a bit under the top of its block. */
    private static final float BANK_HEIGHT = 2.4F;
    /** How far in front of it a bank has to end. */
    private static final double BANK_DISTANCE = 0.5;
    /** Volume of falling into water, compared to one beat of the tail. */
    private static final float SPLASH_LOUDNESS = 3.0F;
    /** Falling into water faster than this makes a big splash, in blocks per tick. */
    private static final double SPLASH_SPEED = 0.3;
    /** Volume of coming down from a jump, compared to one step. */
    private static final float LANDING_LOUDNESS = 3.0F;
    /** The splash of a small one that is scared: how loud and high, how near another one has to be for it to say nothing, in blocks, and how long it takes until the next one. */
    private static final float STARTLE_LOUDNESS = 0.3F;
    private static final float STARTLE_PITCH = 1.4F;
    private static final double STARTLE_EARSHOT = 8.0;
    private static final int STARTLE_PAUSE = 200;
    /** How long a hit by a player's dinosaur counts as one by the player. The same as vanilla's for players. */
    private static final int PLAYER_CREDIT_TICKS = 100;
    private static final int ROAR_SOUND_TICK = 11;
    /** Of somebody who is still far away. That is heard up to 16 times as many blocks. */
    private static final float CALL_LOUDNESS = 7.0F;
    /** What is left of its falling speed after each tick for those that flutter down. The same as for a chicken. */
    private static final double FLUTTERING = 0.6;
    /** Torpor from one narcotic. For a Tyrannosaurus that is one more minute of sleep. */
    private static final float NARCOTIC_DOSE = 90.0F;
    /** How close a player has to be to any part of the body to use the inventory. */
    private static final double INVENTORY_REACH = 8.0;
    /** Leaves about half of its running speed when it can barely stand. */
    private static final float GROGGY_SLOWDOWN = 0.3F;
    /** How much it nods along when its rider looks up and down. */
    private static final float RIDER_PITCH_SHARE = 0.5F;
    private static final double LOOK_DISTANCE = 32.0;
    /** How far it can bend its neck up and down, in radians. */
    private static final float MAX_NOD = 50.0F * Mth.DEG_TO_RAD;
    /** After a dive into something it is back on its feet by then. */
    private static final int SHORT_SLAM_TICKS = 8;
    /** When its feet come down on landing. */
    private static final int TOUCH_DOWN_TICK = 4;
    private static final int CALL_SOUND_TICK = 4;
    /** When it hoots twice. */
    private static final Set<Integer> WARN_SOUND_TICKS = Set.of(6, 15);
    /** When its mouth shuts around something on the ground, and when it lets go of a log. */
    private static final int PICK_UP_TICK = 9;
    private static final int UNLOAD_TICK = 14;
    private static final DinosaurSounds.Sound DEFLECTION = new DinosaurSounds.Sound(SoundEvents.SHIELD_BLOCK, 1.5F, 0.8F);
    /** Share of a full stomach that a new one has at least. */
    private static final float LEAST_FOOD_IN_THE_WILD = 0.4F;
    /** How much its head still looks to the side after each tick of turning around. */
    private static final float HEAD_STRAIGHTENING = 0.7F;
    /** How much faster than it can turn its body follows when it was left behind. */
    private static final float CATCHING_UP = 1.5F;
    /** Of the goals that every species shares. Orders to attack come first. */
    private static final int HERD_PRIORITY = 5;
    private static final int NEST_PRIORITY = 2;

    private final DinosaurSpecies species;
    private final DinosaurAnimator animator;
    private final Pose pose;
    private final Proportions proportions;
    private final Matrix4f[] frames;
    private final int seatBone;
    /** The one each seat moves with. */
    private final int[] seatBones;
    private final List<DinosaurPart> parts;
    /** Those of them it really has, see {@link Dimorphism}. */
    private List<DinosaurPart> ownParts;
    /** Only on clients, and only with legs. */
    private final @Nullable FootPlanter footPlanter;
    private final Set<Entity> bitten = new HashSet<>();
    /** Whether it bends down for food. On the server only. */
    private boolean pickingUp;
    private final TreeBreaker trees = new TreeBreaker(this);
    private final Dimorphism dimorphism;
    private final Shedding shedding = new Shedding(this);
    private final Growth growth;
    private final Levels levels = new Levels(this);
    private final Torpor torpor;
    private final Stamina stamina;
    private final Food food;
    private final Taming taming;
    private final TagKey<EntityType<?>> rivals;
    private final HandFeeding handFeeding;
    private final Work work = new Work(this);
    private final Herding herding = new Herding(this);
    private final Residing residing = new Residing(this);
    /** While it may not step up. */
    private boolean staysDown;
    private final Riding riding;
    private final Pouncing pouncing;
    private final Holding holding = new Holding(this);
    private final Stinging stinging = new Stinging(this);
    private final Hiding hiding = new Hiding(this);
    private final Harvesting harvesting = new Harvesting(this);
    private final Stealing stealing = new Stealing(this);
    private final Perching perching = new Perching(this);
    private final Striking striking = new Striking(this);
    private final Cover cover = new Cover(this);
    private final Searching searching = new Searching(this);
    private final Browsing browsing;
    private final Elbowroom elbowroom;
    private final Shaking shaking;
    private final Stations stations;
    private final Flying flying;
    private final Flitting flitting;
    private final Territory territory = new Territory(this);
    private final Grasping grasping;
    private final Slinging slinging;
    private final Swallowing swallowing;
    private final Lunging lunging = new Lunging(this);
    private final Drowning drowning = new Drowning(this);
    private final Mauling mauling = new Mauling(this);
    private final Diving diving;
    private final Gliding gliding = new Gliding(this);
    private final Charging charging;
    private final Rolling rolling;
    private final Sheltering sheltering = new Sheltering(this);
    private final Mining mining;
    private final Stranding stranding = new Stranding(this);
    private final Carcass carcass = new Carcass(this);
    private final Might might = new Might(this);
    private final Visit visit = new Visit(this);
    private final Nesting nesting = new Nesting(this);
    private final Breeding breeding;
    private final FoodLaying foodLaying = new FoodLaying(this);
    private final Attitude attitude = new Attitude();
    private final int rootBone;
    /** Its whole body tilts around the joint of this one. */
    private final int tiltBone;
    private final Pack pack;
    private final Pockets inventory = new Pockets(MOST_SLOTS, this::openSlots);
    private @Nullable AABB partBounds;
    private @Nullable DinosaurPart struckPart;
    private @Nullable LivingEntity threat;
    private int nextStartle;
    private @Nullable Vec3 lastPosition;
    /** Blocks it covered in the last tick. */
    private Vec3 moved = Vec3.ZERO;
    /** The height its feet may climb to out of the water it was in last. */
    private double climbLimit = Double.NEGATIVE_INFINITY;
    /** From its position to where each rider sits, in blocks. */
    private final List<Vector3f> seats;
    private float partScale = 1.0F;
    private float partsGrown = 1.0F;
    private boolean partsLying;
    private boolean partsFree;
    /** Where it was and which way it faced when its parts got their places. */
    private Vec3 partsPosition = Vec3.ZERO;
    /** Where it was when the box around them got its place. The parts only follow when somebody asks for them. */
    private Vec3 boundsPosition = Vec3.ZERO;
    private float partsYaw;
    private int nextPose;
    private boolean unseen;
    private int skipped;
    /** Where its body faced when it started its action, in degrees. */
    private float actionYaw;
    /** Null for everybody who lives, see {@link #holdStill}. */
    private @Nullable Pose still;

    protected DinosaurEntity(EntityType<? extends DinosaurEntity> type, Level level, DinosaurSpecies species) {
        super(type, level);
        this.species = species;
        this.rivals = TagKey.create(Registries.ENTITY_TYPE, DinoMod.id(species.name() + "_rivals"));
        int[] neck = neckBones().stream().filter(species.skeleton()::has).mapToInt(species.skeleton()::index).toArray();
        this.elbowroom = new Elbowroom(this, neck);
        this.animator = new DinosaurAnimator(species.animations(), neck,
            species.walkStride(), species.runStride(), species.charge() == null ? 0.0F : species.charge().stride(), species.swimStride(), species.dive() == null ? 0.0F : species.dive().stride(),
            species.flight() != null ? species.flight().motion().speed() / TICKS_PER_SECOND : flit() != null ? flit().motion().speed() / TICKS_PER_SECOND : 0.0F, hide() == null || hide().stalk() == null ? 0.0F : hide().stalk().stride(),
            hide() == null || hide().lurk() == null ? 0.0F : hide().lurk().stride());
        this.dimorphism = new Dimorphism(this, species);
        this.growth = new Growth(this, species.growthMinutes());
        this.torpor = new Torpor(this, species.maxTorpor());
        this.stamina = new Stamina(this, species.maxStamina());
        this.browsing = new Browsing(this, browse());
        this.shaking = new Shaking(this, shake());
        this.stations = new Stations(this, saddleStations());
        this.food = new Food(this, species.maxFood(), species.diet());
        this.taming = new Taming(this, species.diet());
        this.handFeeding = new HandFeeding(this, handTaming());
        this.pouncing = new Pouncing(this, species.pounce());
        this.flying = new Flying(this, species.flight());
        this.flitting = new Flitting(this, flit());
        this.grasping = new Grasping(this, grasp());
        this.slinging = new Slinging(this, grasp());
        this.swallowing = new Swallowing(this, gulp());
        this.diving = new Diving(this, species.dive());
        this.charging = new Charging(this, species.charge());
        this.rolling = new Rolling(this, roll(), species.skeleton().index("body"));
        this.mining = new Mining(this, mine());
        this.pack = new Pack(this, species.social());
        this.breeding = new Breeding(this, species.offspring());
        this.pose = new Pose(species.skeleton());
        this.proportions = new Proportions(species.newborn());
        this.frames = species.skeleton().createFrames();
        species.skeleton().apply(pose, frames);
        this.rootBone = species.skeleton().index("root");
        this.seatBone = species.skeleton().index(species.mount().bone());
        this.tiltBone = species.dive() == null ? seatBone : species.skeleton().index("body");
        this.seatBones = species.mount().seatBones().stream().mapToInt(species.skeleton()::index).toArray();
        this.riding = new Riding(this, species.mount(), Arrays.stream(seatBones).mapToObj(bone -> frames[bone]).toList());
        this.seats = species.mount().seats().stream().map(place -> new Vector3f()).toList();
        this.footPlanter = level.isClientSide && species.hasLegs() && (species.skeleton().has("left_thigh") || species.skeleton().has("left_leg_4_foot")) ? new FootPlanter(species.skeleton(), species.physique().footReach()) : null;
        this.moveControl = new DinosaurMoveControl(this);
        this.parts = species.hitboxes().boxes().stream()
            .map(box -> new DinosaurPart(this, box.region(), box.bone(), dimensions(box.standing()), dimensions(box.lying()), dimensions(box.free().size())))
            .toList();
        this.ownParts = parts;
        reshape();
        // Reserves consecutive ids, so client and server agree on the parts' ids without sending them.
        setId(EntityAccessor.dinomod$entityCounter().getAndAdd(parts.size() + 1) + 1);
        inventory.addListener(container -> entityData.set(PACKED, !container.isEmpty()));
        if (!level.isClientSide) {
            targetSelector.addGoal(0, new HerdTargetGoal(this));
            targetSelector.addGoal(HERD_PRIORITY, new HerdGuardGoal(this));
            goalSelector.addGoal(HERD_PRIORITY, new HerdHomeGoal(this));
            goalSelector.addGoal(HERD_PRIORITY, new PaddockHomeGoal(this));
            goalSelector.addGoal(HERD_PRIORITY, new TroughGoal(this));
            targetSelector.addGoal(NEST_PRIORITY, new GuardNestGoal(this));
            goalSelector.addGoal(HERD_PRIORITY, new HomeGoal(this));
            goalSelector.addGoal(HERD_PRIORITY, new SearchGoal(this));
        }
    }

    private static EntityDimensions dimensions(HitboxRig.Size size) {
        return EntityDimensions.scalable(size.width() * BLOCKS_PER_PIXEL, size.height() * BLOCKS_PER_PIXEL);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, (byte) 0);
        builder.define(KNOCKED_OUT, false);
        builder.define(TORPOR, (byte) 0);
        builder.define(COLORS, 0L);
        builder.define(SADDLED, false);
        builder.define(PREY, NO_PREY);
        builder.define(AIRBORNE, false);
        builder.define(STAMINA, (byte) 100);
        builder.define(FOOD, (byte) 100);
        builder.define(DIVING, false);
        builder.define(CHARGING, false);
        builder.define(GROWN, 1.0F);
        builder.define(FEMALE, false);
        builder.define(CARCASS, false);
        builder.define(MAY_BREAK_TREES, false);
        builder.define(HIDDEN, false);
        builder.define(HARVESTED, false);
        builder.define(PACKED, false);
        builder.define(HOST, Perching.NOBODY);
        builder.define(LOOT, ItemStack.EMPTY);
        builder.define(SEATING, new CompoundTag());
        builder.define(CARRIED, Grasping.NOBODY);
        builder.define(HAUL, ItemStack.EMPTY);
        builder.define(SHED, (byte) 100);
        builder.define(AIM, new Vector3f());
        builder.define(BEND, 0.0F);
        builder.define(SMELTING, false);
        builder.define(CHEST_OPEN, false);
        builder.define(RANK, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTION.equals(key)) {
            actionYaw = yBodyRot;
            animator.play(action());
            rolling.actionChanged();
            if (firstTick && action() == DinosaurAction.BURIED) {
                animator.settle();
            }
        } else if (KNOCKED_OUT.equals(key) || HIDDEN.equals(key)) {
            refreshDimensions();
        } else if (DIVING.equals(key)) {
            // The box under water is a different one.
            reapplyPosition();
            if (!firstTick) {
                updateFluidHeightAndDoFluidPushing(FluidTags.WATER, 0.0);
            }
            if (!isDiving()) {
                riding.control().resume(diving.isAquatic() ? 0.0F : swimmingPace());
            }
        } else if (CHARGING.equals(key) && isCharging()) {
            charging.begin();
        } else if (FEMALE.equals(key) || SHED.equals(key)) {
            reshape();
        } else if (GROWN.equals(key)) {
            reshape();
            refreshPace();
        } else if (RANK.equals(key)) {
            refreshPace();
        } else if (HOST.equals(key)) {
            perching.changed();
        } else if (SEATING.equals(key)) {
            riding.seatingChanged(entityData.get(SEATING));
        }
    }

    /** Something about the size of its bones has changed. */
    private void reshape() {
        proportions.set(grownShare(), dimorphism.shape(), dimorphism.sunken());
        striking.reshape();
        if (dimorphism.isVisible()) {
            ownParts = parts.stream().filter(part -> boneSize(part.bone()) > 0.0F).toList();
            // The boxes follow in the next tick.
            partScale = 0.0F;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        growth.save(tag);
        levels.save(tag);
        dimorphism.save(tag);
        shedding.save(tag);
        torpor.save(tag);
        stamina.save(tag);
        food.save(tag);
        taming.save(tag);
        handFeeding.save(tag);
        work.save(tag);
        herding.save(tag);
        residing.save(tag);
        riding.save(tag);
        flying.save(tag);
        territory.save(tag);
        diving.save(tag);
        carcass.save(tag);
        visit.save(tag);
        nesting.save(tag);
        breeding.save(tag);
        foodLaying.save(tag);
        hiding.save(tag);
        harvesting.save(tag);
        stealing.save(tag);
        perching.save(tag);
        stations.save(tag);
        saveColors(tag);
        tag.putBoolean(FEMALE_TAG, isFemale());
        ContainerHelper.saveAllItems(tag, inventory.getItems(), registryAccess());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // Those from before there were females get one or the other for good.
        entityData.set(FEMALE, tag.contains(FEMALE_TAG) ? tag.getBoolean(FEMALE_TAG) : (getUUID().getLeastSignificantBits() & 1L) == 0L);
        growth.load(tag);
        levels.load(tag);
        dimorphism.load(tag);
        shedding.load(tag);
        torpor.load(tag);
        stamina.load(tag);
        food.load(tag);
        taming.load(tag);
        handFeeding.load(tag);
        work.load(tag);
        herding.load(tag);
        residing.load(tag);
        riding.load(tag);
        flying.load(tag);
        territory.load(tag);
        diving.load(tag);
        carcass.load(tag);
        visit.load(tag);
        nesting.load(tag);
        breeding.load(tag);
        foodLaying.load(tag);
        hiding.load(tag);
        harvesting.load(tag);
        stealing.load(tag);
        perching.load(tag);
        stations.load(tag);
        loadColors(tag);
        ContainerHelper.loadAllItems(tag, inventory.getItems(), registryAccess());
        inventory.setChanged();
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        for (int i = 0; i < parts.size(); i++) {
            parts.get(i).setId(id + i + 1);
        }
    }

    public List<DinosaurPart> parts() {
        catchUp();
        return ownParts;
    }

    /** Also those that its sex does not have, in the order of {@link HitboxRig#boxes}. */
    List<DinosaurPart> allParts() {
        catchUp();
        return parts;
    }

    /** The part with this id, or null. */
    public @Nullable DinosaurPart part(int id) {
        catchUp();
        int index = id - getId() - 1;
        return index >= 0 && index < parts.size() ? parts.get(index) : null;
    }

    /** Box around all parts. */
    public AABB partBounds() {
        return partBounds == null ? getBoundingBox() : partBounds;
    }

    /** Whether any part of the body reaches into the area. */
    public boolean touches(AABB area) {
        if (partBounds().intersects(area)) {
            for (DinosaurPart part : parts()) {
                if (part.getBoundingBox().intersects(area)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** From its center to the farther end of its body, in blocks. */
    public float bodyRadius() {
        return species.hitboxes().radius() * BLOCKS_PER_PIXEL * getScale();
    }

    /** The same for an adult of its species. */
    float grownRadius() {
        return species.hitboxes().radius() * BLOCKS_PER_PIXEL * (float) getAttributeBaseValue(Attributes.SCALE);
    }

    /** The point of the body nearest to {@code from}. */
    public Vec3 closestPoint(Vec3 from) {
        return closestPoint(closestPart(from).getBoundingBox(), from);
    }

    /** The point of any mob's body nearest to {@code from}. */
    public static Vec3 closestPoint(Entity entity, Vec3 from) {
        return entity instanceof DinosaurEntity dinosaur ? dinosaur.closestPoint(from) : closestPoint(entity.getBoundingBox(), from);
    }

    private static Vec3 closestPoint(AABB box, Vec3 from) {
        return new Vec3(Mth.clamp(from.x, box.minX, box.maxX), Mth.clamp(from.y, box.minY, box.maxY), Mth.clamp(from.z, box.minZ, box.maxZ));
    }

    /**
     * The same for an attack that comes in low: without what is higher than that, like the chest of a giant, and without head and tail, which
     * are somewhere else a moment later.
     */
    Vec3 closestPointBelow(Vec3 from) {
        return closestPoint(closestPart(from, part -> (part.region().isTrunk() || part.region() == HitRegion.LEG)
            && part.getBoundingBox().minY <= from.y).getBoundingBox(), from);
    }

    DinosaurPart closestPart(Vec3 from) {
        return closestPart(from, part -> true);
    }

    private DinosaurPart closestPart(Vec3 from, Predicate<DinosaurPart> wanted) {
        catchUp();
        DinosaurPart closest = ownParts.getFirst();
        double distance = Double.POSITIVE_INFINITY;
        for (DinosaurPart part : parts()) {
            double partDistance = part.getBoundingBox().distanceToSqr(from);
            if (partDistance < distance && wanted.test(part)) {
                distance = partDistance;
                closest = part;
            }
        }
        return closest;
    }

    public DinosaurAction action() {
        return ACTIONS[entityData.get(ACTION)];
    }

    public boolean isActing() {
        return action() != DinosaurAction.NONE;
    }

    /** Whether the current action keeps it from walking. */
    public boolean isRooted() {
        return action().isRooted();
    }

    /** Ticks since the current action started. */
    public int actionTicks() {
        return animator.actionTicks();
    }

    /** Starts an action on the server. Does nothing while another one is playing, or if its species cannot do this or it is too young. */
    public boolean perform(DinosaurAction action) {
        return growth.hasReached(action.from()) && animate(action);
    }

    /** The same at any age. */
    public boolean animate(DinosaurAction action) {
        if (isActing() && !action().isIdle() || isKnockedOut() || !isAlive() || action.isRooted() && !hasHold() && !(isDiving() && action.worksUnderWater()) || !species.animations().has(action.animation())) {
            return false;
        }
        start(action);
        return true;
    }

    /** Whether it can throw its whole body into something. That takes ground under its feet, or water around it if that is where it lives. */
    private boolean hasHold() {
        return diving.isAquatic() && !crawls() ? isDiving() : !isFree();
    }

    /** Starts an action whatever it was doing, or stops when given {@link DinosaurAction#NONE}. */
    void start(DinosaurAction action) {
        bitten.clear();
        pickingUp = false;
        entityData.set(ACTION, (byte) action.ordinal());
    }

    /** Something hit it so hard that it forgets about its attack. */
    void flinch() {
        if (action().isAttack()) {
            start(DinosaurAction.NONE);
        }
    }

    /** Whether the current action has already hit this one. On the server only. */
    public boolean hasBitten(Entity target) {
        return bitten.contains(target);
    }

    /** Whether the current action has already hit anybody. */
    boolean hasStruck() {
        return !bitten.isEmpty();
    }

    void setStruck(Entity target) {
        bitten.add(target);
    }

    /** Bends down to something on the ground. Without an animation for that it moves like for a bite or for grazing, but hurts nobody. Works like {@link #animate}. */
    public boolean pickUp() {
        pickingUp = animate(species.animations().has(DinosaurAction.PICK_UP.animation()) ? DinosaurAction.PICK_UP : species.diet().grazes() ? grazing() : attacks().low());
        return pickingUp;
    }

    /** The same to lay something down. */
    public boolean layDown() {
        if (haul().isEmpty()) {
            return pickUp();
        }
        pickingUp = animate(DinosaurAction.UNLOAD);
        return pickingUp;
    }

    public boolean isPickingUp() {
        return pickingUp && isActing();
    }

    /** Whether its mouth takes something from the ground in this tick, or lays it down. */
    public boolean isMouthDown() {
        return switch (action()) {
            case GRAZE, GRAZE_LOW -> action().chewTicks().contains(actionTicks());
            case PICK_UP -> actionTicks() == PICK_UP_TICK;
            case UNLOAD -> actionTicks() == UNLOAD_TICK;
            default -> actionTicks() == action().lastBiteTick();
        };
    }

    /** Stops an action that can be interrupted. */
    public void stopIdling() {
        if (action().isIdle()) {
            start(DinosaurAction.NONE);
        }
    }

    public Growth growth() {
        return growth;
    }

    public Levels levels() {
        return levels;
    }

    int rank() {
        return entityData.get(RANK);
    }

    void syncRank(int rank) {
        entityData.set(RANK, rank);
    }

    /** What it has of the health, damage, stomach and resistance to torpor of the stronger sex of its species, once that is grown up. */
    float strength() {
        return growth.strength() * dimorphism.strength();
    }

    /** What it has of an adult's size when it hatches. Less than usual for giants, or their babies would be bigger than their eggs and everybody else. */
    protected float newbornSize() {
        return 0.25F;
    }

    float grownShare() {
        return entityData.get(GROWN);
    }

    void syncGrown(float share) {
        entityData.set(GROWN, share);
    }

    /** Size of a bone compared to the one of the model at the same scale. 0 for what this one does not have. */
    public float boneSize(int bone) {
        return proportions.size(bone);
    }

    /** The same for its legs. */
    float legSize() {
        return proportions.legSize();
    }

    /** Growing takes much longer than vanilla's age can tell clients, so {@link Growth} replaces it. */
    @Override
    public boolean isBaby() {
        return !growth.isAdult();
    }

    @Override
    public void setBaby(boolean baby) {
        growth.set(baby ? 0.0F : 1.0F);
    }

    /** Its scale already includes its age. */
    @Override
    public float getAgeScale() {
        return 1.0F;
    }

    /** A spawn egg used on an adult gives one of these. */
    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob mate) {
        AgeableMob child = (AgeableMob) getType().create(level);
        if (child instanceof DinosaurEntity dinosaur) {
            dinosaur.randomizeColors();
            dinosaur.setFemale(species.isBornFemale(random));
            dinosaur.levels().inherit(Talents.child(levels.talents(), (mate instanceof DinosaurEntity other ? other : this).levels().talents(), random));
        }
        return child;
    }

    public Dimorphism dimorphism() {
        return dimorphism;
    }

    public Shedding shedding() {
        return shedding;
    }

    float shedShare() {
        return entityData.get(SHED) / 100.0F;
    }

    void syncShed(float share) {
        entityData.set(SHED, (byte) Mth.floor(share * 100.0F));
    }

    public Torpor torpor() {
        return torpor;
    }

    public Stamina stamina() {
        return stamina;
    }

    public Food food() {
        return food;
    }

    /** From 0 when it is full to 1 when it starves. Known on every side. Wild ones never get past 0.75. */
    public float hunger() {
        return 1.0F - foodShare();
    }

    float foodShare() {
        return entityData.get(FOOD) / 100.0F;
    }

    void syncFood(float share) {
        // Allows for rounding, so half full is not 51 percent.
        entityData.set(FOOD, (byte) Mth.ceil(share * 100.0F - 0.001F));
    }

    public ColorPalette palette() {
        return species.palette();
    }

    public Physique physique() {
        return species.physique();
    }

    public Attacks attacks() {
        return dimorphism.attacks(species.attacks());
    }

    /** Whether plant eaters run from it: it eats meat, is awake and old enough, too big to fly, and too big for a shoulder. */
    public boolean isScary() {
        return species.attacks() == Attacks.BITES && perch() == null && !flying.canFly() && !isKnockedOut() && isAlive() && growth.hasReached(GrowthStage.ADOLESCENT);
    }

    /** From how far away wild ones notice it, its rider, and its owner next to it while they walk, compared to anybody else. See {@link Noticing}. */
    public float quietness() {
        return 1.0F;
    }

    public Pouncing pouncing() {
        return pouncing;
    }

    /** How it holds prey, or null if it does not. Like the next three, for species that can. */
    public @Nullable Hold hold() {
        return null;
    }

    public Holding holding() {
        return holding;
    }

    public @Nullable Sting sting() {
        return null;
    }

    public Stinging stinging() {
        return stinging;
    }

    public @Nullable Hide hide() {
        return null;
    }

    public Elbowroom elbowroom() {
        return elbowroom;
    }

    public Cover cover() {
        return cover;
    }

    public Searching searching() {
        return searching;
    }

    /** Also through glass. */
    @Override
    public boolean hasLineOfSight(Entity entity) {
        return cover.sees(entity);
    }

    public Hiding hiding() {
        return hiding;
    }

    boolean isHidden() {
        return entityData.get(HIDDEN);
    }

    void setHidden(boolean hidden) {
        entityData.set(HIDDEN, hidden);
    }

    public @Nullable Harvest harvest() {
        return null;
    }

    public Harvesting harvesting() {
        return harvesting;
    }

    /** What it can pick up and carry, or null. */
    public @Nullable Grasp grasp() {
        return null;
    }

    /** What it swallows whole, or null. */
    public @Nullable Gulp gulp() {
        return null;
    }

    public Swallowing swallowing() {
        return swallowing;
    }

    public Lunging lunging() {
        return lunging;
    }

    public Drowning drowning() {
        return drowning;
    }

    public Mauling mauling() {
        return mauling;
    }

    Vector3f aim() {
        return entityData.get(AIM);
    }

    void setAim(Vector3f aim) {
        entityData.set(AIM, aim);
    }

    int carried() {
        return entityData.get(CARRIED);
    }

    void setCarried(int player) {
        entityData.set(CARRIED, player);
    }

    void setSeating(CompoundTag seating) {
        entityData.set(SEATING, seating);
    }

    float bend() {
        return entityData.get(BEND);
    }

    void setBend(float degrees) {
        entityData.set(BEND, degrees);
    }

    boolean isSmelting() {
        return entityData.get(SMELTING);
    }

    void setSmelting(boolean smelting) {
        entityData.set(SMELTING, smelting);
    }

    boolean isChestOpen() {
        return entityData.get(CHEST_OPEN);
    }

    void setChestOpen(boolean open) {
        entityData.set(CHEST_OPEN, open);
    }

    /** The log it carries home from work, or nothing. Known on every side. */
    public ItemStack haul() {
        return entityData.get(HAUL);
    }

    void setHaul(ItemStack log) {
        entityData.set(HAUL, log);
    }

    boolean isHarvested() {
        return entityData.get(HARVESTED);
    }

    void setHarvested(boolean harvested) {
        entityData.set(HARVESTED, harvested);
    }

    /** How it steals from players, or null if it does not. */
    public @Nullable Steal steal() {
        return null;
    }

    public Stealing stealing() {
        return stealing;
    }

    ItemStack loot() {
        return entityData.get(LOOT);
    }

    void setLoot(ItemStack loot) {
        entityData.set(LOOT, loot);
    }

    /** How it sits on the shoulder of its owner, or null if it does not. */
    public @Nullable Perch perch() {
        return null;
    }

    public Perching perching() {
        return perching;
    }

    int host() {
        return entityData.get(HOST);
    }

    void setHost(int player) {
        entityData.set(HOST, player);
        updateControlFlags();
    }

    /** Attacks that hit everything in an area, next to its bites or instead of them. Its rider has them as well. By itself it needs a goal that uses them, like {@link net.axelwf.dinomod.entity.ai.BlowGoal}. */
    public List<Blow> blows() {
        return List.of();
    }

    public Striking striking() {
        return striking;
    }

    /** How it eats leaves out of treetops, or null if it does not. Then it needs a {@link net.axelwf.dinomod.entity.ai.BrowseGoal}. */
    public @Nullable Browse browse() {
        return null;
    }

    public Browsing browsing() {
        return browsing;
    }

    /** How it shakes trees, or null if it does not. */
    public @Nullable Shake shake() {
        return null;
    }

    public Shaking shaking() {
        return shaking;
    }

    /** What its blows do to the heads of others, or null if they only hurt. */
    public @Nullable Concussion concussion() {
        return null;
    }

    /** Runs on the server after each of its blows that hurt, with their damage before armor. */
    void concuss(LivingEntity target, float damage) {
        if (concussion() != null) {
            concussion().strike(this, target, damage);
        }
    }

    /** What there is on its saddle for those who sit on it. */
    protected List<Station> saddleStations() {
        return List.of();
    }

    public Stations stations() {
        return stations;
    }

    /** The biggest tree, in logs, that it walks down all the time without noticing it. Bigger ones then stop it for good. 0 is for everybody who only runs through trees. */
    public int tramples() {
        return 0;
    }

    /** How tall somebody may be to walk around between its legs without being pushed, in blocks at scale 1. */
    protected float bellyHeight() {
        return 0.0F;
    }

    /** Bones that share the head turn, from the shoulders up. A spider only has the last one. */
    protected List<String> neckBones() {
        return NECK_BONES;
    }

    /** Its animation for eating from the ground. */
    public DinosaurAction grazing() {
        return species.animations().has(DinosaurAction.GRAZE_LOW.animation()) ? DinosaurAction.GRAZE_LOW : DinosaurAction.GRAZE;
    }

    public DinosaurSpecies species() {
        return species;
    }

    /** What its rider's key for the special attack does: it leaps to where the rider looks, or uses its claws in the air. */
    protected void pounce() {
        pouncing.start();
        if (riding.rider() == null || !slinging.toggle(riding.rider())) {
            grasping.toggle();
        }
    }

    public Pack pack() {
        return pack;
    }

    /** A wild one in a {@link Duel} has eyes for nobody but its rival. */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target == null || isTame() || !pack.isInDuelWithout(target)) {
            super.setTarget(target);
        }
    }

    /** Whether it looks for prey and players by itself. The young ones only defend themselves. */
    public boolean isWildHunter() {
        return !isTame() && growth.hasReached(GrowthStage.ADOLESCENT) && handFeeding.young() == null;
    }

    public Flying flying() {
        return flying;
    }

    /** How it flies if it is small, or null if it does not. */
    public @Nullable Flit flit() {
        return null;
    }

    public Flitting flitting() {
        return flitting;
    }

    Territory territory() {
        return territory;
    }

    /** Whether it walks on the ground of the water like others do on land. Then it only swims to get away. */
    public boolean crawls() {
        return false;
    }

    public Grasping grasping() {
        return grasping;
    }

    public Slinging slinging() {
        return slinging;
    }

    /** How fast it flies or dives has changed. */
    void refreshPace() {
        float pace = growth.pace() * levels.pace();
        flying.setPace(pace * slinging.pace());
        flitting.setPace(pace);
        diving.setPace(pace);
    }

    public Diving diving() {
        return diving;
    }

    public Charging charging() {
        return charging;
    }

    /** How it rolls away as a ball, or null if it does not. */
    public @Nullable Roll roll() {
        return null;
    }

    public Rolling rolling() {
        return rolling;
    }

    public Sheltering sheltering() {
        return sheltering;
    }

    /** Whether it would rather hide from this one than fight it. */
    public boolean isTooBig(LivingEntity other) {
        return false;
    }

    /** How it breaks stone, for its rider and at work, or null if it does not. */
    public @Nullable Mine mine() {
        return null;
    }

    public Mining mining() {
        return mining;
    }

    boolean isCharging() {
        return entityData.get(CHARGING);
    }

    void setCharging(boolean charging) {
        entityData.set(CHARGING, charging);
    }

    /** Whether it moves up and down as it likes, in the air or under water. */
    public boolean isFree() {
        return isAirborne() || isDiving();
    }

    /** Whether it swims by {@link Diving}. This starts at the surface, a bit before it is really under. */
    public boolean isDiving() {
        return entityData.get(DIVING);
    }

    /** Whether it lives in the water and is out of it. Then all it can do is flop around. */
    public boolean isStranded() {
        return diving.isAquatic() && !isDiving() && !isKnockedOut() && !(crawls() && isInWater());
    }

    void setDiving(boolean diving) {
        entityData.set(DIVING, diving);
    }

    /** Whether it flies, from the moment its feet leave the ground. */
    public boolean isAirborne() {
        return entityData.get(AIRBORNE) || action() == DinosaurAction.TAKE_OFF && actionTicks() >= Flying.LIFT_OFF_TICK;
    }

    void setAirborne(boolean airborne) {
        entityData.set(AIRBORNE, airborne);
    }

    float staminaShare() {
        return entityData.get(STAMINA) / 100.0F;
    }

    void syncStamina(float share) {
        entityData.set(STAMINA, (byte) Mth.ceil(share * 100.0F));
    }

    /** Blocks it covered in the last tick. Known on every side, unlike its speed. */
    public Vec3 moved() {
        return moved;
    }

    /** Whatever it holds, see {@link Holding}. */
    @Nullable LivingEntity prey() {
        return isHoldingPrey() && level().getEntity(entityData.get(PREY)) instanceof LivingEntity prey ? prey : null;
    }

    boolean isHoldingPrey() {
        return entityData.get(PREY) != NO_PREY;
    }

    void setPrey(@Nullable LivingEntity prey) {
        entityData.set(PREY, prey == null ? NO_PREY : prey.getId());
    }

    /** @param region from 1 */
    public DinosaurColor color(int region) {
        int index = (int) (entityData.get(COLORS) >> colorShift(region) & 0xFF);
        return index == 0 || index > ALL_COLORS.length ? palette().defaultColor(region, isFemale()) : ALL_COLORS[index - 1];
    }

    /** All of them, by region. */
    public Map<Integer, DinosaurColor> colors() {
        return IntStream.rangeClosed(1, ColorPalette.REGIONS).filter(palette()::uses).boxed().collect(Collectors.toMap(region -> region, this::color));
    }

    public void setColor(int region, DinosaurColor color) {
        long others = entityData.get(COLORS) & ~(0xFFL << colorShift(region));
        entityData.set(COLORS, others | (color.ordinal() + 1L) << colorShift(region));
    }

    private static int colorShift(int region) {
        return (region - 1) * Byte.SIZE;
    }

    public boolean isFemale() {
        return entityData.get(FEMALE);
    }

    /** It stays as hurt, drugged and hungry as it was, and its colors turn into those of that sex. */
    public void setFemale(boolean female) {
        if (female != isFemale()) {
            palette().turned(colors(), female).forEach(this::setColor);
        }
        growth.keepShares(() -> {
            entityData.set(FEMALE, female);
            dimorphism.apply();
        });
    }

    /** Gives it a coat like one from the wild. */
    public void randomizeColors() {
        palette().randomColors(random, isFemale(), level(), blockPosition()).forEach(this::setColor);
    }

    private void saveColors(CompoundTag tag) {
        CompoundTag colors = new CompoundTag();
        colors().forEach((region, color) -> colors.putString(Integer.toString(region), color.getSerializedName()));
        tag.put(COLORS_TAG, colors);
    }

    private void loadColors(CompoundTag tag) {
        CompoundTag colors = tag.getCompound(COLORS_TAG);
        for (int region = 1; region <= ColorPalette.REGIONS; region++) {
            Tag color = colors.get(Integer.toString(region));
            if (color != null && palette().uses(region)) {
                int number = region;
                DinosaurColor.CODEC.parse(NbtOps.INSTANCE, color).result().ifPresent(known -> setColor(number, known));
            }
        }
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType type, @Nullable SpawnGroupData group) {
        randomizeColors();
        setFemale(species.isBornFemale(random));
        levels.roll();
        food.fill(species.isTiny() ? 1.0F : Mth.nextFloat(random, LEAST_FOOD_IN_THE_WILD, 1.0F));
        // Vanilla would turn some animals of a group into babies.
        return super.finalizeSpawn(level, difficulty, type, group == null ? new AgeableMobGroupData(false) : group);
    }

    public Taming taming() {
        return taming;
    }

    /** How it is won over by hand, or null if nobody can. Mammals have this from their {@link Mammal}. */
    protected @Nullable HandTaming handTaming() {
        Mammal mammal = species.mammal();
        return mammal == null ? null : new HandTaming(mammal.meals(), mammal.pause(), false, mammal.guarded(), mammal.whimper());
    }

    public HandFeeding handFeeding() {
        return handFeeding;
    }

    /** Whether it runs instead of fighting: newborns, those that never fight, and wild young ones that can still be won over by hand. */
    public boolean isTimid() {
        return !growth.hasReached(GrowthStage.JUVENILE) || attacks().isNone() || handFeeding.isPossible() && !handTaming().atAnyAge();
    }

    public Work work() {
        return work;
    }

    /** What it can do for a work antenna, or null. */
    public @Nullable Job job() {
        return species.job();
    }

    public Herding herding() {
        return herding;
    }

    public Residing residing() {
        return residing;
    }

    /** Whether it goes where its owner goes: not when it is wild, told to stay or to wander, on a leash, at work, in a zoo or on its way home. */
    public boolean followsOwner() {
        return isTame() && !species.isTiny() && !unableToMoveToOwner() && !work.isEmployed() && !residing.isSettled() && !herding.isHomeBound();
    }

    public SimpleContainer inventory() {
        return inventory;
    }

    /** How many slots of its inventory can be used right now. */
    public int openSlots() {
        return openSlots(isSaddled());
    }

    /** The same with or without its saddle. */
    public int openSlots(boolean saddled) {
        return Math.min((saddled ? INVENTORY_SIZE : species.pockets()) + levels.extraRows() * INVENTORY_ROW, MOST_SLOTS);
    }

    /** Fewer slots may be open than before. What was in the others goes into those that are left, or on the ground. */
    void fitInventory() {
        inventory.close(this::spawnAtLocation);
    }

    /** Parts of its saddle that only show while there is something in its inventory. */
    public List<String> saddleLoad() {
        return List.of();
    }

    /** Parts of its saddle that only glow while the furnace on it burns. Whatever else glows on it always does. */
    public List<String> saddleEmbers() {
        return List.of();
    }

    /** The lid of the chest on its saddle, which is open while somebody looks inside, or null if there is none that moves. */
    public @Nullable String saddleLid() {
        return null;
    }

    /** Parts of its saddle that are gone while it is a ball, with everything on them. */
    public List<String> saddleStowed() {
        return List.of();
    }

    /** How bright the lantern on its saddle is, from 0 to 15. Every player's own game makes that light, see {@link net.axelwf.dinomod.client.SaddleLight}. */
    public int saddleLight() {
        return 0;
    }

    /** Whether there is. Known on every side. */
    public boolean isPacked() {
        return entityData.get(PACKED);
    }

    /** Only its owner, or anyone who tames it by feeding it while it is out. */
    public boolean canUseInventory(Player player) {
        return canTend(player) && (isTame() || taming.isPossible());
    }

    /** Anyone can tend to a wild dinosaur that is out. A tame one only lets its owner. */
    private boolean canTend(Player player) {
        return isAlive() && (isTame() ? isOwnedBy(player) : isLyingDown())
            && closestPoint(player.getEyePosition()).closerThan(player.getEyePosition(), INVENTORY_REACH);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (handFeeding.offer(player, player.getItemInHand(hand))) {
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!canTend(player)) {
            if (!riding.invites(player) || player.isSecondaryUseActive()) {
                return InteractionResult.PASS;
            }
            if (!level().isClientSide) {
                player.startRiding(this);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!level().isClientSide) {
            ItemStack stack = player.getItemInHand(hand);
            if (isLyingDown() && stack.is(ModItems.NARCOTIC.get())) {
                taming.tendedBy(player);
                forceFeed(stack.copyWithCount(1));
                stack.consume(1, player);
            } else if (!canUseInventory(player)) {
                player.displayClientMessage(Component.translatable("taming.dinomod." + (handTaming() == null ? "only_eggs" : handTaming().atAnyAge() ? "by_hand" : "only_by_hand"), getName()), true);
            } else if (!isKnockedOut() && !species.isTiny() && stack.is(Items.EXPERIENCE_BOTTLE)) {
                levels.drink(player, stack);
            } else if (!isKnockedOut() && stack.is(ModItems.AMBER_DEINOCROTON.get())) {
                breeding.enrich(player, stack);
            } else if (!isKnockedOut() && !player.isSecondaryUseActive() && harvesting.use(player, hand)) {
                return InteractionResult.CONSUME;
            } else if (isKnockedOut() || player.isSecondaryUseActive()) {
                openCustomInventoryScreen(player);
            } else if (isSaddled() && riding.isRideable() && riding.canCarry()) {
                player.startRiding(this);
            } else if (riding.fits(stack) && !riding.canCarry()) {
                player.displayClientMessage(Component.translatable("riding.dinomod.too_young", getName()), true);
            } else if (riding.fits(stack)) {
                riding.putOn(stack.consumeAndReturn(1, player));
            } else if (species.isTiny()) {
                openCustomInventoryScreen(player);
            } else {
                toggleStaying(player);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Also what the inventory key does while riding. */
    @Override
    public void openCustomInventoryScreen(Player player) {
        if (player instanceof ServerPlayer serverPlayer && canUseInventory(player)) {
            taming.tendedBy(player);
            MenuRegistry.openMenu(serverPlayer, new SimpleMenuProvider((id, playerInventory, user) -> new DinosaurMenu(id, playerInventory, this), getName()));
        }
    }

    /** Switches between waiting here and following its owner. One that wanders follows. */
    public void toggleStaying(Player player) {
        setOrderedToSit(!super.isOrderedToSit() && !residing.hasSpot());
        getNavigation().stop();
        player.displayClientMessage(Component.translatable("taming.dinomod." + (isOrderedToSit() ? "stay" : residing.isResident() || residing.isInTank() ? "roam" : "follow"), getName()), true);
    }

    public Riding riding() {
        return riding;
    }

    public boolean isSaddled() {
        return entityData.get(SADDLED);
    }

    void setSaddled(boolean saddled) {
        entityData.set(SADDLED, saddled);
        if (!saddled) {
            ejectPassengers();
            fitInventory();
            stations.drop();
        }
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        // Vanilla would let whatever else it carries steer it.
        return isSaddled() ? riding.driver() : null;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return riding.hasSeatFor(passenger);
    }

    /** Vanilla lets whatever a player rides leave the world with him. Not when he is only a guest, or in a trunk. */
    @Override
    public boolean hasExactlyOnePlayerPassenger() {
        return riding.rider() != null && super.hasExactlyOnePlayerPassenger();
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (slinging.holds(passenger)) {
            slinging.added((DinosaurEntity) passenger);
            return;
        }
        if (grasping.holds(passenger)) {
            return;
        }
        if (!level().isClientSide) {
            riding.seated(passenger);
        }
        diving.setCarrying(passenger, true);
        updateSeat();
        if (riding.rider() != null && riding.rider() != passenger) {
            // Only a guest, who changes nothing.
            return;
        }
        riding.control().reset();
        charging.setWanted(false);
        if (!level().isClientSide) {
            driverChanged();
        }
    }

    /** Runs on the server. */
    void driverChanged() {
        setTarget(null);
        halt();
        updateControlFlags();
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (slinging.holds(passenger) || grasping.holds(passenger)) {
            return;
        }
        diving.setCarrying(passenger, false);
        if (!level().isClientSide) {
            stations.wake(passenger);
            riding.left(passenger);
        }
        if (riding.rider() == null) {
            charging.setWanted(false);
            rolling.riderLeft();
        }
    }

    @Override
    public void stopRiding() {
        DinosaurEntity carrier = Slinging.carrier(this);
        super.stopRiding();
        if (carrier != null) {
            carrier.slinging.freed(this);
        }
    }

    /** Stops whatever it does, because somebody puts it into a net. */
    void bundle() {
        hiding.end();
        holding.release();
        charging.setWanted(false);
        rolling.setWanted(false);
        ejectPassengers();
        calmDown();
        setTarget(null);
        setAggressive(false);
        halt();
        diving.stop();
        if (flying.canFly()) {
            setAirborne(false);
        }
        entityData.set(ACTION, (byte) DinosaurAction.NONE.ordinal());
    }

    /** Nothing happens to it when it lands, however high that is. */
    void floatDown(int ticks) {
        resetFallDistance();
        addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, ticks, 0, false, false));
    }

    /** Gets up again after that. */
    void unbundle() {
        if (!isKnockedOut()) {
            start(DinosaurAction.WAKE);
        }
    }

    /** Its box when it stands. */
    EntityDimensions standingSize() {
        return super.getDefaultDimensions(net.minecraft.world.entity.Pose.STANDING).scale(getScale());
    }

    /** With a rider or on a shoulder it has no will of its own. */
    @Override
    protected void updateControlFlags() {
        super.updateControlFlags();
        boolean free = riding.rider() == null && !perching.isActive();
        targetSelector.setControlFlag(Goal.Flag.TARGET, free);
        if (!free) {
            goalSelector.setControlFlag(Goal.Flag.MOVE, false);
            goalSelector.setControlFlag(Goal.Flag.JUMP, false);
            goalSelector.setControlFlag(Goal.Flag.LOOK, false);
        }
    }

    /** The rider's own game moves it, like with a horse. The other sides only turn its body and head. */
    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        boolean steering = isControlledByLocalInstance();
        if (steering && isAirborne()) {
            flying.steer(rider);
        } else if (steering && isDiving()) {
            diving.steer(rider);
        } else if (steering && rolling.isActive()) {
            rolling.steer(rider);
        } else if (steering && !isStranded()) {
            riding.control().tick(rider);
        }
        yBodyRot = getYRot();
        float headYaw = riding.headYaw(rider);
        float headPitch = isFree() ? rider.getXRot() : rider.getXRot() * RIDER_PITCH_SHARE;
        if (steering) {
            yHeadRot = Mth.clamp(Mth.approachDegrees(yHeadRot, headYaw, getHeadRotSpeed()), yBodyRot - getMaxHeadYRot(), yBodyRot + getMaxHeadYRot());
            setXRot(Mth.approach(getXRot(), headPitch, getHeadRotSpeed()));
        } else if (!level().isClientSide) {
            getLookControl().setLookAt(getEyePosition().add(Vec3.directionFromRotation(headPitch, headYaw).scale(LOOK_DISTANCE)));
        }
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 input) {
        return new Vec3(0.0, 0.0, riding.control().speed());
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        return Math.abs(riding.control().speed());
    }

    /** Lets the rider use the sprint key. */
    @Override
    public boolean canSprint() {
        return true;
    }

    /** The server's idea of the head lags behind for whoever is steering it. */
    @Override
    public void lerpHeadTo(float yaw, int steps) {
        if (!isControlledByLocalInstance()) {
            super.lerpHeadTo(yaw, steps);
        }
    }

    /** While standing, vanilla turns the body to wherever the head looks. A rider has to be able to look around freely. */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                if (isFree()) {
                    yBodyRot = getYRot();
                } else if (riding.rider() == null && !action().isWhip()) {
                    float before = yBodyRot;
                    super.clientTick();
                    float turned = Mth.approachDegrees(before, yBodyRot, physique().agility().turnSpeed() * CATCHING_UP);
                    yBodyRot = before;
                    if (turned != before && elbowroom.mayTurnTo(turned)) {
                        yBodyRot = turned;
                    }
                }
            }
        };
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        if (slinging.holds(passenger)) {
            Vec3 place = slinging.hangingPlace((DinosaurEntity) passenger);
            move.accept(passenger, place.x, place.y, place.z);
            ((DinosaurEntity) passenger).face(yBodyRot);
            return;
        }
        if (grasping.holds(passenger)) {
            Vec3 place = grasping.hangingPlace(passenger);
            move.accept(passenger, place.x, place.y, place.z);
            return;
        }
        if (stations.isInBed(passenger)) {
            Vec3 bed = stations.bed();
            move.accept(passenger, bed.x, bed.y, bed.z);
            return;
        }
        Vec3 bottom = passenger.getVehicleAttachmentPoint(this);
        Vector3f seat = seats.get(riding.seat(passenger));
        if (rolling.upright(1.0F) > 0.0F) {
            Vec3 place = position().add(rolling.balance(new Vec3(seat).subtract(bottom)));
            move.accept(passenger, place.x, place.y, place.z);
            return;
        }
        move.accept(passenger, getX() + seat.x - bottom.x, getY() + seat.y - bottom.y, getZ() + seat.z - bottom.z);
    }

    /** Finds the seats in the current pose. Reuses the pose of the hitboxes, which is filled again every tick. */
    private void updateSeat() {
        if (level().isClientSide) {
            // What the player sees also has its feet on the ground, which moves the body.
            poseForRender(pose, species.animations(), 1.0F, Mth.wrapDegrees(yHeadRot - yBodyRot) * Mth.DEG_TO_RAD, getXRot() * Mth.DEG_TO_RAD);
            species.skeleton().apply(pose, frames);
        }
        for (int i = 0; i < seats.size(); i++) {
            riding.lean(i, frames[seatBones[i]]);
            frames[seatBones[i]].transformPosition(species.mount().seats().get(i), seats.get(i)).mul(getScale() * BLOCKS_PER_PIXEL).rotateY(modelFacing());
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return grasping.holds(passenger) || slinging.holds(passenger) ? passenger.position() : riding.dismountLocation(passenger);
    }

    /** Vanilla would draw rows of hearts over the rider's food bar and still not show all of its health. */
    @Override
    public boolean showVehicleHealth() {
        return false;
    }

    public void forceFeed(ItemStack narcotic) {
        chew(narcotic);
        torpor.add(NARCOTIC_DOSE);
    }

    void chew(ItemStack food) {
        if (!isActing()) {
            start(DinosaurAction.EAT);
        }
        play(species.sounds().eat());
        if (level() instanceof ServerLevel serverLevel) {
            float spread = physique().mouthSize() * getScale();
            parts().stream().filter(part -> part.region() == HitRegion.HEAD).findFirst().ifPresent(mouth ->
                serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, food), mouth.getX(), mouth.getY(0.5), mouth.getZ(),
                    16, spread, spread / 1.5, spread, 0.08));
        }
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        stealing.drop();
        work.leave();
        herding.leave();
        residing.leave();
        inventory.removeAllItems().forEach(this::spawnAtLocation);
        stations.drop();
        riding.saddle().removeAllItems().forEach(this::spawnAtLocation);
    }

    @Override
    protected void dropFromLootTable(DamageSource source, boolean byPlayer) {
        carcass.fill(() -> super.dropFromLootTable(source, byPlayer), source);
    }

    @Override
    public @Nullable ItemEntity spawnAtLocation(ItemStack stack, float height) {
        return carcass.keep(stack) ? null : super.spawnAtLocation(stack, height);
    }

    @Override
    public void die(DamageSource source) {
        boolean before = dead;
        super.die(source);
        // Mods for NeoForge can stop it from dying.
        if (before || !dead) {
            return;
        }
        nesting.leave();
        OwnedDinosaurs.update(this);
        if (carcass.isFilled()) {
            becomeCarcass();
            if (!isKnockedOut()) {
                passOut();
            }
            if (isTame() && getOwner() instanceof ServerPlayer owner) {
                owner.sendSystemMessage(Component.translatable("remains.dinomod.body", getName()));
            }
        } else {
            Remains.leave(this);
        }
    }

    /** Whether its body will stay on the ground when it dies. */
    private boolean leavesCarcass() {
        return carcass.isBig() && shouldDropLoot() && level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT);
    }

    /** Whether it is dead and its body still lies there. Known on every side. */
    public boolean isCarcass() {
        return entityData.get(CARCASS);
    }

    public Carcass carcass() {
        return carcass;
    }

    Might might() {
        return might;
    }

    /** Whether it came by itself and will leave again. */
    public Visit visit() {
        return visit;
    }

    /** What its family does about whoever comes to their nest. */
    public NestDefence nestDefence() {
        return NestDefence.PARENTS;
    }

    /** The wild nest it belongs to. */
    public Nesting nesting() {
        return nesting;
    }

    public Breeding breeding() {
        return breeding;
    }

    /** The eggs to eat that it lays without a mate, or null if it does not. */
    public @Nullable FoodEggs foodEggs() {
        return null;
    }

    public FoodLaying foodLaying() {
        return foodLaying;
    }

    void becomeCarcass() {
        entityData.set(CARCASS, true);
        // Anything less, and it would stir like before waking up.
        torpor.set(torpor.max());
    }

    /** The body of a big one stays, without vanilla tipping it over and coloring it red. */
    @Override
    protected void tickDeath() {
        if (!isCarcass()) {
            super.tickDeath();
            return;
        }
        deathTime = 0;
        if (!level().isClientSide) {
            carcass.tick();
        }
    }

    /** It is too big to pop up next to its owner. Those in a herd do that, but only when they are lost, see {@link Herding}. */
    @Override
    public boolean shouldTryTeleportToOwner() {
        return false;
    }

    /** Leaves its owner's other animals alone. One with a job or a place of its own only defends itself. */
    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        return !work.isEmployed() && !residing.isSettled() && !hasSameOwner(target);
    }

    public boolean hasSameOwner(LivingEntity other) {
        return getOwnerUUID() != null && other instanceof OwnableEntity pet && getOwnerUUID().equals(pet.getOwnerUUID());
    }

    void syncTorpor(float share) {
        entityData.set(TORPOR, (byte) Mth.ceil(share * 100.0F));
    }

    private float torporShare() {
        return entityData.get(TORPOR) / 100.0F;
    }

    /** Adds a dose where it was struck: the head takes the most, the tail the least. */
    public void tranquilize(float dose) {
        torpor.add(struckPart == null ? dose : dose * struckPart.region().damageMultiplier());
    }

    /** Whether it lies unconscious, from the moment it starts to fall until it starts to get up. */
    public boolean isKnockedOut() {
        return entityData.get(KNOCKED_OUT);
    }

    /** Whether its body is flat on the ground. */
    public boolean isLyingDown() {
        return isBundled() || isKnockedOut() && action() != DinosaurAction.TUMBLE && (action() != DinosaurAction.FALL || actionTicks() >= DinosaurAction.FALL_IMPACT_TICK);
    }

    /** Whether it hangs in somebody's net, see {@link Slinging}. Then it sleeps, whatever else it did before. */
    public boolean isBundled() {
        return Slinging.carrier(this) != null;
    }

    private void face(float yaw) {
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    void setKnockedOut(boolean knockedOut) {
        entityData.set(KNOCKED_OUT, knockedOut);
    }

    /** Drops the fight and runs. A tame one only drops the fight, unless it is a baby. */
    public void fleeFrom(LivingEntity threat) {
        if (isTame() && !isTimid()) {
            setTarget(null);
            return;
        }
        if (this.threat == null) {
            TorporLog.report(this, "fleeing");
            startle();
        }
        this.threat = threat;
        setTarget(null);
    }

    /** A small one in the water splashes once when something scares it, unless one right next to it just did: a whole shoal is not louder than a few. */
    private void startle() {
        if (!level().isClientSide && isSmallInWater() && isInWater() && tickCount >= nextStartle) {
            nextStartle = tickCount + STARTLE_PAUSE;
            if (pack.mates(STARTLE_EARSHOT).stream().noneMatch(mate -> mate.threat != null)) {
                playSound(SoundEvents.PLAYER_SPLASH, STARTLE_LOUDNESS, STARTLE_PITCH);
            }
        }
    }

    public void calmDown() {
        threat = null;
    }

    /** Whoever it is running from. */
    public @Nullable LivingEntity threat() {
        return threat;
    }

    void halt() {
        getNavigation().stop();
        ((DinosaurMoveControl) moveControl).halt();
    }

    /** Suddenly stands somewhere else. */
    public void appearAt(Vec3 place) {
        halt();
        teleportTo(place.x, place.y, place.z);
        setDeltaMovement(Vec3.ZERO);
        // It did not walk there.
        lastPosition = position();
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return threat == null && !attacks().isNone() && !isTimid() && !isTooBig(target) && herding.allows(target) && residing.allows(target) && hiding.notices(target) && super.canAttack(target);
    }

    void passOut() {
        flitting.stop();
        boolean falling = isAirborne();
        hiding.end();
        perching.end();
        stealing.drop();
        ejectPassengers();
        calmDown();
        setTarget(null);
        setAggressive(false);
        getNavigation().stop();
        ((DinosaurMoveControl) moveControl).halt();
        setKnockedOut(true);
        diving.stop();
        if (falling) {
            flying.fall(moved);
        }
        start(falling ? DinosaurAction.TUMBLE : DinosaurAction.FALL);
        play(species.sounds().collapse());
    }

    void wakeUp() {
        setKnockedOut(false);
        start(DinosaurAction.WAKE);
        play(species.sounds().wake());
    }

    /** Vanilla would only count adults. */
    @Override
    protected boolean shouldDropLoot() {
        return growth.hasReached(GrowthStage.ADOLESCENT);
    }

    @Override
    public boolean shouldDropExperience() {
        return growth.hasReached(GrowthStage.ADOLESCENT);
    }

    /** What it has left of its movement speed attribute, from 1 when fresh. */
    public float vigor() {
        return (1.0F - GROGGY_SLOWDOWN * grogginess()) * food.vigor();
    }

    /** How much it staggers, from 0 to 1. */
    public float grogginess() {
        return Torpor.grogginess(torporShare());
    }

    /** What lives in the water has no lungs to fill in the air. {@link Stranding} takes care of its breath. */
    @Override
    protected int increaseAirSupply(int air) {
        return diving.isAquatic() ? air : super.increaseAirSupply(air);
    }

    /** Stops the whole mind while it cannot control its body. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isKnockedOut() || isBundled() || isStranded() || action().isInvoluntary();
    }

    @Override
    public boolean isPushable() {
        return !isKnockedOut() && !isFixed() && !gliding.isSmallSwimmer() && super.isPushable();
    }

    /** The smallest swimmers do not shove anybody. Looking for whom to shove would cost more than everything else they do. */
    @Override
    protected void pushEntities() {
        if (!gliding.isSmallSwimmer()) {
            super.pushEntities();
        }
    }

    /** Whether it is one of those that come in shoals, see {@link Gliding}. */
    public boolean isSmallSwimmer() {
        return gliding.isSmallSwimmer();
    }

    /** Whether it swims or crawls under water and is too small to be heard doing so. */
    public boolean isSmallInWater() {
        return gliding.isSmallInWater();
    }

    /** From how many blocks away players see it at most. */
    public int seenFrom() {
        return getType().clientTrackingRange() * 16;
    }

    /** There are too many small ones in the sea to keep them all, see {@link Visit#start(boolean)}. */
    @Override
    public boolean shouldBeSaved() {
        return super.shouldBeSaved() && !visit.isFleeting();
    }

    /** Whether nothing moves it: it holds something, lies under the ground, or sits on a shoulder. */
    private boolean isFixed() {
        return holding.isActive() || hiding.isBuried() || perching.isActive() || flitting.isPerched();
    }

    /** While it holds something down, it stands over it without shoving it away. */
    @Override
    protected void doPush(Entity other) {
        if (!isFixed() && !stepsOver(other)) {
            super.doPush(other);
        }
    }

    @Override
    public void push(Entity other) {
        if (!stepsOver(other)) {
            super.push(other);
        }
    }

    private boolean stepsOver(Entity other) {
        return bellyHeight() > 0.0F && !isLyingDown() && other.getBbHeight() <= bellyHeight() * getScale();
    }

    /** Waits as well while somebody is up there who does not want to go anywhere, see {@link Riding#isWaiting}. */
    @Override
    public boolean isOrderedToSit() {
        return super.isOrderedToSit() || riding.isWaiting();
    }

    /** Every order ends what it was told before. */
    @Override
    public void setOrderedToSit(boolean orderedToSit) {
        super.setOrderedToSit(orderedToSit);
        residing.forgetSpot();
        herding.forgetOrder();
    }

    /** Hits do not stop it in the middle of a leap, or lift it off what it holds down. */
    @Override
    public void knockback(double strength, double x, double z) {
        if (action() != DinosaurAction.POUNCE && !isFixed() && !isCarcass() && !rolling.isActive()) {
            super.knockback(strength, x, z);
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose pose) {
        EntityDimensions standing = super.getDefaultDimensions(pose);
        if (hiding.isBuried()) {
            return EntityDimensions.scalable(standing.width(), hide().burrow().height());
        }
        return isKnockedOut() || isBundled() ? EntityDimensions.scalable(standing.width(), physique().lyingHeight()).withEyeHeight(physique().lyingHeight() / 2.0F) : standing;
    }

    /** Turns the whole body a little towards a point and returns the degrees still missing. */
    public float turnTowards(Vec3 point) {
        float wanted = (float) (Mth.atan2(point.z - getZ(), point.x - getX()) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(Mth.approachDegrees(yBodyRot, wanted, physique().agility().turnSpeed()));
        yBodyRot = getYRot();
        return Mth.degreesDifferenceAbs(yBodyRot, wanted);
    }

    /** The way the body faces, level with the ground. */
    public Vec3 forward() {
        return Vec3.directionFromRotation(0.0F, yBodyRot);
    }

    /** Blocks per tick it reaches when moving at this multiple of its speed. */
    public double groundSpeed(double speedModifier) {
        double speed = getAttributeValue(Attributes.MOVEMENT_SPEED) * speedModifier;
        return speed * speed * GROUND_SPEED_FACTOR;
    }

    /** Multiple of its speed when it runs as fast as it can. */
    public float runSpeed() {
        return species.mount().runSpeed();
    }

    /** The opposite of {@link #groundSpeed}. */
    public double speedModifierFor(double groundSpeed) {
        return Math.sqrt(Math.max(groundSpeed, 0.0) / GROUND_SPEED_FACTOR) / getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    public TreeBreaker trees() {
        return trees;
    }

    /** Whether anybody minds if it breaks trees. Known on every side. */
    public boolean mayBreakTrees() {
        return entityData.get(MAY_BREAK_TREES);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new DinosaurNavigation(this, level);
    }

    public float paddleDepth() {
        return physique().paddleDepth() * getScale();
    }

    public float swimDepth() {
        return (isKnockedOut() && diving.canDive() ? physique().lyingHeight() * LIMP_DEPTH : physique().swimDepth()) * getScale();
    }

    /** How high the water reaches above its feet, or 0 if it is dry. Only knows the water around its box, so never much more than its height. */
    public double waterDepth() {
        double water = getFluidHeight(FluidTags.WATER);
        return water > 0.0 && isDiving() ? water + diving.belly() : water;
    }

    /** Whether it is in water that only species at home there enter by choice. */
    public boolean isInDeepWater() {
        return isInWater() && waterDepth() > paddleDepth();
    }

    /** Whether the water carries it, because it is too deep to stand in or because it dives. */
    public boolean isAfloat() {
        return isDiving() || !crawls() && isInWater() && waterDepth() > swimDepth() - (onGround() ? 0.0F : 0.5F) && (!diving.canDive() || diving.isInOpenWater());
    }

    /** Highest bank it climbs out of the water, in blocks above the surface. */
    public float bankHeight() {
        return diving.canDive() ? diving.bankHeight() : BANK_HEIGHT;
    }

    /** What to pass to {@code setSpeed} to go on swimming at the surface as fast as now. */
    public float swimmingPace() {
        return swimmingPace(moved.horizontalDistance());
    }

    /** The same for this many blocks per tick. */
    public float swimmingPace(double speed) {
        return (float) Math.sqrt(speed * WATER_DRAG / physique().swimAcceleration());
    }

    /** Under water the legs are folded away, so its box starts at the belly. */
    @Override
    protected AABB makeBoundingBox() {
        AABB box = super.makeBoundingBox();
        return isDiving() ? box.setMinY(box.minY + diving.belly()) : box;
    }

    /** Vanilla would make it bob and crawl through any puddle. Water is handled in {@link #travel} instead. */
    @Override
    protected boolean isAffectedByFluids() {
        return isInLava();
    }

    @Override
    protected float getFlyingSpeed() {
        return isInWater() ? getSpeed() * physique().swimAcceleration() : canJump() ? getSpeed() * AIR_ACCELERATION : super.getFlyingSpeed();
    }

    /** Whether its species ever jumps. */
    public boolean canJump() {
        return physique().jumpHeight() > 0.0F;
    }

    /** Jumps on the side that moves it, without losing any speed. Only from solid ground, and not while an action moves its feet. */
    public void jump() {
        if (!canJump() || !onGround() || isRooted() || isKnockedOut() || isInDeepWater()) {
            return;
        }
        Vec3 movement = getDeltaMovement();
        setDeltaMovement(movement.x / GROUND_GRIP, jumpSpeed(), movement.z / GROUND_GRIP);
        setOnGround(false);
        hasImpulse = true;
    }

    /** Vanilla also lifts it off the ground where it can stand. Then it could not step or jump up the bank. */
    @Override
    protected void jumpInLiquid(TagKey<Fluid> fluid) {
        if (fluid != FluidTags.WATER || isAfloat()) {
            super.jumpInLiquid(fluid);
        }
    }

    /** Blocks per tick. Air drag and the length of a tick cancel each other out well enough. */
    private double jumpSpeed() {
        return Math.sqrt(2.0 * getGravity() * physique().jumpHeight() * getScale());
    }

    /** Highest ledge it gets up on its way, by stepping or by jumping. */
    public float climbHeight() {
        return Math.max((float) getAttributeValue(Attributes.STEP_HEIGHT), physique().jumpHeight() * getScale() - JUMP_MARGIN);
    }

    /** Giants would simply walk over the fence of a zoo. They slide along it instead. */
    @Override
    public void move(MoverType type, Vec3 movement) {
        Vec3 before = position();
        super.move(type, movement);
        if (movement.y <= 0.0 && getY() > before.y && isOnFence()) {
            setPos(before);
            staysDown = true;
            super.move(type, movement);
            staysDown = false;
        }
    }

    private boolean isOnFence() {
        AABB body = getBoundingBox();
        return level().getBlockStates(body.setMaxY(body.minY).setMinY(body.minY - 0.1)).anyMatch(state -> state.is(ModTags.NOT_STEPPED_ON));
    }

    /** Paths may also lead up what it has to jump on, or climb out of the water. */
    @Override
    public float maxUpStep() {
        if (!((DinosaurNavigation) navigation).isSearching()) {
            return isDiving() || staysDown ? 0.0F : super.maxUpStep();
        }
        // The path of a floating dinosaur starts at the surface, any other one at the bottom.
        return isAfloat() ? Math.max(climbHeight(), bankHeight()) : climbFromHere();
    }

    /** Highest ledge above its feet that it gets onto from where it is, on land or in the water. */
    public float climbFromHere() {
        return isInDeepWater() ? Math.max(climbHeight(), (float) waterDepth() + bankHeight()) : climbHeight();
    }

    @Override
    public boolean isPushedByFluid() {
        return isAfloat() && !isDiving();
    }

    @Override
    public void tick() {
        if (skipsTick()) {
            // Its own time stands still, so that nothing in it misses its turn.
            tickCount--;
            return;
        }
        if (gliding.glide()) {
            tickCount--;
            return;
        }
        super.tick();
        perching.follow();
        // With a rider the server gets the new position before the tick, so its own old position is already the new one.
        moved = lastPosition == null ? Vec3.ZERO : position().subtract(lastPosition);
        lastPosition = position();
        boolean afloat = isAfloat();
        float distance = coveredDistance(moved, afloat) / getScale();
        animator.tickAir((float) moved.y, onGround() || isInWater() || perching.isActive() || isBundled(), (float) jumpSpeed());
        animator.tickBreach((float) moved.y, isInWater() || onGround());
        animator.tickWater(distance, afloat, afloat && horizontalCollision, diving.submersion(), hiding.isStalking());
        animator.tick(afloat ? 0.0F : distance / legSize(), isCharging(), hiding.isStalking(), isKnockedOut() || isBundled(), isAlive(), torporShare(), stranding.breath());
        turnWithAction();
        animator.tickLoad(!slinging.cargo().isEmpty());
        animator.tickCarrying(!slinging.cargo().isEmpty() && isAirborne() ? "carry" : grasping.prey() != null ? grasping.pose() : !loot().isEmpty() ? "carry" : !haul().isEmpty() ? "haul" : null);
        animator.tickDragging(drowning.cycle(distance, afloat), drowning.isDragging(distance));
        grasping.tickBite();
        animator.tickPerched(perching.isActive());
        animator.tickFlight((float) moved.length() / growth.pace(), (float) moved.y / growth.pace(), isAirborne());
        attitude.tick(moved, Mth.wrapDegrees(yBodyRot - yBodyRotO), isFree() && !action().tiltsItself());
        rolling.turnOver();
        elbowroom.tick();
        updateParts();
        if (!level().isClientSide) {
            diving.keepOffWalls();
        }
        if (!level().isClientSide && diving.isAquatic()) {
            // Before its visit, which ends nothing in a tank.
            residing.lookForTank();
        }
        if (!isRemoved()) {
            ((DinosaurTracker) level()).dinomod$dinosaurs().add(this);
            ((DinosaurTracker) level()).dinomod$grid().put(this, partBounds());
        }
        if (footPlanter != null) {
            footPlanter.tick(this, onGround() && !animator.isSwimming() && !rolling.isBall(), frames, modelFacing(), legSize());
        }
        if (level().isClientSide) {
            // The sea is full of small ones. If all of them were heard all the time, nobody would hear anything else.
            if (!isSmallInWater()) {
                playMovementSounds();
            }
        } else if (species.isTiny()) {
            growth.tick();
            might.tick();
            visit.tick();
            handFeeding.tick();
            breeding.tick();
            if (isActing()) {
                tickAction();
            }
        } else {
            growth.tick();
            shedding.tick();
            might.tick();
            visit.tick();
            nesting.tick();
            torpor.tick();
            taming.tick();
            handFeeding.tick();
            food.tick();
            work.tick();
            herding.tick();
            residing.tick();
            breeding.tick();
            foodLaying.tick();
            entityData.set(MAY_BREAK_TREES, DinoModConfig.get().world().breakTrees() && level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING));
            levels.tick();
            trees.tick();
            if (isActing()) {
                tickAction();
            }
            searching.tick();
            holding.tick();
            pouncing.tick();
            hiding.tick();
            harvesting.tick();
            stealing.tick();
            perching.tick();
            swallowing.tick();
            grasping.tick();
            lunging.tick();
            drowning.tick();
            mauling.tick();
            stranding.tick();
            charging.tick();
            shaking.tick();
            rolling.tick();
            mining.tick();
        }
        if (!level().isClientSide && isTame() && (tickCount + getId()) % REPORT_INTERVAL == 0) {
            OwnedDinosaurs.update(this);
        }
        slinging.tick(moved);
        browsing.tick();
        stations.tick();
        flying.tick(moved);
        diving.tick();
        stamina.tick(moved);
        if (isVehicle()) {
            updateSeat();
        }
    }

    /** Where its body faced when it started its action, in degrees. */
    float actionYaw() {
        return actionYaw;
    }

    /** Turns as far as its action says. Both sides do this for themselves, because it is too fast for what the server sends to look smooth. */
    private void turnWithAction() {
        if (!isActing() || !currentAnimation().turns()) {
            return;
        }
        float head = Mth.wrapDegrees(yHeadRot - yBodyRot) * HEAD_STRAIGHTENING;
        yBodyRot = Mth.wrapDegrees(actionYaw + currentAnimation().turn(animator.actionTicks() / TICKS_PER_SECOND));
        setYRot(yBodyRot);
        setYHeadRot(yBodyRot + head);
    }

    /** Its harness jingles with a saddle on, unless it is one of the quiet ones. The steps of a ravager, which wears one as well, have that in them. */
    private DinosaurSounds.Sound stepSound() {
        DinosaurSounds.Sound step = species.sounds().step();
        return isSaddled() && riding.isRideable() && species.hasLegs() && quietness() == 1.0F ? new DinosaurSounds.Sound(SoundEvents.RAVAGER_STEP, step.volume(), step.pitch()) : step;
    }

    /** For sounds that follow the animation, which each client times for itself. */
    void playLocally(DinosaurSounds.Sound sound, float loudness) {
        if (!isSilent()) {
            level().playLocalSound(getX(), getY(), getZ(), sound.event(), getSoundSource(), sound.volume() * loudness * growth.loudness(), sound.pitch() * growth.pitch() + random.nextFloat() * 0.1F, false);
        }
    }

    /** How far it walked or swam this tick, negative when backing up. Actions move their own feet. */
    private float coveredDistance(Vec3 moved, boolean afloat) {
        if (isRooted() || isAirborne() || perching.isActive() || isBundled() || !onGround() && !afloat) {
            return 0.0F;
        }
        if (isDiving()) {
            return (float) (moved.dot(forward()) < 0.0 ? -moved.length() : moved.length());
        }
        float forward = (float) moved.dot(forward());
        float turned = Mth.degreesDifferenceAbs(yBodyRotO, yBodyRot) * Mth.DEG_TO_RAD * physique().hipRadius() * getScale();
        return forward < -1.0E-3F ? forward - turned : forward + turned;
    }

    private void tickAction() {
        DinosaurAction action = action();
        int tick = animator.actionTicks();
        if (striking.isHurting(tick) && !pickingUp) {
            bite();
        }
        if (tick == striking.lastTick() && !striking.isSweeping()) {
            playBiteSound();
        } else if (action == DinosaurAction.ROAR && tick == ROAR_SOUND_TICK) {
            play(species.sounds().roar());
        } else if (action == DinosaurAction.CALL && tick == CALL_SOUND_TICK) {
            play(species.sounds().roar());
        } else if (action.isWarning() && warnsAt(tick)) {
            play(species.sounds().warning());
        } else if (action.chewTicks().contains(tick)) {
            play(species.sounds().eat());
        } else if (action == DinosaurAction.FALL && tick == DinosaurAction.FALL_IMPACT_TICK) {
            hitGround();
        } else if (action == DinosaurAction.TAKE_OFF && tick == Flying.LIFT_OFF_TICK) {
            setAirborne(true);
        } else if (action == DinosaurAction.TOUCH_DOWN && tick == TOUCH_DOWN_TICK) {
            play(stepSound());
        } else if (action == DinosaurAction.TUMBLE && (onGround() || isInWater())) {
            start(DinosaurAction.CRASH);
            hitGround();
            return;
        }
        onActionTick(action, tick);
        boolean over = action == DinosaurAction.SLAM && flying.hasStruck() ? tick >= SHORT_SLAM_TICKS : action == DinosaurAction.BREACH ? animator.isBreachOver()
            : !action.isEndless() && tick >= currentAnimation().length() * TICKS_PER_SECOND;
        if (!isAlive() && !isCarcass() || over) {
            entityData.set(ACTION, (byte) (isAlive() ? action.next() : DinosaurAction.NONE).ordinal());
        }
    }

    /** Whether it hoots, chirps or growls at this tick of a warning. */
    protected boolean warnsAt(int tick) {
        return WARN_SOUND_TICKS.contains(tick);
    }

    /** When its jaws close around food in a hand, in {@link DinosaurAction#TAKE_FOOD}. */
    protected int takingTick() {
        return 21;
    }

    /** For what only one species does in an action. */
    protected void onActionTick(DinosaurAction action, int tick) {
    }

    /** Where the joint of a bone was in the last tick. */
    protected Vec3 joint(int bone) {
        return point(bone, new Vector3f());
    }

    /** The same for a point this far from the joint, in pixels of the resting model. */
    Vec3 point(int bone, Vector3f offset) {
        return new Vec3(frames[bone].transformPosition(species.skeleton().bones().get(bone).pivot().add(offset, new Vector3f()))
            .mul(getScale() * BLOCKS_PER_PIXEL).rotateY(modelFacing())).add(position());
    }

    /** A place on its saddle, this many pixels from the joint of the bone that carries it, and with its right as x. */
    Vec3 pointOnSaddle(Vector3f place) {
        return point(seatBone, place);
    }

    /** The opposite. */
    Vector3f toSaddle(Vec3 place) {
        Vector3f model = place.subtract(position()).toVector3f().rotateY(-modelFacing()).div(getScale() * BLOCKS_PER_PIXEL);
        return new Matrix4f(frames[seatBone]).invert().transformPosition(model).sub(species.skeleton().bones().get(seatBone).pivot());
    }

    Vector3f seatOnSaddle(int seat) {
        if (seatBones[seat] != seatBone) {
            return toSaddle(position().add(new Vec3(seats.get(seat))));
        }
        return new Vector3f(species.mount().seats().get(seat)).sub(species.skeleton().bones().get(seatBone).pivot());
    }

    /** Boats do not save anyone from the giants of the sea. */
    protected void breakBoat(Entity target, float damage) {
        if (target.getVehicle() instanceof Boat boat) {
            boat.hurt(damageSources().mobAttack(this), damage * DinoModConfig.get().fighting().damage(isTame()));
        }
    }

    /** Steps, strokes, flaps and breaths, in time with the animation. */
    private void playMovementSounds() {
        if (animator.landed() && onGround()) {
            playLocally(stepSound(), LANDING_LOUDNESS);
        } else if (animator.stroked()) {
            playLocally(species.sounds().swim(), 1.0F);
        } else if (animator.flapped() && species.flight() != null) {
            playLocally(species.flight().flap(), 1.0F);
        } else if (animator.stepped() && onGround() && !animator.isSwimming()) {
            playLocally(stepSound(), 1.0F + animator.running());
        }
        if (animator.breathed() && !isSilent()) {
            DinosaurSounds.Sound breath = species.sounds().breath();
            level().playLocalSound(getX(), getY(), getZ(), breath.event(), getSoundSource(), breath.volume() * growth.loudness(), breath.pitch() * growth.pitch(), false);
        }
    }

    /** Heard from far away, before it is in the world. */
    void call(ServerLevel level) {
        DinosaurSounds.Sound roar = species.sounds().roar();
        level.playSound(null, getX(), getY(), getZ(), roar.event(), getSoundSource(), CALL_LOUDNESS, roar.pitch());
    }

    /** The sound moves along with it. */
    protected void play(DinosaurSounds.Sound sound) {
        if (!isSilent()) {
            level().playSound(null, this, sound.event(), getSoundSource(), sound.volume() * growth.loudness(), sound.pitch() * growth.pitch());
        }
    }

    /** Whether its species fights this one for its place. Who that is says the entity type tag {@code dinomod:<species>_rivals}. */
    public boolean isRival(Entity other) {
        return other.getType().is(rivals);
    }

    /** How it fights a rival in the sea, or null if it does not. */
    public @Nullable DuelStyle duelStyle() {
        return null;
    }

    /** A quiet threat of somebody who does not show himself yet. */
    public void growl() {
        play(species.sounds().warning());
    }

    public void playBiteSound() {
        play(species.sounds().bite());
    }

    /** Its body comes down on the ground after a hop. */
    void slap(float loudness) {
        DinosaurSounds.Sound step = stepSound();
        playSound(step.event(), step.volume() * loudness * growth.loudness(), step.pitch() * growth.pitch() + random.nextFloat() * 0.1F);
    }

    void hitGround() {
        play(species.sounds().impact());
        if (level() instanceof ServerLevel serverLevel && !getBlockStateOn().isAir()) {
            AABB body = partBounds();
            serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn()), body.getCenter().x, getY() + 0.2, body.getCenter().z,
                physique().dust(), body.getXsize() / 4.0, 0.1, body.getZsize() / 4.0, 0.2);
        }
    }

    /** Hurts whatever the head, or what else it attacks with, is touching, or whatever its rider aims at, once per bite. A stomp takes only the front legs. */
    private void bite() {
        DinosaurAction action = action();
        if (action == DinosaurAction.STING) {
            stinging.strike();
            return;
        }
        if (striking.strike()) {
            return;
        }
        (action.isWhip() ? riding.whipTargets(attacks().whip().area()) : riding.biteTargets()).forEach(this::biteOnce);
        for (DinosaurPart part : parts()) {
            if (!strikesWith(action, part)) {
                continue;
            }
            AABB reach = part.getBoundingBox().inflate(physique().biteMargin() * getScale());
            level().getEntitiesOfClass(LivingEntity.class, reach, this::canBite).forEach(this::biteOnce);
        }
    }

    /** Whether this part of its body hurts what it touches in this action. For species that bite or strike with something of their own. */
    protected boolean strikesWith(DinosaurAction action, DinosaurPart part) {
        return action.strikesWith(part.region()) && (action != DinosaurAction.STOMP || part.position().subtract(position()).dot(forward()) >= 0.0);
    }

    /** Which point of a target it goes for. */
    public Vec3 placeToStrike(LivingEntity target) {
        return closestPoint(target, getEyePosition());
    }

    /** The same for an attack that comes in lower than its head, at this height in blocks at scale 1. */
    protected Vec3 placeToStrikeLow(LivingEntity target, float height) {
        Vec3 from = position().add(0.0, height * getScale(), 0.0);
        return target instanceof DinosaurEntity giant ? giant.closestPointBelow(from) : closestPoint(target, from);
    }

    public void biteOnce(LivingEntity target) {
        if (hasBitten(target) || !cover.letsHit(target)) {
            return;
        }
        bitten.add(target);
        if (!doHurtTarget(target)) {
            return;
        }
        if (action().isWhip()) {
            target.knockback(getAttributeValue(Attributes.ATTACK_KNOCKBACK) / 2.0, getX() - target.getX(), getZ() - target.getZ());
        }
        if (attacks().lift() > 0.0F) {
            target.push(0.0, attacks().lift() * (1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)), 0.0);
            target.hurtMarked = true;
        }
        concuss(target, (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
        afterStrike(target);
    }

    /** For what the attacks of only one species do to those they hurt. */
    protected void afterStrike(LivingEntity target) {
    }

    /** What on it has a halo by night, or null. */
    public @Nullable SimpleAnimal.Lantern lantern() {
        return null;
    }

    /** How much one of its color regions glows right now, from 0 to 1. */
    public float glow(int region, float partialTick) {
        return 0.0F;
    }

    /** For what only one species does with its body on top of the animations. By itself that is only to show whether it has been shorn. */
    protected void adjust(Pose pose, float partialTick) {
        if (harvesting.isEmpty()) {
            for (int bone : species.coat()) {
                pose.resize(bone, 0.0F);
            }
        }
    }

    /** An arrow bounced off. */
    public void playDeflection() {
        if (!level().isClientSide) {
            play(DEFLECTION);
        }
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (Ramming.isLoss(event)) {
            if (rolling.isActive()) {
                rolling.lose(Ramming.lossOf(event));
            } else {
                charging.lose(Ramming.lossOf(event));
            }
        } else {
            super.handleEntityEvent(event);
        }
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim) {
        levels.killed(victim);
        if (!(victim instanceof DinosaurEntity body && body.leavesCarcass())) {
            food.feastOn(victim);
        }
        boolean drops = super.killedEntity(level, victim);
        if (isTame() || food.grazes() || !(victim instanceof Animal) || victim instanceof OwnableEntity) {
            return drops;
        }
        // A wild hunter leaves nothing of its prey.
        chew(new ItemStack(Items.BEEF));
        return false;
    }

    /** Whether it can follow prey to where it is now. */
    public boolean canHuntIn(LivingEntity prey) {
        return !prey.isInWater() || diving.canDive();
    }

    /** Whether it gets there without swimming. */
    public boolean isInReachOnFoot(LivingEntity target) {
        BlockPos feet = target.blockPosition();
        return !target.isInWater() || !level().getFluidState(feet.below()).is(FluidTags.WATER) && !level().getFluidState(feet.above()).is(FluidTags.WATER);
    }

    /** Whether it fights back when somebody attacks it, together with others of its kind nearby. */
    public boolean defendsMates() {
        return true;
    }

    /** Vanilla pushes to where the attacker faces. Whoever a tail hits is behind it, so that would pull them closer. */
    @Override
    protected float getKnockback(Entity target, DamageSource source) {
        return action().isWhip() ? 0.0F : super.getKnockback(target, source);
    }

    /** Never its owner, its mates or its rider. By itself it also keeps off what another one holds, while a rider may hurt that, and a tame one off whoever stands next to its target. */
    public boolean canBite(LivingEntity target) {
        return target != this && target.isAlive() && !isAlliedTo(target) && !hasSameOwner(target) && !isPassengerOfSameVehicle(target)
            && !pack.isMate(target) && (riding.rider() != null || !holding.isTaken(target) && (!isTame() || target == getTarget() || !isBystander(target)));
    }

    /** Whether nobody wants this one to get hurt by accident. */
    private static boolean isBystander(LivingEntity target) {
        return target instanceof Player || target instanceof AbstractVillager || target instanceof AbstractGolem || target instanceof OwnableEntity pet && pet.getOwnerUUID() != null;
    }

    private Animation currentAnimation() {
        return species.animations().get(action().animation());
    }

    /** During an action the animation decides how far the body moves. Only falling and landing keep the momentum it had. */
    @Override
    public void travel(Vec3 input) {
        if (perching.isActive() || flitting.isPerched()) {
            return;
        }
        boolean moving = isControlledByLocalInstance();
        if (moving && action() == DinosaurAction.POUNCE) {
            pouncing.fly();
            return;
        }
        if (rolling.carries()) {
            if (moving) {
                rolling.travel();
            }
            return;
        }
        if (isAirborne()) {
            if (moving && flitting.canFly()) {
                flitting.travel();
            } else if (moving) {
                flying.travel();
            }
            return;
        }
        if (isDiving()) {
            if (moving) {
                diving.travel();
            }
            return;
        }
        if (isStranded()) {
            if (moving) {
                stranding.travel();
            }
            return;
        }
        if (moving && drowning.isPulling() && !isRooted()) {
            drowning.pull();
            swim();
            return;
        }
        if (!moving || !isRooted() || action().keepsMomentum()) {
            boolean falling = !onGround();
            if (moving && falling && getDeltaMovement().y < 0.0 && !isKnockedOut() && animator.flutters()) {
                setDeltaMovement(getDeltaMovement().multiply(1.0, FLUTTERING, 1.0));
            }
            super.travel(input);
            if (canJump() && falling && onGround()) {
                // The air took less of its speed than the ground would have. Without this, landing would push it forward.
                setDeltaMovement(getDeltaMovement().multiply(GROUND_GRIP, 1.0, GROUND_GRIP));
            }
            if (moving) {
                swim();
            }
            return;
        }
        if (lunging.isActive()) {
            lunging.fly();
            swim();
            return;
        }
        Vec3 step = holding.isActive() ? holding.stepToPrey() : forward().scale(lunge()).add(shaking.step());
        setDeltaMovement(step.x, getDeltaMovement().y, step.z);
        super.travel(Vec3.ZERO);
        swim();
    }

    /** Ticks its action takes. */
    public int actionLength() {
        return Mth.ceil(currentAnimation().length() * TICKS_PER_SECOND);
    }

    /** How far its action has carried it forward so far, in blocks. */
    public double actionMotion() {
        return currentAnimation().forwardMotion(animator.actionTicks() / TICKS_PER_SECOND) * BLOCKS_PER_PIXEL * getScale();
    }

    /** How far its action carries it forward in this tick, in blocks. */
    double lunge() {
        Animation animation = currentAnimation();
        int tick = animator.actionTicks();
        float pixels = animation.forwardMotion((tick + 1) / TICKS_PER_SECOND) - animation.forwardMotion(tick / TICKS_PER_SECOND);
        return pixels * BLOCKS_PER_PIXEL * getScale();
    }

    /** Slides to a halt. */
    void coast() {
        super.travel(Vec3.ZERO);
    }

    /** Lets the water carry it at swimming depth, and climbs out of deep water over a bank it runs into. */
    private void swim() {
        if (crawls() && isInWater()) {
            setDeltaMovement(getDeltaMovement().with(Direction.Axis.Y, -CRAWLER_SINK));
            return;
        }
        double water = waterDepth();
        if (isInDeepWater()) {
            climbLimit = getY() + water + bankHeight();
        } else if (onGround()) {
            climbLimit = Double.NEGATIVE_INFINITY;
        }
        if (horizontalCollision && climbLimit > getY() && isAtBank()) {
            setDeltaMovement(getDeltaMovement().with(Direction.Axis.Y, CLIMB_SPEED));
        } else if (isInWater() && (isAfloat() || !onGround() && !isJumpingOut())) {
            setDeltaMovement(getDeltaMovement().with(Direction.Axis.Y, Mth.clamp((water - swimDepth()) * BUOYANCY, -0.2, 0.2)));
        }
    }

    /** Where it can stand it also jumps like on land. The water would pull it right back down. */
    private boolean isJumpingOut() {
        return canJump() && !isInDeepWater() && getDeltaMovement().y > 0.0;
    }

    /** Whether what it runs into ends low enough to climb onto it. Otherwise it would hop up and down in front of every cliff. */
    private boolean isAtBank() {
        AABB feet = getBoundingBox().setMaxY(getY() + 1.0).move(forward().scale(BANK_DISTANCE)).move(0.0, climbLimit - getY(), 0.0);
        return level().noBlockCollision(this, feet);
    }

    /** Its own swimming sounds follow the animation. */
    @Override
    protected void playSwimSound(float volume) {
    }

    /** Vanilla's splash is the same for a chicken, and silent with a rider. What a big swimmer throws up, the client draws itself. */
    @Override
    protected void doWaterSplashEffect() {
        // Small ones skip and bob at the surface all the time: their drops fly, but nobody hears it.
        if (level().isClientSide ? diving.isAquatic() && !isSmallSwimmer() : isSmallInWater()) {
            return;
        }
        super.doWaterSplashEffect();
        if (!level().isClientSide && moved.y < -SPLASH_SPEED) {
            splash();
        }
    }

    void splash() {
        splash(1.0F);
    }

    void splash(float loudness) {
        if (!isSmallInWater()) {
            DinosaurSounds.Sound swim = species.sounds().swim();
            playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, swim.volume() * SPLASH_LOUDNESS * loudness, swim.pitch());
        }
    }

    /** Turns a pose of its species into its own: as old as it is, and without what its sex does not have. */
    public void shape(Pose pose, boolean grounded) {
        adjust(pose, 1.0F);
        proportions.apply(pose, grounded ? 1.0F : 0.0F);
    }

    /** From now on it is always drawn like this. Only for one that is not in the world and never ticks, see {@link net.axelwf.dinomod.zoo.SkeletonStandBlockEntity}. */
    public void holdStill(Pose pose) {
        still = pose;
    }

    /** Fills {@code pose} for drawing, with the feet on the ground. */
    public void poseForRender(Pose pose, AnimationSet animations, float partialTick, float headYaw, float headPitch) {
        if (still != null) {
            pose.set(still);
            return;
        }
        animator.pose(pose, animations, idleAge(), partialTick, headYaw, nod(headPitch, partialTick));
        browsing.bend(pose, partialTick);
        elbowroom.apply(pose, partialTick);
        rolling.turn(pose, partialTick);
        adjust(pose, partialTick);
        grasping.openJaws(pose, partialTick);
        proportions.apply(pose, animator.grounded(partialTick));
        if (footPlanter != null) {
            footPlanter.apply(pose, getScale(), partialTick);
        }
        tilt(pose, partialTick);
    }

    /** The pose it will have in one tick of an attack from a stand, for whoever has to know that before. */
    void poseForAttack(Pose pose, DinosaurAction attack, float tick, float headPitch) {
        animator.poseForAttack(pose, species.animations(), attack, tick, headPitch * Mth.DEG_TO_RAD);
        proportions.apply(pose, 1.0F);
    }

    /** How far its neck has to bend to look there. The body itself may already point up or down. */
    private float nod(float headPitch, float partialTick) {
        return isFree() ? Mth.clamp(headPitch - attitude.pitch(partialTick), -MAX_NOD, MAX_NOD) : headPitch;
    }

    private void tilt(Pose pose, float partialTick) {
        attitude.apply(pose, rootBone, species.skeleton().bones().get(tiltBone).pivot(), partialTick);
    }

    /** Equal on both sides, but different for each dinosaur so a herd does not breathe in step. */
    private double idleAge() {
        return level().getGameTime() + getId() * 37L % 160L;
    }

    /** Rotation from the model, which faces -z, to the world. */
    private float modelFacing() {
        return Mth.PI - yBodyRot * Mth.DEG_TO_RAD;
    }

    /**
     * Whether its hit boxes may just move along with it on the server. Working out the whole pose is most of what a calm one costs, so it only does
     * that every few ticks. Whoever fights, runs, acts, flies or carries somebody has it right in every tick.
     */
    private boolean mayGuessPose() {
        return guessesPoses() && partBounds != null && tickCount < nextPose && isCalm()
            && (species.isTiny() ? !isActing() || action().isIdle() : !isActing() && Mth.degreesDifferenceAbs(yBodyRot, partsYaw) < Math.max(CALM_TURN, UNNOTICED_SWING / bodyRadius() * Mth.RAD_TO_DEG));
    }

    /** On a client only the smallest swimmers. There are hundreds of them, and what is drawn does not depend on their hit boxes. */
    private boolean guessesPoses() {
        return !level().isClientSide || gliding.isSmallSwimmer();
    }

    /** Whether nothing goes on with it that has to be exact. */
    boolean isCalm() {
        return getTarget() == null && threat() == null && searching.place() == null && hurtTime == 0 && isAlive() && !isKnockedOut() && (!isAirborne() || flitting.canFly()) && !isVehicle() && !isPassenger();
    }

    /** For calm wild ones that no player gets to see, time runs {@link #UNSEEN_PACE} times slower. There may be a hundred of them around him. */
    private boolean skipsTick() {
        if (level().isClientSide) {
            return false;
        }
        if (unseen || tickCount % UNSEEN_LOOK_INTERVAL == 0) {
            unseen = !isTame() && isCalm() && nobodySees();
        }
        skipped = unseen ? (skipped + 1) % UNSEEN_PACE : 0;
        return skipped != 0;
    }

    private boolean nobodySees() {
        double sight = Math.min(getType().clientTrackingRange(), level().getServer().getPlayerList().getViewDistance()) * 16.0 + UNSEEN_MARGIN;
        for (Player player : level().players()) {
            double x = player.getX() - getX();
            double z = player.getZ() - getZ();
            if (x * x + z * z < sight * sight) {
                return false;
            }
        }
        return true;
    }

    /** In between two ticks in which it thinks, see {@link Gliding}. */
    void glide(Vec3 step) {
        setPos(position().add(step));
        lastPosition = position();
        if (partBounds != null) {
            moveBounds();
            ((DinosaurTracker) level()).dinomod$grid().put(this, partBounds);
        }
    }

    /** Moves a small swimmer in open water. Everybody else, and whoever has something in front of it, has to look what it runs into. */
    boolean swimsFreely(Vec3 step) {
        if (!gliding.isSmallSwimmer() || isRooted() || lunging.isActive() || !gliding.isFree(step)) {
            return false;
        }
        setPos(position().add(step));
        setOnGround(false);
        horizontalCollision = false;
        verticalCollision = false;
        return true;
    }

    /** How many ticks have passed since it steered the last time. 1 for everybody who does that all the time. */
    public int ticksOfGliding() {
        return gliding.span();
    }

    private void moveBounds() {
        partBounds = partBounds.move(position().subtract(boundsPosition));
        boundsPosition = position();
    }

    private void catchUp() {
        if (partsPosition != boundsPosition) {
            Vec3 way = boundsPosition.subtract(partsPosition);
            partsPosition = boundsPosition;
            for (DinosaurPart part : parts) {
                part.setOldPosAndRot();
                part.setPos(part.position().add(way));
            }
        }
    }

    private void updateParts() {
        float scale = getScale();
        boolean free = isFree() && !isLyingDown();
        if (scale != partScale || partsGrown != grownShare() || partsLying != isLyingDown() || partsFree != free) {
            partScale = scale;
            partsGrown = grownShare();
            partsLying = isLyingDown();
            partsFree = free;
            parts.forEach(DinosaurPart::refreshDimensions);
        } else if (mayGuessPose()) {
            moveBounds();
            return;
        }
        partsPosition = position();
        boundsPosition = partsPosition;
        partsYaw = yBodyRot;
        if (guessesPoses() && tickCount >= nextPose) {
            nextPose = tickCount + (level().hasNearbyAlivePlayer(getX(), getY(), getZ(), LONELY_DISTANCE) ? CALM_POSE_INTERVAL : LONELY_POSE_INTERVAL);
        }
        animator.pose(pose, species.animations(), idleAge(), 1.0F,
            Mth.wrapDegrees(yHeadRot - yBodyRot) * Mth.DEG_TO_RAD, nod(getXRot() * Mth.DEG_TO_RAD, 1.0F));
        browsing.bend(pose, 1.0F);
        elbowroom.apply(pose, 1.0F);
        rolling.turn(pose, 1.0F);
        adjust(pose, 1.0F);
        grasping.openJaws(pose, 1.0F);
        proportions.apply(pose, animator.grounded(1.0F));
        tilt(pose, 1.0F);
        species.skeleton().apply(pose, frames);
        float facing = modelFacing();
        Vector3f center = new Vector3f();
        AABB bounds = getBoundingBox();
        for (int i = 0; i < parts.size(); i++) {
            HitboxRig.Box box = species.hitboxes().boxes().get(i);
            DinosaurPart part = parts.get(i);
            HitboxRig.Spread spread = box.free();
            frames[free ? spread.bone() : box.bone()].transformPosition(free ? spread.center() : box.center(), center).mul(scale * BLOCKS_PER_PIXEL).rotateY(facing);
            part.setOldPosAndRot();
            part.setPos(getX() + center.x, getY() + center.y - part.getBbHeight() / 2.0F, getZ() + center.z);
            bounds = bounds.minmax(part.getBoundingBox());
        }
        partBounds = bounds;
    }

    /** Runs a hit on this dinosaur while remembering which part it landed on. */
    public <T> T strike(DinosaurPart part, Supplier<T> hit) {
        DinosaurPart previous = struckPart;
        struckPart = part;
        try {
            return hit.get();
        } finally {
            struckPart = previous;
        }
    }

    /** Nothing hits it on a shoulder or in a net. No thorn gets through its skin, and newborns do not burn themselves on the campfire that hatched them. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || (perching.isActive() || isBundled()) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypes.SWEET_BERRY_BUSH) || source.is(DamageTypes.CAMPFIRE) && !growth.hasReached(GrowthStage.JUVENILE);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isCarcass()) {
            return carcass.hurt(source);
        }
        if (source.getEntity() instanceof DinosaurEntity attacker && attacker.getOwner() instanceof Player owner) {
            // Vanilla only does this for wolves, and its setter would remember it for as long as this one has lived.
            lastHurtByPlayer = owner;
            lastHurtByPlayerTime = PLAYER_CREDIT_TICKS;
        }
        DinosaurPart part = hitPart(source);
        float damage = part == null ? amount : amount * part.region().damageMultiplier();
        boolean hurt = super.hurt(source, damage);
        if (hurt) {
            taming.hurt(damage);
            handFeeding.hurt(source);
            holding.hurt(damage);
            grasping.hurt(damage);
            hiding.hurt();
            stealing.drop();
            stations.wakeAll();
            if (source.getEntity() instanceof Player) {
                visit.end();
            }
            if (isTimid() && isAlive() && !isKnockedOut() && source.getEntity() instanceof LivingEntity attacker && !isOwnedBy(attacker)) {
                fleeFrom(attacker);
            }
        }
        if (part == null) {
            return hurt;
        }
        if (hurt && part.region() == HitRegion.SHELL) {
            playDeflection();
        }
        if (hurt && part.region() == HitRegion.HEAD && level() instanceof ServerLevel serverLevel) {
            double spread = part.getBbWidth() / 3.0;
            serverLevel.sendParticles(ParticleTypes.CRIT, part.getX(), part.getY(0.5), part.getZ(), 24, spread, spread, spread, 0.3);
        }
        return hurt;
    }

    /** From food, and from whatever else heals. */
    @Override
    public void heal(float amount) {
        super.heal(amount * levels.factor(Stat.RECOVERY));
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy()) {
            nesting.leave();
        }
        if (!level().isClientSide) {
            holding.release();
            if (reason.shouldDestroy()) {
                OwnedDinosaurs.forget(getServer(), getUUID());
            }
        }
        super.remove(reason);
    }

    private @Nullable DinosaurPart hitPart(DamageSource source) {
        // Explosions reach every part at once, so none of them counts as the one that was hit.
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            return null;
        }
        // Mobs attack the dinosaur as a whole, so they hit whatever is closest to them.
        if (struckPart == null && source.getDirectEntity() != null
            && (source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO))) {
            return closestPart(source.getDirectEntity().getEyePosition());
        }
        return struckPart;
    }

    /** Also tells the server that nobody is cheating when a player rides it through the air. */
    @Override
    public boolean isNoGravity() {
        return isAirborne() || flitting.isPerched() || super.isNoGravity();
    }

    /** Nobody goes for it on a shoulder or in a net. */
    @Override
    public boolean canBeSeenAsEnemy() {
        return !perching.isActive() && !isBundled() && super.canBeSeenAsEnemy();
    }

    /** On a shoulder each side knows better where it is. */
    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        if (perching.host() == null) {
            super.lerpTo(x, y, z, yaw, pitch, steps);
        }
    }

    /** Nothing gets onto a species that nobody rides, not even by command. */
    @Override
    protected boolean couldAcceptPassenger() {
        return riding.isRideable();
    }

    /** Its box may fit into a boat, but the rest of it does not. */
    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    /** The parts are what players and projectiles aim at. */
    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        AABB bounds = partBounds();
        for (DinosaurEntity cargo : slinging.cargo()) {
            bounds = bounds.minmax(cargo.partBounds());
        }
        return bounds.inflate(1.0);
    }

    /** Heavy animals turn slowly, head included. */
    @Override
    public int getHeadRotSpeed() {
        return (int) physique().agility().turnSpeed();
    }

    /** Footsteps follow the animation instead of vanilla's step counter. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }
}
