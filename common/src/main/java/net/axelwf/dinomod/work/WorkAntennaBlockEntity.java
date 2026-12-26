package net.axelwf.dinomod.work;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.GrowthStage;
import net.axelwf.dinomod.platform.ItemStorages;
import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.roster.Member;
import net.axelwf.dinomod.roster.Party;
import net.axelwf.dinomod.roster.RosterHost;
import net.axelwf.dinomod.work.WorkAntennaBlock.Light;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Knows who works here, and which ground around has been dug up already. The dinosaurs do the rest themselves, see {@link net.axelwf.dinomod.entity.ai.WorkGoal}. */
public final class WorkAntennaBlockEntity extends BlockEntity implements RosterHost {
    /** How far from here they work, in blocks. */
    public static final int RANGE = 24;
    private static final int PLACES = 4;
    private static final int INTERVAL = 20;
    /** Ground is dug up in squares this wide, and has something in it again after that long. */
    private static final int PATCH = 5;
    private static final int PATCH_REST = 10 * 60 * 20;
    private static final String MEMBERS_TAG = "Members";

    private final List<Member> members = new ArrayList<>();
    /** When each patch has something in it again. Not saved, that is not worth it. */
    private final Long2LongOpenHashMap dugUp = new Long2LongOpenHashMap();
    private final Pits pits = new Pits(this);
    private boolean full;

    public WorkAntennaBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.WORK_ANTENNA_ENTITY.get(), pos, state);
    }

    /** What it sticks to. */
    public BlockPos container() {
        return WorkAntennaBlock.container(worldPosition, getBlockState());
    }

    /** Puts these into the container, and returns what does not fit. */
    public ItemStack store(ItemStack stack) {
        ItemStack left = ItemStorages.insert(level, container(), getBlockState().getValue(WorkAntennaBlock.FACING), stack);
        full = !left.isEmpty();
        return left;
    }

    public boolean hasSomethingAt(BlockPos ground) {
        return level.getGameTime() >= dugUp.get(patch(ground));
    }

    public void digUp(BlockPos ground) {
        dugUp.put(patch(ground), level.getGameTime() + PATCH_REST);
    }

    /** Where those who bring stone dig for it. */
    public Pits pits() {
        return pits;
    }

    private static long patch(BlockPos pos) {
        return ChunkPos.asLong(Math.floorDiv(pos.getX(), PATCH), Math.floorDiv(pos.getZ(), PATCH));
    }

    /** Runs on the server. */
    void tick() {
        long time = level.getGameTime();
        if ((time + worldPosition.hashCode()) % INTERVAL != 0) {
            return;
        }
        dugUp.values().removeIf(ready -> ready <= time);
        boolean working = false;
        for (int i = members.size() - 1; i >= 0; i--) {
            Member member = members.get(i);
            DinosaurEntity dinosaur = find(member.id());
            if (dinosaur == null) {
                continue;
            }
            if (!dinosaur.isAlive() || !member.owner().equals(dinosaur.getOwnerUUID()) || !dinosaur.work().isAt(this)) {
                members.remove(i);
                setChanged();
                continue;
            }
            Member now = Member.of(dinosaur);
            if (!now.equals(member)) {
                members.set(i, now);
                setChanged();
            }
            working |= dinosaur.work().isReady();
        }
        full &= !members.isEmpty();
        Light light = full ? Light.FULL : working ? Light.WORKING : Light.IDLE;
        if (getBlockState().getValue(WorkAntennaBlock.LIGHT) != light) {
            level.setBlock(worldPosition, getBlockState().setValue(WorkAntennaBlock.LIGHT, light), Block.UPDATE_CLIENTS);
        }
    }

    private @Nullable DinosaurEntity find(UUID id) {
        return ((ServerLevel) level).getEntity(id) instanceof DinosaurEntity dinosaur ? dinosaur : null;
    }

    public boolean employs(DinosaurEntity dinosaur) {
        return members.stream().anyMatch(member -> member.id().equals(dinosaur.getUUID()));
    }

    /** Forgets about it, when it has left by itself. */
    public void forget(DinosaurEntity dinosaur) {
        if (members.removeIf(member -> member.id().equals(dinosaur.getUUID()))) {
            setChanged();
        }
    }

    void dismissAll() {
        List.copyOf(members).forEach(member -> dismiss(member.id()));
    }

    // ---- choosing dinosaurs

    @Override
    public List<Member> members() {
        return members;
    }

    @Override
    public int places() {
        return PLACES;
    }

    @Override
    public List<Component> info() {
        Light light = getBlockState().getValue(WorkAntennaBlock.LIGHT);
        ChatFormatting color = light == Light.FULL ? ChatFormatting.RED : light == Light.WORKING ? ChatFormatting.DARK_GREEN : ChatFormatting.DARK_GRAY;
        int percent = Mth.floor(100.0F * ItemStorages.fullness(level, container(), getBlockState().getValue(WorkAntennaBlock.FACING)));
        return List.of(Component.translatable("work.dinomod.light." + light.getSerializedName()).withStyle(color),
            Component.translatable("work.dinomod.container", level.getBlockState(container()).getBlock().getName(), percent));
    }

    @Override
    public @Nullable Component status(DinosaurEntity dinosaur) {
        return dinosaur.work().status();
    }

    @Override
    public @Nullable Component objection(DinosaurEntity dinosaur) {
        String reason = dinosaur.job() == null ? "no_job" : !dinosaur.growth().hasReached(GrowthStage.JUVENILE) ? "too_young" : dinosaur.isKnockedOut() ? "knocked_out" : null;
        return reason == null ? null : Component.translatable("work.dinomod.objection." + reason);
    }

    @Override
    public @Nullable Component duty(DinosaurEntity dinosaur) {
        String duty = dinosaur.herding().isMember() ? "herd" : dinosaur.work().isEmployed() && !dinosaur.work().isAt(this) ? "works" : dinosaur.residing().isResident() ? "paddock" : null;
        return duty == null ? null : Component.translatable("container.dinomod.roster." + duty);
    }

    /** Teammates share their workers. */
    @Override
    public boolean mayManage(ServerPlayer player, UUID owner) {
        return Party.shares(player, owner);
    }

    @Override
    public void register(DinosaurEntity dinosaur) {
        dinosaur.work().start(this);
        members.add(Member.of(dinosaur));
        setChanged();
    }

    @Override
    public void dismiss(UUID id) {
        members.removeIf(member -> member.id().equals(id));
        setChanged();
        DinosaurEntity dinosaur = find(id);
        // One that is not loaded finds out by itself.
        if (dinosaur != null && dinosaur.work().isAt(this)) {
            dinosaur.work().leave();
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public Vec3 center() {
        return Vec3.atCenterOf(worldPosition);
    }

    // ---- saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        pits.save(tag);
        tag.put(MEMBERS_TAG, Member.CODEC.listOf().encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), members).getOrThrow());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        pits.load(tag);
        members.clear();
        Member.CODEC.listOf().parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get(MEMBERS_TAG)).result().ifPresent(members::addAll);
    }
}
