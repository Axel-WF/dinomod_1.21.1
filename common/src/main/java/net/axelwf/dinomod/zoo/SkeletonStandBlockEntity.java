package net.axelwf.dinomod.zoo;

import net.axelwf.dinomod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Shows a dead dinosaur, as a skeleton or embalmed. It keeps the item as it is, so that whoever takes it out has lost nothing. It is no container, or hoppers would empty it. */
public final class SkeletonStandBlockEntity extends BlockEntity implements MenuProvider {
    /** Steps of one full turn. */
    public static final int TURNS = 24;
    private static final String ITEM_TAG = "Item";
    private static final String EMBALMED_TAG = "Embalmed";
    private static final String POSE_TAG = "Pose";
    private static final String TURN_TAG = "Turn";
    private static final String BEHIND_TAG = "Behind";
    /** Whoever is longer or wider than this hides the sign, in blocks. */
    private static final float BIG = 2.0F;
    private static final StringRepresentable.EnumCodec<StandPose> POSES = StringRepresentable.fromEnum(StandPose::values);

    private ItemStack item = ItemStack.EMPTY;
    private boolean embalmed;
    private StandPose pose = StandPose.STANDING;
    private int turn;
    private boolean behind;
    /** What the renderer has made of all this, so that it does not have to do it again in every frame. */
    private @Nullable Object figure;

    public SkeletonStandBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.SKELETON_STAND_ENTITY.get(), pos, state);
    }

    public ItemStack item() {
        return item;
    }

    /** Whether it shows the animal like it was alive, and not its bones. */
    public boolean isEmbalmed() {
        return embalmed;
    }

    public StandPose pose() {
        return pose;
    }

    /** How far it is turned to the right of the sign, in steps of {@link #TURNS}. */
    public int turn() {
        return turn;
    }

    /** Whether it stands behind the plate and not on it, so that everybody finds the sign. */
    public boolean isBehind() {
        return behind;
    }

    public boolean isHanging() {
        return getBlockState().getValue(SkeletonStandBlock.HANGING);
    }

    public @Nullable Object figure() {
        return figure;
    }

    public void setFigure(@Nullable Object figure) {
        this.figure = figure;
    }

    boolean accepts(ItemStack stack) {
        return accepts(stack, isHanging());
    }

    static boolean accepts(ItemStack stack, boolean hanging) {
        Exhibit exhibit = Exhibit.from(stack);
        return exhibit != null && (!hanging || exhibit.canFly());
    }

    // ---- changing it, only on the server

    void setItem(ItemStack stack) {
        item = stack;
        Exhibit exhibit = Exhibit.from(stack);
        if (exhibit != null) {
            embalmed |= !exhibit.species().hasSkeleton();
            if (isHanging() || !pose.suits(exhibit)) {
                pose = StandPose.usual(exhibit, isHanging());
            }
            behind = !isHanging() && exhibit.footprint(level) > BIG;
        }
        changed();
    }

    /** False if that is not possible with what is on it. */
    boolean setEmbalmed(boolean embalmed) {
        Exhibit exhibit = Exhibit.from(item);
        if (exhibit == null || !embalmed && !exhibit.species().hasSkeleton()) {
            return false;
        }
        this.embalmed = embalmed;
        changed();
        return true;
    }

    /** @param step 1 for the next pose, or -1 for the one before. Whatever hangs only flies */
    boolean changePose(int step) {
        Exhibit exhibit = Exhibit.from(item);
        if (exhibit == null || isHanging()) {
            return false;
        }
        pose = pose.next(exhibit, step);
        changed();
        return true;
    }

    /** To the other place, on the plate or behind it. Whatever hangs is always below it. */
    boolean changePlace() {
        if (isHanging() || Exhibit.from(item) == null) {
            return false;
        }
        behind = !behind;
        changed();
        return true;
    }

    boolean turn(int steps) {
        turn = Math.floorMod(turn + steps, TURNS);
        changed();
        return true;
    }

    /** Saves it and tells the clients. */
    private void changed() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public SkeletonStandMenu createMenu(int id, Inventory inventory, Player player) {
        return new SkeletonStandMenu(id, inventory, this);
    }

    // ---- saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!item.isEmpty()) {
            tag.put(ITEM_TAG, item.save(registries));
        }
        tag.putBoolean(EMBALMED_TAG, embalmed);
        tag.putString(POSE_TAG, pose.getSerializedName());
        tag.putInt(TURN_TAG, turn);
        tag.putBoolean(BEHIND_TAG, behind);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        item = ItemStack.parseOptional(registries, tag.getCompound(ITEM_TAG));
        embalmed = tag.getBoolean(EMBALMED_TAG);
        pose = POSES.byName(tag.getString(POSE_TAG), StandPose.STANDING);
        turn = Math.floorMod(tag.getInt(TURN_TAG), TURNS);
        behind = tag.getBoolean(BEHIND_TAG);
        Exhibit exhibit = Exhibit.from(item);
        // Commands can write anything, and an update can take a pose or a skeleton away.
        if (exhibit != null) {
            embalmed |= !exhibit.species().hasSkeleton();
            pose = pose.suits(exhibit) ? pose : StandPose.usual(exhibit, false);
        }
        figure = null;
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
