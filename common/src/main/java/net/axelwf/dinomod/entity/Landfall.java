package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.nest.BeachRoute;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import org.jetbrains.annotations.Nullable;

/** What a turtle has to do on land: a female that comes out of the sea to bury her eggs, or a young one on its way from there. */
public final class Landfall {
    private static final String TAG = "Landfall";
    private static final String ROUTE_TAG = "Route";
    private static final String PHASE_TAG = "Phase";
    private static final String STEP_TAG = "Step";
    private static final String WORKED_TAG = "Worked";
    private static final String AGE_TAG = "Age";
    private static final String SEA_TAG = "Sea";
    private static final String STAYS_TAG = "Stays";

    private final DinosaurEntity dinosaur;
    private @Nullable BeachRoute route;
    private Phase phase = Phase.COME;
    /** Where she is on that part of her way. */
    private int step;
    /** Ticks she has spent on this phase, without what she did in between. */
    private int worked;
    /** Ticks since she left. */
    private int age;
    private @Nullable BlockPos sea;
    private boolean stays;

    /** In this order. */
    public enum Phase {
        COME,
        CLIMB,
        DIG,
        LAY,
        COVER,
        LEAVE
    }

    Landfall(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    public void begin(BeachRoute route) {
        this.route = route;
        age = 0;
        enter(Phase.COME);
    }

    public void end() {
        route = null;
    }

    public @Nullable BeachRoute route() {
        return route;
    }

    public Phase phase() {
        return phase;
    }

    public void enter(Phase phase) {
        this.phase = phase;
        step = 0;
        worked = 0;
    }

    public int step() {
        return step;
    }

    public void advance() {
        step++;
    }

    public int work() {
        return ++worked;
    }

    public int grow() {
        return ++age;
    }

    /** Whether she is out of the water for her nest. Nobody may disturb her then. */
    public boolean isAshore() {
        return route != null && !dinosaur.isInWater();
    }

    /** @param stays whether it lives in this sea afterwards. The others leave for good */
    public void runTo(BlockPos sea, boolean stays) {
        this.sea = sea;
        this.stays = stays;
    }

    /** Where a young one is going, or null. */
    public @Nullable BlockPos sea() {
        return sea;
    }

    public boolean stays() {
        return stays;
    }

    public void arrive() {
        sea = null;
    }

    void save(CompoundTag tag) {
        if (route == null && sea == null) {
            return;
        }
        CompoundTag saved = new CompoundTag();
        if (route != null) {
            saved.put(ROUTE_TAG, route.save());
            saved.putString(PHASE_TAG, phase.name());
            saved.putInt(STEP_TAG, step);
            saved.putInt(WORKED_TAG, worked);
            saved.putInt(AGE_TAG, age);
        }
        if (sea != null) {
            saved.put(SEA_TAG, NbtUtils.writeBlockPos(sea));
            saved.putBoolean(STAYS_TAG, stays);
        }
        tag.put(TAG, saved);
    }

    void load(CompoundTag tag) {
        CompoundTag saved = tag.getCompound(TAG);
        route = saved.contains(ROUTE_TAG) ? BeachRoute.load(saved.getCompound(ROUTE_TAG)) : null;
        phase = Phase.COME;
        for (Phase known : Phase.values()) {
            if (known.name().equals(saved.getString(PHASE_TAG))) {
                phase = known;
            }
        }
        step = saved.getInt(STEP_TAG);
        worked = saved.getInt(WORKED_TAG);
        age = saved.getInt(AGE_TAG);
        sea = NbtUtils.readBlockPos(saved, SEA_TAG).orElse(null);
        stays = saved.getBoolean(STAYS_TAG);
    }
}
