package net.axelwf.dinomod.entity;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;

/**
 * Vanilla's furnace without its block, so that recipes, fuel, experience and saving are the real ones. It thinks that it stands below the world,
 * where it cannot change any block when it starts to burn.
 */
final class PortableFurnace extends FurnaceBlockEntity {
    private static final int LIT_TIME = 0;

    private final Predicate<Player> users;

    /** @param users who may have it open */
    PortableFurnace(Level level, Predicate<Player> users) {
        super(BlockPos.ZERO.atY(level.getMinBuildHeight() - 1), Blocks.FURNACE.defaultBlockState());
        this.users = users;
        setLevel(level);
    }

    boolean isBurning() {
        return dataAccess.get(LIT_TIME) > 0;
    }

    void tick() {
        serverTick(getLevel(), getBlockPos(), getBlockState().setValue(FurnaceBlock.LIT, isBurning()), this);
    }

    @Override
    public boolean stillValid(Player player) {
        return users.test(player);
    }

    /** It is saved with whoever carries it. */
    @Override
    public void setChanged() {
    }
}
