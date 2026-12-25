package net.axelwf.dinomod.client.renderer;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import net.axelwf.dinomod.client.model.BedrockGeometry;
import net.axelwf.dinomod.client.model.DinosaurModel;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Grasp;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The nets of those it carries, see {@link net.axelwf.dinomod.entity.Slinging}, each stretched over the body of one, and the ropes they hang from. */
final class SlingLayer<T extends DinosaurEntity> extends RenderLayer<T, DinosaurModel<T>> {
    /** How much bigger than the body its net is, in blocks. */
    private static final double SLACK = 0.12;
    private static final int ROPE_PARTS = 10;
    private static final float ROPE_WIDTH = 0.05F;
    /** How far the middle of a rope hangs down, as a share of its length. */
    private static final float SAG = 0.04F;
    private static final Vector3f DARK = new Vector3f(0.37F, 0.27F, 0.16F);
    private static final Vector3f BRIGHT = new Vector3f(0.52F, 0.39F, 0.23F);

    private final ModelPart net;
    private final ResourceLocation texture;
    /** The outer box of the net as it is painted, in blocks. */
    private final AABB shape;
    /** From the feet of the one that is drawn now, before anything turns or scales it. */
    private final Matrix4f feet = new Matrix4f();

    SlingLayer(RenderLayerParent<T, DinosaurModel<T>> parent, JsonObject geometry, ResourceLocation texture) {
        super(parent);
        this.net = BedrockGeometry.bake(geometry);
        this.texture = texture;
        this.shape = shape(geometry);
    }

    private static AABB shape(JsonObject geometry) {
        AABB shape = null;
        for (JsonElement bone : geometry.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones")) {
            for (JsonElement cube : bone.getAsJsonObject().has("cubes") ? bone.getAsJsonObject().getAsJsonArray("cubes") : new JsonArray()) {
                Vec3 from = vector(cube.getAsJsonObject().getAsJsonArray("origin"));
                AABB box = new AABB(from, from.add(vector(cube.getAsJsonObject().getAsJsonArray("size"))));
                shape = shape == null ? box : shape.minmax(box);
            }
        }
        if (shape == null) {
            throw new IllegalStateException("A net without anything in it");
        }
        return shape;
    }

    private static Vec3 vector(JsonArray numbers) {
        return new Vec3(numbers.get(0).getAsDouble() / 16.0, numbers.get(1).getAsDouble() / 16.0, numbers.get(2).getAsDouble() / 16.0);
    }

    /** Has to run before anything of this one is drawn. */
    void begin(PoseStack pose) {
        feet.set(pose.last().pose());
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        Grasp.Sling sling = entity.slinging().sling();
        if (sling == null || entity.slinging().cargo().isEmpty()) {
            return;
        }
        List<Vector3f> knots = sling.ropes().stream().map(rope -> knot(pose, rope)).toList();
        for (DinosaurEntity cargo : entity.slinging().cargo()) {
            AABB body = entity.slinging().bodyOf(cargo);
            if (body != null) {
                renderNet(cargo, body.inflate(SLACK), cargo.getPosition(partialTick).subtract(entity.getPosition(partialTick)), Mth.rotLerp(partialTick, cargo.yBodyRotO, cargo.yBodyRot), knots, buffers, light);
            }
        }
    }

    private Vector3f knot(PoseStack pose, Grasp.Rope rope) {
        pose.pushPose();
        getParentModel().translateTo(rope.bone(), pose);
        Vector3f knot = pose.last().pose().transformPosition(-rope.offset().x / 16.0F, -rope.offset().y / 16.0F, rope.offset().z / 16.0F, new Vector3f());
        pose.popPose();
        return knot;
    }

    private void renderNet(DinosaurEntity cargo, AABB body, Vec3 place, float yaw, List<Vector3f> knots, MultiBufferSource buffers, int light) {
        PoseStack pose = new PoseStack();
        pose.mulPose(feet);
        pose.translate(place.x, place.y, place.z);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        for (int i = 0; i < knots.size(); i++) {
            // Front left, front right, back left, back right.
            Vector3f corner = pose.last().pose().transformPosition(new Vector3f((float) (i % 2 == 0 ? body.maxX : body.minX), (float) body.maxY, (float) (i < 2 ? body.maxZ : body.minZ)));
            renderRope(knots.get(i), corner, buffers, light);
        }
        pose.translate(body.getCenter().x, body.minY, body.getCenter().z);
        pose.scale((float) (body.getXsize() / shape.getXsize()), (float) (body.getYsize() / shape.getYsize()), (float) (body.getZsize() / shape.getZsize()));
        // Its model faces north and hangs upside down from 24 pixels above the ground.
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(-shape.getCenter().x, shape.minY - 1.5, -shape.getCenter().z);
        net.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, OverlayTexture.NO_OVERLAY);
    }

    /** Between two places that are where they are drawn already. Like a leash, two bands that cross. */
    private static void renderRope(Vector3f from, Vector3f to, MultiBufferSource buffers, int light) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.leash());
        Vector3f way = new Vector3f(to).sub(from);
        Vector3f side = new Vector3f(way.z, 0.0F, -way.x);
        if (side.lengthSquared() < 1.0E-4F) {
            side.set(1.0F, 0.0F, 0.0F);
        }
        side.normalize(ROPE_WIDTH);
        Vector3f across = new Vector3f(way).cross(side).normalize(ROPE_WIDTH);
        for (int part = 0; part <= ROPE_PARTS; part++) {
            band(buffer, from, way, side, part, light);
        }
        for (int part = ROPE_PARTS; part >= 0; part--) {
            band(buffer, from, way, across, part, light);
        }
    }

    private static void band(VertexConsumer buffer, Vector3f from, Vector3f way, Vector3f side, int part, int light) {
        float share = (float) part / ROPE_PARTS;
        float sag = way.length() * SAG * 4.0F * share * (1.0F - share);
        Vector3f middle = new Vector3f(way).mul(share).add(from).sub(0.0F, sag, 0.0F);
        Vector3f color = part % 2 == 0 ? DARK : BRIGHT;
        buffer.addVertex(middle.x - side.x, middle.y - side.y, middle.z - side.z).setColor(color.x, color.y, color.z, 1.0F).setLight(light);
        buffer.addVertex(middle.x + side.x, middle.y + side.y, middle.z + side.z).setColor(color.x, color.y, color.z, 1.0F).setLight(light);
    }
}
