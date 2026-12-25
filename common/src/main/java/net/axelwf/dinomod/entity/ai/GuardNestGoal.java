package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.GrowthStage;
import net.axelwf.dinomod.nest.NestBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A wild one close to a nest of its species stays there. Whoever comes near the nest gets a roar first, and is attacked if he comes closer or
 * does not leave. Sneaking helps on the way there, but not right at the nest. The species needs the animation {@code roar}, and calm goals
 * that respect the area an animal is restricted to, like all that stroll.
 */
public final class GuardNestGoal extends TargetGoal {
    /** Ticks between two looks for a nest, and for whoever is near it. */
    private static final int NEST_INTERVAL = 200;
    private static final int LOOK_INTERVAL = 10;
    private static final int CHUNKS = 2;
    private static final int HOME_RANGE = 24;
    /** How close to the nest nobody may come, in blocks, and how close not even after the first warning. */
    private static final double DISTANCE = 14.0;
    private static final double TOO_CLOSE = 4.0;
    /** How long after the roar somebody has to leave, and until it forgets that it has warned him. */
    private static final int WARNING_TICKS = 80;
    private static final int CALM_TICKS = 400;

    private final DinosaurEntity dinosaur;
    private final TargetingConditions anybody = TargetingConditions.forCombat().ignoreInvisibilityTesting().ignoreLineOfSight();
    private @Nullable BlockPos nest;
    private int nextNest;
    private int nextLook;
    private int warnedAt = -CALM_TICKS;
    private int seenAt;

    public GuardNestGoal(DinosaurEntity dinosaur) {
        super(dinosaur, false);
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.tickCount < nextLook) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        if (dinosaur.isTame() || !dinosaur.growth().hasReached(GrowthStage.ADULT)) {
            leaveNest();
            return false;
        }
        if (dinosaur.tickCount >= nextNest) {
            nextNest = dinosaur.tickCount + NEST_INTERVAL;
            findNest();
        }
        if (nest == null || dinosaur.isKnockedOut() || dinosaur.threat() != null) {
            return false;
        }
        Vec3 middle = Vec3.atCenterOf(nest);
        Player intruder = dinosaur.level().getNearestPlayer(anybody, dinosaur, middle.x, middle.y, middle.z);
        double away = intruder == null ? Double.POSITIVE_INFINITY : intruder.position().distanceTo(middle);
        if (intruder == null || away > DISTANCE * (away > TOO_CLOSE ? intruder.getVisibilityPercent(dinosaur) : 1.0) || !dinosaur.canAttack(intruder)) {
            return false;
        }
        boolean forgotten = dinosaur.tickCount - seenAt > CALM_TICKS;
        seenAt = dinosaur.tickCount;
        if (forgotten || warnedAt < 0) {
            warn(intruder);
            return false;
        }
        if (dinosaur.tickCount - warnedAt < WARNING_TICKS && (away > TOO_CLOSE || dinosaur.action() == DinosaurAction.ROAR)) {
            return false;
        }
        targetMob = intruder;
        return true;
    }

    /** If it is busy right now, it does that a moment later. */
    private void warn(Player intruder) {
        if (dinosaur.perform(DinosaurAction.ROAR)) {
            warnedAt = dinosaur.tickCount;
            dinosaur.getLookControl().setLookAt(intruder);
        } else {
            seenAt = -CALM_TICKS;
        }
    }

    /** Asks the chunks around it for their nests, which is a lot less than looking at every block. */
    private void findNest() {
        BlockPos before = nest;
        nest = null;
        double closest = Double.POSITIVE_INFINITY;
        int middleX = dinosaur.chunkPosition().x;
        int middleZ = dinosaur.chunkPosition().z;
        for (int x = middleX - CHUNKS; x <= middleX + CHUNKS; x++) {
            for (int z = middleZ - CHUNKS; z <= middleZ + CHUNKS; z++) {
                if (!(dinosaur.level().getChunkSource().getChunkNow(x, z) instanceof LevelChunk chunk)) {
                    continue;
                }
                for (BlockEntity block : chunk.getBlockEntities().values()) {
                    double away = block.getBlockPos().distSqr(dinosaur.blockPosition());
                    if (block instanceof NestBlockEntity home && home.species() == dinosaur.getType() && away < closest) {
                        closest = away;
                        nest = block.getBlockPos();
                    }
                }
            }
        }
        if (nest != null) {
            dinosaur.restrictTo(nest, HOME_RANGE);
        } else if (before != null) {
            dinosaur.clearRestriction();
        }
    }

    private void leaveNest() {
        if (nest != null) {
            nest = null;
            dinosaur.clearRestriction();
        }
    }

    @Override
    public void start() {
        dinosaur.setTarget(targetMob);
        super.start();
    }
}
