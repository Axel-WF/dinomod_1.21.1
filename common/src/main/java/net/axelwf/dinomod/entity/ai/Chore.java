package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.Work.Activity;
import net.axelwf.dinomod.work.WorkAntennaBlockEntity;
import net.minecraft.util.RandomSource;

/** One kind of work at an antenna. {@link WorkGoal} says when it is time for that, and brings home what it puts into the bag. */
public interface Chore {
    /** Looks for something to do around the antenna and remembers it. Returns whether there is anything. */
    boolean find(WorkAntennaBlockEntity antenna);

    /** Sets off for it. */
    void start();

    /** Goes on with it. Runs every tick. */
    void tick(WorkAntennaBlockEntity antenna);

    /** Whether there is still something to do about what it found. */
    boolean isActive();

    /** Whether it is right in the middle of it, instead of on the way there. Then it takes as long as it takes. */
    boolean isBusy();

    /** Forgets what it found. Returns whether it got it done. */
    boolean stop();

    /** Ticks until the next one, after it got one done. */
    int pause(RandomSource random);

    /** The same after there was nothing to do. */
    int retry();

    /** What it says about that on the screen of the antenna. */
    Activity activity();
}
