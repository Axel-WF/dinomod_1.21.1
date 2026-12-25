package net.axelwf.dinomod.entity;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import org.joml.Vector3f;

/**
 * Something on a saddle that whoever sits there can use, see {@link Stations}. In pixels of the resting model, measured from the joint of the
 * bone of its {@link Mount}, with its right as x.
 *
 * @param middle of the box that has to be looked at
 * @param size of that box
 * @param spot where the smoke of a furnace comes out, or where the feet lie in a bed. Nothing for the others
 */
public record Station(Kind kind, Vector3f middle, Vector3f size, Vector3f spot) {
    public Station(Kind kind, Vector3f middle, Vector3f size) {
        this(kind, middle, size, middle);
    }

    /** What to call it. */
    public Component label() {
        return Component.translatable("station.dinomod." + kind.name().toLowerCase(Locale.ROOT));
    }

    public enum Kind {
        /** With as much room as a large one. */
        CHEST,
        CRAFTING,
        FURNACE,
        BED
    }
}
