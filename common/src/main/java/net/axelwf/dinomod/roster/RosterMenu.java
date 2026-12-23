package net.axelwf.dinomod.roster;

import dev.architectury.networking.NetworkManager;
import dev.architectury.registry.menu.MenuRegistry;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.axelwf.dinomod.network.RosterViewPayload;
import net.axelwf.dinomod.registry.ModMenus;
import net.axelwf.dinomod.roster.RosterView.Access;
import net.axelwf.dinomod.roster.RosterView.Entry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Chooses dinosaurs for a {@link RosterHost}. It has no slots, the server sends a new {@link RosterView} whenever something changes. */
public final class RosterMenu extends AbstractContainerMenu {
    /** Whoever is further away than this from the host is not in the list. */
    private static final double DISTANCE = 48.0;
    private static final int LOOK_INTERVAL = 10;

    /** Null on the client. */
    private final @Nullable RosterHost host;
    private final @Nullable ServerPlayer player;
    private RosterView view = RosterView.EMPTY;
    private int nextLook;

    public RosterMenu(int id, Inventory inventory) {
        this(id, null, null);
    }

    private RosterMenu(int id, @Nullable ServerPlayer player, @Nullable RosterHost host) {
        super(ModMenus.ROSTER.get(), id);
        this.player = player;
        this.host = host;
    }

    public static void open(ServerPlayer player, RosterHost host, Component title) {
        MenuRegistry.openMenu(player, new SimpleMenuProvider((id, inventory, user) -> new RosterMenu(id, player, host), title));
    }

    public RosterView view() {
        return view;
    }

    /** Runs on the client. */
    public void show(RosterView view) {
        this.view = view;
    }

    /** Vanilla calls this in every tick while it is open. */
    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (host != null && --nextLook <= 0) {
            nextLook = LOOK_INTERVAL;
            RosterView now = look();
            if (!now.equals(view)) {
                view = now;
                NetworkManager.sendToPlayer(player, new RosterViewPayload(containerId, now));
            }
        }
    }

    private RosterView look() {
        List<Member> members = host.members();
        List<Entry> others = around().filter(dinosaur -> !isMember(dinosaur.getUUID())).map(this::candidate)
            .sorted(Comparator.comparing(Entry::access).thenComparingInt(Entry::distance)).toList();
        return new RosterView(host.info(), host.places(), members.stream().map(this::member).toList(), others);
    }

    /** All tame dinosaurs close enough that this player may move. */
    private Stream<DinosaurEntity> around() {
        return ((DinosaurTracker) player.serverLevel()).dinomod$dinosaurs().stream().filter(this::isInReach);
    }

    private boolean isInReach(DinosaurEntity dinosaur) {
        return dinosaur.isAlive() && !dinosaur.isRemoved() && dinosaur.isTame() && dinosaur.getOwnerUUID() != null
            && dinosaur.position().closerThan(host.center(), DISTANCE) && host.mayManage(player, dinosaur.getOwnerUUID());
    }

    private boolean isMember(UUID id) {
        return host.members().stream().anyMatch(member -> member.id().equals(id));
    }

    private Entry candidate(DinosaurEntity dinosaur) {
        Component objection = host.objection(dinosaur);
        if (objection == null && host.members().size() >= host.places()) {
            objection = Component.translatable("container.dinomod.roster.full");
        }
        boolean taken = objection == null && host.isTakenElsewhere(dinosaur);
        Optional<Component> note = taken ? Optional.of(Component.translatable("container.dinomod.roster.taken")) : Optional.ofNullable(objection);
        return entry(dinosaur, note, objection != null ? Access.NONE : taken ? Access.TAKEN : Access.FREE);
    }

    private Entry member(Member member) {
        Access access = host.mayManage(player, member.owner()) ? Access.FREE : Access.NONE;
        if (player.serverLevel().getEntity(member.id()) instanceof DinosaurEntity dinosaur) {
            return entry(dinosaur, Optional.ofNullable(host.status(dinosaur)), access);
        }
        return new Entry(member, Entry.UNKNOWN, Entry.UNKNOWN, Optional.of(Component.translatable("container.dinomod.roster.away")), access);
    }

    private Entry entry(DinosaurEntity dinosaur, Optional<Component> note, Access access) {
        return new Entry(Member.of(dinosaur), Math.round(100.0F * dinosaur.getHealth() / dinosaur.getMaxHealth()) / 100.0F,
            (int) Math.round(dinosaur.position().distanceTo(host.center())), note, access);
    }

    /** Registers a dinosaur or sends it away. Runs on the server. */
    public void move(UUID id, boolean in) {
        if (host == null || !stillValid(player)) {
            return;
        }
        if (in) {
            if (!isMember(id) && host.members().size() < host.places() && player.serverLevel().getEntity(id) instanceof DinosaurEntity dinosaur
                && isInReach(dinosaur) && host.objection(dinosaur) == null) {
                host.register(dinosaur);
            }
        } else if (host.members().stream().anyMatch(member -> member.id().equals(id) && host.mayManage(player, member.owner()))) {
            host.dismiss(id);
        }
        nextLook = 0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return host == null || host.stillValid(player);
    }
}
