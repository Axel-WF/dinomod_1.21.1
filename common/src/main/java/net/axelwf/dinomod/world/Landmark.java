package net.axelwf.dinomod.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.jetbrains.annotations.Nullable;

/** Something on the surface of new land that nothing big may grow over, like a wild nest or a dig site. */
public interface Landmark {
    BlockPos middle();

    /** A {@link Structure} whose first {@link StructurePiece} is a landmark. */
    interface Kind {
        /** False if it is in a cave. */
        boolean isOutside();
    }

    /**
     * Whether there is one close to this place, or will be.
     *
     * @param room from the middle of it, in blocks
     */
    static boolean isNear(WorldGenLevel level, BlockPos place, int room) {
        if (!(level instanceof WorldGenRegion region)) {
            return false;
        }
        StructureManager structures = region.getLevel().structureManager().forWorldGenRegion(region);
        ChunkPos middle = new ChunkPos(place);
        for (int x = middle.x - 1; x <= middle.x + 1; x++) {
            for (int z = middle.z - 1; z <= middle.z + 1; z++) {
                for (StructureStart start : structures.startsForStructure(new ChunkPos(x, z), structure -> structure instanceof Kind kind && kind.isOutside())) {
                    if (start.getPieces().getFirst() instanceof Landmark landmark && landmark.middle().atY(place.getY()).closerThan(place, room)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
