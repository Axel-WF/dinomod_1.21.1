package net.axelwf.dinomod.herd;

import java.util.List;
import java.util.UUID;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.roster.Member;
import net.axelwf.dinomod.roster.RosterHost;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** One player choosing their herd at a station. Several can do that at once, each sees their own. */
record HerdDesk(ServerPlayer player, Herd herd, BlockPos station) implements RosterHost {
    /** How much further away than when they opened it players may go, in blocks. */
    private static final double REACH = 4.0;
    private static final int ROWS = 2;

    @Override
    public List<Member> members() {
        return herd.members();
    }

    /** As many as would fit if the rest were small. */
    @Override
    public int places() {
        return herd.members().size() + Herd.POINTS - herd.points();
    }

    @Override
    public int rows() {
        return ROWS;
    }

    @Override
    public List<Component> info() {
        return List.of(Component.translatable("herd.dinomod.points", herd.points(), Herd.POINTS), Component.translatable("herd.dinomod.sizes"));
    }

    @Override
    public @Nullable Component status(DinosaurEntity dinosaur) {
        return dinosaur.herding().status();
    }

    @Override
    public @Nullable Component objection(DinosaurEntity dinosaur) {
        return herd.objection(dinosaur);
    }

    @Override
    public @Nullable Component duty(DinosaurEntity dinosaur) {
        String duty = dinosaur.work().isEmployed() ? "works" : dinosaur.residing().isResident() ? "paddock" : null;
        return duty == null ? null : Component.translatable("container.dinomod.roster." + duty);
    }

    /** Everyone leads their own. */
    @Override
    public boolean mayManage(ServerPlayer player, UUID owner) {
        return player.getUUID().equals(owner);
    }

    @Override
    public void register(DinosaurEntity dinosaur) {
        herd.add(dinosaur);
        dinosaur.herding().follow();
    }

    @Override
    public void dismiss(UUID id) {
        if (player.serverLevel().getEntity(id) instanceof DinosaurEntity dinosaur) {
            dinosaur.herding().leave();
        }
        herd.remove(id);
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().getBlockState(station).is(ModBlocks.HERD_STATION.get()) && player.canInteractWithBlock(station, REACH);
    }

    @Override
    public Vec3 center() {
        return Vec3.atCenterOf(station);
    }
}
