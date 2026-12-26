package net.axelwf.dinomod.zoo;

import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.zoo.FeedingTroughBlock.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Holds the food of a pen. Hoppers fill it like any other container. */
public final class FeedingTroughBlockEntity extends BaseContainerBlockEntity {
    private static final int SLOTS = 9;

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

    public FeedingTroughBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.FEEDING_TROUGH_ENTITY.get(), pos, state);
    }

    /** Also shows what lies in it. */
    @Override
    public void setChanged() {
        super.setChanged();
        if (level != null && !level.isClientSide && getBlockState().getBlock() instanceof FeedingTroughBlock) {
            Content content = content();
            if (getBlockState().getValue(FeedingTroughBlock.CONTENT) != content) {
                level.setBlock(worldPosition, getBlockState().setValue(FeedingTroughBlock.CONTENT, content), Block.UPDATE_ALL);
            }
        }
    }

    private Content content() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                return stack.is(ItemTags.MEAT) || stack.is(ItemTags.FISHES) ? Content.MEAT : Content.PLANTS;
            }
        }
        return Content.EMPTY;
    }

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new DispenserMenu(id, inventory, this);
    }

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
    }
}
