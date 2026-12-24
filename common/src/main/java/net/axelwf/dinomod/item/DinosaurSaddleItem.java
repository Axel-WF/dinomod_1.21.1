package net.axelwf.dinomod.item;

import java.util.function.Supplier;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

/** Fits one species, and lets its owner ride it, or lets it carry more if it is too small for that. */
public final class DinosaurSaddleItem extends Item {
    private final Supplier<? extends EntityType<? extends DinosaurEntity>> species;

    public DinosaurSaddleItem(Supplier<? extends EntityType<? extends DinosaurEntity>> species, Properties properties) {
        super(properties);
        this.species = species;
    }

    public boolean fits(DinosaurEntity dinosaur) {
        return dinosaur.getType() == species.get();
    }
}
