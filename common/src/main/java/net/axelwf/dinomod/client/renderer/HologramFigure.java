package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.animation.Bounds;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.animation.Skeleton;
import net.axelwf.dinomod.client.model.DinosaurModel;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.zoo.Exhibit;
import net.axelwf.dinomod.zoo.StandPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * An animal made of light, above a projector or on a screen. It is see-through, but only up to its front: one never sees its insides. Dark and light lines lie
 * across it at the same heights, no matter how it moves. Its places are blocks from the middle of the bottom of the projector.
 */
public final class HologramFigure {
    private static final float PIXEL = 1.0F / 16.0F;
    /** Models of creatures hang from 24 pixels above the ground. */
    private static final float MODEL_TOP = 24.0F * PIXEL;
    /** A small one gets as big as fits into this, in blocks. */
    private static final float HIGH = 2.05F;
    private static final float LONG = 3.4F;
    /** Its feet are so high above the ground, and those of a giant in its real size. */
    private static final float LIFT = 0.95F;
    private static final float GIANT_LIFT = 2.2F;
    /** Lines from its feet to its head, and how high one of them may be. */
    private static final float LINES = 32.0F;
    private static final float THINNEST = 0.03125F;
    private static final float THICKEST = 0.125F;
    private static final int[] SEE_THROUGH = {204, 133};
    /** One line is brighter and moves up, so many of them behind each other, and so many lines in a second. */
    private static final int BRIGHT = 247;
    private static final int BRIGHT_EVERY = 22;
    private static final float BRIGHT_SPEED = 7.0F;
    /** From dark to light. */
    private static final int[] TONES = {0x0B3169, 0x195AB8, 0x2F96FB, 0x4CC4FF, 0x78DCFF, 0xA8ECFF};
    /** Share of its darkest and lightest pixels that do not count, or a single eye would take all the contrast. */
    private static final float EXTREMES = 0.02F;
    /** Corners of a side that has been cut by two lines, with room to spare. */
    private static final int MOST_CORNERS = 10;
    /** On a screen it is so far in front of its frame that nothing of it ends up behind that. */
    private static final float SCREEN_DEPTH = 150.0F;
    private static final float SCREEN_EYE = 10000.0F;
    private static final float SCREEN_PITCH = 10.0F;
    /** Pictures that are kept. The one that nobody has looked at for the longest time makes room. */
    private static final int MOST_SKINS = 32;

    private static final Map<String, Skin> SKINS = new LinkedHashMap<>(16, 0.75F, true);
    private static int skinsMade;

    private final Exhibit exhibit;
    private final StandPose stance;
    private final DinosaurEntity dinosaur;
    private final DinosaurRenderer<DinosaurEntity> renderer;
    private final String look;
    private final float size;
    private final float lift;
    private final float line;
    /** Moves its middle to 0, before it is made smaller. */
    private final Vector3f middle;
    /** The box around it, no matter how far it has turned. */
    private final Bounds box;
    private final FigureMesh mesh = new FigureMesh();
    private float meshAt = Float.NaN;
    private float seconds;
    private double last = Double.NaN;
    private int drawnIn = -1;
    private boolean natural;

    private long[] order = new long[0];
    private float[] rest = new float[MOST_CORNERS * FigureMesh.CORNER];
    private float[] above = new float[MOST_CORNERS * FigureMesh.CORNER];
    private final float[] below = new float[MOST_CORNERS * FigureMesh.CORNER];
    private final Vector3f corner = new Vector3f();
    private final Vector3f up = new Vector3f();

    private record Skin(ResourceLocation texture, RenderType type) {
    }

    /** @param real whether it is as big as the living animal, and not only as big as a room has space for */
    public HologramFigure(Exhibit exhibit, StandPose stance, boolean real, Level level) {
        this.exhibit = exhibit;
        this.stance = stance;
        dinosaur = exhibit.likeness(level);
        renderer = renderer(dinosaur);
        look = exhibit.species().name() + new TreeMap<>(exhibit.colors());

        Skeleton skeleton = exhibit.species().skeleton();
        Matrix4f[] frames = skeleton.createFrames();
        // The model looks to the north.
        Matrix4f model = new Matrix4f().rotateY(Mth.PI).scale(dinosaur.getScale() * PIXEL);
        Pose resting = new Pose(skeleton);
        dinosaur.shape(resting, true);
        skeleton.apply(resting, frames);
        Bounds rest = Bounds.of(skeleton, frames, model);
        skeleton.apply(pose(0.0F), frames);
        Bounds now = Bounds.of(skeleton, frames, model);
        middle = new Vector3f(rest.min()).add(rest.max()).mul(-0.5F);
        middle.y = -now.min().y;
        float high = now.max().y - now.min().y;
        float wide = Math.max(widest(rest), widest(now));
        // Somebody who sleeps does not get bigger than the others.
        size = real ? 1.0F : Math.min(HIGH / Math.max(high, rest.max().y - rest.min().y), LONG / wide);
        lift = real ? Mth.clamp(LIFT + (high - HIGH) * 0.15F, LIFT, GIANT_LIFT) : LIFT;
        line = Mth.clamp(high * size / LINES, THINNEST, THICKEST);
        float around = 0.0F;
        for (Bounds one : new Bounds[] {rest, now}) {
            float x = Math.max(Math.abs(one.min().x + middle.x), Math.abs(one.max().x + middle.x));
            float z = Math.max(Math.abs(one.min().z + middle.z), Math.abs(one.max().z + middle.z));
            around = Math.max(around, (float) Mth.length(x, z) * size);
        }
        // A roar or a flap reaches a bit further.
        around = Math.max(around * 1.1F, 0.8F);
        box = new Bounds(new Vector3f(-around, 0.0F, -around), new Vector3f(around, lift + high * size * 1.2F + 0.2F, around));
    }

    private static float widest(Bounds bounds) {
        return Math.max(bounds.max().x - bounds.min().x, bounds.max().z - bounds.min().z);
    }

    @SuppressWarnings("unchecked")
    private static DinosaurRenderer<DinosaurEntity> renderer(DinosaurEntity dinosaur) {
        EntityRenderer<? super DinosaurEntity> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(dinosaur);
        return (DinosaurRenderer<DinosaurEntity>) (EntityRenderer<?>) renderer;
    }

    /** Whether resources have been reloaded since it was made. */
    public boolean isOutdated() {
        return renderer != renderer(dinosaur);
    }

    public Bounds box() {
        return box;
    }

    /** Units for a block with which it fits into this much room, no matter how far it has turned. */
    public float scaleFor(float width, float height) {
        // Its box has a bit of room around it.
        return Math.min(width * 1.1F / (2.0F * box.max().x), height * 1.15F / (box.max().y - lift));
    }

    /** On a screen it can also be shown as it is, with its real colors. */
    public void setNatural(boolean natural) {
        this.natural = natural;
    }

    /** How big it is compared to the living animal. */
    public float size() {
        return size;
    }

    /** How far its feet are above the ground. */
    public float lift() {
        return lift;
    }

    public float seconds() {
        return seconds;
    }

    /**
     * Whether this is the first time in this frame. The game asks twice for whatever is bigger than its block, and light on light would be brighter.
     *
     * @param frame number of the one that is drawn now
     */
    boolean isFirst(int frame) {
        boolean first = drawnIn != frame;
        drawnIn = frame;
        return first;
    }

    /** @param now in ticks. While it stands still, no time goes by for it */
    public void advance(double now, boolean moves) {
        if (moves && now > last) {
            // After it has stood still or out of sight it goes on where it was.
            seconds += (float) Math.min(now - last, 2.0) / 20.0F;
        }
        last = now;
    }

    // ---- its look

    /** Has to be called when resources reload. */
    static void forget() {
        SKINS.values().forEach(skin -> Minecraft.getInstance().getTextureManager().release(skin.texture()));
        SKINS.clear();
    }

    private RenderType skin() {
        String look = (natural ? "natural " : "") + this.look;
        Skin skin = SKINS.get(look);
        if (skin == null) {
            if (SKINS.size() >= MOST_SKINS) {
                Skin oldest = SKINS.remove(SKINS.keySet().iterator().next());
                Minecraft.getInstance().getTextureManager().release(oldest.texture());
            }
            NativeImage image = renderer.painting(dinosaur);
            if (!natural) {
                lighten(image);
            }
            ResourceLocation id = DinoMod.id("dynamic/hologram/" + skinsMade++);
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
            skin = new Skin(id, natural ? RenderType.entityCutoutNoCull(id) : HologramRenderType.of(id));
            SKINS.put(look, skin);
        }
        return skin.type();
    }

    /** Only how light a pixel is stays, in a few blue tones. */
    static void lighten(NativeImage image) {
        int width = image.getWidth();
        int pixels = width * image.getHeight();
        int[] counts = new int[256];
        int total = 0;
        for (int i = 0; i < pixels; i++) {
            int pixel = image.getPixelRGBA(i % width, i / width);
            if (FastColor.ABGR32.alpha(pixel) != 0) {
                counts[RegionTextures.lightness(pixel)]++;
                total++;
            }
        }
        int extremes = (int) (total * EXTREMES);
        int dark = 0;
        for (int darker = counts[0]; dark < 254 && darker <= extremes; darker += counts[dark]) {
            dark++;
        }
        int light = 255;
        for (int lighter = counts[255]; light > dark + 1 && lighter <= extremes; lighter += counts[light]) {
            light--;
        }
        for (int i = 0; i < pixels; i++) {
            int pixel = image.getPixelRGBA(i % width, i / width);
            if (FastColor.ABGR32.alpha(pixel) != 0) {
                int tone = TONES[Mth.clamp((RegionTextures.lightness(pixel) - dark) * TONES.length / (light - dark), 0, TONES.length - 1)];
                image.setPixelRGBA(i % width, i / width, FastColor.ABGR32.color(255, tone & 0xFF, tone >> 8 & 0xFF, tone >> 16));
            }
        }
    }

    // ---- drawing it

    private Pose pose(float seconds) {
        Pose pose = stance.moving(exhibit, seconds);
        dinosaur.shape(pose, stance.isGrounded());
        return pose;
    }

    private void updateMesh() {
        if (meshAt == seconds) {
            return;
        }
        meshAt = seconds;
        mesh.clear();
        dinosaur.holdStill(pose(seconds));
        DinosaurModel<DinosaurEntity> model = renderer.getModel();
        model.setupAnim(dinosaur, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        PoseStack stack = new PoseStack();
        stack.translate(0.0F, lift, 0.0F);
        stack.scale(size, size, size);
        stack.translate(middle.x, middle.y, middle.z);
        stack.scale(dinosaur.getScale(), dinosaur.getScale(), dinosaur.getScale());
        stack.mulPose(Axis.YP.rotationDegrees(180.0F));
        stack.scale(-1.0F, -1.0F, 1.0F);
        stack.translate(0.0F, -MODEL_TOP, 0.0F);
        model.root().render(stack, mesh, 0, OverlayTexture.NO_OVERLAY);
    }

    /** @param eye where one looks at it from, in its own blocks */
    public void draw(PoseStack.Pose pose, MultiBufferSource buffers, Vector3f eye) {
        updateMesh();
        float[] sides = mesh.floats();
        int count = 0;
        if (order.length < mesh.sides()) {
            order = new long[mesh.sides()];
        }
        for (int side = 0; side < mesh.sides(); side++) {
            int at = side * FigureMesh.SIDE;
            int facing = at + FigureMesh.CORNERS * FigureMesh.CORNER;
            // Opposite corners.
            int other = at + 2 * FigureMesh.CORNER;
            float x = eye.x - (sides[at] + sides[other]) / 2.0F;
            float y = eye.y - (sides[at + 1] + sides[other + 1]) / 2.0F;
            float z = eye.z - (sides[at + 2] + sides[other + 2]) / 2.0F;
            if (x * sides[facing] + y * sides[facing + 1] + z * sides[facing + 2] > 0.0F) {
                order[count++] = (long) Float.floatToIntBits(x * x + y * y + z * z) << 32 | side;
            }
        }
        // The closest first, see HologramRenderType.
        Arrays.sort(order, 0, count);
        VertexConsumer buffer = buffers.getBuffer(skin());
        pose.transformNormal(0.0F, 1.0F, 0.0F, up);
        int bright = (int) (seconds * BRIGHT_SPEED) % BRIGHT_EVERY;
        for (int i = 0; i < count; i++) {
            drawSide(sides, (int) order[i] * FigureMesh.SIDE, bright, pose.pose(), buffer);
        }
    }

    /**
     * Draws it right away on a screen, from the front and a little from above.
     *
     * @param x of its middle
     * @param y of the ground under its feet
     * @param scale units of the pose for a block
     * @param yaw how far it has turned, in degrees
     */
    public void draw(GuiGraphics graphics, float x, float y, float scale, float yaw) {
        PoseStack pose = graphics.pose();
        graphics.flush();
        pose.pushPose();
        pose.translate(x, y, SCREEN_DEPTH);
        Vector3f eye = pose.last().pose().transformPosition(new Vector3f());
        eye.z = SCREEN_EYE;
        // Screens count downwards.
        pose.scale(scale, -scale, scale);
        pose.mulPose(Axis.XP.rotationDegrees(SCREEN_PITCH));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(0.0F, -lift, 0.0F);
        Lighting.setupForEntityInInventory();
        if (natural) {
            updateMesh();
            mesh.draw(pose.last(), graphics.bufferSource().getBuffer(skin()), LightTexture.FULL_BRIGHT, -1);
        } else {
            draw(pose.last(), graphics.bufferSource(), new Matrix4f(pose.last().pose()).invert().transformPosition(eye));
        }
        graphics.flush();
        Lighting.setupFor3DItems();
        pose.popPose();
    }

    /** Cuts it wherever a line begins. */
    private void drawSide(float[] sides, int at, int bright, Matrix4f place, VertexConsumer buffer) {
        float facing = sides[at + FigureMesh.CORNERS * FigureMesh.CORNER + 1];
        int shade = facing > 0.6F ? 255 : facing < -0.4F ? 184 : 224;
        System.arraycopy(sides, at, rest, 0, FigureMesh.CORNERS * FigureMesh.CORNER);
        int corners = FigureMesh.CORNERS;
        float low = Float.POSITIVE_INFINITY;
        float high = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < corners; i++) {
            low = Math.min(low, rest[i * FigureMesh.CORNER + 1]);
            high = Math.max(high, rest[i * FigureMesh.CORNER + 1]);
        }
        int number = Mth.floor(low / line);
        for (; (number + 1) * line < high; number++) {
            float height = (number + 1) * line;
            int under = 0;
            int over = 0;
            for (int i = 0; i < corners; i++) {
                int from = i * FigureMesh.CORNER;
                int to = (i + 1) % corners * FigureMesh.CORNER;
                float before = rest[from + 1] - height;
                float after = rest[to + 1] - height;
                if (before <= 0.0F) {
                    System.arraycopy(rest, from, below, under++ * FigureMesh.CORNER, FigureMesh.CORNER);
                }
                if (before >= 0.0F) {
                    System.arraycopy(rest, from, above, over++ * FigureMesh.CORNER, FigureMesh.CORNER);
                }
                if (before * after < 0.0F) {
                    float share = before / (before - after);
                    for (int k = 0; k < FigureMesh.CORNER; k++) {
                        float value = rest[from + k] + (rest[to + k] - rest[from + k]) * share;
                        below[under * FigureMesh.CORNER + k] = value;
                        above[over * FigureMesh.CORNER + k] = value;
                    }
                    under++;
                    over++;
                }
            }
            write(below, under, color(number, bright, shade), place, buffer);
            float[] left = rest;
            rest = above;
            above = left;
            corners = over;
        }
        write(rest, corners, color(number, bright, shade), place, buffer);
    }

    private static int color(int line, int bright, int shade) {
        return FastColor.ARGB32.color(Math.floorMod(line, BRIGHT_EVERY) == bright ? BRIGHT : SEE_THROUGH[line & 1], shade, shade, shade);
    }

    /** A flat shape with any number of corners, in pieces with four. */
    private void write(float[] shape, int corners, int color, Matrix4f place, VertexConsumer buffer) {
        for (int i = 1; i < corners - 1; i += 2) {
            corner(shape, 0, color, place, buffer);
            corner(shape, i, color, place, buffer);
            corner(shape, i + 1, color, place, buffer);
            corner(shape, Math.min(i + 2, corners - 1), color, place, buffer);
        }
    }

    private void corner(float[] shape, int number, int color, Matrix4f place, VertexConsumer buffer) {
        int at = number * FigureMesh.CORNER;
        place.transformPosition(shape[at], shape[at + 1], shape[at + 2], corner);
        buffer.addVertex(corner.x, corner.y, corner.z, color, shape[at + 3], shape[at + 4], OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT, up.x, up.y, up.z);
    }
}
