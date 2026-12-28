package net.axelwf.dinomod.zoo;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.roster.Member;
import net.axelwf.dinomod.roster.Party;
import net.axelwf.dinomod.roster.RosterHost;
import net.axelwf.dinomod.roster.RosterMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Knows who lives in the {@link Pen} or the {@link Tank} behind it. Clients know that as well, for the sign. The dinosaurs do the rest themselves, see {@link net.axelwf.dinomod.entity.Residing}. */
public final class PaddockStationBlockEntity extends BlockEntity implements RosterHost {
    private static final int PLACES = 12;
    private static final int ROWS = 2;
    private static final int INTERVAL = 20;
    private static final int MEASURE_INTERVAL = 200;
    /** How far they may go when nothing closes the pen, in blocks. */
    private static final int[] DISTANCES = {16, 24, 32, 48};
    /** The sign does not have to know every bit that somebody grows. */
    private static final float GROWN = 0.02F;
    private static final String MEMBERS_TAG = "Members";
    private static final String DISTANCE_TAG = "Distance";
    private static final String PEN_TAG = "Pen";

    private final List<Member> members = new ArrayList<>();
    private int distance = DISTANCES[1];
    private @Nullable Pen pen;
    /** The water behind it, if that is what is there, tank or not. */
    private @Nullable Tank tank;
    private long nextMeasure;
    /** Null until somebody looks at it, and again whenever clients hear about the residents. */
    private @Nullable List<List<Component>> board;

    public PaddockStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.PADDOCK_STATION_ENTITY.get(), pos, state);
    }

    /** Null on clients, and until it has been measured. */
    public @Nullable Pen pen() {
        return pen;
    }

    /** The pages of its board, for clients. */
    public List<List<Component>> board() {
        if (board == null) {
            board = PaddockBoard.pages(members);
        }
        return board;
    }

    private void measure() {
        Direction behind = getBlockState().getValue(PaddockStationBlock.FACING).getOpposite();
        BlockPos water = Pen.water((ServerLevel) level, worldPosition, behind);
        if (water != null) {
            Tank body = Tank.look((ServerLevel) level, water);
            // A big one takes a moment. Until then the old one counts.
            nextMeasure = level.getGameTime() + (body == Tank.UNKNOWN ? INTERVAL : MEASURE_INTERVAL);
            if (body != Tank.UNKNOWN) {
                tank = body;
                pen = null;
            }
            return;
        }
        tank = null;
        Pen measured = Pen.measure((ServerLevel) level, worldPosition, behind, distance, pen);
        // While a part of it is not loaded, the old one still counts.
        pen = measured == null ? pen : measured;
        nextMeasure = level.getGameTime() + MEASURE_INTERVAL;
    }

    /** Runs on the server. */
    void tick() {
        long time = level.getGameTime();
        if ((time + worldPosition.hashCode()) % INTERVAL != 0) {
            return;
        }
        if (time >= nextMeasure && (pen == null && tank == null || !members.isEmpty())) {
            measure();
        }
        for (int i = members.size() - 1; i >= 0; i--) {
            Member member = members.get(i);
            DinosaurEntity dinosaur = find(member.id());
            if (dinosaur == null) {
                continue;
            }
            if (!dinosaur.isAlive() || !member.owner().equals(dinosaur.getOwnerUUID()) || !dinosaur.residing().isAt(this)) {
                members.remove(i);
                changed();
                continue;
            }
            Member now = Member.of(dinosaur);
            if (!isSame(member, now)) {
                members.set(i, now);
                changed();
            }
        }
    }

    private static boolean isSame(Member before, Member now) {
        return before.name().equals(now.name()) && before.colors().equals(now.colors()) && before.female() == now.female() && before.carrying() == now.carrying()
            && Math.abs(before.grown() - now.grown()) < GROWN && (now.grown() < 1.0F || before.grown() == 1.0F);
    }

    /** Saves it and tells the clients. */
    private void changed() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    private @Nullable DinosaurEntity find(UUID id) {
        return ((ServerLevel) level).getEntity(id) instanceof DinosaurEntity dinosaur ? dinosaur : null;
    }

    public boolean houses(DinosaurEntity dinosaur) {
        return members.stream().anyMatch(member -> member.id().equals(dinosaur.getUUID()));
    }

    /** Forgets about it, when it has left by itself. */
    public void forget(DinosaurEntity dinosaur) {
        if (members.removeIf(member -> member.id().equals(dinosaur.getUUID()))) {
            changed();
        }
    }

    void dismissAll() {
        List.copyOf(members).forEach(member -> dismiss(member.id()));
    }

    /** Lets a player choose, and shows them where the fence is open. */
    void open(ServerPlayer player) {
        measure();
        if (pen != null && pen.hole() != null) {
            Vec3 hole = Vec3.atCenterOf(pen.hole());
            player.serverLevel().sendParticles(player, ParticleTypes.END_ROD, true, hole.x, hole.y + 0.5, hole.z, 40, 0.2, 1.0, 0.2, 0.01);
        }
        RosterMenu.open(player, this, getBlockState().getBlock().getName());
    }

    /** The next one, for a pen that is not closed. If it was, that is forgotten. */
    void changeDistance(Player player) {
        int next = 0;
        while (next < DISTANCES.length - 1 && DISTANCES[next] <= distance) {
            next++;
        }
        distance = distance >= DISTANCES[DISTANCES.length - 1] ? DISTANCES[0] : DISTANCES[next];
        pen = null;
        measure();
        setChanged();
        player.displayClientMessage(Component.translatable("zoo.dinomod.distance", distance), true);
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
    public int rows() {
        return ROWS;
    }

    /** Two lines, more do not fit on the screen. */
    private List<Component> tankInfo(Tank tank) {
        Component measures = Component.translatable("zoo.dinomod.tank.size", tank.width(), tank.length(), tank.depth(), tank.size());
        if (tank.state() != Tank.State.TANK) {
            return List.of(Component.translatable("zoo.dinomod.tank." + tank.state().name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.RED),
                measures.copy().withStyle(ChatFormatting.DARK_GRAY));
        }
        List<DinosaurEntity> cramped = members.stream().map(member -> find(member.id())).filter(dinosaur -> dinosaur != null && !tank.hasRoomFor(dinosaur)).toList();
        if (!cramped.isEmpty()) {
            return List.of(measures.copy().withStyle(ChatFormatting.DARK_GREEN), Component.translatable("zoo.dinomod.tank.small_for" + (cramped.size() == 1 ? "" : ".many"),
                cramped.getFirst().getName(), cramped.size() - 1).withStyle(ChatFormatting.RED));
        }
        long wild = ((DinosaurTracker) level).dinomod$dinosaurs().stream()
            .filter(dinosaur -> !dinosaur.isTame() && dinosaur.isAlive() && dinosaur.diving().isAquatic() && tank.contains(dinosaur.diving().center())).count();
        return List.of(measures.copy().withStyle(ChatFormatting.DARK_GREEN), Component.translatable("zoo.dinomod.tank.wild", wild).withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public List<Component> info() {
        if (tank != null) {
            return tankInfo(tank);
        }
        if (pen == null) {
            return List.of(Component.translatable("zoo.dinomod.pen.none").withStyle(ChatFormatting.RED));
        }
        if (pen.isClosed()) {
            return List.of(Component.translatable("zoo.dinomod.pen.closed", pen.size()).withStyle(ChatFormatting.DARK_GREEN),
                Component.translatable("zoo.dinomod.troughs", pen.troughs().size()).withStyle(pen.troughs().isEmpty() ? ChatFormatting.RED : ChatFormatting.DARK_GRAY));
        }
        BlockPos hole = pen.hole();
        if (hole == null) {
            return List.of(Component.translatable("zoo.dinomod.pen.open").withStyle(ChatFormatting.DARK_GRAY), Component.translatable("zoo.dinomod.pen.distance", distance));
        }
        return List.of(Component.translatable("zoo.dinomod.pen." + (pen.isTooLow() ? "low" : "hole"), hole.getX(), hole.getY(), hole.getZ()).withStyle(ChatFormatting.RED),
            pen.isTooLow() ? Component.translatable("zoo.dinomod.pen.height") : pen.isFenced() ? Component.translatable("zoo.dinomod.pen.give_up")
                : Component.translatable("zoo.dinomod.pen.distance", distance));
    }

    @Override
    public @Nullable Component status(DinosaurEntity dinosaur) {
        String doing = dinosaur.isKnockedOut() ? "asleep" : dinosaur.isOrderedToSit() ? "staying"
            : tank != null ? !tank.contains(dinosaur.diving().center()) ? "elsewhere" : dinosaur.food().isWeak() ? "hungry" : !tank.hasRoomFor(dinosaur) ? "cramped" : "home"
            : pen == null || !pen.contains(dinosaur.position()) ? "outside" : dinosaur.food().isWeak() ? "hungry" : !pen.hasRoomFor(dinosaur) ? "cramped" : "home";
        return Component.translatable("zoo.dinomod.status." + doing);
    }

    @Override
    public @Nullable Component objection(DinosaurEntity dinosaur) {
        if (dinosaur.isKnockedOut()) {
            return Component.translatable("work.dinomod.objection.knocked_out");
        }
        if (tank != null) {
            String why = !dinosaur.diving().isAquatic() ? "land" : tank.state() != Tank.State.TANK ? "no_tank" : tank.contains(dinosaur.diving().center()) ? null : "not_in_tank";
            return why == null ? null : Component.translatable("zoo.dinomod.objection." + why);
        }
        if (dinosaur.species().isTiny()) {
            return Component.translatable("zoo.dinomod.objection.tiny");
        }
        return dinosaur.diving().isAquatic() ? Component.translatable("zoo.dinomod.objection.water") : pen == null ? Component.translatable("zoo.dinomod.pen.none") : null;
    }

    @Override
    public @Nullable Component duty(DinosaurEntity dinosaur) {
        String duty = dinosaur.herding().isMember() ? "herd" : dinosaur.work().isEmployed() ? "works" : dinosaur.residing().isResident() ? "paddock" : null;
        return duty == null ? null : Component.translatable("container.dinomod.roster." + duty);
    }

    /** Teammates share their zoo. */
    @Override
    public boolean mayManage(ServerPlayer player, UUID owner) {
        return Party.shares(player, owner);
    }

    @Override
    public void register(DinosaurEntity dinosaur) {
        dinosaur.residing().moveIn(this);
        members.add(Member.of(dinosaur));
        changed();
    }

    @Override
    public void dismiss(UUID id) {
        members.removeIf(member -> member.id().equals(id));
        changed();
        DinosaurEntity dinosaur = find(id);
        // One that is not loaded finds out by itself.
        if (dinosaur != null && dinosaur.residing().isAt(this)) {
            dinosaur.residing().leave();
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
        tag.putInt(DISTANCE_TAG, distance);
        // A closed one is measured again in no time, but not where it was closed before.
        if (pen != null && pen.isFenced() && !pen.isClosed()) {
            tag.put(PEN_TAG, pen.save());
        }
        tag.put(MEMBERS_TAG, Member.CODEC.listOf().encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), members).getOrThrow());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        distance = tag.contains(DISTANCE_TAG) ? tag.getInt(DISTANCE_TAG) : distance;
        pen = tag.contains(PEN_TAG) ? Pen.load(tag.getCompound(PEN_TAG)) : pen;
        members.clear();
        Member.CODEC.listOf().parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get(MEMBERS_TAG)).result().ifPresent(members::addAll);
        board = null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        tag.remove(PEN_TAG);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
