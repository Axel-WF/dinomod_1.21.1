package net.axelwf.dinomod.egg;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import net.axelwf.dinomod.entity.ColorPalette;
import net.axelwf.dinomod.entity.DinosaurColor;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Who is inside an egg. Decided when it is laid, so its shell can already show the colors of the baby.
 *
 * @param species a dinosaur
 * @param colors by color region, from 1. Only the ones its species uses
 * @param size compared to the model of the egg. Only the egg has it, not the baby
 */
public record DinosaurEgg(EntityType<?> species, Map<Integer, DinosaurColor> colors, float size) {
    public static final float MIN_SIZE = 0.9F;
    public static final float MAX_SIZE = 1.1F;
    /** Named like the colors that dinosaurs save. */
    private static final Codec<Map<Integer, DinosaurColor>> COLORS_CODEC = Codec.unboundedMap(
        Codec.stringResolver(String::valueOf, DinosaurEgg::region), DinosaurColor.CODEC);
    public static final Codec<DinosaurEgg> CODEC = RecordCodecBuilder.create(egg -> egg.group(
        BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("species").forGetter(DinosaurEgg::species),
        COLORS_CODEC.fieldOf("colors").forGetter(DinosaurEgg::colors),
        Codec.floatRange(MIN_SIZE, MAX_SIZE).fieldOf("size").forGetter(DinosaurEgg::size)
    ).apply(egg, DinosaurEgg::new));
    private static final DinosaurColor[] ALL_COLORS = DinosaurColor.values();
    public static final StreamCodec<RegistryFriendlyByteBuf, DinosaurEgg> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.registry(Registries.ENTITY_TYPE), DinosaurEgg::species,
        ByteBufCodecs.map(HashMap::new, ByteBufCodecs.VAR_INT, ByteBufCodecs.idMapper(id -> ALL_COLORS[id], DinosaurColor::ordinal)), DinosaurEgg::colors,
        ByteBufCodecs.FLOAT, DinosaurEgg::size,
        DinosaurEgg::new);

    public DinosaurEgg {
        colors = Map.copyOf(colors);
    }

    /** Null if there is no such region. */
    private static @Nullable Integer region(String name) {
        for (int region = 1; region <= ColorPalette.REGIONS; region++) {
            if (name.equals(Integer.toString(region))) {
                return region;
            }
        }
        return null;
    }

    /** The child of two dinosaurs of the same species. Each region has the color of one of them. */
    public static DinosaurEgg of(DinosaurEntity mother, DinosaurEntity father, RandomSource random) {
        Map<Integer, DinosaurColor> colors = new HashMap<>();
        for (int region = 1; region <= ColorPalette.REGIONS; region++) {
            if (mother.palette().uses(region)) {
                colors.put(region, (random.nextBoolean() ? mother : father).color(region));
            }
        }
        return new DinosaurEgg(mother.getType(), colors, Mth.nextFloat(random, MIN_SIZE, MAX_SIZE));
    }

    /** Puts a wild newborn there. Null if this is not the egg of a dinosaur, which only commands can make. */
    public @Nullable DinosaurEntity hatch(ServerLevel level, Vec3 place) {
        if (!(species.create(level) instanceof DinosaurEntity baby)) {
            return null;
        }
        baby.moveTo(place.x, place.y, place.z, level.random.nextFloat() * 360.0F, 0.0F);
        colors.forEach((region, color) -> {
            if (baby.palette().uses(region)) {
                baby.setColor(region, color);
            }
        });
        baby.growth().set(0.0F);
        level.addFreshEntity(baby);
        return baby;
    }
}
