package net.axelwf.dinomod.entity;

import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Dinosaurs that are only there to be drawn or measured. They are not in the world, and nobody ticks them. */
public final class Likeness {
    private Likeness() {
    }

    /**
     * Null if it is no dinosaur.
     *
     * @param colors by region
     * @param grown from 0 for a newborn to 1 for an adult
     */
    public static @Nullable DinosaurEntity of(EntityType<?> type, boolean female, Map<Integer, DinosaurColor> colors, float grown, Level level) {
        if (!(type.create(level) instanceof DinosaurEntity dinosaur)) {
            return null;
        }
        dinosaur.setFemale(female);
        colors.forEach(dinosaur::setColor);
        dinosaur.growth().set(grown);
        return dinosaur;
    }
}
