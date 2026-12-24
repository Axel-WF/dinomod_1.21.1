package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Sits in the dark for a long time, and gets out of the light quickly. A tame one strolls like any other. */
public final class LurkGoal extends StrollGoal {
    private static final int TRIES = 10;
    /** From this light level on it looks for a darker place. */
    private static final int BRIGHT = 8;
    /** On average, in ticks. */
    private static final int HURRIED = 20;
    private static final int PATIENT = 300;

    private final DinosaurEntity dinosaur;

    public LurkGoal(DinosaurEntity dinosaur, double speed) {
        super(dinosaur, speed);
        this.dinosaur = dinosaur;
    }

    @Override
    public boolean canUse() {
        setInterval(dinosaur.isTame() ? DEFAULT_INTERVAL : brightness(dinosaur.position()) >= BRIGHT ? HURRIED : PATIENT);
        return super.canUse();
    }

    @Override
    protected @Nullable Vec3 getPosition() {
        if (dinosaur.isTame()) {
            return super.getPosition();
        }
        Vec3 darkest = null;
        for (int i = 0; i < TRIES; i++) {
            Vec3 place = super.getPosition();
            if (place != null && (darkest == null || brightness(place) < brightness(darkest))) {
                darkest = place;
            }
        }
        // Better to stay than to step into the light.
        return darkest == null || brightness(darkest) >= BRIGHT && brightness(dinosaur.position()) < BRIGHT ? null : darkest;
    }

    private int brightness(Vec3 place) {
        return dinosaur.level().getMaxLocalRawBrightness(BlockPos.containing(place));
    }
}
