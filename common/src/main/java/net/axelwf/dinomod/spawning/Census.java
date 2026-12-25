package net.axelwf.dinomod.spawning;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.axelwf.dinomod.config.DinoModConfig;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

/** The wild dinosaurs around a player, without the families of nests. Players who are close to each other have the same ones around them, so they share the room as well. */
public final class Census {
    /** How far that goes, in blocks. Height does not matter. It covers all that is loaded, or herds would walk out of it, make room for others, and come back. */
    static final double AREA = 192.0;
    /** How many whole groups of the same kind there may be. More, and the rare ones would pile up where nobody else lives. */
    private static final int GROUPS = 3;

    private final Object2IntMap<EntityType<?>> counts = new Object2IntOpenHashMap<>();
    private final Map<SpawnRule.Realm, Float> points = new EnumMap<>(SpawnRule.Realm.class);

    private Census() {
    }

    public static Census around(ServerLevel level, Vec3 place) {
        Census census = new Census();
        for (DinosaurEntity dinosaur : ((DinosaurTracker) level).dinomod$dinosaurs()) {
            if (dinosaur.isAlive() && !dinosaur.isTame() && !dinosaur.nesting().hasHome() && dinosaur.position().subtract(place).horizontalDistanceSqr() < AREA * AREA) {
                census.counts.mergeInt(dinosaur.getType(), 1, Integer::sum);
            }
        }
        // Some species have several rules, but everybody takes room only once.
        Set<EntityType<?>> counted = new HashSet<>();
        for (SpawnRule rule : SpawnRules.all()) {
            if (counted.add(rule.species())) {
                census.points.merge(rule.realm(), rule.points() * census.counts.getInt(rule.species()), Float::sum);
            }
        }
        return census;
    }

    /** What the config makes of it. */
    private static float room(SpawnRule.Realm realm) {
        return realm.room() * DinoModConfig.get().world().dinosaurs();
    }

    /** How much of the room is taken. */
    float share(SpawnRule.Realm realm) {
        return points.getOrDefault(realm, 0.0F) / room(realm);
    }

    /** How many more of them may come. */
    int roomFor(SpawnRule rule) {
        return (int) ((room(rule.realm()) - points.getOrDefault(rule.realm(), 0.0F)) / rule.points());
    }

    /** Whether another group may come. In caves there is rock between them, so a few of them somewhere do not mean that anybody ever meets one. */
    boolean hasRoomFor(SpawnRule rule) {
        boolean another = rule.realm() == SpawnRule.Realm.CAVES || counts.getInt(rule.species()) < rule.group().min() * Math.max(GROUPS * DinoModConfig.get().world().dinosaurs(), 1.0F);
        return another && roomFor(rule) >= rule.group().min();
    }

    /** For commands. */
    @Override
    public String toString() {
        String rooms = List.of(SpawnRule.Realm.values()).stream()
            .map(realm -> String.format("%s %.0f/%.0f", realm.getSerializedName(), points.getOrDefault(realm, 0.0F), room(realm))).collect(Collectors.joining(", "));
        String animals = counts.object2IntEntrySet().stream().map(count -> count.getIntValue() + " " + count.getKey().toShortString()).sorted().collect(Collectors.joining(", "));
        return animals.isEmpty() ? rooms : rooms + ": " + animals;
    }
}
