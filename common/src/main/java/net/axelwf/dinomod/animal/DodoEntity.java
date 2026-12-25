package net.axelwf.dinomod.animal;

import java.util.List;
import java.util.Map;
import net.axelwf.dinomod.animal.ai.CirclingPanicGoal;
import net.axelwf.dinomod.animal.ai.CuriousGoal;
import net.axelwf.dinomod.animal.ai.DanceForFoodGoal;
import net.axelwf.dinomod.animal.ai.GawkGoal;
import net.axelwf.dinomod.animal.ai.MoveGoal;
import net.axelwf.dinomod.animal.ai.ShowMoveGoal;
import net.axelwf.dinomod.animal.ai.SleepGoal;
import net.axelwf.dinomod.animal.ai.StumbleGoal;
import net.axelwf.dinomod.animation.AnimalAnimator.Turn;
import net.axelwf.dinomod.animation.Move;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.registry.ModEntityTypes;
import net.axelwf.dinomod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Takes the place of the chicken. Dumb, trusting and clumsy: he is afraid of nobody, not even of who is about to eat him. */
public class DodoEntity extends Chicken implements RemadeAnimal {
    /** His normal scale. The model is bigger than the animal. */
    private static final float SCALE = 0.7F;
    /** Compared to how fast he walks. Any faster and his legs would be a blur. */
    private static final double RUN_SPEED = 1.6;
    private static final double HURRY = 1.25;
    /** When his belly, his beak or his feet touch the ground in his moves, in ticks. */
    private static final List<Integer> PECKS = List.of(10, 16, 21);
    private static final int CRASH = 10;
    private static final int DANCE_ROUND = 24;
    private static final List<Integer> HOPS = List.of(10, 22);
    /** How far in front of him his beak gets, in blocks. */
    private static final double PECK_REACH = 0.8;
    private static final double CRASH_REACH = 1.2;
    /** He sits down this long before he lays an egg, in ticks. */
    private static final int BROODING = 80;
    private static final int EGG_TICKS = 6000;

    private static final Move PECK = Move.once("peck");
    private static final Move STARE = Move.once("stare");
    private static final Move TRIP = Move.once("trip");
    private static final Move DANCE = Move.loop("dance");
    private static final Move SIT = new Move("sit", true, true, 0.4F);
    private static final Move SLEEP = new Move("sleep", true, false, 0.6F);

    public static final AnimalSpecies SPECIES = AnimalSpecies.load("dodo", 1.0F, 1.43F,
        new AnimalSpecies.Young("chick", 0.45F, new NewbornShape.Parts(Map.of("neck", 0.8F, "head", 1.5F, "eye", 1.62F, "eyelid", 1.62F, "beak", 1.15F, "jaw", 1.15F, "wing", 0.75F, "leg", 0.8F, "tail", 0.5F),
            Map.of("body", 2.2F))),
        List.of(new Turn("neck", 0.15F, 0.0F), new Turn("neck_upper", 0.3F, 0.3F), new Turn("head", 0.55F, 0.7F)),
        List.of(new Variant("brown", 60), new Variant("grey", 37), new Variant("white", 3)),
        List.of(PECK, STARE, TRIP, DANCE, SIT, SLEEP));

    private static final EntityDataAccessor<Byte> MOVE = SynchedEntityData.defineId(DodoEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> VARIANT = SynchedEntityData.defineId(DodoEntity.class, EntityDataSerializers.BYTE);

    private final AnimalBody body = new AnimalBody(this, SPECIES, MOVE, VARIANT);

    public DodoEntity(EntityType<? extends DodoEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.SCALE, SCALE)
            .add(Attributes.MAX_HEALTH, 6.0)
            .add(Attributes.MOVEMENT_SPEED, 0.163);
    }

    /** Whoever comes first may interrupt the others. Nobody wakes him for a hunter or for seeds. */
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ShowMoveGoal<>(this));
        goalSelector.addGoal(2, new StumbleGoal<>(this, TRIP));
        goalSelector.addGoal(3, new CirclingPanicGoal(this, RUN_SPEED));
        goalSelector.addGoal(4, new BreedGoal(this, HURRY));
        goalSelector.addGoal(5, new SleepGoal<>(this, SLEEP));
        goalSelector.addGoal(6, new GawkGoal<>(this, STARE));
        goalSelector.addGoal(7, new DanceForFoodGoal<>(this, DANCE, HURRY));
        goalSelector.addGoal(8, new FollowParentGoal(this, HURRY));
        goalSelector.addGoal(9, new MoveGoal<>(this, SIT, 120, 2, 4) {
            @Override
            public boolean canUse() {
                return !isBaby() && eggTime < BROODING && isFree() || super.canUse();
            }
        });
        goalSelector.addGoal(10, new CuriousGoal<>(this, STARE, HURRY));
        goalSelector.addGoal(11, new MoveGoal<>(this, PECK, 12, 1, 2));
        goalSelector.addGoal(12, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(13, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(14, new RandomLookAroundGoal(this));
    }

    @Override
    public AnimalBody body() {
        return body;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        AnimalBody.define(data, MOVE, VARIANT);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
        super.onSyncedDataUpdated(data);
        // Vanilla already sets its health in its constructor.
        if (body != null) {
            body.onData(data);
        }
    }

    @Override
    public void aiStep() {
        // Right before vanilla would lay the egg of a chicken.
        if (!level().isClientSide && eggTime <= 1 && isAlive() && !isBaby() && !isChickenJockey()) {
            playSound(SoundEvents.CHICKEN_EGG, 1.0F, getVoicePitch());
            spawnAtLocation(ModItems.DODO_EGG.get());
            gameEvent(GameEvent.ENTITY_PLACE);
            eggTime = random.nextInt(EGG_TICKS) + EGG_TICKS;
        }
        super.aiStep();
        body.tick();
    }

    @Override
    public void onMoveTick(Move move, int tick) {
        if (move == TRIP && tick == CRASH) {
            playSound(SoundEvents.GENERIC_SMALL_FALL, 0.8F, 0.8F);
            playSound(SoundEvents.CHICKEN_HURT, 0.6F, getVoicePitch() * 0.9F);
            throwDirt(CRASH_REACH, 14);
        } else if (move == PECK && PECKS.contains(tick)) {
            playSound(SoundEvents.CHICKEN_STEP, 0.25F, 0.6F);
            throwDirt(PECK_REACH, 3);
        } else if (move == DANCE && HOPS.contains(tick % DANCE_ROUND)) {
            playSound(SoundEvents.CHICKEN_STEP, 0.3F, 0.7F);
            if (random.nextInt(3) == 0) {
                playSound(SoundEvents.PARROT_AMBIENT, 0.7F, getVoicePitch());
            }
        } else if (move == STARE && tick == 9) {
            playSound(SoundEvents.PARROT_AMBIENT, 0.6F, getVoicePitch() * 0.8F);
        }
    }

    /** Bits of the ground in front of him. Only clients show them. */
    private void throwDirt(double reach, int amount) {
        if (!level().isClientSide) {
            return;
        }
        Vec3 place = position().add(Vec3.directionFromRotation(0.0F, yBodyRot).scale(reach * getAgeScale()));
        BlockState ground = level().getBlockState(BlockPos.containing(place.x, getY() - 0.2, place.z));
        if (ground.getRenderShape() != RenderShape.INVISIBLE) {
            for (int i = 0; i < amount; i++) {
                level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), place.x + random.nextGaussian() * 0.12, getY() + 0.05, place.z + random.nextGaussian() * 0.12,
                    random.nextGaussian() * 0.05, 0.1, random.nextGaussian() * 0.05);
            }
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData group) {
        body.setVariant(SPECIES.randomVariant(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    public @Nullable DodoEntity getBreedOffspring(ServerLevel level, AgeableMob mate) {
        DodoEntity chick = ModEntityTypes.DODO.get().create(level);
        if (chick != null && mate instanceof DodoEntity father) {
            chick.body.inherit(random, this, father);
        }
        return chick;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        body.save(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        body.load(tag);
    }

    @Override
    public float getAgeScale() {
        return isBaby() ? SPECIES.young().size() : 1.0F;
    }

    /** Vanilla has the size of a chick here. */
    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return getType().getDimensions().scale(getAgeScale());
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return body.is(SLEEP) ? SoundEvents.FOX_SLEEP : SoundEvents.CHICKEN_AMBIENT;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState block) {
        playSound(SoundEvents.CHICKEN_STEP, 0.15F, 0.7F);
    }

    /** A chicken that is much too big. */
    @Override
    public float getVoicePitch() {
        return (random.nextFloat() - random.nextFloat()) * 0.12F + (isBaby() ? 1.15F : 0.65F);
    }
}
