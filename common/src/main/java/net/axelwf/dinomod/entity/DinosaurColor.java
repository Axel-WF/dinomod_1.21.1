package net.axelwf.dinomod.entity;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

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
    SWAMP(0x827D5D);

    public static final Codec<DinosaurColor> CODEC = StringRepresentable.fromEnum(DinosaurColor::values);

    private final int rgb;

    DinosaurColor(int rgb) {
        this.rgb = rgb;
    }

    public int rgb() {
        return rgb;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
