package net.axelwf.dinomod.spawning;

import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.WeakHashMap;
import java.util.stream.Stream;
import net.axelwf.dinomod.config.DinoModConfig;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Brings wild dinosaurs into the Overworld. Land that was not loaded for a while has some from the start, see {@link SettledLand}. After that,
 * unlike vanilla, it does not look into every chunk all the time, but around every player now and then: whether there is room, who lives there,
 * and where a whole group fits without anybody seeing it appear.
 */
public final class DinosaurSpawner {
    private static final int LOOK_INTERVAL = 40;
    /** How far out of sight they appear, in blocks. The world is hardly loaded any further. */
    private static final double BEYOND_SIGHT = 16.0;
    /** Share of the tries that go there. The rest looks for places closer by that are hidden. */
    private static final float BEYOND_CHANCE = 0.5F;
    /** The same in caves, where hardly any place fits, but looking at one costs next to nothing. */
    private static final int CAVE_TRIES = 60;
    /** How far away they appear in caves at most, in blocks. */
    private static final double CAVE_FAR = 72.0;
    /** Whoever covers more than this between two looks is on his way, in blocks. Then they appear ahead of him, up to this far to the side in radians. */
    private static final double TRAVELLING = 6.0;
    private static final double AHEAD = 1.0;
    /** Places per look. */
    private static final int TRIES = 12;
    /** Share of the chance per look that somebody comes once half of the room is taken. */
    private static final float WHEN_FULLER = 0.1F;
    /** Ticks between two looks for new land. */
    private static final int ARRIVAL_INTERVAL = 2;
    /** How many squares of land around a player's own that covers, to every side. */
    private static final int ARRIVAL_REACH = 3;

    /** Somebody who appears in the sea in full sight, because it has just been loaded, is at least this far away, in blocks. */
    private static final double NEAREST_IN_SIGHT = 40.0;
    private static final List<Crowd> CROWDS = Stream.<Crowd>concat(Arrays.stream(SpawnRule.Realm.values()), Arrays.stream(SeaCrowd.values())).toList();
    private static final List<SpawnRule.Realm> ABOVE_GROUND = Arrays.stream(SpawnRule.Realm.values()).filter(realm -> realm != SpawnRule.Realm.CAVES).toList();

    private static @Nullable DinosaurSpawner current;

    private final ServerLevel level;
    /** Where each player was at the last look. */
    private final Map<ServerPlayer, Vec3> places = new WeakHashMap<>();
    /** How far he got between the last two. */
    private final Map<ServerPlayer, Vec3> ways = new WeakHashMap<>();
    private final SettledLand land;
    /** Groups that live in new land and are not there yet. */
    private final Queue<Arrival> arrivals = new ArrayDeque<>();
    /** The one that is just appearing. */
    private @Nullable ArrivingGroup group;

    private DinosaurSpawner(ServerLevel level) {
        this.level = level;
        this.land = SettledLand.of(level);
    }

    public static void register() {
        SpawnRules.register();
        TickEvent.SERVER_LEVEL_POST.register(level -> {
            if (level.dimension() == Level.OVERWORLD) {
                if (current == null || current.level != level) {
                    current = new DinosaurSpawner(level);
                }
                current.tick();
            }
        });
        LifecycleEvent.SERVER_STOPPED.register(server -> current = null);
    }

    private void tick() {
        if (group != null) {
            // Only a few per tick, so that a herd is never noticed as a stutter.
            if (!group.placeSome()) {
                group = null;
            }
            return;
        }
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            long time = level.getGameTime() + player.getId();
            if (group == null && time % ARRIVAL_INTERVAL == 0) {
                group = arrive(player);
            }
            if (group == null && time % LOOK_INTERVAL == 0) {
                Vec3 place = player.position();
                ways.put(player, place.subtract(Objects.requireNonNullElse(places.put(player, place), place)));
                group = look(player, turn(player));
            }
            if (group == null && time % LOOK_INTERVAL == LOOK_INTERVAL / 2 && Census.seaAround(level, player.position(), SeaCrowd.SMALL.area()) > 0.0F) {
                group = look(player, turn(List.of(SeaCrowd.values())));
            }
        }
    }

    /** Finds out who lives in the land around him that has just been loaded, one group after the other and the closest land first. */
    private @Nullable ArrivingGroup arrive(ServerPlayer player) {
        float amount = DinoModConfig.get().world().dinosaurs();
        if (amount == 0.0F) {
            return null;
        }
        settle(player, amount, false);
        settle(player, amount, true);
        Arrival arrival = arrivals.poll();
        // A boat may be far away again before it is their turn.
        while (arrival != null && arrival.isOver()) {
            arrival = arrivals.poll();
        }
        return arrival == null || !level.hasChunksAt(arrival.x, arrival.z, arrival.x + arrival.size - 1, arrival.z + arrival.size - 1) ? null : inhabit(arrival);
    }

    /** @param fleeting which ones look for new land: those that are gone with it, or those that are saved with it */
    private void settle(ServerPlayer player, float amount, boolean fleeting) {
        long now = level.getGameTime();
        int size = fleeting ? SettledLand.SMALL_SIZE : SettledLand.SIZE;
        int middleX = Math.floorDiv(player.getBlockX(), size);
        int middleZ = Math.floorDiv(player.getBlockZ(), size);
        long next = 0L;
        // Whoever lives further away than the census goes would not be counted.
        double area = fleeting ? SeaCrowd.SMALL.area() : Census.AREA;
        double closest = area;
        for (int squareX = middleX - ARRIVAL_REACH; squareX <= middleX + ARRIVAL_REACH; squareX++) {
            for (int squareZ = middleZ - ARRIVAL_REACH; squareZ <= middleZ + ARRIVAL_REACH; squareZ++) {
                int x = squareX * size;
                int z = squareZ * size;
                double distance = Math.hypot(x + size / 2.0 - player.getX(), z + size / 2.0 - player.getZ());
                if (distance >= area || !level.hasChunksAt(x, z, x + size - 1, z + size - 1)) {
                    continue;
                }
                long square = ChunkPos.asLong(squareX, squareZ);
                if (!land.isNew(square, now, fleeting)) {
                    land.visit(square, now, fleeting);
                } else if (distance < closest) {
                    closest = distance;
                    next = square;
                }
            }
        }
        if (closest < area) {
            land.visit(next, now, fleeting);
            for (Crowd crowd : CROWDS) {
                for (float groups = crowd.isFleeting() == fleeting ? crowd.settled() * amount : 0.0F; level.random.nextFloat() < groups; groups--) {
                    arrivals.add(new Arrival(player, ChunkPos.getX(next) * size, ChunkPos.getZ(next) * size, size, crowd));
                }
            }
        }
    }

    /** A group for a square of land that this player has found. */
    private record Arrival(ServerPlayer player, int x, int z, int size, Crowd crowd) {
        boolean isOver() {
            return player.isRemoved() || Math.hypot(x + size / 2.0 - player.getX(), z + size / 2.0 - player.getZ()) > crowd.area() + size;
        }
    }

    /** Somebody who already lives in this square, or null. Hidden if possible, but land that has just been loaded was not there before either. */
    private @Nullable ArrivingGroup inhabit(Arrival arrival) {
        RandomSource random = level.random;
        boolean sea = arrival.crowd instanceof SeaCrowd;
        // At a coast that makes as many groups fewer as there is less sea.
        BlockPos middle = sea ? somewhere(arrival) : surface(arrival.x + arrival.size / 2, arrival.z + arrival.size / 2);
        if (sea && !SpawnPlaces.isSea(level, middle.getX(), middle.getZ())) {
            return null;
        }
        Census census = Census.around(level, arrival.player.position());
        SpawnRule rule = pick(candidates(census, arrival.crowd), level.getBiome(middle), random);
        if (rule == null || !(rule.species().create(level) instanceof DinosaurEntity first)) {
            return null;
        }
        double nearest = rule.nearest();
        int tries = rule.place().tries();
        for (int i = 0; i < tries; i++) {
            BlockPos place = somewhere(arrival);
            if (rule.livesIn(level.getBiome(place)) && SpawnPlaces.settle(level, first, rule.place(), place)
                && (i < tries / 2 ? SpawnPlaces.isHidden(level, first, nearest) : SpawnPlaces.isAway(level, first, sea ? NEAREST_IN_SIGHT : nearest))) {
                return new ArrivingGroup(level, rule, first, Math.min(rule.group().size(random), census.roomFor(rule)), true);
            }
        }
        return null;
    }

    private BlockPos somewhere(Arrival arrival) {
        return surface(arrival.x + level.random.nextInt(arrival.size), arrival.z + level.random.nextInt(arrival.size));
    }

    /** Whoever of that crowd there is still room for. */
    private static List<SpawnRule> candidates(Census census, Crowd crowd) {
        return SpawnRules.all().stream().filter(rule -> rule.crowd() == crowd && census.hasRoomFor(rule)).toList();
    }

    /** Who comes on land and in rivers with this look, if anybody. While he is in a cave the land above goes on living, with every second look. */
    private @Nullable Crowd turn(ServerPlayer player) {
        if (level.getBrightness(LightLayer.SKY, player.blockPosition()) == 0 && !player.isInWater() && level.random.nextBoolean()) {
            return level.random.nextFloat() < SpawnRule.Realm.CAVES.chance() ? SpawnRule.Realm.CAVES : null;
        }
        return turn(ABOVE_GROUND);
    }

    private @Nullable Crowd turn(List<? extends Crowd> crowds) {
        float luck = level.random.nextFloat();
        for (Crowd crowd : crowds) {
            luck -= crowd.chance();
            if (luck < 0.0F) {
                return crowd;
            }
        }
        return null;
    }

    private BlockPos surface(int x, int z) {
        return new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), z);
    }

    private @Nullable ArrivingGroup look(ServerPlayer player, @Nullable Crowd crowd) {
        if (crowd == null) {
            return null;
        }
        Vec3 way = ways.getOrDefault(player, Vec3.ZERO);
        Census census = Census.around(level, player.position());
        RandomSource random = level.random;
        // They come close by then, and others leave for them.
        boolean empty = census.isEmptyNearby(crowd);
        boolean lucky = random.nextFloat() < WHEN_FULLER;
        List<SpawnRule> rules = empty ? SpawnRules.all().stream().filter(rule -> rule.crowd() == crowd).toList()
            : candidates(census, crowd).stream().filter(rule -> lucky || census.share(rule) < crowd.plenty()).toList();
        if (rules.isEmpty()) {
            return null;
        }
        boolean cave = crowd == SpawnRule.Realm.CAVES;
        int tries = cave ? CAVE_TRIES : TRIES;
        for (int i = 0; i < tries; i++) {
            double angle = way.horizontalDistance() > TRAVELLING ? Math.atan2(way.z, way.x) + Mth.nextDouble(random, -AHEAD, AHEAD) : random.nextDouble() * Math.PI * 2.0;
            double distance = cave ? Mth.nextDouble(random, SpawnRule.Place.CAVE.nearest(), CAVE_FAR) : empty ? Mth.nextDouble(random, rules.getFirst().nearest(), crowd.surroundings())
                : crowd.isFleeting() ? Mth.nextDouble(random, rules.getFirst().nearest(), crowd.area()) : distanceOnLand(player, random);
            int x = Mth.floor(player.getX() + Math.cos(angle) * distance);
            int z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
            if (!level.isLoaded(new BlockPos(x, 0, z))) {
                continue;
            }
            BlockPos place = cave ? new BlockPos(x, player.getBlockY(), z) : surface(x, z);
            SpawnRule rule = pick(rules, level.getBiome(place), random);
            if (rule != null && rule.species().create(level) instanceof DinosaurEntity first && SpawnPlaces.settle(level, first, rule.place(), place) && SpawnPlaces.isHidden(level, first, rule.nearest())) {
                int size = rule.group().size(random);
                if (empty) {
                    Census.sendAway(level, rule, size - census.roomFor(rule));
                    return new ArrivingGroup(level, rule, first, size, false);
                }
                return new ArrivingGroup(level, rule, first, Math.min(size, census.roomFor(rule)), false);
            }
        }
        return null;
    }

    private double distanceOnLand(ServerPlayer player, RandomSource random) {
        double nearest = SpawnRule.Place.LAND.nearest();
        double sight = Math.max(SpawnPlaces.sight(level, player, SpawnPlaces.TRACKED), nearest);
        return random.nextFloat() < BEYOND_CHANCE ? sight + random.nextDouble() * BEYOND_SIGHT : Mth.nextDouble(random, nearest, sight);
    }

    /** Null if nobody lives there, or if only rare ones do and none of them comes this time. */
    private static @Nullable SpawnRule pick(List<SpawnRule> rules, Holder<Biome> biome, RandomSource random) {
        List<SpawnRule> locals = rules.stream().filter(rule -> rule.livesIn(biome)).toList();
        int number = random.nextInt(Math.max(locals.stream().mapToInt(SpawnRule::weight).sum(), rules.isEmpty() ? 1 : rules.getFirst().crowd().rarity()));
        for (SpawnRule rule : locals) {
            number -= rule.weight();
            if (number < 0) {
                return rule;
            }
        }
        return null;
    }
}
