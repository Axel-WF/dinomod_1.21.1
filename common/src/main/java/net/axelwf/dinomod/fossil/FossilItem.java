package net.axelwf.dinomod.fossil;

import java.util.List;
import java.util.function.Supplier;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A piece of rock with the bones of a species in it, from a {@link DigSiteStructure}. Only to collect and to show: it never brings anybody back. */
public final class FossilItem extends Item {
    private final Supplier<? extends EntityType<? extends DinosaurEntity>> species;

    public FossilItem(Supplier<? extends EntityType<? extends DinosaurEntity>> species, Properties properties) {
        super(properties);
        this.species = species;
    }

    public EntityType<? extends DinosaurEntity> species() {
        return species.get();
    }

    @Override
    public Component getDescription() {
        return Component.translatable("item.dinomod.fossil", species().getDescription());
    }

    @Override
    public Component getName(ItemStack stack) {
        return getDescription();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("item.dinomod.fossil.hint").withStyle(ChatFormatting.GRAY));
    }
}
