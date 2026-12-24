package net.axelwf.dinomod.remains;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Bones to carry around. Without {@link Remains} they are nobody's, and nobody can place them. */
public final class RemainsItem extends BlockItem {
    public RemainsItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    protected @Nullable BlockState getPlacementState(BlockPlaceContext context) {
        return Remains.from(context.getItemInHand()) == null ? null : super.getPlacementState(context);
    }

    @Override
    public Component getName(ItemStack stack) {
        Remains remains = Remains.from(stack);
        return remains == null ? super.getName(stack) : remains.title();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        Remains remains = Remains.from(stack);
        if (remains != null) {
            lines.add(remains.description().copy().withStyle(ChatFormatting.GRAY));
        }
    }
}
