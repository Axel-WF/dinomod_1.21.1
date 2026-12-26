package net.axelwf.dinomod.zoo;

import java.util.Map;
import java.util.Optional;
import net.axelwf.dinomod.animation.Bounds;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.entity.DinosaurColor;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.entity.Likeness;
import net.axelwf.dinomod.fossil.FossilItem;
import net.axelwf.dinomod.remains.Remains;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * Whom an item in a {@link SkeletonStandBlockEntity} shows.
 *
 * @param grown from 0 for a newborn to 1 for an adult
 * @param name the one its owner gave it
 * @param fossil whether these are only bones, and nobody knows how it looked
 */
public record Exhibit(EntityType<?> type, DinosaurSpecies species, boolean female, float grown, Map<Integer, DinosaurColor> colors, Optional<Component> name, boolean fossil) {
    private static final float BLOCKS_PER_PIXEL = 1.0F / 16.0F;

    /** Null if it is nothing for a stand. Whatever else shall fit into one is added here, and nowhere else. */
    public static @Nullable Exhibit from(ItemStack stack) {
        if (stack.getItem() instanceof FossilItem fossil) {
            DinosaurSpecies found = DinosaurSpecies.of(fossil.species());
            return found == null || !found.hasSkeleton() ? null : new Exhibit(fossil.species(), found, false, 1.0F, Map.of(), Optional.empty(), true);
        }
        Remains remains = Remains.from(stack);
        DinosaurSpecies species = remains == null ? null : DinosaurSpecies.of(remains.species());
        return species == null ? null : new Exhibit(remains.species(), species, remains.female(), remains.grown(), remains.colors(), remains.name(), false);
    }

    /** Whether it can be shown embalmed, or as a skeleton. */
    public boolean canBe(boolean embalmed) {
        return embalmed ? !fossil : species.hasSkeleton();
    }

    /** Somebody who looks like that, in no world. */
    public DinosaurEntity likeness(Level level) {
        return Likeness.of(type, female, colors, grown, level);
    }

    /** The longer side of the ground it stands on in the resting pose, in blocks. */
    float footprint(Level level) {
        DinosaurEntity dinosaur = likeness(level);
        Pose resting = new Pose(species.skeleton());
        dinosaur.shape(resting, true);
        Matrix4f[] frames = species.skeleton().createFrames();
        species.skeleton().apply(resting, frames);
        Bounds bounds = Bounds.of(species.skeleton(), frames, new Matrix4f().scaling(dinosaur.getScale() * BLOCKS_PER_PIXEL));
        return Math.max(bounds.max().x - bounds.min().x, bounds.max().z - bounds.min().z);
    }

    /** Whether it can hang from a ceiling. */
    public boolean canFly() {
        return StandPose.FLYING.suits(this);
    }
}
