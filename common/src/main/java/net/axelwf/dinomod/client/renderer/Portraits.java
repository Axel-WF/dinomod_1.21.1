package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.animation.Bounds;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.animation.Skeleton;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.DinosaurColor;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.entity.Likeness;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * Pictures of dinosaurs that stand still, for screens that show many of them. Each is drawn once into a texture of its own and then only that,
 * until resources reload. Also draws one that moves, see {@link Model}. Nobody of them is in the world.
 */
public final class Portraits {
    /** Shows its right side, a bit from the front and from above. In degrees. */
    public static final float YAW = 118.0F;
    public static final float PITCH = 11.0F;
    /** Exactly from the side. */
    public static final float SIDE = 90.0F;
    private static final float PIXEL = 1.0F / 16.0F;
    /** Share of its frame that it fills. */
    private static final float FILL = 0.94F;
    /** Time for new ones in each frame, in nanoseconds. Whoever has to wait is there a few frames later, instead of all of them together a moment too late. */
    private static final long BUDGET = 6_000_000L;
    /** Less than this is a glow around it, and not a part of its shape. */
    private static final int SOLID = 128;
    private static final int WHITE = 0xFFFFFFFF;

    private static final Map<Shot, Picture> TAKEN = new HashMap<>();
    private static EggRenderer.@Nullable Shells shells;
    private static long spent;
    private static int count;

    private Portraits() {
    }

    /**
     * What it does.
     *
     * @param animations the first one of these that it has
     * @param moment share of its length
     * @param grounded whether its feet carry it
     */
    public record Stance(List<String> animations, float moment, boolean grounded) {
        public static final Stance STANDING = new Stance(List.of("idle", "dive_idle"), 0.0F, true);
        public static final Stance SWIMMING = new Stance(List.of("dive_idle", "idle"), 0.0F, false);
        public static final Stance FLYING = new Stance(List.of("glide", "fly", "idle"), 0.0F, false);

        private @Nullable String find(DinosaurSpecies species) {
            return animations.stream().filter(species.animations()::has).findFirst().orElse(null);
        }

        private Pose of(DinosaurSpecies species, float time) {
            String own = find(species);
            String rest = species.animations().has("idle") ? "idle" : "dive_idle";
            // Those two are whole poses. All others only move a part of the body.
            List<String> names = own == null ? List.of(rest) : own.equals("idle") || own.equals("dive_idle") ? List.of(own) : List.of(rest, own);
            return species.animations().still(names, time, species.skeleton());
        }
    }

    public enum Finish {
        NATURAL,
        /** Only its shape, in white, so that it can be drawn in any color. */
        SHAPE,
        /** In the blue tones of a {@link HologramFigure}. */
        LIGHT
    }

    public enum Subject {
        ANIMAL,
        BONES,
        EGG
    }

    /**
     * @param grown from 0 to 1
     * @param width of the picture, in pixels of the screen
     * @param largest pixels for a block at most, so that two of them fit together
     * @param colors by region, or nothing for the usual ones of its species
     */
    public record Shot(EntityType<?> type, boolean female, float grown, Subject subject, Stance stance, float yaw, float pitch, int width, int height, Finish finish, float largest, Map<Integer, DinosaurColor> colors) {
        /** What everybody looks like as long as nobody says anything else. */
        public static Shot of(EntityType<?> type, float yaw, float pitch, int width, int height) {
            return new Shot(type, false, 1.0F, Subject.ANIMAL, Stance.STANDING, yaw, pitch, width, height, Finish.NATURAL, Float.MAX_VALUE, Map.of());
        }

        public Shot as(Subject subject) {
            return new Shot(type, female, grown, subject, stance, yaw, pitch, width, height, finish, largest, colors);
        }

        public Shot doing(Stance stance) {
            return new Shot(type, female, grown, subject, stance, yaw, pitch, width, height, finish, largest, colors);
        }

        public Shot newborn() {
            return new Shot(type, female, 0.0F, subject, stance, yaw, pitch, width, height, finish, largest, colors);
        }

        public Shot flatten() {
            return new Shot(type, female, grown, subject, stance, yaw, pitch, width, height, Finish.SHAPE, largest, colors);
        }

        public Shot of(boolean female) {
            return new Shot(type, female, grown, subject, stance, yaw, pitch, width, height, finish, largest, colors);
        }

        public Shot from(float yaw, float pitch) {
            return new Shot(type, female, grown, subject, stance, yaw, pitch, width, height, finish, largest, colors);
        }

        public Shot colored(Map<Integer, DinosaurColor> colors) {
            return new Shot(type, female, grown, subject, stance, yaw, pitch, width, height, finish, largest, Map.copyOf(colors));
        }

        public Shot grown(float grown) {
            return new Shot(type, female, grown, subject, stance, yaw, pitch, width, height, finish, largest, colors);
        }

        /** As a hologram. */
        public Shot glowing() {
            return new Shot(type, female, grown, subject, stance, yaw, pitch, width, height, Finish.LIGHT, largest, colors);
        }

        public Shot atMost(float largest) {
            return new Shot(type, female, grown, subject, stance, yaw, pitch, width, height, finish, largest, colors);
        }
    }

    /**
     * @param scale pixels of the screen for a block
     * @param wide how much of its width the animal takes. It is in the middle
     * @param high the same for its height
     * @param solid how much of that box a shape fills, from 0 to 1. The more it is, the more it looks like a lump
     */
    public record Picture(ResourceLocation texture, int width, int height, float scale, float wide, float high, float solid) {
    }

    /** Has to be called at the start of every frame that draws any. */
    public static void beginFrame() {
        spent = 0L;
    }

    /** Null while it is not its turn yet. */
    public static @Nullable Picture get(Shot shot) {
        Picture picture = TAKEN.get(shot);
        if (picture == null && spent < BUDGET) {
            long start = System.nanoTime();
            picture = take(shot);
            TAKEN.put(shot, picture);
            spent += System.nanoTime() - start;
        }
        return picture;
    }

    /** Has to be called when resources reload, or when another size of them is needed. */
    public static void forget() {
        TAKEN.values().forEach(picture -> Minecraft.getInstance().getTextureManager().release(picture.texture()));
        TAKEN.clear();
        shells = null;
    }

    // ---- where things are on the screen

    /** From the world to the screen, seen a little from above. */
    private static Quaternionf view(float pitch) {
        return new Quaternionf().rotateZ(Mth.PI).rotateX(-pitch * Mth.DEG_TO_RAD);
    }

    private static Bounds bounds(Skeleton skeleton, Pose pose, float size, float yaw, float pitch) {
        Matrix4f[] frames = skeleton.createFrames();
        skeleton.apply(pose, frames);
        return Bounds.of(skeleton, frames, new Matrix4f().rotate(view(pitch)).rotateY((180.0F - yaw) * Mth.DEG_TO_RAD).scale(size * PIXEL));
    }

    private static float fit(Bounds bounds, float width, float height) {
        return Math.min(width / wide(bounds), height / high(bounds));
    }

    private static float wide(Bounds bounds) {
        return bounds.max().x - bounds.min().x;
    }

    private static float high(Bounds bounds) {
        return bounds.max().y - bounds.min().y;
    }

    // ---- pictures

    private static Picture take(Shot shot) {
        DinosaurSpecies species = DinosaurSpecies.of(shot.type);
        float width = shot.width * FILL;
        float height = shot.height * FILL;
        if (shot.subject == Subject.EGG) {
            DinosaurEgg plain = DinosaurEgg.plain(shot.type);
            DinosaurEgg egg = shot.colors.isEmpty() ? plain : new DinosaurEgg(shot.type, shot.colors, 1.0F);
            EggTraits.Size size = egg.traits().size();
            float high = size.height() * PIXEL * egg.drawnSize();
            // Room for the corners when it is turned.
            float scale = Math.min(width / (size.width() * PIXEL * egg.drawnSize() * 1.2F), height / (high * 1.1F));
            return develop(shot, scale, size.width() * PIXEL * egg.drawnSize() * scale, high * scale, (pose, buffers) -> {
                pose.translate(shot.width / 2.0F, shot.height / 2.0F, 0.0F);
                pose.scale(scale, scale, -scale);
                pose.mulPose(view(shot.pitch));
                pose.mulPose(new Quaternionf().rotationY(-shot.yaw * Mth.DEG_TO_RAD));
                pose.translate(0.0F, -high / 2.0F, 0.0F);
                if (shells == null) {
                    shells = EggRenderer.Shells.load(Minecraft.getInstance().getResourceManager(), "compendium_");
                }
                shells.render(egg, pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            });
        }
        DinosaurEntity dinosaur = likeness(shot.type, shot.female, shot.colors.isEmpty() ? species.palette().defaultColors(shot.female) : shot.colors, shot.grown);
        String animation = shot.stance.find(species);
        Pose stance = shot.stance.of(species, animation == null ? 0.0F : shot.stance.moment * species.animations().get(animation).length());
        dinosaur.shape(stance, shot.stance.grounded);
        if (shot.subject == Subject.BONES) {
            StandFigure.Bones bones = StandFigure.Bones.of(species.name());
            Pose fossil = stance.on(bones.skeleton(), species.skeleton());
            Bounds bounds = bounds(bones.skeleton(), fossil, dinosaur.getScale(), shot.yaw, shot.pitch);
            float scale = Math.min(fit(bounds, width, height), shot.largest);
            return develop(shot, scale, wide(bounds) * scale, high(bounds) * scale, (pose, buffers) -> {
                place(pose, bounds, scale, shot.width / 2.0F, shot.height / 2.0F, shot.pitch);
                pose.mulPose(new Quaternionf().rotationY(-shot.yaw * Mth.DEG_TO_RAD));
                FigureMesh mesh = new FigureMesh();
                bones.render(fossil, dinosaur.getScale(), new PoseStack(), mesh);
                mesh.draw(pose.last(), buffers.getBuffer(bones.texture()), LightTexture.FULL_BRIGHT, WHITE);
            });
        }
        dinosaur.holdStill(stance);
        Bounds bounds = bounds(species.skeleton(), stance, dinosaur.getScale(), shot.yaw, shot.pitch);
        float scale = Math.min(fit(bounds, width, height), shot.largest);
        return develop(shot, scale, wide(bounds) * scale, high(bounds) * scale, (pose, buffers) -> {
            place(pose, bounds, scale, shot.width / 2.0F, shot.height / 2.0F, shot.pitch);
            render(dinosaur, shot.yaw, pose, buffers);
        });
    }

    /** Puts the middle of what has these bounds there. */
    private static void place(PoseStack pose, Bounds bounds, float scale, float x, float y, float pitch) {
        pose.translate(x - scale * (bounds.min().x + bounds.max().x) / 2.0F, y - scale * (bounds.min().y + bounds.max().y) / 2.0F, 0.0F);
        pose.scale(scale, scale, -scale);
        pose.mulPose(view(pitch));
    }

    private static DinosaurEntity likeness(EntityType<?> type, boolean female, Map<Integer, DinosaurColor> colors, float grown) {
        return Likeness.of(type, female, colors, grown, Minecraft.getInstance().level);
    }

    private static void render(DinosaurEntity dinosaur, float yaw, PoseStack pose, MultiBufferSource buffers) {
        dinosaur.setYRot(yaw);
        dinosaur.yRotO = yaw;
        dinosaur.yBodyRot = yaw;
        dinosaur.yBodyRotO = yaw;
        dinosaur.yHeadRot = yaw;
        dinosaur.yHeadRotO = yaw;
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        dispatcher.setRenderShadow(false);
        RenderSystem.runAsFancy(() -> dispatcher.render(dinosaur, 0.0, 0.0, 0.0, 0.0F, 1.0F, pose, buffers, LightTexture.FULL_BRIGHT));
        dispatcher.setRenderShadow(true);
    }

    /** Draws it into a texture of its own size, with nothing behind it. */
    private static Picture develop(Shot shot, float scale, float wide, float high, BiConsumer<PoseStack, MultiBufferSource> draw) {
        Minecraft minecraft = Minecraft.getInstance();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        // Whatever the screen has not drawn yet would end up in the picture.
        buffers.endBatch();
        TextureTarget target = new TextureTarget(shot.width, shot.height, true, Minecraft.ON_OSX);
        NativeImage image = new NativeImage(shot.width, shot.height, false);
        try {
            target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);
            RenderSystem.backupProjectionMatrix();
            // The same as for screens, but one pixel for one of the texture.
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, shot.width, shot.height, 0.0F, 1000.0F, 21000.0F), VertexSorting.ORTHOGRAPHIC_Z);
            Lighting.setupForEntityInInventory();
            draw.accept(new PoseStack(), buffers);
            buffers.endBatch();
            Lighting.setupFor3DItems();
            RenderSystem.restoreProjectionMatrix();
            RenderSystem.bindTexture(target.getColorTextureId());
            image.downloadTexture(0, false);
            image.flipY();
        } finally {
            target.destroyBuffers();
            minecraft.getMainRenderTarget().bindWrite(true);
        }
        int filled = 0;
        if (shot.finish == Finish.LIGHT) {
            HologramFigure.lighten(image);
        }
        if (shot.finish == Finish.SHAPE) {
            for (int y = 0; y < shot.height; y++) {
                for (int x = 0; x < shot.width; x++) {
                    boolean solid = FastColor.ABGR32.alpha(image.getPixelRGBA(x, y)) >= SOLID;
                    filled += solid ? 1 : 0;
                    image.setPixelRGBA(x, y, solid ? WHITE : 0);
                }
            }
        }
        DynamicTexture texture = new DynamicTexture(image);
        texture.setFilter(false, false);
        ResourceLocation id = DinoMod.id("dynamic/portrait/" + count++);
        minecraft.getTextureManager().register(id, texture);
        return new Picture(id, shot.width, shot.height, scale, wide, high, filled / (wide * high));
    }

    // ---- one that moves

    /** An adult that plays the animation of its stance again and again. */
    public static final class Model {
        private final DinosaurSpecies species;
        private final DinosaurEntity dinosaur;
        private final Stance stance;
        private final float length;
        /** From the side, where it is longest, and from {@link #YAW}. In blocks on the screen. */
        private final Bounds side;
        private final Bounds front;

        public Model(EntityType<?> type, boolean female, Map<Integer, DinosaurColor> colors, Stance stance) {
            this.species = DinosaurSpecies.of(type);
            this.dinosaur = likeness(type, female, colors, 1.0F);
            this.stance = stance;
            String animation = stance.find(species);
            this.length = animation == null ? 0.0F : species.animations().get(animation).length();
            Pose pose = pose(0.0F);
            side = bounds(species.skeleton(), pose, dinosaur.getScale(), SIDE, PITCH);
            front = bounds(species.skeleton(), pose, dinosaur.getScale(), YAW, PITCH);
        }

        public DinosaurEntity dinosaur() {
            return dinosaur;
        }

        /** From its snout to the end of its tail, in blocks. */
        public float width() {
            return wide(side);
        }

        public float height() {
            return Math.max(high(side), high(front));
        }

        private Pose pose(float seconds) {
            Pose pose = stance.of(species, length == 0.0F ? 0.0F : seconds % length);
            dinosaur.shape(pose, stance.grounded);
            return pose;
        }

        /**
         * Draws it right away.
         *
         * @param x of its middle
         * @param y of its middle, or of its feet if it stands on something
         * @param scale units of the pose for a block
         */
        public void draw(PoseStack pose, float x, float y, float scale, float yaw, float seconds) {
            dinosaur.holdStill(pose(seconds));
            pose.pushPose();
            // It turns around its middle, not around the place where it stands, or a long tail would leave the picture.
            float middle = (side.min().x + side.max().x) / 2.0F * Mth.cos((yaw - SIDE) * Mth.DEG_TO_RAD);
            pose.translate(x - scale * middle, y - scale * (stance.grounded ? front.max().y : (front.min().y + front.max().y) / 2.0F), 0.0F);
            pose.scale(scale, scale, -scale);
            pose.mulPose(view(PITCH));
            Lighting.setupForEntityInInventory();
            MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
            render(dinosaur, yaw, pose, buffers);
            buffers.endBatch();
            Lighting.setupFor3DItems();
            pose.popPose();
        }
    }
}
