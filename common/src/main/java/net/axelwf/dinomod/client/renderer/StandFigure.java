package net.axelwf.dinomod.client.renderer;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.animation.Bounds;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.animation.Skeleton;
import net.axelwf.dinomod.client.model.BedrockGeometry;
import net.axelwf.dinomod.client.model.DinosaurModel;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.entity.GrowthStage;
import net.axelwf.dinomod.zoo.Exhibit;
import net.axelwf.dinomod.zoo.SkeletonStandBlockEntity;
import net.axelwf.dinomod.zoo.StandPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Somebody on a {@link SkeletonStandBlockEntity}, as a skeleton or embalmed. Everything about it is worked out once, and it is thrown away as soon
 * as something changes. Its places are blocks from the middle of the bottom of the stand, whose sign looks to the south.
 */
public final class StandFigure {
    private static final float PIXEL = 1.0F / 16.0F;
    /** Models of creatures hang from 24 pixels above the ground. */
    private static final float MODEL_TOP = 24.0F * PIXEL;
    private static final float PLATE = 2.0F * PIXEL;
    /** Everything between a stand and the end of its sign. */
    private static final float EDGE = 0.5F;
    /** The nearest point of whoever stands behind it, half a block away. */
    private static final float BEHIND = -EDGE - 0.5F;
    /** The highest point of whoever hangs. */
    private static final float HANGING_TOP = 0.1F;
    /** The ends of the wires, one after the other around the hook. */
    private static final float EYELET = 5.5F * PIXEL;
    private static final float EYELET_HEIGHT = 12.25F * PIXEL;
    private static final float[][] CORNERS = {{-1.0F, -1.0F}, {1.0F, -1.0F}, {1.0F, 1.0F}, {-1.0F, 1.0F}};
    private static final float WIRE_WIDTH = 0.025F;
    private static final int WIRE_COLOR = 0xFF96A0AA;
    /** How much higher a place has to be for each block it is further from the middle, or a wire holds it somewhere else. */
    private static final float WIRE_SPREAD = 0.6F;
    private static final RenderType WIRE = RenderType.entityCutoutNoCull(ResourceLocation.withDefaultNamespace("textures/misc/white.png"));
    /** The rod that carries whoever swims, because its fins reach lower than its belly. In blocks, and only if there is at least this much room. */
    private static final float ROD_WIDTH = 0.14F;
    private static final float ROD_FROM = 0.15F;
    private static final int ROD_COLOR = 0xFF3C4248;
    private static final int UNTINTED = -1;
    /** Room for a line on the sign, in pixels of its letters, and how small those may get before a line is cut. */
    private static final int LINE_WIDTH = 74;
    private static final float SMALLEST_LINE = 0.55F;
    private static final String CUT = "\u2026";
    private static final Matrix4f VIEW = new Matrix4f();

    /** By species, and a new one whenever resources reload. */
    private static Map<String, Bones> known = new HashMap<>();

    private final Map<String, Bones> source = known;
    private final DinosaurEntity dinosaur;
    /** Null if it is embalmed. */
    private final @Nullable FigureMesh mesh;
    private final @Nullable RenderType texture;
    /** Null on the ground. */
    private final @Nullable FigureMesh wires;
    /** Null for whoever has legs, or hangs. */
    private final @Nullable FigureMesh rod;
    private final Quaternionf turned;
    /** Moves its middle to 0, before it is turned. */
    private final Vector3f middle;
    /** How far it is moved to the south after that. */
    private final float distance;
    private final Skeleton skeleton;
    /** Where its bones are, and what moves them onto the stand. */
    private final Matrix4f[] frames;
    private final Matrix4f whole;
    private final Bounds box;
    private final List<Line> sign;
    private @Nullable AABB worldBox;
    private @Nullable Direction worldFacing;
    private int drawnIn = -1;
    private final Matrix4f drawnAt = new Matrix4f();

    /**
     * A line on the sign.
     *
     * @param width in pixels of its letters
     * @param size of those compared to the others
     */
    record Line(FormattedCharSequence text, int width, float size) {
        private static Line of(Component text) {
            Font font = Minecraft.getInstance().font;
            int most = Mth.floor(LINE_WIDTH / SMALLEST_LINE);
            FormattedCharSequence line = font.width(text) <= most ? text.getVisualOrderText()
                : Component.literal(font.substrByWidth(text, most - font.width(CUT)).getString() + CUT).getVisualOrderText();
            int width = font.width(line);
            return new Line(line, width, Math.min((float) LINE_WIDTH / width, 1.0F));
        }
    }

    /** @param parts in the order of the skeleton */
    record Bones(ModelPart root, List<ModelPart> parts, Skeleton skeleton, RenderType texture) {
        /** Kept until resources reload. */
        static Bones of(String species) {
            return known.computeIfAbsent(species, Bones::load);
        }

        private static Bones load(String species) {
            ResourceManager resources = Minecraft.getInstance().getResourceManager();
            JsonObject geometry = DinosaurRenderer.read(resources, DinosaurSpecies.skeletonGeometryPath(species));
            Skeleton skeleton = Skeleton.read(geometry);
            ModelPart root = BedrockGeometry.bake(geometry);
            // Some of them are open shells, so both sides have to show.
            return new Bones(root, skeleton.bones().stream().map(bone -> DinosaurModel.findBone(root, bone.name()).orElseThrow()).toList(), skeleton,
                RenderType.entityCutoutNoCull(DinoMod.id(DinosaurSpecies.skeletonTexturePath(species))));
        }

        /** In blocks, facing south, with the middle of its feet at 0, 0, 0. */
        void render(Pose pose, float size, PoseStack stack, VertexConsumer mesh) {
            for (int i = 0; i < parts.size(); i++) {
                DinosaurModel.pose(parts.get(i), pose, i);
            }
            stack.pushPose();
            stack.scale(size, size, size);
            stack.mulPose(Axis.YP.rotationDegrees(180.0F));
            stack.scale(-1.0F, -1.0F, 1.0F);
            stack.translate(0.0F, -MODEL_TOP, 0.0F);
            root.render(stack, mesh, 0, OverlayTexture.NO_OVERLAY);
            stack.popPose();
        }
    }

    /**
     * @param turn see {@link SkeletonStandBlockEntity#turn}
     * @param behind whether it stands on the ground behind the stand
     */
    public static StandFigure of(Exhibit exhibit, boolean embalmed, StandPose pose, int turn, boolean behind, boolean hanging, Level level) {
        return new StandFigure(exhibit, exhibit.likeness(level), embalmed ? null : Bones.of(exhibit.species().name()), pose, turn, behind, hanging);
    }

    private StandFigure(Exhibit exhibit, DinosaurEntity dinosaur, @Nullable Bones bones, StandPose standPose, int turn, boolean behind, boolean hanging) {
        this.dinosaur = dinosaur;
        Skeleton living = exhibit.species().skeleton();
        Skeleton shown = bones == null ? living : bones.skeleton();
        skeleton = shown;
        frames = shown.createFrames();
        // The model looks to the north.
        Matrix4f model = new Matrix4f().rotateY(Mth.PI).scale(dinosaur.getScale() * PIXEL);
        turned = new Quaternionf().rotationY(turn * Mth.TWO_PI / SkeletonStandBlockEntity.TURNS);

        // Its middle and its distance are those of the resting model, or it would jump to the side with every other pose.
        Pose resting = new Pose(living);
        dinosaur.shape(resting, true);
        shown.apply(bones == null ? resting : resting.on(shown, living), frames);
        Bounds rest = Bounds.of(shown, frames, model);
        middle = new Vector3f(rest.min()).add(rest.max()).mul(-0.5F, 0.0F, -0.5F);
        float front = Bounds.of(shown, frames, new Matrix4f().rotation(turned).translate(middle).mul(model)).max().z;
        distance = behind ? BEHIND - front : 0.0F;

        Pose pose = standPose.of(exhibit);
        dinosaur.shape(pose, standPose.isGrounded());
        dinosaur.holdStill(pose);
        Pose shownPose = bones == null ? pose : pose.on(shown, living);
        shown.apply(shownPose, frames);
        Bounds now = Bounds.of(shown, frames, model);
        // Something of it always touches the ground.
        middle.y = hanging ? HANGING_TOP - now.max().y : behind ? -now.min().y : PLATE - now.min().y;
        Matrix4f moved = new Matrix4f().translation(middle).mul(model);
        wires = hanging ? wires(moved) : null;
        rod = hanging || exhibit.species().dive() == null || !exhibit.species().dive().aquatic() ? null : rod(moved, behind ? 0.0F : PLATE);
        whole = new Matrix4f().translation(0.0F, 0.0F, distance).rotate(turned).mul(moved);
        box = bounds(new Matrix4f());
        mesh = bones == null ? null : new FigureMesh();
        texture = bones == null ? null : bones.texture();
        if (bones != null) {
            PoseStack stack = new PoseStack();
            move(stack);
            bones.render(shownPose, dinosaur.getScale(), stack, mesh);
        }
        sign = sign(exhibit);
    }

    private void move(PoseStack pose) {
        pose.translate(0.0F, 0.0F, distance);
        pose.mulPose(turned);
        pose.translate(middle.x, middle.y, middle.z);
    }

    /** The box around it and its stand, seen from another side. */
    public Bounds bounds(Matrix4f view) {
        Bounds bounds = Bounds.of(skeleton, frames, new Matrix4f(view).mul(whole));
        for (int corner = 0; corner < 8; corner++) {
            bounds.add(view.transformPosition(new Vector3f((corner & 1) - EDGE, corner >> 1 & 1, (corner >> 2) - EDGE)));
        }
        return bounds;
    }

    /** Has to be called when resources reload. */
    static void forgetModels() {
        known = new HashMap<>();
    }

    /** Whether resources have been reloaded since it was made. */
    public boolean isOutdated() {
        return source != known;
    }

    private static List<Line> sign(Exhibit exhibit) {
        List<Line> lines = new ArrayList<>();
        exhibit.name().ifPresent(name -> lines.add(Line.of(name)));
        lines.add(Line.of(exhibit.type().getDescription()));
        lines.add(Line.of(exhibit.fossil() ? Component.translatable("zoo.dinomod.sign.fossil") : Component.translatable("zoo.dinomod.sign." + (exhibit.female() ? "female" : "male"),
            Component.translatable("growth.dinomod.stage." + GrowthStage.of(exhibit.grown()).getSerializedName()))));
        return lines;
    }

    /** Name, species and sex. */
    List<Line> sign() {
        return sign;
    }

    /** From the stand straight up to the belly. Null if that lies on it, or if nothing is above it. */
    private @Nullable FigureMesh rod(Matrix4f moved, float bottom) {
        Vector3f low = new Vector3f(Float.POSITIVE_INFINITY);
        Vector3f high = new Vector3f(Float.NEGATIVE_INFINITY);
        float[] belly = {Float.POSITIVE_INFINITY};
        int[] corners = {0};
        // Eight corners of one box after the other.
        skeleton.corners(frames, moved, point -> {
            low.min(point);
            high.max(point);
            if (++corners[0] % 8 == 0) {
                if (low.x <= 0.0F && high.x >= 0.0F && low.z <= 0.0F && high.z >= 0.0F) {
                    belly[0] = Math.min(belly[0], (low.y + high.y) / 2.0F);
                }
                low.set(Float.POSITIVE_INFINITY);
                high.set(Float.NEGATIVE_INFINITY);
            }
        });
        if (belly[0] == Float.POSITIVE_INFINITY || belly[0] - bottom < ROD_FROM) {
            return null;
        }
        FigureMesh mesh = new FigureMesh();
        mesh.addWire(new Vector3f(0.0F, bottom, distance), new Vector3f(0.0F, belly[0], distance), ROD_WIDTH);
        return mesh;
    }

    /** Four of them, each to a high place close to its middle, in front or behind, left or right. */
    private FigureMesh wires(Matrix4f moved) {
        Vector3f[] holds = new Vector3f[CORNERS.length];
        float[] best = {Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY};
        skeleton.corners(frames, moved, point -> {
            int corner = point.z < 0.0F ? point.x < 0.0F ? 0 : 1 : point.x < 0.0F ? 3 : 2;
            float score = point.y - WIRE_SPREAD * (float) Mth.length(point.x, point.z);
            if (score > best[corner]) {
                best[corner] = score;
                holds[corner] = new Vector3f(point);
            }
        });
        Vector3f[] eyelets = new Vector3f[CORNERS.length];
        for (int i = 0; i < eyelets.length; i++) {
            eyelets[i] = new Vector3f(CORNERS[i][0] * EYELET, EYELET_HEIGHT, CORNERS[i][1] * EYELET);
            if (holds[i] != null) {
                turned.transform(holds[i]);
            }
        }
        // When it is turned, the next eyelet may be closer. They never cross.
        int shift = 0;
        float shortest = Float.POSITIVE_INFINITY;
        for (int s = 0; s < eyelets.length; s++) {
            float length = 0.0F;
            for (int i = 0; i < holds.length; i++) {
                length += holds[i] == null ? 0.0F : holds[i].distance(eyelets[(i + s) % eyelets.length]);
            }
            if (length < shortest) {
                shortest = length;
                shift = s;
            }
        }
        FigureMesh mesh = new FigureMesh();
        for (int i = 0; i < holds.length; i++) {
            if (holds[i] != null) {
                mesh.addWire(eyelets[(i + shift) % eyelets.length], holds[i], WIRE_WIDTH);
            }
        }
        return mesh;
    }

    /** Where it is in the world, for a stand with its sign on this side. */
    AABB worldBox(BlockPos pos, Direction facing) {
        if (worldBox == null || worldFacing != facing) {
            Quaternionf turn = Axis.YP.rotationDegrees(-facing.toYRot());
            Vector3f one = turn.transform(new Vector3f(box.min()));
            Vector3f other = turn.transform(new Vector3f(box.max()));
            worldBox = new AABB(one.x, one.y, one.z, other.x, other.y, other.z).move(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            worldFacing = facing;
        }
        return worldBox;
    }

    /**
     * Whether anything of it is in view, and this is the first time in this frame. The game asks twice for whatever is bigger than its block:
     * once with the chunk it is in, and once with everything that may be in view without its chunk.
     *
     * @param frame number of the one that is drawn now
     */
    boolean isWanted(PoseStack.Pose pose, int frame) {
        Matrix4f view = VIEW.set(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix()).mul(pose.pose());
        // Shaders draw everything once more from the sun, which is another view.
        if (drawnIn == frame && view.equals(drawnAt) || !view.testAab(box.min().x, box.min().y, box.min().z, box.max().x, box.max().y, box.max().z)) {
            return false;
        }
        drawnIn = frame;
        drawnAt.set(view);
        return true;
    }

    public void draw(PoseStack pose, MultiBufferSource buffers, int light) {
        if (mesh != null) {
            mesh.draw(pose.last(), buffers.getBuffer(texture), light, UNTINTED);
        } else {
            pose.pushPose();
            move(pose);
            Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(dinosaur).render(dinosaur, 0.0F, 1.0F, pose, buffers, light);
            pose.popPose();
        }
        if (wires != null) {
            wires.draw(pose.last(), buffers.getBuffer(WIRE), light, WIRE_COLOR);
        }
        if (rod != null) {
            rod.draw(pose.last(), buffers.getBuffer(WIRE), light, ROD_COLOR);
        }
    }
}
