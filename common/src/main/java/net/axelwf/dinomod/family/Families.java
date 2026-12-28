package net.axelwf.dinomod.family;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.egg.EggBlockEntity;
import net.axelwf.dinomod.egg.EggCare;
import net.axelwf.dinomod.nest.NestBlockEntity;
import net.axelwf.dinomod.registry.ModComponents;
import net.axelwf.dinomod.roster.Owned;
import net.axelwf.dinomod.roster.OwnedDinosaurs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/** Puts the {@link Family} together out of the dinosaurs of a player, of what those remember, and of the eggs around him. Runs on the server when somebody looks at it. */
public final class Families {
    /** How far around the player it looks for eggs, in chunks. */
    private static final int EGG_REACH = 6;
    /** Nobody has more young ones than fit into one packet. */
    private static final int MOST_CHILDREN = 60;

    /** Where to go from the family one looks at. */
    public enum Way {
        /** To the one where it is a child, or to its own one if nobody knows its parents. */
        TO,
        /** To the one where it is a parent, and then to the next one of those. */
        DOWN,
        NEXT,
        PREVIOUS,
        /** The same again, because time goes by. */
        STAY
    }

    /** Somebody who is not known is nothing. */
    private record Pair(Optional<UUID> father, Optional<UUID> mother) {
        private static Pair of(Origin origin) {
            return new Pair(origin.fatherId(), origin.motherId());
        }

        private boolean contains(UUID id) {
            return father.filter(id::equals).isPresent() || mother.filter(id::equals).isPresent();
        }
    }

    /** What a pair has, and what its young ones remember of it. */
    private static final class Litter {
        private final List<Owned> children = new ArrayList<>();
        private final List<Unborn> unborn = new ArrayList<>();
        private EntityType<?> species;
        private Optional<Relative> father = Optional.empty();
        private Optional<Relative> mother = Optional.empty();

        private void remember(EntityType<?> species, Origin origin) {
            this.species = species;
            father = origin.father().or(() -> father);
            mother = origin.mother().or(() -> mother);
        }

        private int best() {
            return children.stream().mapToInt(Owned::level).max().orElse(0);
        }
    }

    private final Map<UUID, Owned> owned = new HashMap<>();
    private final Map<Pair, Litter> litters = new LinkedHashMap<>();
    /** The pairs in the order in which one looks at them. */
    private final List<Pair> order;

    private Families(ServerPlayer player) {
        OwnedDinosaurs all = OwnedDinosaurs.of(player.server);
        all.refresh(player.server, player.getUUID());
        all.of(player.getUUID()).forEach(one -> owned.put(one.id(), one));
        for (Owned one : owned.values()) {
            one.origin().ifPresent(origin -> {
                Litter litter = litter(Pair.of(origin));
                litter.remember(one.member().species(), origin);
                litter.children.add(one);
            });
            one.expected().ifPresent(expected -> {
                Litter litter = litter(new Pair(expected.father(), Optional.of(one.id())));
                litter.species = one.member().species();
                litter.unborn.add(new Unborn(Unborn.Place.MOTHER, expected.count(), expected.colors(), expected.progress(), expected.minutes()));
            });
        }
        findEggs(player);
        litters.values().forEach(litter -> litter.children.sort(Comparator.comparingInt(Owned::level).reversed().thenComparing(Owned::id)));
        order = litters.entrySet().stream().sorted(Comparator.<Map.Entry<Pair, Litter>, String>comparing(litter -> EntityType.getKey(litter.getValue().species).getPath())
            .thenComparing(litter -> -litter.getValue().best())).map(Map.Entry::getKey).toList();
    }

    private Litter litter(Pair pair) {
        return litters.computeIfAbsent(pair, id -> new Litter());
    }

    // ---- eggs

    private void findEggs(ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            add(DinosaurEgg.from(stack), stack, Unborn.Place.BAG);
        }
        ChunkPos middle = player.chunkPosition();
        ChunkPos.rangeClosed(middle, EGG_REACH).forEach(place -> {
            LevelChunk chunk = player.serverLevel().getChunkSource().getChunkNow(place.x, place.z);
            if (chunk == null) {
                return;
            }
            for (BlockEntity block : chunk.getBlockEntities().values()) {
                if (block instanceof EggBlockEntity egg && egg.egg() != null) {
                    add(egg.egg(), new Unborn(Unborn.Place.EGG, 1, egg.egg().colors(), egg.progress(), egg.minutesLeft()));
                } else if (block instanceof NestBlockEntity nest) {
                    for (int spot = 0; spot < NestBlockEntity.MOST_EGGS; spot++) {
                        add(nest.egg(spot), ItemStack.EMPTY, Unborn.Place.NEST);
                    }
                }
            }
        });
    }

    private void add(@Nullable DinosaurEgg egg, ItemStack stack, Unborn.Place place) {
        if (egg != null) {
            EggCare care = stack.get(ModComponents.EGG_CARE.get());
            add(egg, new Unborn(place, 1, egg.colors(), care == null ? 0.0F : Math.min(care.age() / egg.traits().hatchMinutes(), 1.0F), 0));
        }
    }

    /** Only those with a parent that belongs to him, or that already have a brother or sister. */
    private void add(DinosaurEgg egg, Unborn unborn) {
        egg.origin().ifPresent(origin -> {
            Pair pair = Pair.of(origin);
            if (litters.containsKey(pair) || Stream.of(pair.father, pair.mother).flatMap(Optional::stream).anyMatch(owned::containsKey)) {
                Litter litter = litter(pair);
                litter.remember(egg.species(), origin);
                litter.unborn.add(unborn);
            }
        });
    }

    // ---- choosing one

    /**
     * Nothing if this player has no dinosaurs.
     *
     * @param animal somebody in the family, or nobody in particular
     * @param number of the family one looks at now, see {@link Family#number}
     */
    public static Optional<Family> find(ServerPlayer player, Optional<UUID> animal, Way way, int number) {
        Families all = new Families(player);
        return all.owned.isEmpty() ? Optional.empty() : Optional.of(all.find(animal, way, number));
    }

    private Family find(Optional<UUID> animal, Way way, int number) {
        if (way == Way.STAY && number > 0 && number <= order.size()) {
            return family(number - 1, animal);
        }
        if (way == Way.NEXT || way == Way.PREVIOUS) {
            if (!order.isEmpty()) {
                return family(Math.floorMod(number - 1 + (way == Way.NEXT ? 1 : -1), order.size()), Optional.empty());
            }
        } else if (animal.isPresent()) {
            UUID id = animal.get();
            Owned one = owned.get(id);
            Optional<Origin> origin = one == null ? Optional.empty() : one.origin();
            if (way == Way.TO && origin.isPresent()) {
                return family(order.indexOf(Pair.of(origin.get())), animal);
            }
            for (int i = 0; i < order.size(); i++) {
                int next = Math.floorMod(number + i, order.size());
                if (order.get(next).contains(id)) {
                    return family(next, animal);
                }
            }
            if (one != null) {
                return alone(one);
            }
        }
        return order.isEmpty() ? alone(owned.values().stream().max(Comparator.comparingInt(Owned::level)).orElseThrow())
            : family(order.stream().max(Comparator.comparingInt(pair -> litters.get(pair).best())).map(order::indexOf).orElse(0), Optional.empty());
    }

    private Family alone(Owned one) {
        return new Family(one.member().species(), one.id(), Optional.empty(), Optional.empty(), List.of(one.relative().alone()), List.of(), Set.of(one.id()), Set.of(), 0, order.size());
    }

    /** @param chosen nobody for the best of its young ones */
    private Family family(int index, Optional<UUID> chosen) {
        Pair pair = order.get(index);
        Litter litter = litters.get(pair);
        Optional<Relative> father = pair.father.flatMap(id -> parent(id, litter.father));
        Optional<Relative> mother = pair.mother.flatMap(id -> parent(id, litter.mother));
        List<Relative> children = new ArrayList<>(litter.children.stream().limit(MOST_CHILDREN).map(child -> child.relative().alone()).toList());
        UUID who = chosen.orElseGet(() -> children.isEmpty() ? pair.mother.or(pair::father).orElseThrow() : children.getFirst().id());
        litter.children.stream().skip(MOST_CHILDREN).filter(child -> child.id().equals(who)).forEach(child -> children.add(child.relative().alone()));
        Set<UUID> all = new HashSet<>();
        children.forEach(child -> all.add(child.id()));
        Stream.of(father, mother).flatMap(Optional::stream).forEach(parent -> {
            all.add(parent.id());
            parent.origin().ifPresent(origin -> Stream.of(origin.fatherId(), origin.motherId()).flatMap(Optional::stream).forEach(all::add));
        });
        Set<UUID> here = new HashSet<>(all);
        here.retainAll(owned.keySet());
        Set<UUID> parents = new HashSet<>(all);
        parents.removeIf(id -> order.stream().noneMatch(other -> !other.equals(pair) && other.contains(id)));
        return new Family(litter.species, who, father, mother, children, List.copyOf(litter.unborn), here, parents, index + 1, order.size());
    }

    /** As it is now if it still lives here, or as its young ones remember it. */
    private Optional<Relative> parent(UUID id, Optional<Relative> remembered) {
        UnaryOperator<Relative> now = relative -> owned.containsKey(relative.id()) ? owned.get(relative.id()).relative() : relative;
        return Optional.ofNullable(owned.get(id)).map(Owned::relative).or(() -> remembered).map(relative -> relative.renewed(parent -> now.apply(parent).alone()));
    }
}
