package net.axelwf.dinomod.egg;

import java.util.List;
import net.axelwf.dinomod.registry.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/** An egg to carry around. Without a {@link DinosaurEgg} it is empty, and nobody can place it. */
public final class EggItem extends BlockItem {
    public EggItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    protected @Nullable BlockState getPlacementState(BlockPlaceContext context) {
        DinosaurEgg egg = DinosaurEgg.from(context.getItemInHand());
        BlockState state = super.getPlacementState(context);
        return egg == null || state == null ? null : EggBlock.stateOf(egg).setValue(EggBlock.WATERLOGGED, egg.traits().isAquatic() && context.getLevel().getFluidState(context.getClickedPos()).isSourceOfType(Fluids.WATER));
    }

    @Override
    public Component getName(ItemStack stack) {
        DinosaurEgg egg = DinosaurEgg.from(stack);
        return egg == null ? super.getName(stack) : egg.name();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        DinosaurEgg egg = DinosaurEgg.from(stack);
        EggCare care = stack.get(ModComponents.EGG_CARE.get());
        if (egg != null && care != null) {
            lines.add(Component.translatable("egg.dinomod.progress", Mth.floor(care.age() / egg.traits().hatchMinutes() * 100.0F)).withStyle(ChatFormatting.GRAY));
        }
    }
}
