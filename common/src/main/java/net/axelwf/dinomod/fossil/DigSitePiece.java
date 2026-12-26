package net.axelwf.dinomod.fossil;

import net.axelwf.dinomod.registry.ModStructures;
import net.axelwf.dinomod.world.ChunkPart;
import net.axelwf.dinomod.world.Landmark;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A dig site. The game builds it chunk by chunk, each on its own and in any order. So {@link DigPlan} works out everything from the place alone, and the
 * height of the ground is only asked for in the chunk that is being built.
 */
public final class DigSitePiece extends StructurePiece implements Landmark {
    static final int REACH = 14;
    private static final int DEPTH = 16;
    private static final int HEIGHT = 16;
    private static final String LAND_TAG = "Land";
    private static final String MIDDLE_TAG = "Middle";
    private static final String WAY_TAG = "Way";
    private static final String FALL_TAG = "Fall";

    private final DigLand land;
    private final BlockPos middle;
    private final Direction way;
    private final float fall;

    /**
     * @param middle right above the ground
     * @param way where the slope goes down
     * @param fall blocks it goes down for each block in that direction
     */
    DigSitePiece(DigLand land, BlockPos middle, Direction way, float fall) {
        super(ModStructures.DIG_SITE_PIECE.get(), 0, new BoundingBox(middle.getX() - REACH, middle.getY() - DEPTH, middle.getZ() - REACH, middle.getX() + REACH, middle.getY() + HEIGHT, middle.getZ() + REACH));
        this.land = land;
        this.middle = middle;
        this.way = way;
        this.fall = fall;
    }

    public DigSitePiece(CompoundTag tag) {
        super(ModStructures.DIG_SITE_PIECE.get(), tag);
        this.land = DigLand.CODEC.byName(tag.getString(LAND_TAG), DigLand.PLAINS);
        this.middle = NbtUtils.readBlockPos(tag, MIDDLE_TAG).orElseGet(() -> boundingBox.getCenter());
        this.way = Direction.from2DDataValue(tag.getInt(WAY_TAG));
        this.fall = tag.getFloat(FALL_TAG);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString(LAND_TAG, land.getSerializedName());
        tag.put(MIDDLE_TAG, NbtUtils.writeBlockPos(middle));
        tag.putInt(WAY_TAG, way.get2DDataValue());
        tag.putFloat(FALL_TAG, fall);
    }

    @Override
    public BlockPos middle() {
        return middle;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource chunkRandom, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        new DigPlan(land, middle, way, fall, level.getSeaLevel(), level.getBiome(middle)).build(new ChunkPart(level, box));
    }
}
