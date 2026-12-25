package net.axelwf.dinomod.animation;

/** Something with one of our models, which knows how its body looks right now. */
public interface Posed {
    /**
     * Overwrites {@code pose} for drawing.
     *
     * @param animations the ones to play, which the client may have reloaded
     * @param headYaw turn of the head from the body, in radians
     */
    void poseForRender(Pose pose, AnimationSet animations, float partialTick, float headYaw, float headPitch);
}
