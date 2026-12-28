package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** A model that never moves again. Its corners are worked out once, instead of in every frame. */
final class FigureMesh implements VertexConsumer {
    static final int CORNERS = 4;
    /** x, y, z, u, v. */
    static final int CORNER = 5;
    /** The corners of one side, and then which way it looks. */
    static final int SIDE = CORNERS * CORNER + 3;
    /** Pixels of a bone that has no size are smaller than this, in blocks squared. */
    private static final float NOTHING = 1.0E-10F;

    private final FloatArrayList floats = new FloatArrayList();
    private final Vector3f normal = new Vector3f();
    private final Vector3f corner = new Vector3f();

    /** All sides one after the other. */
    float[] floats() {
        return floats.elements();
    }

    int sides() {
        return floats.size() / SIDE;
    }

    void clear() {
        floats.clear();
    }

    /** Takes four of these for each side. */
    @Override
    public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
        floats.add(x);
        floats.add(y);
        floats.add(z);
        floats.add(u);
        floats.add(v);
        if (floats.size() % SIDE != CORNERS * CORNER) {
            return;
        }
        int side = floats.size() - CORNERS * CORNER;
        if (isNothing(side)) {
            floats.size(side);
            return;
        }
        floats.add(normalX);
        floats.add(normalY);
        floats.add(normalZ);
    }

    /** What this one does not have is still there, but without a size. */
    private boolean isNothing(int side) {
        float x = floats.getFloat(side) - floats.getFloat(side + 2 * CORNER);
        float y = floats.getFloat(side + 1) - floats.getFloat(side + 2 * CORNER + 1);
        float z = floats.getFloat(side + 2) - floats.getFloat(side + 2 * CORNER + 2);
        return x * x + y * y + z * z < NOTHING;
    }

    /** A thin wire with four sides, all in one color of the texture. */
    void addWire(Vector3f from, Vector3f to, float width) {
        Vector3f way = new Vector3f(to).sub(from).normalize();
        Vector3f across = Math.abs(way.y) < 0.99F ? new Vector3f(way).cross(0.0F, 1.0F, 0.0F).normalize() : new Vector3f(1.0F, 0.0F, 0.0F);
        Vector3f other = new Vector3f(way).cross(across).normalize();
        for (int i = 0; i < CORNERS; i++) {
            Vector3f edge = new Vector3f(across).add(other).mul(width / 2.0F);
            Vector3f next = new Vector3f(across).negate().add(other).mul(width / 2.0F);
            addVertex(from.x + edge.x, from.y + edge.y, from.z + edge.z, 0, 0.0F, 0.0F, 0, 0, other.x, other.y, other.z);
            addVertex(from.x + next.x, from.y + next.y, from.z + next.z, 0, 0.0F, 0.0F, 0, 0, other.x, other.y, other.z);
            addVertex(to.x + next.x, to.y + next.y, to.z + next.z, 0, 0.0F, 0.0F, 0, 0, other.x, other.y, other.z);
            addVertex(to.x + edge.x, to.y + edge.y, to.z + edge.z, 0, 0.0F, 0.0F, 0, 0, other.x, other.y, other.z);
            // The next side is a quarter further around it.
            Vector3f turned = new Vector3f(across).negate();
            across.set(other);
            other.set(turned);
        }
    }

    void draw(PoseStack.Pose pose, VertexConsumer buffer, int light, int color) {
        float[] floats = this.floats.elements();
        Matrix4f place = pose.pose();
        for (int side = 0; side < this.floats.size(); side += SIDE) {
            int facing = side + CORNERS * CORNER;
            pose.transformNormal(floats[facing], floats[facing + 1], floats[facing + 2], normal);
            for (int i = side; i < facing; i += CORNER) {
                place.transformPosition(floats[i], floats[i + 1], floats[i + 2], corner);
                buffer.addVertex(corner.x, corner.y, corner.z, color, floats[i + 3], floats[i + 4], OverlayTexture.NO_OVERLAY, light, normal.x, normal.y, normal.z);
            }
        }
    }

    // ---- models hand over whole corners

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        throw new UnsupportedOperationException();
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        throw new UnsupportedOperationException();
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        throw new UnsupportedOperationException();
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        throw new UnsupportedOperationException();
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        throw new UnsupportedOperationException();
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        throw new UnsupportedOperationException();
    }
}
