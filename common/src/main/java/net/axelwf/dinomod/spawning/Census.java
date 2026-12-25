package net.axelwf.dinomod.spawning;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.axelwf.dinomod.animal.RemadeAnimal;
import net.axelwf.dinomod.config.DinoModConfig;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The wild dinosaurs and remade animals around a player, without the families of nests. Players who are close to each other have the same ones around them, so they share the room as well. */
public final class Census {
    /** How far that goes, in blocks. Height does not matter. It covers all that is loaded, or herds would walk out of it, make room for others, and come back. */
    static final double AREA = 192.0;
    /** How many whole groups of the same kind there may be. More, and the rare ones would pile up where nobody else lives. */
    private static final int GROUPS = 3;

    private final Object2IntMap<EntityType<?>> counts = new Object2IntOpenHashMap<>();
    /** The same by rule, because some species live above the ground as well as in caves. */
    private final Object2IntMap<SpawnRule> residents = new Object2IntOpenHashMap<>();
    private final Map<SpawnRule.Realm, Float> points = new EnumMap<>(SpawnRule.Realm.class);

    /** Whether the spawner brings remade animals as well. Otherwise vanilla does that and has its own limits. */
    private final boolean hasSmallOnes;

    private Census(boolean hasSmallOnes) {
        this.hasSmallOnes = hasSmallOnes;
    }

    public static Census around(ServerLevel level, Vec3 place) {
        Census census = new Census(!VanillaMobs.mayAppear(level));
        for (DinosaurEntity dinosaur : ((DinosaurTracker) level).dinomod$dinosaurs()) {
            if (dinosaur.isAlive() && !dinosaur.isTame() && !dinosaur.nesting().hasHome() && dinosaur.position().subtract(place).horizontalDistanceSqr() < AREA * AREA) {
                census.count(level, dinosaur);
            }
        }
        if (census.hasSmallOnes) {
            AABB area = new AABB(place.x - AREA, level.getMinBuildHeight(), place.z - AREA, place.x + AREA, level.getMaxBuildHeight(), place.z + AREA);
            // Those on a farm do not keep others away.
            level.getEntities(EntityTypeTest.forClass(Animal.class), area, animal -> animal instanceof RemadeAnimal remade && remade.visit().isActive()).forEach(animal -> census.count(level, animal));
        }
        SpawnRules.all().forEach(rule -> census.points.merge(rule.realm(), rule.points() * census.residents.getInt(rule), Float::sum));
        return census;
    }

    private void count(ServerLevel level, Animal animal) {
        counts.mergeInt(animal.getType(), 1, Integer::sum);
        SpawnRule home = home(level, animal);
        if (home != null) {
            residents.mergeInt(home, 1, Integer::sum);
        }
    }

    /** The rule it takes room from, or null if its species has none. */
    private static @Nullable SpawnRule home(ServerLevel level, Animal animal) {
        List<SpawnRule> rules = SpawnRules.of(animal.getType());
        if (rules.size() < 2) {
            return rules.isEmpty() ? null : rules.getFirst();
        }
        return home(rules, level.getBrightness(LightLayer.SKY, animal.blockPosition()) == 0);
    }

    /** Some species have several rules. All of those above the ground share one count, and so do all in caves. */
    private static SpawnRule home(List<SpawnRule> rules, boolean cave) {
        return rules.stream().filter(rule -> (rule.place() == SpawnRule.Place.CAVE) == cave).findFirst().orElse(rules.getFirst());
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
        boolean another = rule.realm() == SpawnRule.Realm.CAVES || residents.getInt(home(SpawnRules.of(rule.species()), rule.place() == SpawnRule.Place.CAVE)) < rule.group().min() * Math.max(GROUPS * DinoModConfig.get().world().dinosaurs(), 1.0F);
        return another && roomFor(rule) >= rule.group().min();
    }

    /** For commands. */
    @Override
    public String toString() {
        String rooms = List.of(SpawnRule.Realm.values()).stream().filter(realm -> realm != SpawnRule.Realm.SMALL || hasSmallOnes)
            .map(realm -> String.format("%s %.0f/%.0f", realm.getSerializedName(), points.getOrDefault(realm, 0.0F), room(realm))).collect(Collectors.joining(", "));
        String animals = counts.object2IntEntrySet().stream().map(count -> count.getIntValue() + " " + count.getKey().toShortString()).sorted().collect(Collectors.joining(", "));
        return animals.isEmpty() ? rooms : rooms + ": " + animals;
    }
}
