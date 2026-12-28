package net.axelwf.dinomod.compendium;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** What a player does with a species. Each of them opens its own part of its {@link Page}, in any order. */
public enum Step implements StringRepresentable {
    /** Has been close to one. */
    SEEN,
    /** Has watched one do something, see {@link Moment}. */
    WATCHED,
    /** Has had one of its eggs, or fed one by hand. */
    EGG,
    /** One of his has grown up. */
    RAISED,
    /** Two of his have had a young one. */
    BRED,
    /** Has held its fossil, and its trophy if it leaves one. */
    FOUND;

    public static final Codec<Step> CODEC = StringRepresentable.fromEnum(Step::values);
    /** After this many there is a new skull: copper, silver and gold. */
    public static final int PER_SKULL = 2;

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
