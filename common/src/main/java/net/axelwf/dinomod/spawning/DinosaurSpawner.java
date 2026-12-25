package net.axelwf.dinomod.spawning;

import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.WeakHashMap;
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

    private static @Nullable DinosaurSpawner current;

    private final ServerLevel level;
    /** Where each player was at the last look. */
    private final Map<ServerPlayer, Vec3> places = new WeakHashMap<>();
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
            // One per tick, so that a herd is never noticed as a stutter.
            if (!group.placeNext()) {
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
                group = look(player);
            }
        }
    }

    /** Finds out who lives in the land around him that has just been loaded, one group after the other and the closest land first. */
    private @Nullable ArrivingGroup arrive(ServerPlayer player) {
        float amount = DinoModConfig.get().world().dinosaurs();
        if (amount == 0.0F) {
            return null;
        }
        long now = level.getGameTime();
        int middleX = Math.floorDiv(player.getBlockX(), SettledLand.SIZE);
        int middleZ = Math.floorDiv(player.getBlockZ(), SettledLand.SIZE);
        long next = 0L;
        // Whoever lives further away than the census goes would not be counted.
        double closest = Census.AREA;
        for (int squareX = middleX - ARRIVAL_REACH; squareX <= middleX + ARRIVAL_REACH; squareX++) {
            for (int squareZ = middleZ - ARRIVAL_REACH; squareZ <= middleZ + ARRIVAL_REACH; squareZ++) {
                int x = squareX * SettledLand.SIZE;
                int z = squareZ * SettledLand.SIZE;
                double distance = Math.hypot(x + SettledLand.SIZE / 2.0 - player.getX(), z + SettledLand.SIZE / 2.0 - player.getZ());
                if (distance >= Census.AREA || !level.hasChunksAt(x, z, x + SettledLand.SIZE - 1, z + SettledLand.SIZE - 1)) {
                    continue;
                }
                long square = ChunkPos.asLong(squareX, squareZ);
                if (!land.isNew(square, now)) {
                    land.visit(square, now);
                } else if (distance < closest) {
                    closest = distance;
                    next = square;
                }
            }
        }
        if (closest < Census.AREA) {
            land.visit(next, now);
            for (SpawnRule.Realm realm : SpawnRule.Realm.values()) {
                for (float groups = realm.settled() * amount; level.random.nextFloat() < groups; groups--) {
                    arrivals.add(new Arrival(player, ChunkPos.getX(next) * SettledLand.SIZE, ChunkPos.getZ(next) * SettledLand.SIZE, realm));
                }
            }
        }
        Arrival arrival = arrivals.poll();
        return arrival == null || arrival.player.isRemoved() || !level.hasChunksAt(arrival.x, arrival.z, arrival.x + SettledLand.SIZE - 1, arrival.z + SettledLand.SIZE - 1) ? null : inhabit(arrival);
    }

    /** A group for a square of land that this player has found. */
    private record Arrival(ServerPlayer player, int x, int z, SpawnRule.Realm realm) {
    }

    /** Somebody who already lives in this square, or null. Hidden if possible, but land that has just been loaded was not there before either. */
    private @Nullable ArrivingGroup inhabit(Arrival arrival) {
        RandomSource random = level.random;
        BlockPos middle = surface(arrival.x + SettledLand.SIZE / 2, arrival.z + SettledLand.SIZE / 2);
        Census census = Census.around(level, arrival.player.position());
        SpawnRule rule = pick(candidates(census, arrival.realm), level.getBiome(middle), random);
        if (rule == null || !(rule.species().create(level) instanceof DinosaurEntity first)) {
            return null;
        }
        double nearest = rule.nearest();
        int tries = rule.place().tries();
        for (int i = 0; i < tries; i++) {
            BlockPos place = surface(arrival.x + random.nextInt(SettledLand.SIZE), arrival.z + random.nextInt(SettledLand.SIZE));
            if (rule.livesIn(level.getBiome(place)) && SpawnPlaces.settle(level, first, rule.place(), place)
                && (i < tries / 2 ? SpawnPlaces.isHidden(level, first, nearest) : SpawnPlaces.isAway(level, first, nearest))) {
                return new ArrivingGroup(level, rule, first, Math.min(rule.group().size(random), census.roomFor(rule)), true);
            }
        }
        return null;
    }

    /** Whoever of that size there is still room for. */
    private static List<SpawnRule> candidates(Census census, SpawnRule.Realm realm) {
        return SpawnRules.all().stream().filter(rule -> rule.realm() == realm && census.hasRoomFor(rule)).toList();
    }

    /** Who comes with this look, if anybody. While he is in a cave the land above goes on living, with every second look. */
    private @Nullable SpawnRule.Realm turn(ServerPlayer player) {
        if (level.getBrightness(LightLayer.SKY, player.blockPosition()) == 0 && level.random.nextBoolean()) {
            return level.random.nextFloat() < SpawnRule.Realm.CAVES.chance() ? SpawnRule.Realm.CAVES : null;
        }
        float luck = level.random.nextFloat();
        for (SpawnRule.Realm realm : SpawnRule.Realm.values()) {
            luck -= realm == SpawnRule.Realm.CAVES ? 0.0F : realm.chance();
            if (luck < 0.0F) {
                return realm;
            }
        }
        return null;
    }

    private BlockPos surface(int x, int z) {
        return new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), z);
    }

    private @Nullable ArrivingGroup look(ServerPlayer player) {
        Vec3 way = player.position().subtract(Objects.requireNonNullElse(places.put(player, player.position()), player.position()));
        SpawnRule.Realm realm = turn(player);
        if (realm == null) {
            return null;
        }
        Census census = Census.around(level, player.position());
        RandomSource random = level.random;
        // They come close by then, and others leave for them.
        boolean empty = census.isEmptyNearby(realm);
        boolean lucky = random.nextFloat() < WHEN_FULLER;
        List<SpawnRule> rules = empty ? SpawnRules.all().stream().filter(rule -> rule.realm() == realm).toList()
            : candidates(census, realm).stream().filter(rule -> lucky || census.share(rule) < 0.5F).toList();
        if (rules.isEmpty()) {
            return null;
        }
        boolean cave = realm == SpawnRule.Realm.CAVES;
        int tries = cave ? CAVE_TRIES : TRIES;
        for (int i = 0; i < tries; i++) {
            double angle = way.horizontalDistance() > TRAVELLING ? Math.atan2(way.z, way.x) + Mth.nextDouble(random, -AHEAD, AHEAD) : random.nextDouble() * Math.PI * 2.0;
            double distance = cave ? Mth.nextDouble(random, SpawnRule.Place.CAVE.nearest(), CAVE_FAR) : empty ? Mth.nextDouble(random, rules.getFirst().nearest(), realm.surroundings()) : distanceOnLand(player, random);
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
        int number = random.nextInt(Math.max(locals.stream().mapToInt(SpawnRule::weight).sum(), rules.isEmpty() ? 1 : rules.getFirst().realm().rarity()));
        for (SpawnRule rule : locals) {
            number -= rule.weight();
            if (number < 0) {
                return rule;
            }
        }
        return null;
    }
}
