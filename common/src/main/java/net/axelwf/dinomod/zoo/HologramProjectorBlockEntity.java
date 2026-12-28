package net.axelwf.dinomod.zoo;

import dev.architectury.networking.NetworkManager;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.axelwf.dinomod.compendium.Coat;
import net.axelwf.dinomod.compendium.Compendiums;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.network.HologramPayload;
import net.axelwf.dinomod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Keeps the {@link Hologram} above a projector. */
public final class HologramProjectorBlockEntity extends BlockEntity {
    private static final String HOLOGRAM_TAG = "Hologram";
    /** How much further away than usual he may be while the screen is open, in blocks. */
    private static final double REACH = 4.0;

    private @Nullable Hologram hologram;
    /** What the renderer has made of it, so that it does not have to do that in every frame. */
    private @Nullable Object figure;

    public HologramProjectorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.HOLOGRAM_PROJECTOR_ENTITY.get(), pos, state);
    }

    /** Null while it is off. */
    public @Nullable Hologram hologram() {
        return hologram;
    }

    /** Lets a player choose. */
    void open(ServerPlayer player) {
        NetworkManager.sendToPlayer(player, new HologramPayload(worldPosition, Optional.ofNullable(hologram), Compendiums.golden(player)));
    }

    /** Only animals he may choose, in looks that he knows. What somebody else has chosen before may stay. */
    public static void choose(ServerPlayer player, BlockPos pos, @Nullable Hologram wish) {
        if (!player.canInteractWithBlock(pos, REACH) || !(player.level().getBlockEntity(pos) instanceof HologramProjectorBlockEntity projector)) {
            return;
        }
        if (wish == null) {
            projector.show(null);
            return;
        }
        Hologram now = projector.hologram;
        boolean same = now != null && now.species() == wish.species();
        List<Coat> coats = Compendiums.golden(player).get(wish.species());
        boolean known = coats != null || same;
        boolean dressed = wish.coat().isEmpty() || coats != null && coats.contains(wish.coat().get()) || same && wish.coat().equals(now.coat());
        if (known && dressed) {
            projector.show(wish.fitting());
        }
    }

    /** Only on the server. */
    public void show(@Nullable Hologram hologram) {
        this.hologram = hologram;
        setChanged();
        level.setBlock(worldPosition, getBlockState().setValue(HologramProjectorBlock.LIT, hologram != null), Block.UPDATE_ALL);
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    public @Nullable Object figure() {
        return figure;
    }

    public void setFigure(@Nullable Object figure) {
        this.figure = figure;
    }

    // ---- saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (hologram != null) {
            tag.put(HOLOGRAM_TAG, Hologram.CODEC.encodeStart(NbtOps.INSTANCE, hologram).getOrThrow());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        Hologram before = hologram;
        // Commands can write anything, and an update can take a pose away.
        hologram = Hologram.CODEC.parse(NbtOps.INSTANCE, tag.get(HOLOGRAM_TAG)).result().filter(one -> DinosaurSpecies.of(one.species()) != null).map(Hologram::fitting).orElse(null);
        if (!Objects.equals(hologram, before)) {
            figure = null;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
