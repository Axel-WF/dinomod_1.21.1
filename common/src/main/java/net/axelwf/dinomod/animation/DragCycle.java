package net.axelwf.dinomod.animation;

import net.minecraft.util.Mth;

/** Pulling something backwards with the jaws, over the ground or in the water. The tugs follow the distance, like steps. */
final class DragCycle {
    private static final float BLEND_SPEED = 0.2F;

    private float weight;
    private float weightO;
    private float beats;
    private float beatsO;

    /**
     * @param cycle share of one cycle it went backwards in this tick
     * @param dragging whether it pulls at something, or at least holds it without walking on
     * @param covered whether something else moves the whole body. All of that ends where this begins
     */
    void tick(float cycle, boolean dragging, boolean covered) {
        weightO = weight;
        beatsO = beats;
        weight = Mth.approach(weight, dragging ? 1.0F : 0.0F, BLEND_SPEED);
        if (covered) {
            beats = 0.0F;
            beatsO = 0.0F;
        } else {
            beats += cycle;
        }
    }

    /** @param afloat how much the water carries it, from 0 to 1 */
    void pose(Pose pose, AnimationSet set, float partialTick, float afloat) {
        float weight = Mth.lerp(partialTick, weightO, this.weight);
        if (weight <= 0.0F) {
            return;
        }
        float beat = Mth.frac(Mth.lerp(partialTick, beatsO, beats));
        Animation walking = set.get("drag");
        walking.replace(pose, beat * walking.length(), weight);
        if (afloat > 0.0F) {
            Animation swimming = set.get("drag_swim");
            // It covers part of the one before it.
            swimming.replace(pose, beat * swimming.length(), weight * afloat);
        }
    }
}
