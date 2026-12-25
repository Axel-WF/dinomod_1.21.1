package net.axelwf.dinomod.entity.ai;

import java.util.List;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Work.Activity;
import net.axelwf.dinomod.work.WorkAntennaBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Digs in the ground, and picks ripe berry bushes. It moves its head like for grazing. */
public final class DigChore implements Chore {
    /** Ticks between two of them, and as many more by chance. With the way there that makes one find in about 40 seconds. */
    private static final int BREAK = 450;
    private static final int LONGER_BREAK = 200;
    private static final int RETRY = 200;
    /** Places it looks at before it decides, and how far up and down from the antenna. */
    private static final int LOOKS = 48;
    private static final int CLIMB = 6;
    /** When the last bite of the animation goes down. */
    private static final int DONE_TICK = 75;
    private static final int RIPE = 2;

    private final DinosaurEntity dinosaur;
    private final Mouth mouth;
    private final TagKey<Block> digs;
    private final ResourceKey<LootTable> finds;
    private @Nullable BlockPos place;
    private boolean bending;
    private boolean done;

    /**
     * @param digs the ground it finds something in
     * @param finds what that is, for each time it digs
     */
    public DigChore(DinosaurEntity dinosaur, double reach, TagKey<Block> digs, ResourceKey<LootTable> finds) {
        this.dinosaur = dinosaur;
        this.mouth = new Mouth(dinosaur, reach);
        this.digs = digs;
        this.finds = finds;
    }

    /** Somewhere around the antenna, the nearest of a few. */
    @Override
    public boolean find(WorkAntennaBlockEntity antenna) {
        RandomSource random = dinosaur.getRandom();
        place = null;
        for (int i = 0; i < LOOKS; i++) {
            double angle = random.nextDouble() * Math.TAU;
            double distance = Math.sqrt(random.nextDouble()) * WorkAntennaBlockEntity.RANGE;
            BlockPos found = something(antenna, antenna.getBlockPos().offset(Mth.floor(Math.cos(angle) * distance), 0, Mth.floor(Math.sin(angle) * distance)));
            if (found != null && (place == null || found.distToCenterSqr(dinosaur.position()) < place.distToCenterSqr(dinosaur.position()))) {
                place = found;
            }
        }
        return place != null;
    }

    /** A ripe bush, or the block above ground that has something in it. Null if there is neither above or below this place. */
    private @Nullable BlockPos something(WorkAntennaBlockEntity antenna, BlockPos around) {
        for (int up = CLIMB; up >= -CLIMB; up--) {
            BlockPos pos = around.above(up);
            if (isRipe(pos) || isGround(pos) && antenna.hasSomethingAt(pos)) {
                return pos;
            }
        }
        return null;
    }

    private boolean isRipe(BlockPos pos) {
        BlockState state = dinosaur.level().getBlockState(pos);
        return state.getBlock() instanceof SweetBerryBushBlock && state.getValue(SweetBerryBushBlock.AGE) >= RIPE && dinosaur.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    private boolean isGround(BlockPos pos) {
        BlockState state = dinosaur.level().getBlockState(pos);
        return dinosaur.level().getBlockState(pos.below()).is(digs) && state.getCollisionShape(dinosaur.level(), pos).isEmpty() && state.getFluidState().isEmpty()
            && !(state.getBlock() instanceof SweetBerryBushBlock);
    }

    @Override
    public void start() {
        bending = false;
        done = false;
        mouth.walkTo(place);
    }

    @Override
    public void tick(WorkAntennaBlockEntity antenna) {
        if (bending) {
            if (!done && dinosaur.actionTicks() >= DONE_TICK) {
                done = true;
                take(antenna);
            }
        } else if (dinosaur.getNavigation().isDone() && mouth.aimAt(place)) {
            bending = isInReach(place) && (isRipe(place) || isGround(place)) && dinosaur.perform(DinosaurAction.GRAZE);
            if (!bending) {
                place = null;
            }
        }
    }

    /** It may not have got all the way there. */
    private boolean isInReach(BlockPos pos) {
        return mouth.ahead().subtract(Vec3.atBottomCenterOf(pos)).horizontalDistance() < mouth.reach();
    }

    private void take(WorkAntennaBlockEntity antenna) {
        ServerLevel level = (ServerLevel) dinosaur.level();
        BlockState state = level.getBlockState(place);
        List<ItemStack> found;
        if (isRipe(place)) {
            found = Block.getDrops(state, level, place, null, dinosaur, ItemStack.EMPTY);
            level.playSound(null, place, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.9F);
            level.setBlock(place, state.setValue(SweetBerryBushBlock.AGE, 1), Block.UPDATE_CLIENTS);
        } else {
            antenna.digUp(place);
            level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, place.below(), Block.getId(level.getBlockState(place.below())));
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(place)).withParameter(LootContextParams.THIS_ENTITY, dinosaur)
                .create(LootContextParamSets.GIFT);
            found = level.getServer().reloadableRegistries().getLootTable(finds).getRandomItems(params);
        }
        found.forEach(dinosaur.work()::carry);
    }

    @Override
    public boolean isActive() {
        return place != null && (!bending || dinosaur.action() == DinosaurAction.GRAZE);
    }

    @Override
    public boolean isBusy() {
        return bending;
    }

    @Override
    public boolean stop() {
        place = null;
        return done;
    }

    @Override
    public int pause(RandomSource random) {
        return BREAK + random.nextInt(LONGER_BREAK);
    }

    @Override
    public int retry() {
        return RETRY;
    }

    @Override
    public Activity activity() {
        return Activity.DIGGING;
    }
}
