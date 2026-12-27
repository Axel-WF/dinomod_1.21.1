package net.axelwf.dinomod.nest;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.axelwf.dinomod.config.DinoModConfig;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.NestDefence;
import net.axelwf.dinomod.entity.Visit;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.axelwf.dinomod.spawning.SpawnPlaces;
import net.axelwf.dinomod.spawning.SpawnRule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The family of one wild nest: two parents, and in herds a few more. There are never more of them than on the first day. */
public final class WildNest {
    static final int MOST_OTHERS = 8;
    /** How far from the nest they live, in blocks, and the one who guards it. */
    public static final int RANGE = 32;
    public static final int GUARD_RANGE = 12;
    private static final int INTERVAL = 20;
    /** After loading it waits this long for those who live there. */
    private static final int SETTLING_TICKS = 200;
    /** How often there may be a new egg, and how likely that is. */
    private static final int EGG_INTERVAL = 6000;
    private static final float EGG_CHANCE = 0.25F;
    /** What it catches up on at most after nobody was there. That is 2 hours. */
    private static final int MOST_CATCHING_UP = 24;
    private static final int SHIFT = 6000;
    private static final double VISITED = 64.0;
    /** After this long without anybody around a new family moves into an empty nest. */
    private static final int DESERTED = 3 * Visit.DAY;
    /** Whoever nobody has seen for so long while the nest was loaded is gone for good. */
    private static final int MISSING = Visit.DAY;
    private static final int TRIES = 24;
    /** How often it tries to find room for one of them. */
    private static final int ATTEMPTS = 20;
    /** How high above the bottom of the sea fish appear there, in blocks. */
    private static final double LOWEST = 1.0;
    private static final double HIGHER = 5.0;
    private static final double YOUNG_SPREAD = 20.0;
    private static final double PARENT_SPREAD = 8.0;
    private static final float YOUNG_CHANCE = 0.35F;
    private static final float YOUNGEST = 0.15F;
    private static final float OLDEST = 0.9F;
    /** Parents this far away still come when somebody robs them. */
    private static final double HEARS_THIEF = 64.0;
    private static final String MEMBERS_TAG = "Members";
    private static final String ID_TAG = "Id";
    private static final String GROWN_TAG = "Grown";
    private static final String MISSING_TAG = "Missing";
    private static final String MOTHER_TAG = "Mother";
    private static final String FATHER_TAG = "Father";
    private static final String SETTLED_TAG = "Settled";
    private static final String ARRIVING_TAG = "Arriving";
    private static final String NEXT_EGG_TAG = "NextEgg";
    private static final String VISITED_TAG = "Visited";

    private final BlockPos place;
    private final Map<UUID, Member> members = new HashMap<>();
    private @Nullable UUID mother;
    private @Nullable UUID father;
    /** Who stays at the nest right now. */
    private @Nullable UUID guard;
    private long shiftEnds;
    /** Whether anybody has ever lived there. */
    private boolean settled;
    /** How many are still on their way. */
    private int arriving;
    private int attempts;
    private long nextEgg;
    private long visited;
    private int loadedFor;

    WildNest(BlockPos place) {
        this.place = place;
    }

    public boolean isMember(UUID id) {
        return members.containsKey(id);
    }

    public boolean isParent(UUID id) {
        return id.equals(mother) || id.equals(father);
    }

    public boolean isGuard(UUID id) {
        return id.equals(guard);
    }

    public int size() {
        return members.size();
    }

    void tick(ServerLevel level, NestBlockEntity nest, WildNests all) {
        long now = level.getGameTime();
        loadedFor++;
        if (!settled) {
            if (!mayAppear(level)) {
                return;
            }
            settled = true;
            arriving = nest.family();
            visited = now;
            nextEgg = now + EGG_INTERVAL;
            all.setDirty();
        }
        if (arriving > 0) {
            // One per tick, like the herds of the spawner.
            arrive(level, nest);
            all.setDirty();
            return;
        }
        if ((now + place.hashCode()) % INTERVAL != 0 || loadedFor < SETTLING_TICKS) {
            return;
        }
        count(level);
        if (level.hasNearbyAlivePlayer(place.getX(), place.getY(), place.getZ(), VISITED)) {
            visited = now;
        } else if (now - visited > DESERTED && members.values().stream().filter(member -> member.grown).count() < 2 && mayAppear(level)) {
            arriving = nest.family() - members.size();
            attempts = 0;
            visited = now;
        }
        DinosaurEntity she = parent(level, mother);
        DinosaurEntity he = parent(level, father);
        changeShift(now, she, he);
        if (she != null && he != null) {
            nest.inherit(she, he);
        }
        if (now >= nextEgg) {
            int chances = (int) Math.min(1 + (now - nextEgg) / EGG_INTERVAL, MOST_CATCHING_UP);
            nextEgg = now + EGG_INTERVAL;
            for (int i = 0; i < chances && she != null && he != null && mayAppear(level); i++) {
                if (level.random.nextFloat() < EGG_CHANCE) {
                    reproduce(level, nest, she, he);
                }
            }
        }
        all.setDirty();
    }

    /** It respects the same switches as the spawner. */
    private static boolean mayAppear(ServerLevel level) {
        return level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING) && DinoModConfig.get().world().dinosaurs() > 0.0F;
    }

    // ---- who lives there

    /** Crosses off whoever has been missing for too long, and finds new parents among the others. */
    private void count(ServerLevel level) {
        for (Iterator<Map.Entry<UUID, Member>> entries = members.entrySet().iterator(); entries.hasNext(); ) {
            Map.Entry<UUID, Member> entry = entries.next();
            DinosaurEntity dinosaur = find(level, entry.getKey());
            Member member = entry.getValue();
            if (dinosaur != null) {
                member.grown = dinosaur.growth().isAdult();
                member.missing = 0;
            } else if ((member.missing += INTERVAL) > MISSING) {
                entries.remove();
            }
        }
        mother = isMember(mother, true) ? mother : heir(level, true);
        father = isMember(father, true) ? father : heir(level, false);
    }

    private boolean isMember(@Nullable UUID id, boolean grown) {
        Member member = id == null ? null : members.get(id);
        return member != null && (member.grown || !grown);
    }

    private @Nullable UUID heir(ServerLevel level, boolean female) {
        return members.entrySet().stream().filter(entry -> entry.getValue().grown).map(Map.Entry::getKey)
            .filter(id -> find(level, id) instanceof DinosaurEntity dinosaur && dinosaur.isFemale() == female).findFirst().orElse(null);
    }

    private static @Nullable DinosaurEntity find(ServerLevel level, @Nullable UUID id) {
        return id != null && level.getEntity(id) instanceof DinosaurEntity dinosaur && dinosaur.isAlive() ? dinosaur : null;
    }

    /** Null while it is busy or not at home. */
    private @Nullable DinosaurEntity parent(ServerLevel level, @Nullable UUID id) {
        DinosaurEntity dinosaur = find(level, id);
        return dinosaur != null && dinosaur.growth().isAdult() && !dinosaur.isKnockedOut() && dinosaur.getTarget() == null && dinosaur.threat() == null
            && dinosaur.position().subtract(Vec3.atCenterOf(place)).horizontalDistance() < RANGE + dinosaur.bodyRadius() * 2.0 ? dinosaur : null;
    }

    boolean remove(UUID id) {
        guard = id.equals(guard) ? null : guard;
        return members.remove(id) != null;
    }

    /** One of them stays while the other one looks for food. They only change when both are there. */
    private void changeShift(long now, @Nullable DinosaurEntity she, @Nullable DinosaurEntity he) {
        if (guard != null && (now < shiftEnds || she == null || he == null)) {
            return;
        }
        if (she != null && he != null) {
            guard = isGuard(she.getUUID()) ? he.getUUID() : isGuard(he.getUUID()) ? she.getUUID() : she.food().share() > he.food().share() ? she.getUUID() : he.getUUID();
        } else if (she != null || he != null) {
            guard = (she != null ? she : he).getUUID();
        }
        shiftEnds = now + SHIFT;
    }

    void robbed(ServerLevel level, Player thief) {
        for (UUID id : members.keySet()) {
            DinosaurEntity member = find(level, id);
            if (member != null && member.growth().isAdult() && (isParent(id) || member.nestDefence() != NestDefence.PARENTS) && member.closerThan(thief, HEARS_THIEF)) {
                member.nesting().chase(thief);
            }
        }
    }

    // ---- eggs

    /** A new egg, or a new member when somebody is missing. */
    private void reproduce(ServerLevel level, NestBlockEntity nest, DinosaurEntity she, DinosaurEntity he) {
        if (members.size() < nest.family() && !nest.isEmpty()) {
            DinosaurEgg egg = DinosaurEgg.from(nest.takeOldest());
            DinosaurEntity baby = egg == null ? null : egg.hatch(level, Vec3.atBottomCenterOf(place).add(0.0, 1.0, 0.0), 0.0F);
            if (baby != null) {
                join(baby);
            }
        } else {
            nest.lay(DinosaurEgg.of(she, he, level.random));
        }
    }

    // ---- moving in

    private void arrive(ServerLevel level, NestBlockEntity nest) {
        List<DinosaurEntity> grown = members.keySet().stream().map(id -> find(level, id)).filter(dinosaur -> dinosaur != null && dinosaur.growth().isAdult()).toList();
        boolean parent = grown.size() < 2;
        if (nest.species() == null || !(nest.species().create(level) instanceof DinosaurEntity next)) {
            arriving = 0;
            return;
        }
        double spread = parent ? PARENT_SPREAD : YOUNG_SPREAD;
        if (!settle(level, next, spread)) {
            if (++attempts > ATTEMPTS) {
                arriving = 0;
            }
            return;
        }
        RandomSource random = level.random;
        next.finalizeSpawn(level, level.getCurrentDifficultyAt(next.blockPosition()), MobSpawnType.STRUCTURE, null);
        if (parent) {
            next.setFemale(grown.isEmpty() || !grown.getFirst().isFemale());
        } else if (random.nextFloat() < YOUNG_CHANCE) {
            next.growth().set(Mth.nextFloat(random, YOUNGEST, OLDEST));
        }
        level.addFreshEntity(next);
        // Where nothing moves yet it would not be counted.
        ((DinosaurTracker) level).dinomod$dinosaurs().add(next);
        join(next);
        if (parent) {
            mother = next.isFemale() ? next.getUUID() : mother;
            father = next.isFemale() ? father : next.getUUID();
        }
        if (--arriving == 0 && nest.isEmpty()) {
            DinosaurEntity she = find(level, mother);
            DinosaurEntity he = find(level, father);
            for (int i = random.nextInt(NestBlockEntity.MOST_EGGS); i >= 0 && she != null && he != null; i--) {
                nest.lay(DinosaurEgg.of(she, he, random));
            }
        }
    }

    private void join(DinosaurEntity dinosaur) {
        Member member = new Member();
        member.grown = dinosaur.growth().isAdult();
        members.put(dinosaur.getUUID(), member);
        dinosaur.nesting().settle(place);
    }

    /** Looks for good ground first, and takes any place on which it can stand after that. */
    private boolean settle(ServerLevel level, DinosaurEntity dinosaur, double spread) {
        boolean cave = level.getHeight(Heightmap.Types.OCEAN_FLOOR, place.getX(), place.getZ()) > place.getY() + 4;
        double nearest = 2.5 + dinosaur.getBbWidth() / 2.0;
        for (int i = 0; i < TRIES * 2; i++) {
            double angle = level.random.nextDouble() * Math.TAU;
            double away = nearest + level.random.nextDouble() * (cave ? PARENT_SPREAD : spread);
            BlockPos column = place.offset((int) Math.round(Math.cos(angle) * away), 0, (int) Math.round(Math.sin(angle) * away));
            if (dinosaur.diving().isAquatic()) {
                if (level.isLoaded(column) && hover(level, dinosaur, column)) {
                    return true;
                }
            } else if (i < TRIES && !cave) {
                if (SpawnPlaces.settle(level, dinosaur, SpawnRule.Place.LAND, column)) {
                    return true;
                }
            } else if (level.isLoaded(column) && stand(level, dinosaur, column, cave)) {
                return true;
            }
        }
        return false;
    }

    /** Puts a fish into the water above this place, not far from the bottom. */
    private static boolean hover(ServerLevel level, DinosaurEntity dinosaur, BlockPos column) {
        double bottom = level.getHeight(Heightmap.Types.OCEAN_FLOOR, column.getX(), column.getZ()) + LOWEST;
        double highest = level.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ()) - dinosaur.getBbHeight();
        if (highest < bottom || !level.isWaterAt(BlockPos.containing(column.getX(), bottom, column.getZ()))) {
            return false;
        }
        dinosaur.moveTo(column.getX() + 0.5, Math.min(bottom + level.random.nextDouble() * HIGHER, highest), column.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        dinosaur.yBodyRot = dinosaur.getYRot();
        dinosaur.setYHeadRot(dinosaur.getYRot());
        return level.noCollision(dinosaur);
    }

    private static boolean stand(ServerLevel level, DinosaurEntity dinosaur, BlockPos column, boolean cave) {
        BlockPos feet = cave ? column.above(2) : level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        for (int down = 0; cave && down < 5 && level.getBlockState(feet.below()).isAir(); down++) {
            feet = feet.below();
        }
        if (!level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP) || !level.getFluidState(feet).isEmpty()) {
            return false;
        }
        dinosaur.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        dinosaur.yBodyRot = dinosaur.getYRot();
        dinosaur.setYHeadRot(dinosaur.getYRot());
        return level.noCollision(dinosaur);
    }

    // ---- saving

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        members.forEach((id, member) -> {
            CompoundTag saved = new CompoundTag();
            saved.putUUID(ID_TAG, id);
            saved.putBoolean(GROWN_TAG, member.grown);
            saved.putInt(MISSING_TAG, member.missing);
            list.add(saved);
        });
        tag.put(MEMBERS_TAG, list);
        if (mother != null) {
            tag.putUUID(MOTHER_TAG, mother);
        }
        if (father != null) {
            tag.putUUID(FATHER_TAG, father);
        }
        tag.putBoolean(SETTLED_TAG, settled);
        tag.putInt(ARRIVING_TAG, arriving);
        tag.putLong(NEXT_EGG_TAG, nextEgg);
        tag.putLong(VISITED_TAG, visited);
        return tag;
    }

    static WildNest load(BlockPos place, CompoundTag tag) {
        WildNest nest = new WildNest(place);
        for (Tag saved : tag.getList(MEMBERS_TAG, Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) saved;
            Member member = new Member();
            member.grown = entry.getBoolean(GROWN_TAG);
            member.missing = entry.getInt(MISSING_TAG);
            nest.members.put(entry.getUUID(ID_TAG), member);
        }
        nest.mother = tag.hasUUID(MOTHER_TAG) ? tag.getUUID(MOTHER_TAG) : null;
        nest.father = tag.hasUUID(FATHER_TAG) ? tag.getUUID(FATHER_TAG) : null;
        nest.settled = tag.getBoolean(SETTLED_TAG);
        nest.arriving = tag.getInt(ARRIVING_TAG);
        nest.nextEgg = tag.getLong(NEXT_EGG_TAG);
        nest.visited = tag.getLong(VISITED_TAG);
        return nest;
    }

    private static final class Member {
        private boolean grown;
        /** Ticks since anybody has seen it, counted only while the nest is loaded. */
        private int missing;
    }
}
