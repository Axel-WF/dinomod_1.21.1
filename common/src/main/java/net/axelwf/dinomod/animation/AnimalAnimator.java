package net.axelwf.dinomod.animation;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Blends what a small animal does into one pose: standing, walking, running and falling by itself, and on top of that the {@link Move}s
 * it is told to do. The small brother of {@link DinosaurAnimator}. Only clients need it, because nothing is hit by its bones.
 */
public final class AnimalAnimator {
    private static final float TICKS_PER_SECOND = 20.0F;
    /** It falls when it has gone down for this long, so that a step does not count. */
    private static final int MIN_FALL_TICKS = 3;
    private static final float FALL_BLEND_SPEED = 0.34F;
    /** How far it can turn its head, in radians. */
    private static final float MAX_TURN = 75.0F * Mth.DEG_TO_RAD;

    private final Gait gait;
    /** The bones that turn when it looks somewhere. */
    private final int[] neck;
    private final List<Turn> turns;
    /** What it does now, and what it is just coming out of. */
    private final List<Layer> layers = new ArrayList<>(2);
    private int fallTicks;
    private float falling;
    private float fallingO;

    /**
     * @param walkStride blocks one walk cycle covers at scale 1
     * @param runStride the same for the run
     */
    public AnimalAnimator(Skeleton skeleton, AnimationSet animations, float walkStride, float runStride, List<Turn> turns) {
        this.gait = new Gait(animations, walkStride, runStride, 0.0F, 0.0F);
        this.turns = turns;
        this.neck = turns.stream().mapToInt(turn -> skeleton.index(turn.bone())).toArray();
    }

    /** Starts a move, or only ends the current one when given null. */
    public void play(@Nullable Move next) {
        layers.forEach(layer -> layer.over = true);
        if (next != null) {
            layers.add(new Layer(next));
        }
    }

    /**
     * @param distance blocks walked this tick at scale 1, negative when backing up
     * @param sinking whether it is in the air and on its way down
     */
    public void tick(float distance, boolean sinking) {
        fallTicks = sinking ? fallTicks + 1 : 0;
        fallingO = falling;
        falling = Mth.approach(falling, fallTicks >= MIN_FALL_TICKS ? 1.0F : 0.0F, FALL_BLEND_SPEED);
        gait.tick(distance, false, false, false);
        if (!layers.isEmpty()) {
            layers.removeIf(Layer::isGone);
            layers.forEach(Layer::tick);
        }
    }

    /**
     * Overwrites the pose with the current one.
     *
     * @param set the animations to play, which the client may have reloaded
     * @param headYaw turn of the head from the body, in radians
     * @param age ticks for breathing
     * @param own the end of the names of animations that only animals of its age play, or nothing
     */
    public void pose(Pose pose, AnimationSet set, double age, float partialTick, float headYaw, float headPitch, String own) {
        pose.clear();
        double time = (age + partialTick) / TICKS_PER_SECOND;
        gait.pose(pose, set, time, partialTick);
        float attention = 1.0F;
        float fall = Mth.lerp(partialTick, fallingO, falling);
        if (fall > 0.0F) {
            Animation flap = set.get("flap");
            flap.replace(pose, (float) (time % flap.length()), fall);
        }
        for (Layer layer : layers) {
            float weight = layer.apply(pose, set, partialTick, own);
            if (!layer.move.looksAround()) {
                attention *= 1.0F - weight;
            }
        }
        float yaw = Mth.clamp(headYaw, -MAX_TURN, MAX_TURN) * attention;
        for (int i = 0; i < neck.length; i++) {
            pose.rotate(neck[i], headPitch * attention * turns.get(i).pitch(), yaw * turns.get(i).yaw(), 0.0F);
        }
    }

    /**
     * What one bone does when it looks somewhere.
     *
     * @param yaw its share of the turn to the side
     * @param pitch its share of looking up or down
     */
    public record Turn(String bone, float yaw, float pitch) {
    }

    private static final class Layer {
        private final Move move;
        private int ticks;
        private float weight;
        private float weightO;
        private boolean over;

        private Layer(Move move) {
            this.move = move;
        }

        private void tick() {
            ticks++;
            weightO = weight;
            weight = Mth.approach(weight, over ? 0.0F : 1.0F, 1.0F / (move.fade() * TICKS_PER_SECOND));
        }

        private boolean isGone() {
            return over && weight == 0.0F;
        }

        /** Returns how much of the body does this. */
        private float apply(Pose pose, AnimationSet set, float partialTick, String own) {
            float smooth = Mth.lerp(partialTick, weightO, weight);
            smooth = smooth * smooth * (3.0F - 2.0F * smooth);
            Animation animation = set.get(set.has(move.animation() + own) ? move.animation() + own : move.animation());
            float time = Math.max(ticks - 1 + partialTick, 0.0F) / TICKS_PER_SECOND;
            animation.replace(pose, move.loops() ? time % animation.length() : time, smooth);
            return smooth;
        }
    }
}
