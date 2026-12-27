package net.axelwf.dinomod.egg;

import java.util.Comparator;
import java.util.List;
import net.axelwf.dinomod.entity.Delivery;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.axelwf.dinomod.nest.NestBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A mother that lays her egg right away: into a nest next to her, or on the ground. */
final class Laying implements Delivery {
    /** From her body to the middle of a nest, which has a radius of up to 3.5. */
    private static final double NEST_DISTANCE = 6.0;
    /** How far next to her body the egg can be without a nest, in blocks, and how much higher or lower. */
    private static final int EGG_DISTANCE = 3;
    private static final int EGG_HEIGHT = 2;

    private final DinosaurEntity mother;

    Laying(DinosaurEntity mother) {
        this.mother = mother;
    }

    @Override
    public int litter(RandomSource random) {
        return 1;
    }

    @Override
    public boolean begin(ServerLevel level, List<Child> children) {
        Child child = children.getFirst();
        DinosaurEgg egg = child.genes();
        NestBlockEntity nest = findNest(level, egg);
        BlockPos ground = nest == null ? findGround(level, EggBlock.stateOf(egg)) : null;
        if (nest != null) {
            nest.lay(egg);
        } else if (ground != null) {
            EggBlock.lay(level, ground, egg, mother.getOwnerUUID());
        } else {
            return false;
        }
        // Only a few have it.
        mother.animate(DinosaurAction.LAY);
        mother.playSound(SoundEvents.TURTLE_LAY_EGG, 1.0F, 0.6F);
        if (mother.getOwner() instanceof ServerPlayer owner) {
            MutableComponent news = Component.translatable("breeding.dinomod.laid" + (nest == null ? "" : ".nest"), mother.getName());
            if (child.mutated()) {
                news.append(" ").append(Component.translatable("breeding.dinomod.mutated").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            owner.sendSystemMessage(news);
        }
        return true;
    }

    /** The closest one next to her with room for this egg. */
    private @Nullable NestBlockEntity findNest(ServerLevel level, DinosaurEgg egg) {
        NestBlockEntity closest = null;
        double distance = NEST_DISTANCE;
        double reach = mother.bodyRadius() + NEST_DISTANCE;
        for (int x = SectionPos.blockToSectionCoord(mother.getX() - reach); x <= SectionPos.blockToSectionCoord(mother.getX() + reach); x++) {
            for (int z = SectionPos.blockToSectionCoord(mother.getZ() - reach); z <= SectionPos.blockToSectionCoord(mother.getZ() + reach); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity block : chunk.getBlockEntities().values()) {
                    if (block instanceof NestBlockEntity nest && nest.hasRoomFor(egg)) {
                        Vec3 middle = Vec3.atBottomCenterOf(nest.getBlockPos());
                        double away = mother.closestPoint(middle).distanceTo(middle);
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
        float half = mother.getBbWidth() / 2.0F;
        Vec3 behind = mother.position().subtract(Vec3.directionFromRotation(0.0F, mother.yBodyRot).scale(half + 1.0));
        Vec3 from = mother.position().add(0.0, 1.0, 0.0);
        int reach = Mth.ceil(half) + EGG_DISTANCE;
        return BlockPos.betweenClosedStream(mother.blockPosition().offset(-reach, -EGG_HEIGHT, -reach), mother.blockPosition().offset(reach, EGG_HEIGHT, reach))
            .map(BlockPos::immutable)
            .sorted(Comparator.comparingDouble(pos -> Vec3.atBottomCenterOf(pos).distanceToSqr(behind)))
            .filter(pos -> EggBlock.fits(level, pos, egg) && isFree(level, pos)
                && level.clip(new ClipContext(from, Vec3.atCenterOf(pos), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mother)).getType() == HitResult.Type.MISS)
            .findFirst().orElse(null);
    }

    /** Vanilla only finds those whose middle is close, and misses the giants. */
    private static boolean isFree(ServerLevel level, BlockPos pos) {
        AABB place = new AABB(pos);
        return ((DinosaurTracker) level).dinomod$dinosaurs().stream().noneMatch(other -> other.getBoundingBox().intersects(place));
    }
}
