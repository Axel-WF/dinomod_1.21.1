package net.axelwf.dinomod.entity;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.animation.AnimationSet;
import net.axelwf.dinomod.animation.Skeleton;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.axelwf.dinomod.entity.hitbox.HitboxRig;
import net.minecraft.util.GsonHelper;

/**
 * What every dinosaur of a species shares.
 *
 * @param walkStride blocks one walk cycle covers without the feet sliding
 * @param runStride the same for the run
 * @param maxTorpor torpor at which it passes out
 * @param diet what it eats, and how much of it to be tamed
 * @param palette its colors in the wild
 * @param mount how it carries a rider
 */
public record DinosaurSpecies(String name, float walkStride, float runStride, float maxTorpor, Diet diet, ColorPalette palette, Mount mount, Skeleton skeleton, HitboxRig hitboxes, AnimationSet animations) {
    /** Reads the model and animations from the mod jar, because a dedicated server has no resource packs. */
    public static DinosaurSpecies load(String name, float walkStride, float runStride, float maxTorpor, int mealsToTame, ColorPalette palette, Mount mount, Map<String, HitRegion> regions) {
        Skeleton skeleton = Skeleton.read(readBundled(geometryPath(name)));
        AnimationSet animations = AnimationSet.read(readBundled(animationPath(name)), skeleton);
        HitboxRig hitboxes = new HitboxRig(skeleton, animations.firstPose("sleep", skeleton), regions);
        return new DinosaurSpecies(name, walkStride, runStride, maxTorpor, Diet.of(name, mealsToTame), palette, mount, skeleton, hitboxes, animations);
    }

    public static String geometryPath(String name) {
        return "geo/entity/" + name + ".geo.json";
    }

    public static String animationPath(String name) {
        return "animations/entity/" + name + ".animation.json";
    }

    /** The painted texture, in its natural colors. */
    public static String texturePath(String name) {
        return "textures/entity/" + name + ".png";
    }

    /** Which parts of the texture belong to which color region. */
    public static String regionMapPath(String name) {
        return "textures/entity/" + name + "_regions.png";
    }

    /** The saddle's model. Bones named like the dinosaur's move with them. */
    public static String saddleGeometryPath(String name) {
        return geometryPath(name + "_saddle");
    }

    public static String saddleTexturePath(String name) {
        return texturePath(name + "_saddle");
    }

    private static JsonObject readBundled(String asset) {
        String path = "/assets/" + DinoMod.MOD_ID + "/" + asset;
        try (InputStream stream = DinosaurSpecies.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IllegalStateException("Missing " + path);
            }
            return GsonHelper.parse(new InputStreamReader(stream, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + path, e);
        }
    }
}
