package net.axelwf.dinomod.nest;

import dev.architectury.event.events.common.TickEvent;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.axelwf.dinomod.config.DinoModConfig;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.BeachNester;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.registry.ModTags;
import net.axelwf.dinomod.spawning.SpawnRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The nights in which turtles come out of the sea and bury their eggs, and the tracks they leave behind. The world is divided into squares, and
 * each has at most one nest. Whether somebody comes there in a night is always the same, no matter whether a player is there: if he is, she
 * comes while he can watch, and if he only comes later, he finds what she has left.
 */
public final class BeachNights extends SavedData {
    /** From dusk to dawn, in ticks. */
    public static final int NIGHT_LENGTH = 10000;
    private static final int DAY = 24000;
    private static final int DUSK = 13000;
    /** A stretch of beach, in blocks. */
    private static final int SIZE = 96;
    private static final int INTERVAL = 100;
    /** Share of the nights in which somebody comes. */
    private static final float CHANCE = 0.4F;
    /** When she comes, in ticks after dusk: at least, and at most that much later. Later than the last it is not worth it anymore. */
    private static final int EARLIEST = 500;
    private static final int LATER = 4500;
    private static final int LATEST = 6500;
    /** Nights until there can be another nest. This one is gone by then. */
    private static final int REST = 3;
    /** Nights he can have missed. Anything older would be gone. */
    private static final int MISSED = 2;
    /** She only comes while he is watching if he is this close to the nest, and takes this from the sea nearby if there is a female, in blocks. */
    private static final double AUDIENCE = 80.0;
    private static final double SEARCH = 48.0;
    /** She never appears closer to a player than this, and tracks never do either, unless he looks somewhere else. */
    private static final double HIDDEN = 24.0;
    private static final double OUT_OF_SIGHT = 64.0;
    /** The cosine of the angle from the middle of the view that is not in the picture anymore. */
    private static final double EDGE_OF_VIEW = 0.26;
    /** How far below the surface she appears, in blocks. The sea is at least that deep there. */
    private static final double DEPTH = 4.0;
    /** When the wind has blown half of a track away and when all of it, in ticks. Every piece goes a bit later, up to so much. */
    private static final int OLD = 9600;
    private static final int OLD_LATER = 4800;
    private static final int GONE = 20400;
    private static final int GONE_LATER = 7200;
    /** Time does not jump by this much unless somebody has slept. After that he sees nothing for a moment. */
    private static final int SKIP = 1000;
    private static final int WAKING_UP = 200;
    private static final String FILE = "dinomod_beach_nights";
    private static final String BEACHES_TAG = "Beaches";
    private static final String SQUARE_TAG = "Square";
    private static final String NIGHT_TAG = "Night";
    private static final String BUSY_TAG = "Busy";
    private static final String TRACK_TAG = "Track";
    private static final String TRACK_TIME_TAG = "TrackTime";

    private final Long2ObjectMap<Beach> beaches = new Long2ObjectOpenHashMap<>();
    private long lastTime = Long.MIN_VALUE;
    private long wakingUntil;

    /** What has happened on one stretch. */
    private static final class Beach {
        /** The last night that is over or has begun there. */
        private long night = Long.MIN_VALUE;
        /** No other nest before this night. */
        private long busyUntil = Long.MIN_VALUE;
        /** Every block of a track, and when it was made. */
        private final LongArrayList track = new LongArrayList();
        private long trackTime;
    }

    public static void register() {
        TickEvent.SERVER_LEVEL_POST.register(level -> {
            if (level.dimension() == Level.OVERWORLD && level.getGameTime() % INTERVAL == 0) {
                of(level).tick(level);
            }
        });
    }

    public static BeachNights of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(BeachNights::new, BeachNights::load, null), FILE);
    }

    /** The night that began last. */
    public static long night(long dayTime) {
        return Math.floorDiv(dayTime - DUSK, (long) DAY);
    }

    /** Ticks since that began. */
    public static int sinceDusk(long dayTime) {
        return (int) Math.floorMod(dayTime - DUSK, (long) DAY);
    }

    private static long square(BlockPos pos) {
        return ChunkPos.asLong(Math.floorDiv(pos.getX(), SIZE), Math.floorDiv(pos.getZ(), SIZE));
    }

    /** Whether anybody wild may come, and may change the land. */
    private static boolean isAllowed(ServerLevel level) {
        return level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING) && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) && DinoModConfig.get().world().dinosaurs() > 0.0F;
    }

    private void tick(ServerLevel level) {
        long time = level.getDayTime();
        if (lastTime != Long.MIN_VALUE && time - lastTime > SKIP) {
            wakingUntil = level.getGameTime() + WAKING_UP;
        }
        lastTime = time;
        blow(level, time);
        if (!isAllowed(level)) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            int middleX = Math.floorDiv(player.getBlockX(), SIZE);
            int middleZ = Math.floorDiv(player.getBlockZ(), SIZE);
            for (int x = middleX - 1; x <= middleX + 1; x++) {
                for (int z = middleZ - 1; z <= middleZ + 1; z++) {
                    look(level, x, z, time);
                }
            }
        }
    }

    /** Catches up with the nights that nobody has seen, and lets somebody come in this one. */
    private void look(ServerLevel level, int x, int z, long time) {
        long tonight = night(time);
        int dusk = sinceDusk(time);
        boolean dark = dusk < NIGHT_LENGTH;
        long over = dark ? tonight - 1 : tonight;
        Beach beach = beaches.get(ChunkPos.asLong(x, z));
        if (beach != null && beach.night >= tonight || !level.hasChunksAt(x * SIZE, z * SIZE, x * SIZE + SIZE - 1, z * SIZE + SIZE - 1)) {
            return;
        }
        if (beach == null) {
            beach = new Beach();
            beaches.put(ChunkPos.asLong(x, z), beach);
        }
        if (beach.night < over) {
            if (!catchUp(level, beach, x, z, over, time)) {
                return;
            }
            beach.night = over;
            setDirty();
        }
        if (dark && (beach.busyUntil > tonight || !comes(level, x, z, tonight) || dusk >= arrival(level, x, z, tonight) && dusk < LATEST && hasCome(level, x, z, tonight))) {
            beach.night = tonight;
            setDirty();
        }
    }

    /** Leaves behind what somebody would have left there in the nights before. False if that has to wait, because a player would see it appear. */
    private boolean catchUp(ServerLevel level, Beach beach, int x, int z, long over, long time) {
        for (long missed = over; missed > Math.max(beach.night, over - MISSED); missed--) {
            BeachRoute route = beach.busyUntil <= missed && comes(level, x, z, missed) ? findRoute(level, x, z, missed) : null;
            if (route != null) {
                if (!isHidden(level, route)) {
                    return false;
                }
                settle(level, beach, route, missed, time);
                return true;
            }
        }
        return true;
    }

    /** Sends somebody there if a player can watch. If there is none, he finds in the morning what she has left. */
    private boolean hasCome(ServerLevel level, int x, int z, long night) {
        BeachRoute route = findRoute(level, x, z, night);
        return route == null || level.hasNearbyAlivePlayer(route.nest().getX(), route.nest().getY(), route.nest().getZ(), AUDIENCE) && come(level, route);
    }

    private static RandomSource random(ServerLevel level, int x, int z, long night) {
        return RandomSource.create(level.getSeed() ^ Mth.getSeed(x, (int) night, z) * 31L);
    }

    private static boolean comes(ServerLevel level, int x, int z, long night) {
        return random(level, x, z, night).nextFloat() < CHANCE * Math.min(DinoModConfig.get().world().dinosaurs(), 1.0F);
    }

    private static int arrival(ServerLevel level, int x, int z, long night) {
        RandomSource random = random(level, x, z, night);
        random.nextFloat();
        return EARLIEST + random.nextInt(LATER);
    }

    private static @Nullable BeachRoute findRoute(ServerLevel level, int x, int z, long night) {
        return BeachRoute.find(level, x * SIZE, z * SIZE, SIZE, random(level, x, z, night), sea -> nester(level, sea) != null);
    }

    /** Who lives in the sea there and buries its eggs, or null. */
    private static @Nullable EntityType<?> nester(ServerLevel level, BlockPos sea) {
        return BuiltInRegistries.ENTITY_TYPE.stream().filter(type -> {
            EggTraits eggs = DinosaurSpecies.of(type) == null ? null : DinosaurSpecies.of(type).eggs();
            return eggs != null && eggs.isBuried() && SpawnRules.livesInSea(type, level.getBiome(sea));
        }).findFirst().orElse(null);
    }

    // ---- she comes

    /** Sends the closest wild female there, or a new one. False if somebody would see that one appear. */
    private boolean come(ServerLevel level, BeachRoute route) {
        EntityType<?> type = nester(level, route.sea());
        // The beach is about as high as the water.
        Vec3 sea = Vec3.atBottomCenterOf(route.sea().atY(route.up().getFirst().pos().getY())).subtract(0.0, DEPTH, 0.0);
        if (type == null || !level.isPositionEntityTicking(route.sea()) || !level.isPositionEntityTicking(route.nest())) {
            return false;
        }
        DinosaurEntity she = level.getEntitiesOfClass(DinosaurEntity.class, AABB.ofSize(sea, SEARCH * 2.0, SEARCH, SEARCH * 2.0),
                other -> other.getType() == type && other.isFemale() && !other.isTame() && other.growth().isAdult() && !other.isKnockedOut() && other.getTarget() == null && other.diving().isSwimming()
                    && other instanceof BeachNester nester && nester.landfall().route() == null)
            .stream().min(Comparator.comparingDouble(other -> other.distanceToSqr(sea))).orElse(null);
        if (she == null) {
            if (level.players().stream().anyMatch(player -> player.position().subtract(sea).horizontalDistance() < HIDDEN) || !(type.create(level) instanceof DinosaurEntity created)) {
                return false;
            }
            she = created;
            BeachRoute.Step first = route.up().getFirst();
            she.moveTo(sea.x, sea.y, sea.z, first.way() * 45.0F + 180.0F, 0.0F);
            she.finalizeSpawn(level, level.getCurrentDifficultyAt(route.sea()), MobSpawnType.EVENT, null);
            she.setFemale(true);
            she.visit().start();
            level.addFreshEntity(she);
        }
        if (!(she instanceof BeachNester nester)) {
            return false;
        }
        nester.landfall().begin(route);
        return true;
    }

    /** For commands. Lets somebody come to the closest beach in this square right now. Returns where, or null if there is none. */
    public @Nullable BlockPos call(ServerLevel level, BlockPos near) {
        int x = Math.floorDiv(near.getX(), SIZE);
        int z = Math.floorDiv(near.getZ(), SIZE);
        BeachRoute route = BeachRoute.find(level, x * SIZE, z * SIZE, SIZE, level.random, sea -> nester(level, sea) != null);
        return route != null && come(level, route) ? route.nest() : null;
    }

    /** She has dug a hole. Nobody else comes to this stretch for a while. */
    public @Nullable TurtleNestBlockEntity dig(ServerLevel level, BeachRoute route, @Nullable UUID mother) {
        if (!TurtleNestBlock.fits(level, route.nest())) {
            return null;
        }
        long night = night(level.getDayTime());
        beaches.computeIfAbsent(square(route.nest()), square -> new Beach()).busyUntil = night + REST;
        setDirty();
        TurtleNestBlockEntity nest = TurtleNestBlock.build(level, route.nest(), TurtleNestBlock.LAYERS);
        if (nest != null) {
            nest.dig(night, mother, route.sea());
        }
        return nest;
    }

    // ---- she was here

    /** Whether nobody sees it when everything appears at once. */
    private boolean isHidden(ServerLevel level, BeachRoute route) {
        if (level.getGameTime() < wakingUntil) {
            return true;
        }
        Vec3 middle = Vec3.atBottomCenterOf(route.nest());
        return level.players().stream().allMatch(player -> {
            Vec3 way = middle.subtract(player.getEyePosition());
            return way.length() > OUT_OF_SIGHT || way.length() > HIDDEN && way.normalize().dot(player.getLookAngle()) < EDGE_OF_VIEW;
        });
    }

    /** Everything she would have left behind in that night. */
    private void settle(ServerLevel level, Beach beach, BeachRoute route, long night, long time) {
        int x = Math.floorDiv(route.nest().getX(), SIZE);
        int z = Math.floorDiv(route.nest().getZ(), SIZE);
        long arrival = night * DAY + DUSK + arrival(level, x, z, night);
        EntityType<?> type = nester(level, route.sea());
        TurtleNestBlockEntity nest = type == null ? null : TurtleNestBlock.build(level, route.nest(), 0);
        if (nest == null) {
            return;
        }
        beach.busyUntil = night + REST;
        nest.dig(night, null, route.sea());
        nest.fill();
        for (int eggs = clutch(level.random); eggs > 0; eggs--) {
            nest.lay(DinosaurEgg.natural(type, level.random));
        }
        if (time - arrival < GONE + GONE_LATER) {
            route.up().forEach(step -> tread(level, beach, step, arrival));
            route.back().forEach(step -> tread(level, beach, step, arrival));
            blow(level, beach, time);
        }
    }

    /** How many eggs there are for a player. */
    public static int clutch(RandomSource random) {
        return 1 + random.nextInt(NestBlockEntity.MOST_EGGS);
    }

    // ---- tracks

    /** She crawls over this place. */
    public void tread(ServerLevel level, BeachRoute route, BeachRoute.Step step) {
        tread(level, beaches.computeIfAbsent(square(route.nest()), square -> new Beach()), step, level.getDayTime());
    }

    private void tread(ServerLevel level, Beach beach, BeachRoute.Step step, long time) {
        BlockState track = ModBlocks.TURTLE_TRACK.get().defaultBlockState().setValue(TurtleTrackBlock.WAY, step.way());
        for (TurtleTrackBlock.Part part : TurtleTrackBlock.Part.values()) {
            BlockPos pos = part.beside(step.pos(), step.way());
            if (!level.isLoaded(pos)) {
                continue;
            }
            pos = pos.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()));
            if (Math.abs(pos.getY() - step.pos().getY()) > 1 || !level.getBlockState(pos).isAir() || !level.getBlockState(pos.below()).is(ModTags.TURTLES_NEST_IN)) {
                continue;
            }
            level.setBlockAndUpdate(pos, track.setValue(TurtleTrackBlock.PART, part));
            if (beach.track.isEmpty()) {
                beach.trackTime = time;
            }
            beach.track.add(pos.asLong());
            setDirty();
        }
    }

    /** The wind blows over every track. */
    private void blow(ServerLevel level, long time) {
        long night = night(time);
        beaches.values().removeIf(beach -> {
            if (!beach.track.isEmpty()) {
                blow(level, beach, time);
            }
            return beach.track.isEmpty() && beach.busyUntil <= night && beach.night < night - MISSED;
        });
    }

    private void blow(ServerLevel level, Beach beach, long time) {
        // Somebody may have turned back the time.
        beach.trackTime = Math.min(beach.trackTime, time);
        long age = time - beach.trackTime;
        if (age < OLD) {
            return;
        }
        if (beach.track.removeIf((long place) -> {
            BlockPos pos = BlockPos.of(place);
            if (!level.hasChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()))) {
                return false;
            }
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof TurtleTrackBlock)) {
                return true;
            }
            float later = (Mth.getSeed(pos) >>> 16 & 0xFFFF) / 65535.0F;
            if (age >= GONE + (long) (GONE_LATER * later)) {
                level.removeBlock(pos, false);
                return true;
            }
            if (!state.getValue(TurtleTrackBlock.OLD) && age >= OLD + (long) (OLD_LATER * later)) {
                level.setBlockAndUpdate(pos, state.setValue(TurtleTrackBlock.OLD, true));
            }
            return false;
        })) {
            setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        beaches.forEach((square, beach) -> {
            CompoundTag saved = new CompoundTag();
            saved.putLong(SQUARE_TAG, square);
            saved.putLong(NIGHT_TAG, beach.night);
            saved.putLong(BUSY_TAG, beach.busyUntil);
            if (!beach.track.isEmpty()) {
                saved.putLongArray(TRACK_TAG, beach.track.toLongArray());
                saved.putLong(TRACK_TIME_TAG, beach.trackTime);
            }
            list.add(saved);
        });
        tag.put(BEACHES_TAG, list);
        return tag;
    }

    private static BeachNights load(CompoundTag tag, HolderLookup.Provider registries) {
        BeachNights nights = new BeachNights();
        for (Tag entry : tag.getList(BEACHES_TAG, Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) entry;
            Beach beach = new Beach();
            beach.night = saved.getLong(NIGHT_TAG);
            beach.busyUntil = saved.getLong(BUSY_TAG);
            beach.track.addElements(0, saved.getLongArray(TRACK_TAG));
            beach.trackTime = saved.getLong(TRACK_TIME_TAG);
            nights.beaches.put(saved.getLong(SQUARE_TAG), beach);
        }
        return nights;
    }
}
