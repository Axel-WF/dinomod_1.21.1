package net.axelwf.dinomod.spawning;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.axelwf.dinomod.config.DinoModConfig;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.GrowthStage;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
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
    /** Room in rivers and swamps compared to that on land, where more species live. */
    private static final float WATER_ROOM = 0.5F;
    /** Places around him that tell how much sea there is. */
    private static final int SEA_LOOKS = 24;
    private static final double GOLDEN_ANGLE = Math.PI * (3.0 - Math.sqrt(5.0));

    private final Object2IntMap<EntityType<?>> counts = new Object2IntOpenHashMap<>();
    /** The same by rule, because some species live above the ground as well as in caves. */
    private final Object2IntMap<SpawnRule> residents = new Object2IntOpenHashMap<>();
    private final Object2IntMap<SpawnRule.Realm> onLand = new Object2IntOpenHashMap<>();
    private final Object2IntMap<SpawnRule.Realm> inWater = new Object2IntOpenHashMap<>();
    private final Object2IntMap<SeaCrowd> inSea = new Object2IntOpenHashMap<>();
    private final Object2IntMap<Crowd> near = new Object2IntOpenHashMap<>();
    /** How much of what is around him is sea, from 0 to 1, as far as the small ones there are counted, and how much of what is close to him. */
    private final float sea;
    private final float nearSea;

    private Census(float sea, float nearSea) {
        this.sea = sea;
        this.nearSea = nearSea;
    }

    public static Census around(ServerLevel level, Vec3 place) {
        Census census = new Census(seaAround(level, place, SeaCrowd.SMALL.area()), seaAround(level, place, SeaCrowd.SMALL.surroundings()));
        for (DinosaurEntity dinosaur : ((DinosaurTracker) level).dinomod$dinosaurs()) {
            double distance = dinosaur.position().subtract(place).horizontalDistanceSqr();
            // Those in tanks take no room of the wild ones around them.
            if (dinosaur.isAlive() && !dinosaur.isTame() && !dinosaur.residing().isInTank() && distance < AREA * AREA) {
                census.counts.mergeInt(dinosaur.getType(), 1, Integer::sum);
                SpawnRule home = home(level, dinosaur);
                if (home == null || distance >= Mth.square(home.crowd().area())) {
                    continue;
                }
                census.residents.mergeInt(home, 1, Integer::sum);
                if (home.crowd() instanceof SeaCrowd crowd) {
                    census.inSea.mergeInt(crowd, 1, Integer::sum);
                } else {
                    census.sizes(home.place()).mergeInt(home.realm(), 1, Integer::sum);
                }
                if (distance < Mth.square(home.crowd().surroundings())) {
                    census.near.mergeInt(home.crowd(), 1, Integer::sum);
                }
            }
        }
        return census;
    }

    /** The share of the loaded land within so many blocks that is sea. Looks at a few places that are spread evenly. */
    static float seaAround(ServerLevel level, Vec3 place, double distance) {
        int looks = 0;
        int sea = 0;
        for (int i = 0; i < SEA_LOOKS; i++) {
            double far = distance * Math.sqrt((i + 0.5) / SEA_LOOKS);
            int x = Mth.floor(place.x + Math.cos(i * GOLDEN_ANGLE) * far);
            int z = Mth.floor(place.z + Math.sin(i * GOLDEN_ANGLE) * far);
            if (level.hasChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z))) {
                looks++;
                sea += SpawnPlaces.isSea(level, x, z) ? 1 : 0;
            }
        }
        return looks == 0 ? 0.0F : (float) sea / looks;
    }

    /** The rule it takes room from, or null if its species has none, or if it got lost under the rock below the sea. */
    private static @Nullable SpawnRule home(ServerLevel level, DinosaurEntity dinosaur) {
        List<SpawnRule> rules = SpawnRules.of(dinosaur.getType());
        if (rules.isEmpty()) {
            return null;
        }
        SpawnRule home = rules.getFirst();
        if (rules.size() > 1) {
            boolean young = !dinosaur.growth().hasReached(GrowthStage.ADOLESCENT);
            boolean sea = rules.stream().anyMatch(rule -> rule.place().isSea())
                && SpawnRules.isSea(level.getNoiseBiome(QuartPos.fromBlock(dinosaur.getBlockX()), QuartPos.fromBlock(dinosaur.getBlockY()), QuartPos.fromBlock(dinosaur.getBlockZ())));
            // It is dark deep down in the sea as well.
            home = home(rules, young, sea, !sea && level.getBrightness(LightLayer.SKY, dinosaur.blockPosition()) == 0);
        }
        return home.place().isSea() && SpawnPlaces.isUnderRock(level, dinosaur.blockPosition()) ? null : home;
    }

    /** Some species have several rules. All of those above the ground share one count, and so do all in caves, all in the sea, and the young ones that live alone. */
    private static SpawnRule home(List<SpawnRule> all, boolean young, boolean sea, boolean cave) {
        List<SpawnRule> rules = all.stream().filter(rule -> rule.grown().isPresent() == young).toList();
        rules = rules.isEmpty() ? all : rules;
        return rules.stream().filter(rule -> rule.place().isSea() == sea && (rule.place() == SpawnRule.Place.CAVE) == cave).findFirst().orElse(rules.getFirst());
    }

    private Object2IntMap<SpawnRule.Realm> sizes(SpawnRule.Place place) {
        return place.isWater() ? inWater : onLand;
    }

    /** What the config makes of it. */
    private static float room(SpawnRule.Realm realm, boolean water) {
        return realm.room() * (water ? WATER_ROOM : 1.0F) * DinoModConfig.get().world().dinosaurs();
    }

    /** The same for the sea, by how much of it is around him. */
    private float room(SeaCrowd crowd) {
        return crowd.room() * sea * DinoModConfig.get().world().dinosaurs();
    }

    private float room(SpawnRule rule) {
        return rule.crowd() instanceof SeaCrowd crowd ? room(crowd) : room(rule.realm(), rule.place().isWater());
    }

    private int taken(SpawnRule rule) {
        return rule.crowd() instanceof SeaCrowd crowd ? inSea.getInt(crowd) : sizes(rule.place()).getInt(rule.realm());
    }

    /** How much of the room for this one is taken. */
    float share(SpawnRule rule) {
        return taken(rule) / room(rule);
    }

    /** How many more of them may come. */
    int roomFor(SpawnRule rule) {
        return (int) room(rule) - taken(rule);
    }

    /** Whether they have all wandered off, so that somebody who stays in one place would hardly see any. */
    boolean isEmptyNearby(Crowd crowd) {
        return near.getInt(crowd) < crowd.near() * (crowd instanceof SeaCrowd ? nearSea : 1.0F) * Math.min(DinoModConfig.get().world().dinosaurs(), 1.0F);
    }

    /** Makes room for this one: others of its size that came by themselves and are the furthest from every player go away. */
    static void sendAway(ServerLevel level, SpawnRule rule, int number) {
        ((DinosaurTracker) level).dinomod$dinosaurs().stream()
            .filter(dinosaur -> dinosaur.visit().isActive() && !dinosaur.isTame() && !dinosaur.residing().isInTank() && dinosaur.isAlive() && home(level, dinosaur) instanceof SpawnRule home && home.crowd() == rule.crowd()
                && home.place().isWater() == rule.place().isWater() && distance(level, dinosaur) > rule.crowd().surroundings() + UNNOTICED)
            .sorted(Comparator.comparingDouble((DinosaurEntity dinosaur) -> distance(level, dinosaur)).reversed()).limit(Math.max(number, 0)).toList().forEach(DinosaurEntity::discard);
    }

    private static double distance(ServerLevel level, DinosaurEntity dinosaur) {
        return level.players().stream().mapToDouble(player -> player.position().subtract(dinosaur.position()).horizontalDistance()).min().orElse(0.0);
    }

    /** Whether another group may come. */
    boolean hasRoomFor(SpawnRule rule) {
        int known = residents.getInt(home(SpawnRules.of(rule.species()), rule.grown().isPresent(), rule.place().isSea(), rule.place() == SpawnRule.Place.CAVE));
        return known < rule.group().min() * Math.max(rule.crowd().groups() * DinoModConfig.get().world().dinosaurs(), 1.0F) && roomFor(rule) >= rule.group().min();
    }

    /** For commands. */
    @Override
    public String toString() {
        String rooms = List.of(SpawnRule.Realm.values()).stream()
            .map(realm -> String.format("%s %d/%.0f", realm.getSerializedName(), onLand.getInt(realm), room(realm, false))
                + (inWater.getInt(realm) == 0 ? "" : String.format(" and %d/%.0f in the water", inWater.getInt(realm), room(realm, true)))).collect(Collectors.joining(", "));
        if (sea > 0.0F) {
            rooms += Arrays.stream(SeaCrowd.values()).map(crowd -> String.format("%s %d/%.0f", crowd.name().toLowerCase(Locale.ROOT), inSea.getInt(crowd), room(crowd))).collect(Collectors.joining(", ", ", in the sea ", ""));
        }
        String animals = counts.object2IntEntrySet().stream().map(count -> count.getIntValue() + " " + count.getKey().toShortString()).sorted().collect(Collectors.joining(", "));
        return animals.isEmpty() ? rooms : rooms + ": " + animals;
    }
}
