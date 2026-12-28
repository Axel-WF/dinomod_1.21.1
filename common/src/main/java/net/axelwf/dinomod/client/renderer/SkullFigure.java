package net.axelwf.dinomod.client.renderer;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.animation.Bounds;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.animation.Skeleton;
import net.axelwf.dinomod.client.model.DinosaurModel;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.registry.ModEntityTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FastColor;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.slf4j.Logger;

/**
 * The skull of a species as a thing of metal that fits onto one block, made out of the model of its skeleton. Worked out once for each species,
 * and only its few colors differ by metal. Its places are blocks from the middle of the bottom of the block, whose sign looks to the south.
 */
final class SkullFigure {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final float PIXEL = 1.0F / 16.0F;
    /** On top of its base, and how much room there is above that and to the sides. */
    private static final float BASE = 3.2F * PIXEL;
    private static final float HIGH = 12.6F * PIXEL;
    private static final float WIDE = 15.8F * PIXEL;
    /** Pixels of the metal for a block. */
    private static final int TEXELS = 32;
    private static final int CORNERS = 4;
    /** x, y, z, u, v of each corner, which way the side looks, and where its middle is. */
    private static final int SIDE = CORNERS * 5 + 6;
    /** How much of the screen a side has to take for each block it is away, or nobody would see it: about one pixel. */
    private static final float SEEN = 0.0012F;
    /** Milliseconds for new ones in each frame, so that nobody notices when he comes into a museum. */
    private static final long BUDGET = 5_000_000L;
    /** For each metal: light, middle, shade, dark, holes. */
    private static final int[][] METALS = {
        {0xFFC0A0, 0xE58A68, 0xC4674A, 0x93452F, 0x5A271A},
        {0xEEF3F4, 0xBCC6CC, 0x929DA6, 0x69737D, 0x3F4751},
        {0xFFF9B0, 0xFCD840, 0xE3A322, 0xB2701A, 0x70400F}};
    private static final byte LIGHT = 1;
    private static final byte MIDDLE = 2;
    private static final byte SHADE = 3;
    private static final byte DARK = 4;
    private static final byte HOLE = 5;
    private static final int BRIGHT_EYE = 90;

    private static final Map<EntityType<?>, SkullFigure> KNOWN = new HashMap<>();
    /** Those that reach over the edge of their block. Other threads ask for it, so there is only ever a whole new one. */
    private static volatile Set<EntityType<?>> giants = Set.of();
    private static long spent;

    private final String name;
    /** The biggest sides come first. */
    private final float[] sides;
    private final float[] lengths;
    private final boolean[] flat;
    private final int width;
    private final int height;
    private final byte[] tones;
    private final Bounds box;
    private final RenderType[] textures = new RenderType[METALS.length];

    /**
     * What is special about one species, in {@code metal_skulls/<species>.json}. Most need no such file.
     *
     * @param gape how far its jaw is open, in degrees
     * @param side how far it is turned from the side towards whoever reads the sign, in degrees
     * @param rise how far its front is lifted, in degrees. Skulls lie level without that
     * @param whole whether it is the whole skeleton, because nobody would know it by its head
     * @param over bones with this in their name do not count for its size, and may reach over the edge of the block
     */
    private record Look(float gape, float side, float rise, boolean whole, Optional<String> over) {
        private static final float GAPE = 18.0F;
        private static final float SIDE = 26.0F;

        private static Look of(EntityType<?> species) {
            String name = DinosaurSpecies.of(species).name();
            Optional<Resource> file = Minecraft.getInstance().getResourceManager().getResource(DinoMod.id("metal_skulls/" + name + ".json"));
            JsonObject json = new JsonObject();
            if (file.isPresent()) {
                try (Reader reader = file.get().openAsReader()) {
                    json = GsonHelper.parse(reader);
                } catch (IOException | JsonParseException problem) {
                    LOGGER.error("Could not read how the skull of {} looks", name, problem);
                }
            }
            return new Look(GsonHelper.getAsFloat(json, "gape", GAPE), GsonHelper.getAsFloat(json, "side", SIDE), GsonHelper.getAsFloat(json, "rise", 0.0F), GsonHelper.getAsBoolean(json, "whole", false),
                Optional.ofNullable(GsonHelper.getAsString(json, "over", null)));
        }
    }

    // ---- all of them

    /** Has to be called when resources reload. */
    static void forget() {
        KNOWN.values().forEach(SkullFigure::release);
        KNOWN.clear();
        Set<EntityType<?>> big = new HashSet<>();
        ModEntityTypes.dinosaurs().forEach(type -> {
            if (Look.of(type.get()).over().isPresent()) {
                big.add(type.get());
            }
        });
        giants = big;
    }

    static void startFrame() {
        spent = 0L;
    }

    static boolean isGiant(EntityType<?> species) {
        return giants.contains(species);
    }

    /** Null while it is not its turn yet. */
    static @Nullable SkullFigure of(EntityType<?> species) {
        SkullFigure figure = KNOWN.get(species);
        if (figure == null && spent < BUDGET && DinosaurSpecies.of(species) != null) {
            long start = System.nanoTime();
            figure = new SkullFigure(species, Look.of(species));
            KNOWN.put(species, figure);
            spent += System.nanoTime() - start;
        }
        return figure;
    }

    private void release() {
        for (int metal = 1; metal <= METALS.length; metal++) {
            if (textures[metal - 1] != null) {
                Minecraft.getInstance().getTextureManager().release(texture(metal));
            }
        }
    }

    private ResourceLocation texture(int metal) {
        return DinoMod.id("dynamic/metal_skull/" + name + "_" + metal);
    }

    // ---- making one

    /** Four corners of a side of the model, what it is made of, and later its place in the texture. */
    private static final class Face {
        private final float[] corners = new float[CORNERS * 5];
        private final Vector3f normal = new Vector3f();
        private final boolean flat;
        private final String bone;
        private int x;
        private int y;
        private int width;
        private int height;
        private byte[] tones;

        private Face(String bone, boolean flat) {
            this.bone = bone;
            this.flat = flat;
        }

        private Vector3f corner(int number) {
            return new Vector3f(corners[number * 5], corners[number * 5 + 1], corners[number * 5 + 2]);
        }

        /** Between 0, 1 and 1, 2. */
        private float edge(int from) {
            return corner(from).distance(corner(from + 1));
        }

        private float least(int what) {
            return Math.min(Math.min(corners[what], corners[5 + what]), Math.min(corners[10 + what], corners[15 + what]));
        }

        private float most(int what) {
            return Math.max(Math.max(corners[what], corners[5 + what]), Math.max(corners[10 + what], corners[15 + what]));
        }

        private boolean isTooth() {
            return flat || bone.contains("tooth") || bone.contains("teeth") || bone.contains("blade");
        }

        private boolean isEye() {
            return bone.contains("eye") && !bone.contains("lid") && !bone.contains("ring") && !bone.contains("brow");
        }
    }

    /** Takes over the sides of one bone after the other. */
    private static final class Faces implements VertexConsumer {
        private final List<Face> all = new ArrayList<>();
        private String bone;
        private List<Skeleton.Cube> cubes;
        private int cube;
        private int side;
        private int corner;

        private void start(Skeleton.Bone bone) {
            this.bone = bone.name();
            cubes = bone.cubes();
            cube = 0;
            side = 0;
            corner = 0;
        }

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
            boolean flat = cubes.get(cube).isFlat();
            if (corner == 0) {
                Face face = new Face(bone, flat);
                face.normal.set(normalX, normalY, normalZ);
                all.add(face);
            }
            System.arraycopy(new float[] {x, y, z, u, v}, 0, all.getLast().corners, corner * 5, 5);
            if (++corner == CORNERS) {
                corner = 0;
                // Flat ones only have one side.
                if (flat || ++side == 6) {
                    side = 0;
                    cube++;
                }
            }
        }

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

    private SkullFigure(EntityType<?> species, Look look) {
        name = DinosaurSpecies.of(species).name();
        StandFigure.Bones bones = StandFigure.Bones.of(name);
        Skeleton skeleton = bones.skeleton();
        Pose pose = new Pose(skeleton);
        if (skeleton.has("jaw")) {
            pose.rotate(skeleton.index("jaw"), look.gape() * Mth.DEG_TO_RAD, 0.0F, 0.0F);
        }
        // The resting neck tips the head, but on a shelf every skull lies level.
        float rise = look.rise() * Mth.DEG_TO_RAD;
        if (!look.whole()) {
            Matrix4f[] frames = skeleton.createFrames();
            skeleton.apply(pose, frames);
            Vector3f ahead = frames[skeleton.index("head")].transformDirection(new Vector3f(0.0F, 0.0F, -1.0F));
            rise -= (float) Mth.atan2(ahead.y, -ahead.z);
        }
        List<Face> faces = faces(bones, pose, look.whole());

        Matrix4f turned = new Matrix4f().rotateY((look.side() - 90.0F) * Mth.DEG_TO_RAD).rotateX(-rise);
        for (Face face : faces) {
            turned.transformDirection(face.normal);
            for (int i = 0; i < CORNERS; i++) {
                move(face, i, turned.transformPosition(face.corner(i)));
            }
        }
        Bounds size = empty();
        faces.stream().filter(face -> look.over().isEmpty() || !face.bone.contains(look.over().get())).forEach(face -> add(size, face));
        float scale = Math.min(HIGH / (size.max().y - size.min().y), WIDE / Math.max(size.max().x - size.min().x, size.max().z - size.min().z));
        Vector3f middle = new Vector3f(size.min()).add(size.max()).mul(0.5F);
        for (Face face : faces) {
            for (int i = 0; i < CORNERS; i++) {
                move(face, i, face.corner(i).sub(middle.x, size.min().y, middle.z).mul(scale).add(0.0F, BASE, 0.0F));
            }
        }

        // The smallest ones would only flicker.
        faces.removeIf(face -> {
            float one = face.edge(0);
            float other = face.edge(1);
            return Math.min(one, other) < 0.2F / TEXELS && Math.max(one, other) < 1.5F / TEXELS;
        });
        try (NativeImage skin = skin(name)) {
            for (int i = 0; i < faces.size(); i++) {
                paint(faces.get(i), skin, i);
            }
        }
        width = 128;
        height = arrange(faces, width);
        tones = new byte[width * height];
        faces.sort(Comparator.comparingDouble(face -> -Math.max(face.edge(0), face.edge(1))));
        sides = new float[faces.size() * SIDE];
        lengths = new float[faces.size()];
        flat = new boolean[faces.size()];
        box = empty();
        for (int i = 0; i < faces.size(); i++) {
            Face face = faces.get(i);
            for (int row = 0; row < face.height; row++) {
                System.arraycopy(face.tones, row * face.width, tones, (face.y + row) * width + face.x, face.width);
            }
            lengths[i] = Math.max(face.edge(0), face.edge(1));
            flat[i] = face.flat;
            write(face, i * SIDE);
            add(box, face);
        }
        box.add(new Vector3f(-0.5F, 0.0F, -0.5F));
        box.add(new Vector3f(0.5F, 1.0F, 0.5F));
    }

    private static List<Face> faces(StandFigure.Bones bones, Pose pose, boolean whole) {
        Skeleton skeleton = bones.skeleton();
        boolean[] wanted = new boolean[skeleton.bones().size()];
        for (int i = 0; i < wanted.length; i++) {
            Skeleton.Bone bone = skeleton.bones().get(i);
            // Parents come first.
            wanted[i] = whole || bone.name().equals("head") || bone.parent() >= 0 && wanted[bone.parent()];
        }
        Faces faces = new Faces();
        bones.parts().forEach(part -> part.skipDraw = true);
        for (int i = 0; i < wanted.length; i++) {
            if (wanted[i] && !skeleton.bones().get(i).cubes().isEmpty()) {
                ModelPart part = bones.parts().get(i);
                part.skipDraw = false;
                faces.start(skeleton.bones().get(i));
                bones.render(pose, 1.0F, new PoseStack(), faces);
                part.skipDraw = true;
            }
        }
        bones.parts().forEach(part -> part.skipDraw = false);
        return faces.all;
    }

    private static Bounds empty() {
        return new Bounds(new Vector3f(Float.POSITIVE_INFINITY), new Vector3f(Float.NEGATIVE_INFINITY));
    }

    private static void add(Bounds bounds, Face face) {
        for (int i = 0; i < CORNERS; i++) {
            bounds.add(face.corner(i));
        }
    }

    private static void move(Face face, int corner, Vector3f place) {
        face.corners[corner * 5] = place.x;
        face.corners[corner * 5 + 1] = place.y;
        face.corners[corner * 5 + 2] = place.z;
    }

    private static NativeImage skin(String species) {
        ResourceManager resources = Minecraft.getInstance().getResourceManager();
        ResourceLocation file = DinoMod.id(DinosaurSpecies.skeletonTexturePath(species));
        try (InputStream stream = resources.open(file)) {
            return NativeImage.read(stream);
        } catch (IOException problem) {
            throw new IllegalStateException("Could not read " + file, problem);
        }
    }

    // ---- its metal

    private static void paint(Face face, NativeImage skin, int number) {
        if (face.isTooth() || face.isEye()) {
            etch(face, skin);
            return;
        }
        int width = face.width = Math.max(Math.round(face.edge(0) * TEXELS), 1);
        int height = face.height = Math.max(Math.round(face.edge(1) * TEXELS), 1);
        byte[] tones = face.tones = new byte[width * height];
        float up = face.normal.y;
        boolean top = up > 0.6F;
        boolean low = up < -0.4F;
        Arrays.fill(tones, top ? LIGHT : low ? DARK : up > 0.2F || number % 5 != 0 ? MIDDLE : SHADE);
        if (low) {
            return;
        }
        byte edge = top ? SHADE : DARK;
        if (width > 3 && height > 3) {
            // Like vanilla's blocks of metal: light comes from the upper left.
            for (int x = 0; x < width; x++) {
                tones[x] = LIGHT;
                tones[(height - 1) * width + x] = x == 0 ? LIGHT : edge;
            }
            for (int y = 1; y < height; y++) {
                tones[y * width] = LIGHT;
                tones[y * width + width - 1] = edge;
            }
            if (width > 7 && height > 6) {
                RandomSource random = RandomSource.create(number * 31L);
                int x = 2 + random.nextInt(width - 6);
                int y = 2 + random.nextInt(height - 5);
                Arrays.fill(tones, y * width + x, y * width + x + 3, top ? MIDDLE : LIGHT);
                Arrays.fill(tones, (y + 1) * width + x, (y + 1) * width + x + 2, top ? MIDDLE : LIGHT);
            }
        } else if (height > 2) {
            Arrays.fill(tones, 0, width, LIGHT);
            Arrays.fill(tones, (height - 1) * width, height * width, top ? MIDDLE : SHADE);
        } else if (width > 2) {
            for (int y = 0; y < height; y++) {
                tones[y * width] = LIGHT;
                tones[y * width + width - 1] = top ? MIDDLE : SHADE;
            }
        }
    }

    /** Teeth and eyes keep what is painted on them, in tones of the metal. */
    private static void etch(Face face, NativeImage skin) {
        int left = Mth.clamp(Math.round(face.least(3) * skin.getWidth()), 0, skin.getWidth() - 1);
        int top = Mth.clamp(Math.round(face.least(4) * skin.getHeight()), 0, skin.getHeight() - 1);
        int width = face.width = Mth.clamp(Math.round(face.most(3) * skin.getWidth()) - left, 1, skin.getWidth() - left);
        int height = face.height = Mth.clamp(Math.round(face.most(4) * skin.getHeight()) - top, 1, skin.getHeight() - top);
        byte[] tones = face.tones = new byte[width * height];
        int[] lights = new int[width * height];
        int[] solid = new int[width * height];
        int count = 0;
        for (int i = 0; i < lights.length; i++) {
            int pixel = skin.getPixelRGBA(left + i % width, top + i / width);
            lights[i] = FastColor.ABGR32.alpha(pixel) == 0 ? -1 : (FastColor.ABGR32.red(pixel) + FastColor.ABGR32.green(pixel) + FastColor.ABGR32.blue(pixel)) / 3;
            if (lights[i] >= 0) {
                solid[count++] = lights[i];
            }
        }
        if (count == 0) {
            return;
        }
        Arrays.sort(solid, 0, count);
        int shade = solid[(int) (0.3F * (count - 1))];
        int light = solid[(int) (0.65F * (count - 1))];
        for (int i = 0; i < lights.length; i++) {
            if (lights[i] >= 0) {
                tones[i] = face.isTooth() ? lights[i] > light ? LIGHT : lights[i] > shade ? MIDDLE : SHADE : lights[i] < BRIGHT_EYE ? HOLE : LIGHT;
            }
        }
    }

    /** Gives every side its place in the texture, in rows, the highest ones first. Returns how high that is. */
    private static int arrange(List<Face> faces, int width) {
        faces.sort(Comparator.comparingInt(face -> -face.height));
        int x = 0;
        int y = 0;
        int row = 0;
        for (Face face : faces) {
            if (x + face.width > width) {
                x = 0;
                y += row;
                row = 0;
            }
            face.x = x;
            face.y = y;
            x += face.width;
            row = Math.max(row, face.height);
        }
        return Mth.smallestEncompassingPowerOfTwo(Math.max(y + row, 1));
    }

    private void write(Face face, int at) {
        float middleU = (face.least(3) + face.most(3)) / 2.0F;
        float middleV = (face.least(4) + face.most(4)) / 2.0F;
        boolean narrow = face.least(3) == face.most(3);
        boolean shallow = face.least(4) == face.most(4);
        Vector3f middle = new Vector3f();
        for (int i = 0; i < CORNERS; i++) {
            boolean right = narrow ? i == 0 || i == 3 : face.corners[i * 5 + 3] > middleU;
            boolean bottom = shallow ? i >= 2 : face.corners[i * 5 + 4] > middleV;
            System.arraycopy(face.corners, i * 5, sides, at + i * 5, 3);
            // A little inside, so that nothing of its neighbors shows.
            sides[at + i * 5 + 3] = (face.x + (right ? face.width - 0.02F : 0.02F)) / width;
            sides[at + i * 5 + 4] = (face.y + (bottom ? face.height - 0.02F : 0.02F)) / height;
            middle.add(face.corner(i));
        }
        middle.div(CORNERS);
        int facing = at + CORNERS * 5;
        sides[facing] = face.normal.x;
        sides[facing + 1] = face.normal.y;
        sides[facing + 2] = face.normal.z;
        sides[facing + 3] = middle.x;
        sides[facing + 4] = middle.y;
        sides[facing + 5] = middle.z;
    }

    private RenderType in(int metal) {
        RenderType type = textures[metal - 1];
        if (type == null) {
            NativeImage image = new NativeImage(width, height, true);
            for (int i = 0; i < tones.length; i++) {
                if (tones[i] > 0) {
                    int color = METALS[metal - 1][tones[i] - 1];
                    image.setPixelRGBA(i % width, i / width, FastColor.ABGR32.color(255, color & 0xFF, color >> 8 & 0xFF, color >> 16));
                }
            }
            DynamicTexture texture = new DynamicTexture(image);
            texture.setFilter(false, false);
            Minecraft.getInstance().getTextureManager().register(texture(metal), texture);
            type = textures[metal - 1] = RenderType.entityCutoutNoCull(texture(metal));
        }
        return type;
    }

    // ---- on the screen

    Bounds box() {
        return box;
    }

    /**
     * @param inWorld whether the camera is at 0, 0, 0 of the pose. Then sides that nobody can see are left out
     */
    void draw(PoseStack.Pose pose, MultiBufferSource buffers, int metal, int light, boolean inWorld) {
        VertexConsumer buffer = buffers.getBuffer(in(metal));
        Matrix4f place = pose.pose();
        // The sun of shader packs looks without perspective, and from somewhere else.
        boolean seen = inWorld && RenderSystem.getProjectionMatrix().m33() == 0.0F;
        Vector3f eye = seen ? new Matrix4f(place).invert().transformPosition(new Vector3f()) : new Vector3f();
        float smallest = seen ? eye.length() * SEEN : 0.0F;
        Vector3f normal = new Vector3f();
        Vector3f corner = new Vector3f();
        for (int side = 0; side < lengths.length && lengths[side] >= smallest; side++) {
            int at = side * SIDE;
            int facing = at + CORNERS * 5;
            if (seen && !flat[side] && sides[facing] * (eye.x - sides[facing + 3]) + sides[facing + 1] * (eye.y - sides[facing + 4]) + sides[facing + 2] * (eye.z - sides[facing + 5]) <= 0.0F) {
                continue;
            }
            pose.transformNormal(sides[facing], sides[facing + 1], sides[facing + 2], normal);
            for (int i = at; i < facing; i += 5) {
                place.transformPosition(sides[i], sides[i + 1], sides[i + 2], corner);
                buffer.addVertex(corner.x, corner.y, corner.z, -1, sides[i + 3], sides[i + 4], OverlayTexture.NO_OVERLAY, light, normal.x, normal.y, normal.z);
            }
        }
    }
}
