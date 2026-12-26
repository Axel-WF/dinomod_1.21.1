package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Walks back to where it belongs when it is too far away and nothing else is going on: a wild one to its nest, a tame one to where it was told to
 * wander or to stay. Wild ones that fly do that in {@link SoarGoal}.
 */
public final class HomeGoal extends Goal {
    private static final double SPEED = 1.2;
    private static final int PATH_INTERVAL = 40;
    /** Share of its range at which it is close enough again. */
    private static final double CLOSE = 0.6;
    /** The same for a single spot, in blocks, plus a share of its size. */
    private static final double ARRIVAL_DISTANCE = 1.5;
    private static final double ARRIVAL_SHARE = 0.25;
    /** It tries this long, and then does something else for a while. */
    private static final int PATIENCE = 1200;
    private static final int BREAK_TICKS = 600;

    private final DinosaurEntity dinosaur;
    private int nextPath;
    private int nextTry;
    private int until;

    public HomeGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    /** Null if it belongs nowhere. */
    private @Nullable Vec3 home() {
        if (dinosaur.isTame()) {
            return dinosaur.residing().spot();
        }
        BlockPos nest = dinosaur.flying().canFly() ? null : dinosaur.nesting().home();
        return nest == null ? null : Vec3.atBottomCenterOf(nest);
    }

    private double range() {
        return dinosaur.isTame() ? dinosaur.residing().range() : dinosaur.nesting().range();
    }

    private double distance(Vec3 home) {
        return home.subtract(dinosaur.position()).horizontalDistance();
    }

    private boolean isClose(Vec3 home) {
        return distance(home) <= Math.max(range() * CLOSE, ARRIVAL_DISTANCE + dinosaur.bodyRadius() * ARRIVAL_SHARE);
    }

    private boolean isFree() {
        return (!dinosaur.isFree() || dinosaur.isTame() && dinosaur.diving().isAquatic()) && dinosaur.getTarget() == null && dinosaur.threat() == null && dinosaur.herding().target() == null;
    }

    @Override
    public boolean canUse() {
        Vec3 home = dinosaur.tickCount >= nextTry && isFree() ? home() : null;
        return home != null && distance(home) >= range();
    }

    @Override
    public boolean canContinueToUse() {
        Vec3 home = dinosaur.tickCount < until && isFree() ? home() : null;
        return home != null && !isClose(home);
    }

    @Override
    public void start() {
        // Not all of them in the same tick.
        nextPath = dinosaur.tickCount + dinosaur.getRandom().nextInt(PATH_INTERVAL / 2);
        until = dinosaur.tickCount + PATIENCE;
        ((DinosaurNavigation) dinosaur.getNavigation()).setMaySwim(true);
    }

    @Override
    public void stop() {
        boolean late = dinosaur.tickCount >= until;
        nextTry = late ? dinosaur.tickCount + BREAK_TICKS : 0;
        dinosaur.getNavigation().stop();
        ((DinosaurNavigation) dinosaur.getNavigation()).setMaySwim(false);
        Vec3 home = home();
        if (dinosaur.isTame() && home != null && (late || isFree() && isClose(home))) {
            dinosaur.residing().arrive();
        }
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        Vec3 home = home();
        if (home == null) {
            return;
        }
        DinosaurNavigation navigation = (DinosaurNavigation) dinosaur.getNavigation();
        if (dinosaur.diving().isAquatic()) {
            Vec3 middle = dinosaur.diving().center().subtract(dinosaur.position());
            dinosaur.diving().swimTowards(home.add(middle), dinosaur.diving().motion().speed());
        } else if (!navigation.closeIn(home, SPEED) && dinosaur.tickCount >= nextPath) {
            nextPath = dinosaur.tickCount + PATH_INTERVAL;
            navigation.moveTo(home.x, home.y, home.z, SPEED);
        }
    }
}
