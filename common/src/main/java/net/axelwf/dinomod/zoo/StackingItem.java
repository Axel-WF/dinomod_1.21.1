package net.axelwf.dinomod.zoo;

import java.util.List;
import java.util.function.BiPredicate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Goes on top of a whole post or gate that it is used on, so that nobody needs a ladder. Sneaking places it like any other block. */
public final class StackingItem extends BlockItem {
    private final BiPredicate<BlockState, Direction> climbs;

    /** @param climbs whether it goes to the top when it is used on this side of this block */
    public StackingItem(Block block, BiPredicate<BlockState, Direction> climbs, Properties properties) {
        super(block, properties);
        this.climbs = climbs;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public @Nullable BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        Level level = context.getLevel();
        Direction side = context.getClickedFace();
        // Vanilla only tells the place next to the block that was clicked.
        BlockPos clicked = context.getClickedPos().relative(side.getOpposite());
        BlockState state = level.getBlockState(clicked);
        if (context.isSecondaryUseActive() || context.replacingClickedOnBlock() || side.getAxis().isVertical() || !climbs.test(state, side)) {
            return context;
        }
        BlockPos.MutableBlockPos top = clicked.mutable();
        while (level.getBlockState(top).is(state.getBlock())) {
            top.move(Direction.UP);
        }
        BlockPlaceContext above = BlockPlaceContext.at(context, top.immutable(), Direction.UP);
        return above.replacingClickedOnBlock() && !level.isOutsideBuildHeight(top) ? above : null;
    }
}
