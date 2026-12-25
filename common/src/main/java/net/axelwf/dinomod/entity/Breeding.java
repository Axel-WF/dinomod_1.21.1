package net.axelwf.dinomod.entity;

import java.util.Comparator;
import net.axelwf.dinomod.config.DinoModConfig;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.egg.EggBlock;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.axelwf.dinomod.nest.NestBlockEntity;
import net.axelwf.dinomod.registry.ModGameRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Its breed mode, which its owner turns on and off. A tame pair that has it on and is close together makes an egg. Then she needs a break.
 * Only known on the server.
 */
public final class Breeding {
    private static final int INTERVAL = 10;
    /** How long the two look at each other before there is an egg. */
    private static final int COURTING_TICKS = 200;
    /** Room between the two, in blocks. */
    private static final double CLOSE = 8.0;
    /** From her body to the middle of a nest, which has a radius of up to 3.5. */
    private static final double NEST_DISTANCE = 6.0;
    /** How far next to her body the egg can be without a nest, in blocks, and how much higher or lower. */
    private static final int EGG_DISTANCE = 3;
    private static final int EGG_HEIGHT = 2;
    private static final float MUTATION_CHANCE = 0.05F;
    private static final float TICKS_PER_MINUTE = 1200.0F;
    private static final String TAG = "Breeding";
    private static final String ACTIVE_TAG = "Active";
    private static final String BREAK_TAG = "Break";

    private final DinosaurEntity dinosaur;
    private final @Nullable EggTraits eggs;
    private boolean active;
    /** Ticks until she can lay the next egg. */
    private float pause;
    private int courting;
    /** Whether there was no place for the last egg. */
    private boolean cramped;

    /** @param eggs what its eggs are like, or null if it lays none */
    Breeding(DinosaurEntity dinosaur, @Nullable EggTraits eggs) {
        this.dinosaur = dinosaur;
        this.eggs = eggs;
    }

    /** Whether its owner can turn on its breed mode. */
    public boolean isPossible() {
        return eggs != null && dinosaur.isTame() && dinosaur.isAlive();
    }

    public boolean isActive() {
        return active;
    }

    public void toggle() {
        active = !active;
    }

    /** Until she can lay the next egg, rounded up. */
    public int minutesLeft() {
        return Mth.ceil(pause / (TICKS_PER_MINUTE * speed()));
    }

    private float speed() {
        return dinosaur.level().getGameRules().getInt(ModGameRules.BREEDING_SPEED) / 100.0F;
    }

    public Status status() {
        Status obstacle = obstacle();
        return obstacle != null ? obstacle : findMate() == null ? Status.ALONE : cramped ? Status.NO_ROOM : Status.COURTING;
    }

    /** What keeps it from breeding, apart from having nobody for it. */
    private @Nullable Status obstacle() {
        if (!active) {
            return Status.OFF;
        }
        if (!dinosaur.growth().isAdult()) {
            return Status.YOUNG;
        }
        if (pause > 0.0F) {
            return Status.RESTING;
        }
        if (dinosaur.food().isHungry()) {
            return Status.HUNGRY;
        }
        boolean busy = dinosaur.isKnockedOut() || dinosaur.isFree() || dinosaur.isVehicle() || dinosaur.isPassenger() || dinosaur.getTarget() != null || dinosaur.threat() != null;
        return busy ? Status.BUSY : null;
    }

    private boolean isReady() {
        return isPossible() && obstacle() == null;
    }

    private @Nullable DinosaurEntity findMate() {
        return ((DinosaurTracker) dinosaur.level()).dinomod$dinosaurs().stream()
            .filter(other -> other.getType() == dinosaur.getType() && other.isFemale() != dinosaur.isFemale() && !other.isRemoved()
                && other.partBounds().intersects(dinosaur.partBounds().inflate(CLOSE)) && other.breeding().isReady())
            .min(Comparator.comparingDouble(dinosaur::distanceToSqr)).orElse(null);
    }

    /** Runs on the server. She does it for both. */
    void tick() {
        if (pause > 0.0F) {
            pause = Math.max(pause - speed(), 0.0F);
        }
        if (!active || dinosaur.tickCount % INTERVAL != 0) {
            return;
        }
        DinosaurEntity father = dinosaur.isFemale() && isReady() ? findMate() : null;
        if (father == null) {
            courting = 0;
            return;
        }
        admire(father);
        father.breeding().admire(dinosaur);
        courting += INTERVAL;
        if (courting >= COURTING_TICKS) {
            courting = 0;
            layEgg((ServerLevel) dinosaur.level(), father);
        }
    }

    private void admire(DinosaurEntity mate) {
        if (dinosaur.getNavigation().isDone()) {
            dinosaur.getLookControl().setLookAt(mate, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
        }
        if (dinosaur.level() instanceof ServerLevel level) {
            dinosaur.parts().stream().filter(part -> part.region() == HitRegion.HEAD).findFirst().ifPresent(head -> {
                double spread = head.getBbWidth() / 2.0;
                level.sendParticles(ParticleTypes.HEART, head.getX(), head.getY(1.0), head.getZ(), 1, spread, spread / 2.0, spread, 0.0);
            });
        }
    }

    private void layEgg(ServerLevel level, DinosaurEntity father) {
        DinosaurEgg egg = DinosaurEgg.of(dinosaur, father, dinosaur.getRandom());
        boolean mutated = dinosaur.getRandom().nextFloat() < MUTATION_CHANCE * DinoModConfig.get().breeding().mutations();
        if (mutated) {
            egg = egg.mutated(dinosaur.getRandom());
        }
        NestBlockEntity nest = findNest(level, egg);
        BlockPos ground = nest == null ? findGround(level, EggBlock.stateOf(egg)) : null;
        cramped = nest == null && ground == null;
        if (cramped) {
            return;
        }
        if (nest != null) {
            nest.lay(egg);
        } else {
            EggBlock.lay(level, ground, egg, dinosaur.getOwnerUUID());
        }
        pause = eggs.hatchMinutes() * TICKS_PER_MINUTE;
        dinosaur.playSound(SoundEvents.TURTLE_LAY_EGG, 1.0F, 0.6F);
        if (dinosaur.getOwner() instanceof ServerPlayer owner) {
            MutableComponent news = Component.translatable("breeding.dinomod.laid" + (nest == null ? "" : ".nest"), dinosaur.getName());
            if (mutated) {
                news.append(" ").append(Component.translatable("breeding.dinomod.mutated").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            owner.sendSystemMessage(news);
        }
    }

    /** The closest one next to her with room for this egg. */
    private @Nullable NestBlockEntity findNest(ServerLevel level, DinosaurEgg egg) {
        NestBlockEntity closest = null;
        double distance = NEST_DISTANCE;
        double reach = dinosaur.bodyRadius() + NEST_DISTANCE;
        for (int x = SectionPos.blockToSectionCoord(dinosaur.getX() - reach); x <= SectionPos.blockToSectionCoord(dinosaur.getX() + reach); x++) {
            for (int z = SectionPos.blockToSectionCoord(dinosaur.getZ() - reach); z <= SectionPos.blockToSectionCoord(dinosaur.getZ() + reach); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity block : chunk.getBlockEntities().values()) {
                    if (block instanceof NestBlockEntity nest && nest.hasRoomFor(egg)) {
                        Vec3 middle = Vec3.atBottomCenterOf(nest.getBlockPos());
                        double away = dinosaur.closestPoint(middle).distanceTo(middle);
                        if (away <= distance) {
                            distance = away;
                            closest = nest;
                        }
                    }
                }
            }
        }
        return closest;
    }

    /** Behind her if there is room, or else next to her, but not on the other side of a wall. */
    private @Nullable BlockPos findGround(ServerLevel level, BlockState egg) {
        float half = dinosaur.getBbWidth() / 2.0F;
        Vec3 behind = dinosaur.position().subtract(Vec3.directionFromRotation(0.0F, dinosaur.yBodyRot).scale(half + 1.0));
        Vec3 from = dinosaur.position().add(0.0, 1.0, 0.0);
        int reach = Mth.ceil(half) + EGG_DISTANCE;
        return BlockPos.betweenClosedStream(dinosaur.blockPosition().offset(-reach, -EGG_HEIGHT, -reach), dinosaur.blockPosition().offset(reach, EGG_HEIGHT, reach))
            .map(BlockPos::immutable)
            .sorted(Comparator.comparingDouble(pos -> Vec3.atBottomCenterOf(pos).distanceToSqr(behind)))
            .filter(pos -> EggBlock.fits(level, pos, egg) && isFree(level, pos)
                && level.clip(new ClipContext(from, Vec3.atCenterOf(pos), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dinosaur)).getType() == HitResult.Type.MISS)
            .findFirst().orElse(null);
    }

    /** Vanilla only finds those whose middle is close, and misses the giants. */
    private static boolean isFree(ServerLevel level, BlockPos pos) {
        AABB place = new AABB(pos);
        return ((DinosaurTracker) level).dinomod$dinosaurs().stream().noneMatch(other -> other.getBoundingBox().intersects(place));
    }

    void save(CompoundTag tag) {
        if (active || pause > 0.0F) {
            CompoundTag breeding = new CompoundTag();
            breeding.putBoolean(ACTIVE_TAG, active);
            breeding.putFloat(BREAK_TAG, pause);
            tag.put(TAG, breeding);
        }
    }

    void load(CompoundTag tag) {
        CompoundTag breeding = tag.getCompound(TAG);
        active = breeding.getBoolean(ACTIVE_TAG);
        pause = breeding.getFloat(BREAK_TAG);
    }

    /** For its owner, who wants to know why there is no egg. */
    public enum Status {
        OFF,
        YOUNG,
        RESTING,
        HUNGRY,
        /** Knocked out, fighting, fleeing, flying, diving or carrying somebody. */
        BUSY,
        /** Nobody around who is ready too. */
        ALONE,
        NO_ROOM,
        COURTING
    }
}
