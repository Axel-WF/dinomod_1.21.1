package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** Many blocks that are drawn as one thing and can be turned. Minecraft puts them together once, with the light they stand in, so they look like the real ones. */
final class BlockMesh implements VertexConsumer {
    /** x, y, z, u, v, and which way it looks. */
    private static final int FLOATS = 8;
    private static final int INTS = 2;

    private final FloatArrayList floats = new FloatArrayList();
    /** Color, and light. */
    private final IntArrayList ints = new IntArrayList();

    private BlockMesh() {
    }

    /** @param middle where 0, 0, 0 is */
    static BlockMesh of(BlockAndTintGetter level, Long2ObjectMap<BlockState> blocks, Vec3 middle, Predicate<BlockState> which) {
        BlockMesh mesh = new BlockMesh();
        BlockAndTintGetter alone = new Alone(level, blocks);
        BlockRenderDispatcher renderer = Minecraft.getInstance().getBlockRenderer();
        RandomSource random = RandomSource.create();
        PoseStack pose = new PoseStack();
        blocks.forEach((place, state) -> {
            if (!which.test(state)) {
                return;
            }
            BlockPos pos = BlockPos.of(place);
            pose.pushPose();
            pose.translate(pos.getX() - middle.x, pos.getY() - middle.y, pos.getZ() - middle.z);
            renderer.getModelRenderer().tesselateBlock(alone, renderer.getBlockModel(state), state, pos, pose, mesh, true, random, state.getSeed(pos), OverlayTexture.NO_OVERLAY);
            pose.popPose();
        });
        mesh.floats.trim();
        mesh.ints.trim();
        return mesh;
    }

    void draw(PoseStack.Pose pose, VertexConsumer buffer) {
        float[] floats = this.floats.elements();
        int[] ints = this.ints.elements();
        Vector3f normal = new Vector3f();
        for (int i = 0, k = 0; i < this.floats.size(); i += FLOATS, k += INTS) {
            float x = floats[i + 5];
            float y = floats[i + 6];
            float z = floats[i + 7];
            pose.transformNormal(x, y, z, normal);
            // Minecraft darkens the sides of blocks, and those are others now.
            float shade = shade(normal.x, normal.y, normal.z) / shade(x, y, z);
            int color = ints[k];
            buffer.addVertex(pose, floats[i], floats[i + 1], floats[i + 2])
                .setColor(shaded(color >> 16, shade), shaded(color >> 8, shade), shaded(color, shade), 255)
                .setUv(floats[i + 3], floats[i + 4]).setLight(ints[k + 1]).setNormal(normal.x, normal.y, normal.z);
        }
    }

    private static int shaded(int color, float shade) {
        return Math.min(Math.round((color & 255) * shade), 255);
    }

    /** The same as vanilla for the six sides, and something between them for everything else. */
    private static float shade(float x, float y, float z) {
        return x * x * 0.6F + y * y * (y > 0.0F ? 1.0F : 0.5F) + z * z * 0.8F;
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        floats.add(x);
        floats.add(y);
        floats.add(z);
        return this;
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        ints.add(red << 16 | green << 8 | blue);
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        floats.add(u);
        floats.add(v);
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        ints.add(v << 16 | u);
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        // As it was handed over, only the sides of blocks.
        float length = Mth.sqrt(x * x + y * y + z * z);
        floats.add(x / length);
        floats.add(y / length);
        floats.add(z / length);
        return this;
    }

    /** The world without anything else that would cover the sides of these blocks. */
    private record Alone(BlockAndTintGetter level, Long2ObjectMap<BlockState> blocks) implements BlockAndTintGetter {
        @Override
        public BlockState getBlockState(BlockPos pos) {
            BlockState state = blocks.get(pos.asLong());
            return state == null ? Blocks.AIR.defaultBlockState() : state;
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public float getShade(Direction direction, boolean shaded) {
            return level.getShade(direction, shaded);
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return level.getLightEngine();
        }

        @Override
        public int getBlockTint(BlockPos pos, ColorResolver resolver) {
            return level.getBlockTint(pos, resolver);
        }

        @Override
        public int getHeight() {
            return level.getHeight();
        }

        @Override
        public int getMinBuildHeight() {
            return level.getMinBuildHeight();
        }
    }
}
