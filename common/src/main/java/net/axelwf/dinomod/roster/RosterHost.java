package net.axelwf.dinomod.roster;

import java.util.List;
import java.util.UUID;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Something that players choose their dinosaurs for, in a {@link RosterMenu}. All of this is for the server. */
public interface RosterHost {
    /** Everyone who is registered here. */
    List<Member> members();

    /** How many it takes. */
    int places();

    /** What the screen says at the top, line by line. */
    List<Component> info();

    /** What a registered one is doing right now. Null when there is nothing to say. */
    @Nullable Component status(DinosaurEntity dinosaur);

    /** Why it cannot take this one, or null if it can. */
    @Nullable Component objection(DinosaurEntity dinosaur);

    /** Whether this one is registered somewhere else, and would leave that. */
    boolean isTakenElsewhere(DinosaurEntity dinosaur);

    /** Whether this player may register and send away the dinosaurs of that owner here. */
    boolean mayManage(ServerPlayer player, UUID owner);

    void register(DinosaurEntity dinosaur);

    void dismiss(UUID dinosaur);

    boolean stillValid(Player player);

    Vec3 center();
}
