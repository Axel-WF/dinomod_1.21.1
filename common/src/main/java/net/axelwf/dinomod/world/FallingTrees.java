package net.axelwf.dinomod.world;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.BlockEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/** Giant trees tip over when a player cuts them off from the ground. Vanilla's trees do not. */
public final class FallingTrees {
    private static final List<Chop> CHOPS = new ArrayList<>();
    private static final List<FallingTree> TREES = new ArrayList<>();

    private FallingTrees() {
    }

    public static void register() {
        BlockEvent.BREAK.register((level, pos, state, player, xp) -> {
            if (level instanceof ServerLevel there && state.is(BlockTags.OVERWORLD_NATURAL_LOGS) && FallingTree.isUpright(state, state.getBlock())) {
                CHOPS.add(new Chop(there, pos.immutable(), state.getBlock(), player.position()));
            }
            return EventResult.pass();
        });
        TickEvent.SERVER_LEVEL_POST.register(FallingTrees::tick);
        // Nobody remembers them later.
        LifecycleEvent.SERVER_STOPPING.register(server -> {
            TREES.forEach(tree -> {
                while (tree.tick()) {
                }
            });
            TREES.clear();
            CHOPS.clear();
        });
    }

    private static void tick(ServerLevel level) {
        CHOPS.removeIf(chop -> {
            if (chop.level != level) {
                return false;
            }
            // Another mod may have protected it.
            boolean gone = !level.getBlockState(chop.pos).is(chop.wood);
            if (gone && TREES.stream().noneMatch(tree -> tree.isAt(level, chop.pos))) {
                FallingTree tree = FallingTree.cut(level, chop.pos, chop.wood, chop.from);
                if (tree != null) {
                    TREES.add(tree);
                }
            }
            return true;
        });
        TREES.removeIf(tree -> tree.isIn(level) && !tree.tick());
    }

    /** The log is still there when the event comes, so this waits until the end of the tick. */
    private record Chop(ServerLevel level, BlockPos pos, Block wood, Vec3 from) {
    }
}
