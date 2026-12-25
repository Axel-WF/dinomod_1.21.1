package net.axelwf.dinomod.spawning;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import net.axelwf.dinomod.config.DinoModConfig;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The wild dinosaurs around a player, with the families of nests. Players who are close to each other have the same ones around them, so they share the room as well. */
public final class Census {
    /** How far that goes, in blocks. Height does not matter. It covers all that is loaded, or herds would walk out of it, make room for others, and come back. */
    static final double AREA = 192.0;

    /** So much further away than its {@link SpawnRule.Realm#surroundings} nobody notices that one leaves, in blocks. */
    private static final double UNNOTICED = 32.0;
    /** Room in the water compared to that on land, where more species live. */
    private static final float WATER_ROOM = 0.5F;

    private final Object2IntMap<EntityType<?>> counts = new Object2IntOpenHashMap<>();
    /** The same by rule, because some species live above the ground as well as in caves. */
    private final Object2IntMap<SpawnRule> residents = new Object2IntOpenHashMap<>();
    private final Object2IntMap<SpawnRule.Realm> onLand = new Object2IntOpenHashMap<>();
    private final Object2IntMap<SpawnRule.Realm> inWater = new Object2IntOpenHashMap<>();
    private final Object2IntMap<SpawnRule.Realm> near = new Object2IntOpenHashMap<>();

    private Census() {
    }

    public static Census around(ServerLevel level, Vec3 place) {
        Census census = new Census();
        for (DinosaurEntity dinosaur : ((DinosaurTracker) level).dinomod$dinosaurs()) {
            if (dinosaur.isAlive() && !dinosaur.isTame() && dinosaur.position().subtract(place).horizontalDistanceSqr() < AREA * AREA) {
                census.counts.mergeInt(dinosaur.getType(), 1, Integer::sum);
                SpawnRule home = home(level, dinosaur);
                if (home != null) {
                    census.residents.mergeInt(home, 1, Integer::sum);
                    census.sizes(home.place()).mergeInt(home.realm(), 1, Integer::sum);
                    if (dinosaur.position().subtract(place).horizontalDistance() < home.realm().surroundings()) {
                        census.near.mergeInt(home.realm(), 1, Integer::sum);
                    }
                }
            }
        }
        return census;
    }

    /** The rule it takes room from, or null if its species has none. */
    private static @Nullable SpawnRule home(ServerLevel level, DinosaurEntity dinosaur) {
        List<SpawnRule> rules = SpawnRules.of(dinosaur.getType());
        if (rules.size() < 2) {
            return rules.isEmpty() ? null : rules.getFirst();
        }
        return home(rules, level.getBrightness(LightLayer.SKY, dinosaur.blockPosition()) == 0);
    }

    /** Some species have several rules. All of those above the ground share one count, and so do all in caves. */
    private static SpawnRule home(List<SpawnRule> rules, boolean cave) {
        return rules.stream().filter(rule -> (rule.place() == SpawnRule.Place.CAVE) == cave).findFirst().orElse(rules.getFirst());
    }

    private Object2IntMap<SpawnRule.Realm> sizes(SpawnRule.Place place) {
        return place.isWater() ? inWater : onLand;
    }

    /** What the config makes of it. */
    private static float room(SpawnRule.Realm realm, boolean water) {
        return realm.room() * (water ? WATER_ROOM : 1.0F) * DinoModConfig.get().world().dinosaurs();
    }

    /** How much of the room for this one is taken. */
    float share(SpawnRule rule) {
        return sizes(rule.place()).getInt(rule.realm()) / room(rule.realm(), rule.place().isWater());
    }

    /** How many more of them may come. */
    int roomFor(SpawnRule rule) {
        return (int) room(rule.realm(), rule.place().isWater()) - sizes(rule.place()).getInt(rule.realm());
    }

    /** Whether they have all wandered off, so that somebody who stays in one place would hardly see any. */
    boolean isEmptyNearby(SpawnRule.Realm realm) {
        return near.getInt(realm) < realm.near() * Math.min(DinoModConfig.get().world().dinosaurs(), 1.0F);
    }

    /** Makes room for this one: others of its size that came by themselves and are the furthest from every player go away. */
    static void sendAway(ServerLevel level, SpawnRule rule, int number) {
        ((DinosaurTracker) level).dinomod$dinosaurs().stream()
            .filter(dinosaur -> dinosaur.visit().isActive() && !dinosaur.isTame() && dinosaur.isAlive() && home(level, dinosaur) instanceof SpawnRule home && home.realm() == rule.realm()
                && home.place().isWater() == rule.place().isWater() && distance(level, dinosaur) > rule.realm().surroundings() + UNNOTICED)
            .sorted(Comparator.comparingDouble((DinosaurEntity dinosaur) -> distance(level, dinosaur)).reversed()).limit(Math.max(number, 0)).toList().forEach(DinosaurEntity::discard);
    }

    private static double distance(ServerLevel level, DinosaurEntity dinosaur) {
        return level.players().stream().mapToDouble(player -> player.position().subtract(dinosaur.position()).horizontalDistance()).min().orElse(0.0);
    }

    /** Whether another group may come. */
    boolean hasRoomFor(SpawnRule rule) {
        int known = residents.getInt(home(SpawnRules.of(rule.species()), rule.place() == SpawnRule.Place.CAVE));
        return known < rule.group().min() * Math.max(rule.realm().groups() * DinoModConfig.get().world().dinosaurs(), 1.0F) && roomFor(rule) >= rule.group().min();
    }

    /** For commands. */
    @Override
    public String toString() {
        String rooms = List.of(SpawnRule.Realm.values()).stream()
            .map(realm -> String.format("%s %d/%.0f", realm.getSerializedName(), onLand.getInt(realm), room(realm, false))
                + (inWater.getInt(realm) == 0 ? "" : String.format(" and %d/%.0f in the water", inWater.getInt(realm), room(realm, true)))).collect(Collectors.joining(", "));
        String animals = counts.object2IntEntrySet().stream().map(count -> count.getIntValue() + " " + count.getKey().toShortString()).sorted().collect(Collectors.joining(", "));
        return animals.isEmpty() ? rooms : rooms + ": " + animals;
    }
}
