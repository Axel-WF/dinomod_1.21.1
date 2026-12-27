package net.axelwf.dinomod.entity.hitbox;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** Knows where the bodies of all dinosaurs are, chunk by chunk, so that nobody has to go through all of them to find those in one place. The sea alone has hundreds. */
public final class DinosaurGrid {
    private final Long2ObjectMap<List<DinosaurEntity>> cells = new Long2ObjectOpenHashMap<>();
    private final Reference2ObjectMap<DinosaurEntity, Cells> places = new Reference2ObjectOpenHashMap<>();

    /** It is there now. */
    public void put(DinosaurEntity dinosaur, AABB bounds) {
        Cells before = places.get(dinosaur);
        if (before != null && before.isAround(bounds)) {
            return;
        }
        take(dinosaur, before);
        Cells now = Cells.of(bounds);
        places.put(dinosaur, now);
        for (int x = now.minX; x <= now.maxX; x++) {
            for (int z = now.minZ; z <= now.maxZ; z++) {
                cells.computeIfAbsent(ChunkPos.asLong(x, z), cell -> new ArrayList<>()).add(dinosaur);
            }
        }
    }

    /** It is gone. */
    public void remove(DinosaurEntity dinosaur) {
        take(dinosaur, places.remove(dinosaur));
    }

    private void take(DinosaurEntity dinosaur, @Nullable Cells from) {
        if (from == null) {
            return;
        }
        for (int x = from.minX; x <= from.maxX; x++) {
            for (int z = from.minZ; z <= from.maxZ; z++) {
                List<DinosaurEntity> cell = cells.get(ChunkPos.asLong(x, z));
                cell.remove(dinosaur);
                if (cell.isEmpty()) {
                    cells.remove(ChunkPos.asLong(x, z));
                }
            }
        }
    }

    /** Everybody whose body may reach into the area, each of them once. */
    public void forEach(AABB area, Consumer<DinosaurEntity> action) {
        Cells wanted = Cells.of(area);
        if (wanted.count() > places.size()) {
            places.keySet().forEach(action);
            return;
        }
        for (int x = wanted.minX; x <= wanted.maxX; x++) {
            for (int z = wanted.minZ; z <= wanted.maxZ; z++) {
                List<DinosaurEntity> cell = cells.get(ChunkPos.asLong(x, z));
                if (cell == null) {
                    continue;
                }
                for (DinosaurEntity dinosaur : cell) {
                    Cells own = places.get(dinosaur);
                    // Whoever is in several of them only counts in the first.
                    if (Math.max(own.minX, wanted.minX) == x && Math.max(own.minZ, wanted.minZ) == z) {
                        action.accept(dinosaur);
                    }
                }
            }
        }
    }

    private record Cells(int minX, int minZ, int maxX, int maxZ) {
        static Cells of(AABB bounds) {
            return new Cells(cell(bounds.minX), cell(bounds.minZ), cell(bounds.maxX), cell(bounds.maxZ));
        }

        private static int cell(double coordinate) {
            return SectionPos.blockToSectionCoord(Mth.floor(coordinate));
        }

        boolean isAround(AABB bounds) {
            return cell(bounds.minX) == minX && cell(bounds.minZ) == minZ && cell(bounds.maxX) == maxX && cell(bounds.maxZ) == maxZ;
        }

        long count() {
            return (maxX - minX + 1L) * (maxZ - minZ + 1L);
        }
    }
}
