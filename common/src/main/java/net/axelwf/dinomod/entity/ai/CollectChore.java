package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Work.Activity;
import net.axelwf.dinomod.work.WorkAntennaBlockEntity;
import net.minecraft.util.RandomSource;

/** Picks up everything that lies around the antenna, see {@link Collecting}. */
public final class CollectChore implements Chore {
    private static final double SPEED = 1.5;
    private static final int PAUSE = 5;
    private static final int RETRY = 40;

    private final DinosaurEntity dinosaur;
    private final Collecting collecting;

    public CollectChore(DinosaurEntity dinosaur, double reach) {
        this.dinosaur = dinosaur;
        this.collecting = new Collecting(dinosaur, reach, SPEED, stack -> dinosaur.work().hasRoom(), stack -> dinosaur.work().stow(stack));
    }

    @Override
    public boolean find(WorkAntennaBlockEntity antenna) {
        return collecting.find(antenna.center(), WorkAntennaBlockEntity.RANGE);
    }

    @Override
    public void start() {
        collecting.start();
    }

    @Override
    public void tick(WorkAntennaBlockEntity antenna) {
        collecting.tick();
    }

    @Override
    public boolean isActive() {
        return collecting.isActive();
    }

    @Override
    public boolean isBusy() {
        return dinosaur.isPickingUp();
    }

    @Override
    public boolean stop() {
        return collecting.stop();
    }

    @Override
    public int pause(RandomSource random) {
        return PAUSE;
    }

    @Override
    public int retry() {
        return RETRY;
    }

    @Override
    public Activity activity() {
        return Activity.COLLECTING;
    }
}
