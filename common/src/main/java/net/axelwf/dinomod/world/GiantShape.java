package net.axelwf.dinomod.world;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;

/** What kind of giant it is. All of them get thinner and narrower when they are not as high, so each has a medium version as well. */
public enum GiantShape implements StringRepresentable {
    REDWOOD(GiantShapes::redwood),
    SPRUCE(GiantShapes::spruce),
    ANCIENT_OAK(GiantShapes::ancientOak),
    BIRCH(GiantShapes::birch),
    DARK_OAK(GiantShapes::darkOak),
    ARAUCARIA(GiantShapes::araucaria),
    JUNGLE(GiantShapes::jungle),
    CYPRESS(GiantShapes::cypress),
    GINKGO(GiantShapes::ginkgo),
    CHERRY(GiantShapes::cherry),
    /** Small ones, for between the giants. */
    TREE_FERN(GiantShapes::treeFern),
    CYCAD(GiantShapes::cycad),
    /** Without leaves. */
    BURNT(GiantShapes::burnt),
    /** No tree, but a fungus. Those were the largest things on land before there were trees. */
    FUNGUS(GiantShapes::fungus);

    public static final Codec<GiantShape> CODEC = StringRepresentable.fromEnum(GiantShape::values);

    private final Grower grower;

    GiantShape(Grower grower) {
        this.grower = grower;
    }

    void grow(GiantTree tree, RandomSource random, int height) {
        grower.grow(tree, random, height);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    private interface Grower {
        void grow(GiantTree tree, RandomSource random, int height);
    }
}
