package net.axelwf.dinomod.compendium;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.fossil.DigLand;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import org.jetbrains.annotations.Nullable;

/** A kind of land that a page shows behind its animal, and that says where it lives. */
public enum Habitat implements StringRepresentable {
    FOREST,
    PLAINS,
    JUNGLE,
    SWAMP,
    DESERT,
    BONE_DESERT,
    MOUNTAINS,
    SNOW,
    /** Looks like a desert. */
    BEACH,
    CAVE,
    RIVER,
    SEA,
    SHALLOW_SEA,
    DEEP_SEA,
    /** No biome is this. It is for those that fly. */
    SKY;

    public static final Codec<Habitat> CODEC = StringRepresentable.fromEnum(Habitat::values);
    private static final ResourceKey<Biome> BONES = ResourceKey.create(Registries.BIOME, DinoMod.id("bone_desert"));
    private static final ResourceKey<Biome> REEFS = ResourceKey.create(Registries.BIOME, DinoMod.id("shallow_sea"));

    /** Null for a biome that is none of these. Apart from what only the book tells apart, this is what dig sites go by. */
    public static @Nullable Habitat of(Holder<Biome> biome) {
        if (biome.is(BONES)) {
            return BONE_DESERT;
        }
        if (biome.is(BiomeTags.IS_JUNGLE)) {
            return JUNGLE;
        }
        if (biome.is(BiomeTags.IS_RIVER)) {
            return RIVER;
        }
        if (biome.is(BiomeTags.IS_BEACH)) {
            return BEACH;
        }
        if (biome.is(REEFS) || biome.is(Biomes.WARM_OCEAN)) {
            return SHALLOW_SEA;
        }
        if (biome.is(BiomeTags.IS_DEEP_OCEAN)) {
            return DEEP_SEA;
        }
        for (DigLand land : DigLand.values()) {
            if (biome.is(land.biomes())) {
                return switch (land) {
                    case SEA -> SEA;
                    case SNOW -> SNOW;
                    case WET -> SWAMP;
                    case MOUNTAIN -> MOUNTAINS;
                    case DESERT -> DESERT;
                    case FOREST -> FOREST;
                    case PLAINS -> PLAINS;
                    case CAVE -> CAVE;
                };
            }
        }
        return null;
    }

    /** Whether nothing stands on the ground there, so that an animal is in the middle of the picture. */
    public boolean isOpen() {
        return this == SEA || this == SHALLOW_SEA || this == DEEP_SEA || this == RIVER || this == SKY;
    }

    public ResourceLocation picture() {
        return DinoMod.id("textures/gui/compendium/scene_" + (this == BEACH ? DESERT : this).getSerializedName() + ".png");
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
