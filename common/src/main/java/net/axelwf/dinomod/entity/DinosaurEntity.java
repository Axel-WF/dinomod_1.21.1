package net.axelwf.dinomod.entity;

import dev.architectury.registry.menu.MenuRegistry;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.axelwf.dinomod.animation.Animation;
import net.axelwf.dinomod.animation.AnimationSet;
import net.axelwf.dinomod.animation.DinosaurAnimator;
import net.axelwf.dinomod.animation.FootPlanter;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.entity.ai.DinosaurMoveControl;
import net.axelwf.dinomod.entity.ai.DinosaurNavigation;
import net.axelwf.dinomod.entity.ai.TreeBreaker;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.axelwf.dinomod.entity.hitbox.HitboxRig;
import net.axelwf.dinomod.inventory.DinosaurMenu;
import net.axelwf.dinomod.mixin.EntityAccessor;
import net.axelwf.dinomod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Base for every dinosaur. The entity's own box only handles movement and collision;
 * attacks, projectiles, potions and clicks land on its {@link DinosaurPart}s, which follow the animation.
 */
public abstract class DinosaurEntity extends TamableAnimal {
    public static final int INVENTORY_SIZE = 27;
    /** Bones that share the head turn, from the shoulders up. Every dinosaur model has them. */
    private static final List<String> NECK_BONES = List.of("neck_lower", "neck_upper", "head");
    private static final EntityDataAccessor<Byte> ACTION = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> KNOCKED_OUT = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BOOLEAN);
    /** Share of the maximum in percent, only for how it moves and breathes. */
    private static final EntityDataAccessor<Byte> TORPOR = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.BYTE);
    /** One byte per color region: 0 for the default, or the position of a color plus one. */
    private static final EntityDataAccessor<Long> COLORS = SynchedEntityData.defineId(DinosaurEntity.class, EntityDataSerializers.LONG);
    private static final DinosaurColor[] ALL_COLORS = DinosaurColor.values();
    private static final String COLORS_TAG = "Colors";
    private static final DinosaurAction[] ACTIONS = DinosaurAction.values();
    /** Vanilla ground movement: a mob's speed squared, times this, is blocks per tick. */
    private static final double GROUND_SPEED_FACTOR = 2.16;
    private static final float BLOCKS_PER_PIXEL = 1.0F / 16.0F;
    private static final float TICKS_PER_SECOND = 20.0F;
    /** Degrees per tick. */
    public static final float TURN_SPEED = 6.0F;
    /** Deepest water it enters by choice, in blocks. */
    private static final float PADDLE_DEPTH = 1.0F;
    /** How much of the body is under water when it swims, in blocks. In water less deep than this it can stand. */
    private static final float SWIM_DEPTH = 5.0F;
    private static final double BUOYANCY = 0.15;
    /** Blocks per tick, out of the water over a steep bank. */
    private static final double CLIMB_SPEED = 0.35;
    /** Gives a swimming speed of about two thirds of the speed on land. */
    private static final float SWIM_ACCELERATION = 0.13F;
    /** Distance from the centre to each foot, which walks an arc when the body turns. */
    private static final float HIP_RADIUS = 1.25F;
    private static final float BITE_MARGIN = 0.5F;
    private static final int ROAR_SOUND_TICK = 11;
    /** Torpor from one narcotic. For a Tyrannosaurus that is one more minute of sleep. */
    private static final float NARCOTIC_DOSE = 90.0F;
    /** How close a player has to be to any part of the body to use the inventory. */
    private static final double INVENTORY_REACH = 8.0;
    /** When the body hits the ground while passing out. */
    private static final int FALL_IMPACT_TICK = 31;
    /** Height of the movement box while lying down, in blocks. */
    private static final float LYING_HEIGHT = 3.0F;
    /** Leaves about half of its running speed when it can barely stand. */
    private static final float GROGGY_SLOWDOWN = 0.3F;

    private final DinosaurSpecies species;
    private final DinosaurAnimator animator;
    private final Pose pose;
    private final Matrix4f[] frames;
    private final List<DinosaurPart> parts;
    private final @Nullable FootPlanter footPlanter;
    private final Set<Entity> bitten = new HashSet<>();
    private final TreeBreaker trees = new TreeBreaker(this);
    private final Torpor torpor;
    private final Taming taming;
    private final SimpleContainer inventory = new SimpleContainer(INVENTORY_SIZE);
    private @Nullable AABB partBounds;
    private @Nullable DinosaurPart struckPart;
    private @Nullable LivingEntity threat;
    private float partScale = 1.0F;
    private boolean partsLying;

    protected DinosaurEntity(EntityType<? extends DinosaurEntity> type, Level level, DinosaurSpecies species) {
        super(type, level);
        this.species = species;
        this.animator = new DinosaurAnimator(species.animations(), NECK_BONES.stream().mapToInt(species.skeleton()::index).toArray(),
            species.walkStride(), species.runStride());
        this.torpor = new Torpor(this, species.maxTorpor());
        this.taming = new Taming(this, species.diet());
        this.pose = new Pose(species.skeleton());
        this.frames = species.skeleton().createFrames();
        this.footPlanter = level.isClientSide ? new FootPlanter(species.skeleton()) : null;
        this.moveControl = new DinosaurMoveControl(this);
        this.parts = species.hitboxes().boxes().stream()
            .map(box -> new DinosaurPart(this, box.region(), dimensions(box.standing()), dimensions(box.lying())))
            .toList();
        // Reserves consecutive ids, so client and server agree on the parts' ids without sending them.
        setId(EntityAccessor.dinomod$entityCounter().getAndAdd(parts.size() + 1) + 1);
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
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTION.equals(key)) {
            animator.play(action());
        } else if (KNOCKED_OUT.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        torpor.save(tag);
        taming.save(tag);
        saveColors(tag);
        ContainerHelper.saveAllItems(tag, inventory.getItems(), registryAccess());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        torpor.load(tag);
        taming.load(tag);
        loadColors(tag);
        ContainerHelper.loadAllItems(tag, inventory.getItems(), registryAccess());
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        for (int i = 0; i < parts.size(); i++) {
            parts.get(i).setId(id + i + 1);
        }
    }

    public List<DinosaurPart> parts() {
        return parts;
    }

    /** Box around all parts. */
    public AABB partBounds() {
        return partBounds == null ? getBoundingBox() : partBounds;
    }

    /** Whether any part of the body reaches into the area. */
    public boolean touches(AABB area) {
        if (partBounds().intersects(area)) {
            for (DinosaurPart part : parts) {
                if (part.getBoundingBox().intersects(area)) {
                    return true;
                }
            }
        }
        return false;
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

    private DinosaurPart closestPart(Vec3 from) {
        DinosaurPart closest = parts.getFirst();
        double distance = Double.POSITIVE_INFINITY;
        for (DinosaurPart part : parts) {
            double partDistance = part.getBoundingBox().distanceToSqr(from);
            if (partDistance < distance) {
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

    /** Starts an action on the server. Does nothing while another one is playing. */
    public boolean perform(DinosaurAction action) {
        if (isActing() || isKnockedOut() || !isAlive()) {
            return false;
        }
        start(action);
        return true;
    }

    private void start(DinosaurAction action) {
        bitten.clear();
        entityData.set(ACTION, (byte) action.ordinal());
    }

    public Torpor torpor() {
        return torpor;
    }

    public ColorPalette palette() {
        return species.palette();
    }

    /** @param region from 1 */
    public DinosaurColor color(int region) {
        int index = (int) (entityData.get(COLORS) >> colorShift(region) & 0xFF);
        return index == 0 || index > ALL_COLORS.length ? palette().defaultColor(region) : ALL_COLORS[index - 1];
    }

    public void setColor(int region, DinosaurColor color) {
        long others = entityData.get(COLORS) & ~(0xFFL << colorShift(region));
        entityData.set(COLORS, others | (color.ordinal() + 1L) << colorShift(region));
    }

    private static int colorShift(int region) {
        return (region - 1) * Byte.SIZE;
    }

    /** Gives it a coat like one from the wild. */
    public void randomizeColors() {
        for (int region = 1; region <= ColorPalette.REGIONS; region++) {
            if (palette().uses(region)) {
                setColor(region, palette().randomColor(region, random));
            }
        }
    }

    private void saveColors(CompoundTag tag) {
        CompoundTag colors = new CompoundTag();
        for (int region = 1; region <= ColorPalette.REGIONS; region++) {
            if (palette().uses(region)) {
                colors.putString(Integer.toString(region), color(region).getSerializedName());
            }
        }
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
        return super.finalizeSpawn(level, difficulty, type, group);
    }

    public Taming taming() {
        return taming;
    }

    public SimpleContainer inventory() {
        return inventory;
    }

    /** Anyone can tend to a wild dinosaur that is out. A tame one only lets its owner. */
    public boolean canUseInventory(Player player) {
        return isAlive() && (isTame() ? isOwnedBy(player) : isLyingDown())
            && closestPoint(player.getEyePosition()).closerThan(player.getEyePosition(), INVENTORY_REACH);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!canUseInventory(player)) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide) {
            ItemStack stack = player.getItemInHand(hand);
            if (isLyingDown() && stack.is(ModItems.NARCOTIC.get())) {
                taming.tendedBy(player);
                forceFeed(stack.copyWithCount(1));
                stack.consume(1, player);
            } else if (isKnockedOut() || player.isSecondaryUseActive()) {
                taming.tendedBy(player);
                MenuRegistry.openMenu((ServerPlayer) player, new SimpleMenuProvider((id, playerInventory, user) -> new DinosaurMenu(id, playerInventory, this), getName()));
            } else {
                setOrderedToSit(!isOrderedToSit());
                getNavigation().stop();
                player.displayClientMessage(Component.translatable("taming.dinomod." + (isOrderedToSit() ? "stay" : "follow"), getName()), true);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    public void forceFeed(ItemStack narcotic) {
        chew(narcotic);
        torpor.add(NARCOTIC_DOSE);
    }

    void chew(ItemStack food) {
        if (!isActing()) {
            start(DinosaurAction.EAT);
        }
        playSound(SoundEvents.GENERIC_EAT, 1.5F, 0.6F);
        if (level() instanceof ServerLevel serverLevel) {
            parts.stream().filter(part -> part.region() == HitRegion.HEAD).findFirst().ifPresent(mouth ->
                serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, food), mouth.getX(), mouth.getY(0.5), mouth.getZ(), 16, 0.6, 0.4, 0.6, 0.08));
        }
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        inventory.removeAllItems().forEach(this::spawnAtLocation);
    }

    /** It is too big to pop up next to its owner. */
    @Override
    public boolean shouldTryTeleportToOwner() {
        return false;
    }

    /** Leaves its owner's other animals alone. */
    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        return !hasSameOwner(target);
    }

    private boolean hasSameOwner(LivingEntity other) {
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
        return isKnockedOut() && (action() != DinosaurAction.FALL || actionTicks() >= FALL_IMPACT_TICK);
    }

    void setKnockedOut(boolean knockedOut) {
        entityData.set(KNOCKED_OUT, knockedOut);
    }

    /** Drops the fight and runs. A tame one only drops the fight. */
    public void fleeFrom(LivingEntity threat) {
        if (isTame()) {
            setTarget(null);
            return;
        }
        if (this.threat == null) {
            TorporLog.report(this, "fleeing");
        }
        this.threat = threat;
        setTarget(null);
    }

    public void calmDown() {
        threat = null;
    }

    /** Whoever it is running from. */
    public @Nullable LivingEntity threat() {
        return threat;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return threat == null && super.canAttack(target);
    }

    void passOut() {
        calmDown();
        setTarget(null);
        setAggressive(false);
        getNavigation().stop();
        ((DinosaurMoveControl) moveControl).halt();
        setKnockedOut(true);
        start(DinosaurAction.FALL);
        playSound(SoundEvents.RAVAGER_STUNNED, 3.0F, 0.6F);
    }

    void wakeUp() {
        setKnockedOut(false);
        start(DinosaurAction.WAKE);
        playSound(SoundEvents.RAVAGER_AMBIENT, 3.0F, 0.6F);
    }

    /** What it has left of its movement speed attribute, from 1 when fresh. */
    public float vigor() {
        return 1.0F - GROGGY_SLOWDOWN * Torpor.grogginess(torporShare());
    }

    /** Stops the whole mind while it cannot control its body. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isKnockedOut() || action().isInvoluntary();
    }

    @Override
    public boolean isPushable() {
        return !isKnockedOut() && super.isPushable();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose pose) {
        EntityDimensions standing = super.getDefaultDimensions(pose);
        return isKnockedOut() ? EntityDimensions.scalable(standing.width(), LYING_HEIGHT).withEyeHeight(LYING_HEIGHT / 2.0F) : standing;
    }

    /** Turns the whole body a little towards a point and returns the degrees still missing. */
    public float turnTowards(Vec3 point) {
        float wanted = (float) (Mth.atan2(point.z - getZ(), point.x - getX()) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(Mth.approachDegrees(yBodyRot, wanted, TURN_SPEED));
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

    /** The opposite of {@link #groundSpeed}. */
    public double speedModifierFor(double groundSpeed) {
        return Math.sqrt(Math.max(groundSpeed, 0.0) / GROUND_SPEED_FACTOR) / getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    public TreeBreaker trees() {
        return trees;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new DinosaurNavigation(this, level);
    }

    public float paddleDepth() {
        return PADDLE_DEPTH * getScale();
    }

    public float swimDepth() {
        return SWIM_DEPTH * getScale();
    }

    /** Whether it ended up in water it would not have entered by choice. */
    public boolean isInDeepWater() {
        return isInWater() && getFluidHeight(FluidTags.WATER) > paddleDepth();
    }

    /** Whether the water is too deep to stand in. */
    public boolean isAfloat() {
        return isInWater() && getFluidHeight(FluidTags.WATER) > swimDepth() - (onGround() ? 0.0F : 0.5F);
    }

    /** Vanilla would make it bob and crawl through any puddle. Water is handled in {@link #travel} instead. */
    @Override
    protected boolean isAffectedByFluids() {
        return isInLava();
    }

    @Override
    protected float getFlyingSpeed() {
        return isInWater() ? getSpeed() * SWIM_ACCELERATION : super.getFlyingSpeed();
    }

    /** Heaves itself out over steep banks. */
    @Override
    public float maxUpStep() {
        return isInDeepWater() ? Math.max(super.maxUpStep(), climbFromWater()) : super.maxUpStep();
    }

    public float climbFromWater() {
        return swimDepth() + 1.0F;
    }

    @Override
    public boolean isPushedByFluid() {
        return isAfloat();
    }

    @Override
    public void tick() {
        super.tick();
        animator.tick(walkedDistance() / getScale(), isKnockedOut(), torporShare());
        updateParts();
        ((DinosaurTracker) level()).dinomod$dinosaurs().add(this);
        if (footPlanter != null) {
            footPlanter.tick(this, frames, modelFacing());
            if (animator.stepped() && onGround() && !isSilent()) {
                level().playLocalSound(getX(), getY(), getZ(), SoundEvents.RAVAGER_STEP, getSoundSource(), 1.5F + 1.5F * animator.running(), 0.6F + random.nextFloat() * 0.1F, false);
            }
            if (animator.breathed() && !isSilent()) {
                level().playLocalSound(getX(), getY(), getZ(), SoundEvents.HORSE_BREATHE, getSoundSource(), 1.5F, 0.5F, false);
            }
        } else {
            torpor.tick();
            taming.tick();
            trees.tick();
            if (isActing()) {
                tickAction();
            }
        }
    }

    /** How far the feet had to walk this tick. Actions move their own feet. */
    private float walkedDistance() {
        if (isRooted() || !onGround() && !isAfloat()) {
            return 0.0F;
        }
        Vec3 moved = new Vec3(getX() - xo, 0.0, getZ() - zo);
        float forward = (float) moved.dot(forward());
        float turned = Mth.degreesDifferenceAbs(yBodyRotO, yBodyRot) * Mth.DEG_TO_RAD * HIP_RADIUS * getScale();
        return forward < -1.0E-3F ? forward - turned : forward + turned;
    }

    private void tickAction() {
        DinosaurAction action = action();
        int tick = animator.actionTicks();
        if (action.bitesAt(tick)) {
            bite();
        }
        if (tick == action.lastBiteTick()) {
            playSound(SoundEvents.EVOKER_FANGS_ATTACK, 1.5F, 0.6F);
        } else if (action == DinosaurAction.ROAR && tick == ROAR_SOUND_TICK) {
            playSound(SoundEvents.ENDER_DRAGON_GROWL, 4.0F, 0.8F);
        } else if (action == DinosaurAction.FALL && tick == FALL_IMPACT_TICK) {
            hitGround();
        }
        if (!isAlive() || tick >= currentAnimation().length() * TICKS_PER_SECOND) {
            entityData.set(ACTION, (byte) DinosaurAction.NONE.ordinal());
        }
    }

    private void hitGround() {
        playSound(SoundEvents.HOSTILE_BIG_FALL, 4.0F, 0.4F);
        if (level() instanceof ServerLevel serverLevel && !getBlockStateOn().isAir()) {
            AABB body = partBounds();
            serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn()), body.getCenter().x, getY() + 0.2, body.getCenter().z,
                200, body.getXsize() / 4.0, 0.1, body.getZsize() / 4.0, 0.2);
        }
    }

    /** Hurts whatever the head is touching, once per bite. */
    private void bite() {
        for (DinosaurPart part : parts) {
            if (part.region() != HitRegion.HEAD) {
                continue;
            }
            AABB reach = part.getBoundingBox().inflate(BITE_MARGIN * getScale());
            for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, reach, this::canBite)) {
                if (bitten.add(target)) {
                    doHurtTarget(target);
                }
            }
        }
    }

    private boolean canBite(LivingEntity target) {
        return target != this && target.isAlive() && !isAlliedTo(target) && !hasSameOwner(target) && !isPassengerOfSameVehicle(target);
    }

    private Animation currentAnimation() {
        return species.animations().get(action().animation());
    }

    /** During an action the animation decides how far the body moves. Only passing out keeps the momentum it had. */
    @Override
    public void travel(Vec3 input) {
        if (level().isClientSide || !isRooted() || action() == DinosaurAction.FALL) {
            super.travel(input);
            if (!level().isClientSide && isInWater() && (!onGround() || isAfloat())) {
                swim();
            }
            return;
        }
        Animation animation = currentAnimation();
        int tick = animator.actionTicks();
        float pixels = animation.forwardMotion((tick + 1) / TICKS_PER_SECOND) - animation.forwardMotion(tick / TICKS_PER_SECOND);
        Vec3 step = forward().scale(pixels * BLOCKS_PER_PIXEL * getScale());
        setDeltaMovement(step.x, getDeltaMovement().y, step.z);
        super.travel(Vec3.ZERO);
    }

    /** Settles at swimming depth, or climbs when it runs into a bank. */
    private void swim() {
        double depth = getFluidHeight(FluidTags.WATER) - swimDepth();
        double rise = horizontalCollision ? CLIMB_SPEED : Mth.clamp(depth * BUOYANCY, -0.2, 0.2);
        setDeltaMovement(getDeltaMovement().with(Direction.Axis.Y, rise));
    }

    /** Fills {@code pose} for drawing, with the feet on the ground. */
    public void poseForRender(Pose pose, AnimationSet animations, float partialTick, float headYaw, float headPitch) {
        animator.pose(pose, animations, idleAge(), partialTick, headYaw, headPitch);
        if (footPlanter != null) {
            footPlanter.apply(pose, getScale(), partialTick);
        }
    }

    /** Equal on both sides, but different for each dinosaur so a herd does not breathe in step. */
    private double idleAge() {
        return level().getGameTime() + getId() * 37L % 160L;
    }

    /** Rotation from the model, which faces -z, to the world. */
    private float modelFacing() {
        return Mth.PI - yBodyRot * Mth.DEG_TO_RAD;
    }

    private void updateParts() {
        float scale = getScale();
        if (scale != partScale || partsLying != isLyingDown()) {
            partScale = scale;
            partsLying = isLyingDown();
            parts.forEach(DinosaurPart::refreshDimensions);
        }
        animator.pose(pose, species.animations(), idleAge(), 1.0F,
            Mth.wrapDegrees(yHeadRot - yBodyRot) * Mth.DEG_TO_RAD, getXRot() * Mth.DEG_TO_RAD);
        species.skeleton().apply(pose, frames);
        float facing = modelFacing();
        Vector3f center = new Vector3f();
        AABB bounds = getBoundingBox();
        for (int i = 0; i < parts.size(); i++) {
            HitboxRig.Box box = species.hitboxes().boxes().get(i);
            DinosaurPart part = parts.get(i);
            frames[box.bone()].transformPosition(box.center(), center).mul(scale * BLOCKS_PER_PIXEL).rotateY(facing);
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

    @Override
    public boolean hurt(DamageSource source, float amount) {
        DinosaurPart part = hitPart(source);
        float damage = part == null ? amount : amount * part.region().damageMultiplier();
        boolean hurt = super.hurt(source, damage);
        if (hurt) {
            taming.hurt(damage);
        }
        if (part == null) {
            return hurt;
        }
        if (hurt && part.region() == HitRegion.HEAD && level() instanceof ServerLevel serverLevel) {
            double spread = part.getBbWidth() / 3.0;
            serverLevel.sendParticles(ParticleTypes.CRIT, part.getX(), part.getY(0.5), part.getZ(), 24, spread, spread, spread, 0.3);
        }
        return hurt;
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

    /** The parts are what players and projectiles aim at. */
    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return partBounds().inflate(1.0);
    }

    /** Heavy animals turn slowly, head included. */
    @Override
    public int getHeadRotSpeed() {
        return (int) TURN_SPEED;
    }

    /** Footsteps follow the animation instead of vanilla's step counter. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }
}
