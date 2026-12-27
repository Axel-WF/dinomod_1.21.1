package net.axelwf.dinomod.nest;

import com.mojang.serialization.Codec;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** What the things around a nest are made of, by biome. */
public enum NestScenery implements StringRepresentable {
    OAK(Blocks.OAK_LOG, Blocks.OAK_LEAVES),
    BIRCH(Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES),
    DARK_OAK(Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_LEAVES),
    /** Redwoods too. */
    SPRUCE(Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES),
    ACACIA(Blocks.ACACIA_LOG, Blocks.ACACIA_LEAVES),
    JUNGLE(Blocks.JUNGLE_LOG, Blocks.JUNGLE_LEAVES),
    MANGROVE(Blocks.MANGROVE_LOG, Blocks.MANGROVE_LEAVES),
    CHERRY(Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES),
    GINKGO(Blocks.BIRCH_LOG, Blocks.OAK_LEAVES),
    /** A warm pool instead of boulders. */
    SPRING(Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES),
    /** Between the ribs of a giant. */
    BONES(Blocks.STRIPPED_OAK_LOG, Blocks.OAK_LEAVES),
    /** Burnt wood and glowing rock. */
    VOLCANO(Blocks.STRIPPED_DARK_OAK_LOG, Blocks.DARK_OAK_LEAVES),
    /** Dead wood. */
    TAR(Blocks.STRIPPED_DARK_OAK_LOG, Blocks.DARK_OAK_LEAVES),
    /** Rocks and kelp. The wood is for what else lies there. */
    SEA(Blocks.OAK_LOG, Blocks.OAK_LEAVES),
    /** Corals. */
    REEF(Blocks.OAK_LOG, Blocks.OAK_LEAVES);

    static final Codec<NestScenery> CODEC = StringRepresentable.fromEnum(NestScenery::values);
    private static final Set<String> CONIFERS = Set.of("redwood_forest", "taiga", "snowy_taiga", "grove", "old_growth_pine_taiga", "old_growth_spruce_taiga", "windswept_forest");

    private final Block log;
    private final Block leaves;

    NestScenery(Block log, Block leaves) {
        this.log = log;
        this.leaves = leaves;
    }

    /** By name, because our copies of vanilla's biomes are called like the originals. */
    public static NestScenery of(Holder<Biome> biome) {
        String name = biome.unwrapKey().map(key -> key.location().getPath()).orElse("");
        return switch (name) {
            case "hot_springs" -> SPRING;
            case "bone_desert" -> BONES;
            case "volcanic_land" -> VOLCANO;
            case "tar_pits" -> TAR;
            case "ginkgo_grove" -> GINKGO;
            case "cherry_grove" -> CHERRY;
            case "dark_forest" -> DARK_OAK;
            case "swamp", "mangrove_swamp", "floodplain" -> MANGROVE;
            case "araucaria_highlands" -> ACACIA;
            case "misty_valley" -> JUNGLE;
            case "warm_ocean", "lukewarm_ocean", "shallow_sea" -> REEF;
            default -> name.contains("ocean") ? SEA : name.contains("birch") ? BIRCH : name.contains("jungle") ? JUNGLE : name.contains("savanna") ? ACACIA : CONIFERS.contains(name) ? SPRUCE : OAK;
        };
    }

    /** What a nest looks like there that lies in water. */
    public NestLook underWater() {
        return this == REEF ? NestLook.REEF : NestLook.SEA;
    }

    public Block log() {
        return log;
    }

    public Block leaves() {
        return leaves;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
