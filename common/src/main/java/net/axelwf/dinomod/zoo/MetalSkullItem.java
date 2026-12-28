package net.axelwf.dinomod.zoo;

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

/** Out of the compendium. Without a {@link MetalSkull} it is nobody's, and nobody can place it. */
public final class MetalSkullItem extends BlockItem {
    public MetalSkullItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    protected @Nullable BlockState getPlacementState(BlockPlaceContext context) {
        return MetalSkull.from(context.getItemInHand()) == null ? null : super.getPlacementState(context);
    }

    @Override
    public Component getName(ItemStack stack) {
        MetalSkull skull = MetalSkull.from(stack);
        return skull == null ? super.getName(stack) : skull.title();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        MetalSkull skull = MetalSkull.from(stack);
        if (skull != null && !skull.finder().isEmpty()) {
            lines.add(skull.description().copy().withStyle(ChatFormatting.GRAY));
        }
    }
}
