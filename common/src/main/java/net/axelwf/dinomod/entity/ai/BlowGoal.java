package net.axelwf.dinomod.entity.ai;

import java.util.List;
import net.axelwf.dinomod.entity.Blow;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Fights with blows that hit a whole area, see {@link Blow}. It does not matter to it where a target stands: it takes whatever reaches there,
 * and turns the closer end around if nothing does. It is slow, and pauses after each of them, so whoever pays attention can run.
 */
public final class BlowGoal extends HuntGoal {
    /** Ticks from the start of one blow to the next. */
    private static final int INTERVAL = 80;
    private static final int MORE = 30;
    /** Closer than this share of its reach it does not walk any further, but turns. */
    private static final double CLOSE = 0.85;

    private final float reach;
    private int nextBlow;

    /** @param reach how far its longest blow gets, in blocks at scale 1 */
    public BlowGoal(DinosaurEntity dinosaur, double speed, float reach, float maxHeight) {
        super(dinosaur, speed, new Reach(0.0F, reach), new Reach(0.0F, 0.0F), maxHeight, maxHeight);
        this.reach = reach;
    }

    @Override
    protected void attack(LivingEntity target, Vec3 point) {
        if (dinosaur.tickCount >= nextBlow && canBite() && !isTooHigh(target)) {
            List<Blow> fitting = dinosaur.blows().stream().filter(blow -> dinosaur.striking().reaches(blow, target)).toList();
            if (!fitting.isEmpty() && dinosaur.striking().perform(fitting.get(dinosaur.getRandom().nextInt(fitting.size())))) {
                nextBlow = dinosaur.tickCount + INTERVAL + dinosaur.getRandom().nextInt(MORE);
                navigation().stop();
                return;
            }
        }
        // The nearest point of something huge can be the tip of its tail, which is somewhere else a moment later.
        if (distance(target.position()) > reach * CLOSE && distance(point) > reach * CLOSE) {
            charge(target, point);
            return;
        }
        navigation().stop();
        Vec3 gap = target.position().subtract(dinosaur.position());
        dinosaur.turnTowards(gap.dot(dinosaur.forward()) < 0.0 && distance(target.position()) > reach / 2.0 ? dinosaur.position().subtract(gap) : target.position());
        if (isTooHigh(target)) {
            roar();
        }
    }
}
