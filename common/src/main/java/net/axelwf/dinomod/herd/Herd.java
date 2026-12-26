package net.axelwf.dinomod.herd;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.entity.GrowthStage;
import net.axelwf.dinomod.herd.HerdOrder.Mood;
import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.roster.Member;
import net.axelwf.dinomod.roster.Party;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The dinosaurs that travel and fight with a player, and what they were told. What each of them does about it is in {@link net.axelwf.dinomod.entity.ai.Herding}. */
public final class Herd {
    /** What fits into it. Small ones count 1, medium ones 2 and giants 3. */
    public static final int POINTS = 12;
    /** Whoever is further away than this does not hear its owner, in blocks. */
    public static final double EARSHOT = 64.0;
    private static final String OWNER_TAG = "Owner";
    private static final String MOOD_TAG = "Mood";
    private static final String HOME_TAG = "Home";
    private static final String MEMBERS_TAG = "Members";

    private final Herds herds;
    private final UUID owner;
    private final List<Member> members = new ArrayList<>();
    private Mood mood = Mood.DEFENSIVE;
    /** The station it was last chosen at. */
    private @Nullable GlobalPos home;

    Herd(Herds herds, UUID owner) {
        this.herds = herds;
        this.owner = owner;
    }

    public UUID owner() {
        return owner;
    }

    public List<Member> members() {
        return members;
    }

    public Mood mood() {
        return mood;
    }

    public @Nullable GlobalPos home() {
        return home;
    }

    void setHome(GlobalPos home) {
        if (!home.equals(this.home)) {
            this.home = home;
            herds.changed(this);
        }
    }

    // ---- who is in it

    static int points(EntityType<?> species) {
        DinosaurSpecies known = DinosaurSpecies.of(species);
        return known == null ? DinosaurSpecies.MOST_HERD_POINTS : known.herdPoints();
    }

    /** What is taken. */
    public int points() {
        return members.stream().mapToInt(member -> points(member.species())).sum();
    }

    public boolean contains(UUID dinosaur) {
        return members.stream().anyMatch(member -> member.id().equals(dinosaur));
    }

    /** Why this one cannot join, or null if it can. */
    @Nullable Component objection(DinosaurEntity dinosaur) {
        if (!dinosaur.growth().hasReached(GrowthStage.JUVENILE)) {
            return Component.translatable("work.dinomod.objection.too_young");
        }
        if (dinosaur.isKnockedOut()) {
            return Component.translatable("work.dinomod.objection.knocked_out");
        }
        if (dinosaur.species().isTiny()) {
            return Component.translatable("herd.dinomod.objection.tiny");
        }
        int points = points(dinosaur.getType());
        return points > POINTS - points() ? Component.translatable("herd.dinomod.objection.points", points) : null;
    }

    void add(DinosaurEntity dinosaur) {
        dinosaur.work().leave();
        dinosaur.residing().leave();
        members.add(Member.of(dinosaur));
        herds.changed(this);
        dinosaur.herding().refresh();
    }

    /** Works for one that is not loaded as well. That one finds out by itself. */
    public void remove(UUID dinosaur) {
        if (members.removeIf(member -> member.id().equals(dinosaur))) {
            herds.changed(this);
        }
    }

    /** Remembers what one of them is like now. */
    public void update(DinosaurEntity dinosaur) {
        Member now = Member.of(dinosaur);
        members.replaceAll(member -> {
            if (!member.id().equals(now.id()) || member.equals(now)) {
                return member;
            }
            herds.setDirty();
            return now;
        });
    }

    // ---- orders

    /** @param lookedAt what the player looks at, if the order is about that */
    public void order(ServerPlayer player, HerdOrder order, @Nullable Entity lookedAt) {
        if (order == HerdOrder.MEMBER) {
            toggle(player, lookedAt);
            return;
        }
        if (members.isEmpty()) {
            say(player, "empty");
            return;
        }
        List<DinosaurEntity> listeners = listeners(player);
        if (order.mood() != null) {
            mood = order.mood();
            herds.changed(this);
            if (mood == Mood.PASSIVE) {
                listeners.forEach(dinosaur -> dinosaur.herding().stopFighting());
            }
            whistle(player, order);
            say(player, "mood." + mood.name().toLowerCase(Locale.ROOT));
            return;
        }
        if (listeners.isEmpty()) {
            say(player, "nobody");
            return;
        }
        switch (order) {
            case ATTACK -> {
                if (!(lookedAt instanceof LivingEntity target) || !isFairGame(player, target)) {
                    say(player, "no_target");
                    return;
                }
                listeners.forEach(dinosaur -> dinosaur.herding().attack(target));
                say(player, "attack", listeners.size(), target.getName());
            }
            case FOLLOW -> {
                listeners.forEach(dinosaur -> dinosaur.herding().follow());
                say(player, "follow", listeners.size());
            }
            case STAY -> {
                listeners.forEach(dinosaur -> dinosaur.herding().stay());
                say(player, "stay", listeners.size());
            }
            case HOME -> {
                String problem = problemWithHome(player);
                if (problem != null) {
                    say(player, problem);
                    return;
                }
                listeners.forEach(dinosaur -> dinosaur.herding().goHome());
                say(player, "home", listeners.size());
            }
            default -> throw new IllegalStateException("Not an order for all of them: " + order);
        }
        whistle(player, order);
    }

    /** All of them that hear the player and can do something. The one it rides does what its rider wants anyway. */
    private List<DinosaurEntity> listeners(ServerPlayer player) {
        List<DinosaurEntity> found = new ArrayList<>();
        for (Member member : members) {
            if (player.serverLevel().getEntity(member.id()) instanceof DinosaurEntity dinosaur && dinosaur.isAlive() && dinosaur.isOwnedBy(player)
                && !dinosaur.isKnockedOut() && !dinosaur.isVehicle() && dinosaur.closerThan(player, EARSHOT)) {
                found.add(dinosaur);
            }
        }
        return found;
    }

    /** Never the player, their friends, or anyone's pet of them. */
    static boolean isFairGame(ServerPlayer player, LivingEntity target) {
        if (!target.isAlive() || target == player || target instanceof ArmorStand || !target.closerThan(player, EARSHOT * 1.5)) {
            return false;
        }
        if (target instanceof ServerPlayer other) {
            return player.canHarmPlayer(other) && !Party.shares(player, other.getUUID());
        }
        return !(target instanceof OwnableEntity pet) || pet.getOwnerUUID() == null || !Party.shares(player, pet.getOwnerUUID());
    }

    /** Whether nobody would be sorry for this one. To attack villagers, golems and pets, the herd has to be told so on the wheel. Known on both sides. */
    public static boolean isEnemy(Player player, @Nullable LivingEntity target) {
        return target != null && target.isAlive() && !(target instanceof AbstractVillager) && !(target instanceof AbstractGolem) && !(target instanceof ArmorStand)
            && !(target instanceof OwnableEntity pet && pet.getOwnerUUID() != null) && !player.isAlliedTo(target);
    }

    private @Nullable String problemWithHome(ServerPlayer player) {
        if (home == null) {
            return "no_home";
        }
        if (home.dimension() != player.level().dimension() || !Vec3.atCenterOf(home.pos()).closerThan(player.position(), EARSHOT)) {
            return "home_too_far";
        }
        return player.level().getBlockState(home.pos()).is(ModBlocks.HERD_STATION.get()) ? null : "no_home";
    }

    private void toggle(ServerPlayer player, @Nullable Entity lookedAt) {
        if (!(lookedAt instanceof DinosaurEntity dinosaur) || !dinosaur.isAlive() || !dinosaur.isOwnedBy(player) || !dinosaur.closerThan(player, EARSHOT)) {
            say(player, "not_yours");
            return;
        }
        if (contains(dinosaur.getUUID())) {
            dinosaur.herding().leave();
            say(player, "left", dinosaur.getName(), points(), POINTS);
        } else {
            Component objection = objection(dinosaur);
            if (objection != null) {
                say(player, "refused", dinosaur.getName(), objection);
                return;
            }
            add(dinosaur);
            dinosaur.herding().follow();
            say(player, "joined", dinosaur.getName(), points(), POINTS);
        }
        whistle(player, HerdOrder.MEMBER);
    }

    static void whistle(ServerPlayer player, HerdOrder order) {
        player.level().playSound(null, player, SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1.5F, order.pitch());
    }

    static void say(ServerPlayer player, String message, Object... details) {
        player.displayClientMessage(Component.translatable("herd.dinomod." + message, details), true);
    }

    // ---- saving

    boolean isUntouched() {
        return members.isEmpty() && mood == Mood.DEFENSIVE && home == null;
    }

    CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID(OWNER_TAG, owner);
        tag.putString(MOOD_TAG, mood.name());
        if (home != null) {
            tag.put(HOME_TAG, GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, home).getOrThrow());
        }
        tag.put(MEMBERS_TAG, Member.CODEC.listOf().encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), members).getOrThrow());
        return tag;
    }

    static Herd load(Herds herds, CompoundTag tag, HolderLookup.Provider registries) {
        Herd herd = new Herd(herds, tag.getUUID(OWNER_TAG));
        for (Mood mood : Mood.values()) {
            herd.mood = mood.name().equals(tag.getString(MOOD_TAG)) ? mood : herd.mood;
        }
        herd.home = tag.contains(HOME_TAG) ? GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get(HOME_TAG)).result().orElse(null) : null;
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        Member.CODEC.listOf().parse(ops, tag.get(MEMBERS_TAG)).result().ifPresent(herd.members::addAll);
        return herd;
    }
}
