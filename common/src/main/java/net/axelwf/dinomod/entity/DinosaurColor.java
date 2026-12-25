package net.axelwf.dinomod.entity;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.FastColor;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Every color a dinosaur can have. A region's lightest scales get exactly this color, and the rest darker shades of it.
 * New ones go at the end, because clients and servers exchange their position in this list.
 */
public enum DinosaurColor implements StringRepresentable {
    OLIVE(0x9E8C5E),
    CREAM(0xD8CB9E),
    SOOT(0x333325),
    BONE(0xCDBE93),
    AMBER(0xDE9C2C),
    IVORY(0xFFF9E6),
    BROWN(0x8A6040),
    RUST(0x96482A),
    SAND(0xC8A870),
    TAN(0xC4A27C),
    GREY(0x8C9298),
    SLATE(0x68707A),
    CHARCOAL(0x3A3A3E),
    UMBER(0x4A3224),
    FOREST(0x425C40),
    MOSS(0x6E7A3C),
    WHITE(0xF0F0EC),
    ORANGE(0xC86020),
    GOLD(0xD6B03C),
    YELLOW(0xFADC50),
    GREEN(0x78C850),
    BLUE(0x4C8CDC),
    RED(0xEC3C28),
    CRIMSON(0xB01828),
    VIOLET(0x7A48B8),
    TEAL(0x2C9A94),
    PINK(0xE080A8),
    NAVY(0x28386E),
    BLACK(0x1C1C20),
    STEEL(0x8E9FB0),
    ASH(0xD6D8D4),
    DUNE(0xD6B89A),
    CORAL(0xF26C4E),
    HONEY(0xDEAA32),
    WALNUT(0x6C4C3B),
    BASALT(0x6C6662),
    ABYSS(0x24707A),
    ICE(0xD4F2FF),
    FAWN(0xCC9C60),
    CHESTNUT(0x945A3C),
    SWAMP(0x827D5D),
    FERN(0x91B749),
    OCHRE(0xECB66C),
    WHEAT(0xECCC9E),
    CARAMEL(0xD09860),
    ROSE(0xECB8B2);

    public static final Codec<DinosaurColor> CODEC = StringRepresentable.fromEnum(DinosaurColor::values);

    /** Two colors closer than this look nearly the same on a dinosaur. The most there can be is 442. */
    private static final double RESEMBLANCE = 60.0;

    private final int rgb;

    DinosaurColor(int rgb) {
        this.rgb = rgb;
    }

    public int rgb() {
        return rgb;
    }

    /** The wool of somebody with a coat like this. */
    public Item wool() {
        return switch (this) {
            case WHITE, IVORY, CREAM, BONE, ICE -> Items.WHITE_WOOL;
            case ASH, GREY, STEEL -> Items.LIGHT_GRAY_WOOL;
            case SLATE, CHARCOAL, BASALT -> Items.GRAY_WOOL;
            case BLACK, SOOT -> Items.BLACK_WOOL;
            case BROWN, UMBER, WALNUT, CHESTNUT, RUST, TAN, DUNE, SAND, FAWN, CARAMEL -> Items.BROWN_WOOL;
            case ORANGE, AMBER -> Items.ORANGE_WOOL;
            case YELLOW, GOLD, HONEY, OCHRE, WHEAT -> Items.YELLOW_WOOL;
            case RED, CRIMSON -> Items.RED_WOOL;
            case PINK, CORAL, ROSE -> Items.PINK_WOOL;
            case VIOLET -> Items.PURPLE_WOOL;
            case BLUE, NAVY -> Items.BLUE_WOOL;
            case TEAL, ABYSS -> Items.CYAN_WOOL;
            case GREEN, FERN -> Items.LIME_WOOL;
            case FOREST, MOSS, OLIVE, SWAMP -> Items.GREEN_WOOL;
        };
    }

    /** Whether it is the same color or hard to tell apart from it. */
    boolean resembles(DinosaurColor other) {
        int red = FastColor.ARGB32.red(rgb) - FastColor.ARGB32.red(other.rgb);
        int green = FastColor.ARGB32.green(rgb) - FastColor.ARGB32.green(other.rgb);
        int blue = FastColor.ARGB32.blue(rgb) - FastColor.ARGB32.blue(other.rgb);
        return red * red + green * green + blue * blue < RESEMBLANCE * RESEMBLANCE;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
