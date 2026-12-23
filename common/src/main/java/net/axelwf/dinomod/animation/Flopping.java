package net.axelwf.dinomod.animation;

import net.minecraft.util.Mth;

/** What a body without legs does out of the water: it throws itself around, until it runs out of breath and lies there gasping. */
final class Flopping {
    /** Shares of its breath between which it gives up. */
    private static final float WEAK_FROM = 0.45F;
    private static final float WEAK_TO = 0.15F;
    private static final float BLEND_SPEED = 0.05F;

    private float weakness;
    private float weaknessO;

    /** @param breath share of what it has in the water */
    void tick(float breath) {
        weaknessO = weakness;
        weakness = Mth.approach(weakness, Mth.clamp((WEAK_FROM - breath) / (WEAK_FROM - WEAK_TO), 0.0F, 1.0F), BLEND_SPEED);
    }

    /** @param time seconds */
    void pose(Pose pose, AnimationSet set, double time, float partialTick) {
        Animation flop = set.get("stranded");
        flop.add(pose, (float) (time % flop.length()), 1.0F);
        Animation gasp = set.get("gasping");
        gasp.replace(pose, (float) (time % gasp.length()), Mth.lerp(partialTick, weaknessO, weakness));
    }
}
