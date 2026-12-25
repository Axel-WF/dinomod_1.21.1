package net.axelwf.dinomod.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * How the giants look. {@code tree_lab.py} in the tools folder draws them without the game.
 * <p>None may reach further than 16 blocks to the sides, because new land only allows changes that close. The trunk needs a radius of at
 * least {@link #THINNEST}, or it is no giant to {@link GiantTree#isThick}.
 */
final class GiantShapes {
    private static final double THINNEST = 1.45;
    /** Branches go around the trunk by this much each, so that none is right above another. */
    private static final double GOLDEN_ANGLE = Math.PI * (3.0 - Math.sqrt(5.0));
    private static final double CIRCLE = Math.PI * 2.0;

    private GiantShapes() {
    }

    static void redwood(GiantTree tree, RandomSource random, int height) {
        conifer(tree, random, height, 3.3, 7.0, 9.0);
    }

    /** A redwood of the north: as high, but slender, and narrow so that snow slides off. */
    static void spruce(GiantTree tree, RandomSource random, int height) {
        conifer(tree, random, height, 1.4, 4.5, 5.6);
    }

    /**
     * @param girth radius of the trunk above its foot
     * @param roots how far they reach
     * @param reach how long the lowest branches are
     */
    private static void conifer(GiantTree tree, RandomSource random, int height, double girth, double roots, double reach) {
        double size = height / 56.0;
        double lowest = height * 0.4;
        for (int y = 0; y < height; y++) {
            double radius = (girth * Math.pow(1.0 - (double) y / height, 0.8) + 2.0 * foot(y, 7.0)) * size + 0.55;
            tree.disc(y, y < lowest ? Math.max(radius, THINNEST) : radius);
        }
        roots(tree, random, 7, roots * size, 4.0);
        double angle = random.nextDouble() * CIRCLE;
        for (double y = lowest; y < height - 3; angle += GOLDEN_ANGLE) {
            double share = (y - lowest) / (height - lowest);
            double length = (reach * Math.pow(1.0 - share, 0.75) + 1.4) * (0.6 + 0.4 * Math.min(share * 5.0, 1.0)) * between(random, 0.75, 1.15) * size;
            Vec3 way = around(angle, length);
            tree.branch(new Vec3(0.0, y, 0.0), new Vec3(way.x * 0.8, y - 0.8, way.z * 0.8), 0.7);
            tree.cloud(new Vec3(way.x * 0.88, y - 0.6, way.z * 0.88), 1.7 + length * 0.17, 1.15, 0.35F);
            if (length > 4.5) {
                tree.cloud(new Vec3(way.x * 0.5, y + 0.1, way.z * 0.5), 1.8, 1.0, 0.35F);
            }
            y += 0.95 + 0.25 * (1.0 - share);
        }
        tree.cloud(new Vec3(0.0, height, 0.0), 1.7, 3.2, 0.2F);
    }

    /** Low and wide, with limbs as thick as other trees. */
    static void ancientOak(GiantTree tree, RandomSource random, int height) {
        double size = height / 31.0;
        int fork = (int) Math.round(height * between(random, 0.39, 0.46));
        Vec3 lean = around(random.nextDouble() * CIRCLE, 1.3 * size);
        for (int y = 0; y < fork + 2; y++) {
            double radius = (3.35 - 0.05 * y + 2.4 * foot(y, 5.0) + 0.05 * Mth.square(Math.max(y - fork + 4.0, 0.0))) * size;
            // Whole blocks only, or a thin trunk would not be thick enough anywhere.
            tree.disc(y, Math.max(radius, THINNEST), Math.round(lean.x * y / fork), Math.round(lean.z * y / fork));
        }
        roots(tree, random, 8, 8.0 * size, 3.0);
        Vec3 start = lean.add(0.0, fork, 0.0);
        for (int i = 0; i < 8; i++) {
            double angle = i * CIRCLE / 8.0 + random.nextDouble() * 0.35;
            Vec3 end = around(angle, between(random, 9.8, 11.3) * size).add(0.0, fork + between(random, 4.0, 7.0) * size, 0.0);
            tree.limb(start, end, (i % 2 == 0 ? 1.0 : 1.45) * size, 1.6 * size);
            tree.cloud(end.add(0.0, 1.0, 0.0), 0.7 + 3.5 * size, 0.7 + 1.5 * size, 0.35F);
            Vec3 middle = GiantTree.along(start, end, 1.6 * size, 0.6);
            for (double turn : new double[] {0.75, -0.75}) {
                Vec3 tip = middle.add(around(angle + turn, 5.0 * size)).add(0.0, between(random, 4.2, 5.7) * size, 0.0);
                tree.branch(middle, tip, 0.0);
                tree.cloud(tip.add(0.0, 0.6, 0.0), 0.7 + 3.2 * size, 0.6 + 1.4 * size, 0.35F);
            }
        }
        Vec3 top = new Vec3(lean.x * 2.0, height - 5.0 * size, lean.z * 2.0);
        tree.limb(start, top, 1.45 * size, 0.0);
        tree.cloud(top.add(0.0, 2.5 * size, 0.0), 0.8 + 4.8 * size, 0.7 + 1.7 * size, 0.35F);
        for (int i = 0; i < 5; i++) {
            Vec3 end = around(i * CIRCLE / 5.0 + 0.5, 6.2 * size).add(0.0, top.y, 0.0);
            tree.branch(new Vec3(lean.x * 1.6, height - 8.0 * size, lean.z * 1.6), end, 0.0);
            tree.cloud(end.add(0.0, 0.8, 0.0), 0.7 + 3.7 * size, 0.6 + 1.5 * size, 0.35F);
        }
    }

    /** Slender and light. Its twigs hang down. */
    static void birch(GiantTree tree, RandomSource random, int height) {
        double size = height / 40.0;
        for (int y = 0; y < height - 1; y++) {
            double share = (double) y / height;
            tree.disc(y, share < 0.6 ? THINNEST + (0.9 * (1.0 - share / 0.6) + 1.3 * foot(y, 4.0)) * size : Mth.lerp((share - 0.6) / 0.4, THINNEST, 0.5));
        }
        roots(tree, random, 5, 5.0 * size, 2.0);
        double lowest = height * 0.36;
        double angle = random.nextDouble() * CIRCLE;
        for (double y = lowest; y < height - 2; angle += GOLDEN_ANGLE) {
            double share = (y - lowest) / (height - lowest);
            double length = (1.0 + 8.5 * Math.sin(Math.PI * Math.pow(0.08 + 0.87 * share, 0.7))) * between(random, 0.75, 1.15) * size;
            Vec3 end = around(angle, length).add(0.0, y + length * 0.55, 0.0);
            tree.branch(new Vec3(0.0, y, 0.0), end, 0.5);
            tree.cloud(end.add(0.0, 0.3, 0.0), 1.2 + 1.3 * size, 1.0 + 0.6 * size, 0.4F);
            for (int i = 0; i < 3; i++) {
                tree.hang(end.add(around(random.nextDouble() * CIRCLE, 1.0 + size * random.nextDouble())), 2 + random.nextInt(4));
            }
            y += 1.25;
        }
        tree.cloud(new Vec3(0.0, height, 0.0), 1.2 + 1.2 * size, 1.4 + size, 0.3F);
    }

    /** As wide as it is high, and dark below. */
    static void darkOak(GiantTree tree, RandomSource random, int height) {
        double size = height / 27.0;
        int fork = (int) Math.round(height * 0.52);
        for (int y = 0; y < fork + 3; y++) {
            tree.disc(y, Math.max((3.6 - 0.04 * y + 2.8 * foot(y, 6.0) + 0.06 * Mth.square(Math.max(y - fork + 4.0, 0.0))) * size, THINNEST));
        }
        roots(tree, random, 9, 9.0 * size, 4.0);
        Vec3 start = new Vec3(0.0, fork, 0.0);
        for (int i = 0; i < 9; i++) {
            double angle = i * CIRCLE / 9.0 + random.nextDouble() * 0.3;
            Vec3 end = around(angle, between(random, 9.0, 10.8) * size).add(0.0, fork + between(random, 3.5, 5.5) * size, 0.0);
            tree.limb(start, end, (i % 3 == 0 ? 1.45 : 1.0) * size, 1.4 * size);
            tree.cloud(end.add(0.0, 1.0, 0.0), 0.8 + 4.0 * size, 0.6 + 1.2 * size, 0.2F);
            Vec3 tip = around(angle + 0.35, 5.6 * size).add(0.0, fork + 8.0 * size, 0.0);
            tree.branch(GiantTree.along(start, end, 1.4 * size, 0.35), tip, 0.0);
            tree.cloud(tip.add(0.0, 0.7, 0.0), 0.8 + 3.8 * size, 0.7 + 1.4 * size, 0.2F);
        }
        Vec3 top = new Vec3(0.0, height - 3.0 * size, 0.0);
        tree.limb(start, top, 1.45 * size, 0.0);
        tree.cloud(top.add(0.0, 1.4 * size, 0.0), 0.8 + 5.0 * size, 0.7 + 1.3 * size, 0.2F);
    }

    /** An umbrella. The long bare trunk kept its leaves away from long necks. */
    static void araucaria(GiantTree tree, RandomSource random, int height) {
        double size = height / 36.0;
        for (int y = 0; y < height - 1; y++) {
            tree.disc(y, THINNEST + (0.6 * (1.0 - (double) y / height) + 1.0 * foot(y, 3.0)) * size);
        }
        roots(tree, random, 5, 4.0 * size, 1.5);
        for (int i = 0; i < 4; i++) {
            Vec3 stub = around(random.nextDouble() * CIRCLE, 3.4);
            double y = height * (0.4 + 0.07 * i);
            tree.branch(new Vec3(0.0, y, 0.0), stub.add(0.0, y + 0.7, 0.0), 0.0);
        }
        double[][] tiers = {{7.5, 7.5, 7.0}, {3.5, 11.5, 12.0}, {0.0, 7.0, 7.0}};
        for (int tier = 0; tier < tiers.length; tier++) {
            int count = (int) Math.round(tiers[tier][2] * (0.4 + 0.6 * size));
            double y = height - tiers[tier][0] * size;
            for (int i = 0; i < count; i++) {
                double angle = i * CIRCLE / count + tier * 0.4 + random.nextDouble() * 0.2;
                Vec3 end = around(angle, tiers[tier][1] * between(random, 0.86, 1.1) * size).add(0.0, y + 1.4 * size, 0.0);
                tree.branch(new Vec3(0.0, y - size, 0.0), end, -0.9 * size);
                tree.cloud(end.add(0.0, 0.5, 0.0), 1.1 + 1.6 * size, 0.95, 0.2F);
                if (tier > 0) {
                    tree.cloud(new Vec3(end.x * 0.6, end.y + 0.2, end.z * 0.6), 1.0 + 1.4 * size, 0.95, 0.3F);
                }
            }
        }
        tree.cloud(new Vec3(0.0, height + 1.4 * size, 0.0), 1.0 + 4.0 * size, 1.2, 0.2F);
    }

    /** Stands above all others, on roots like walls. */
    static void jungle(GiantTree tree, RandomSource random, int height) {
        double size = height / 52.0;
        for (int y = 0; y < height - 2; y++) {
            tree.disc(y, THINNEST + 1.4 * (1.0 - (double) y / height) * size);
        }
        double wall = 10.0 * size;
        for (int i = 0; i < 5; i++) {
            Vec3 way = around(i * CIRCLE / 5.0 + random.nextDouble() * 0.6, 1.0);
            for (int y = 0; y < wall; y++) {
                for (double out = 1.0; out <= 2.0 + 6.5 * size * Math.pow(1.0 - y / wall, 1.7); out += 0.5) {
                    tree.log(way.x * out, y, way.z * out, Direction.Axis.Y);
                }
            }
        }
        double[][] tiers = {{0.62, 7.0, 4.0}, {0.78, 10.5, 7.0}, {0.92, 9.0, 7.0}};
        for (int tier = 0; tier < tiers.length; tier++) {
            int count = (int) Math.round(tiers[tier][2] * (0.5 + 0.5 * size));
            for (int i = 0; i < count; i++) {
                double angle = i * CIRCLE / count + tier * 0.5 + random.nextDouble() * 0.4;
                double y = Math.min(height * tiers[tier][0] + random.nextDouble() * 2.0, height - 3.0);
                Vec3 end = around(angle, tiers[tier][1] * between(random, 0.85, 1.05) * size).add(0.0, y + 3.0 * size, 0.0);
                tree.limb(new Vec3(0.0, y, 0.0), end, tier == 1 ? size : 0.0, 1.0);
                tree.cloud(end.add(0.0, 0.8, 0.0), 0.9 + 3.2 * size, 0.7 + 0.9 * size, 0.3F);
                tree.cloud(new Vec3(end.x * 0.55, end.y + 0.4, end.z * 0.55), 0.8 + 2.2 * size, 0.6 + 0.8 * size, 0.3F);
                for (int k = 0; k < 3; k++) {
                    tree.hang(end.add(around(random.nextDouble() * CIRCLE, 2.5 * size * random.nextDouble())), 2 + random.nextInt(5));
                }
            }
        }
        tree.cloud(new Vec3(0.0, height, 0.0), 1.0 + 4.0 * size, 0.8 + 1.4 * size, 0.3F);
    }

    /** Swells where it stands in the water, and breathes through its knees. */
    static void cypress(GiantTree tree, RandomSource random, int height) {
        double size = height / 33.0;
        for (int y = 0; y < height - 1; y++) {
            tree.disc(y, THINNEST + (3.7 * Math.exp(-y / (4.5 * size)) + 0.4 * (1.0 - (double) y / height)) * size);
        }
        roots(tree, random, 8, 8.4 * size, 4.5);
        for (int i = 0; i < 7; i++) {
            Vec3 knee = around(random.nextDouble() * CIRCLE, between(random, 9.5, 13.0) * size);
            for (int y = random.nextInt(3); y >= 0; y--) {
                tree.log(knee.x, y, knee.z, Direction.Axis.Y);
            }
        }
        double[][] tiers = {{0.62, 7.5, 6.0}, {0.77, 10.5, 9.0}, {0.91, 8.0, 8.0}};
        for (int tier = 0; tier < tiers.length; tier++) {
            int count = (int) Math.round(tiers[tier][2] * (0.4 + 0.6 * size));
            double y = height * tiers[tier][0];
            for (int i = 0; i < count; i++) {
                double angle = i * CIRCLE / count + tier * 0.5 + random.nextDouble() * 0.4;
                Vec3 end = around(angle, tiers[tier][1] * between(random, 0.8, 1.15) * size).add(0.0, y + 1.6 * size, 0.0);
                tree.branch(new Vec3(0.0, y, 0.0), end, 0.6);
                tree.cloud(end.add(0.0, 0.6, 0.0), 0.9 + 2.5 * size, 0.8 + 0.45 * size, 0.35F);
                for (int k = 0; k < 4; k++) {
                    tree.hang(end.add(around(random.nextDouble() * CIRCLE, 2.3 * size * random.nextDouble())), 2 + random.nextInt(4));
                }
            }
        }
        tree.cloud(new Vec3(0.0, height, 0.0), 1.0 + 2.8 * size, 1.0 + 0.8 * size, 0.35F);
    }

    /** All branches go up, like a fan. */
    static void ginkgo(GiantTree tree, RandomSource random, int height) {
        double size = height / 30.0;
        for (int y = 0; y < height - 2; y++) {
            double share = (double) y / height;
            tree.disc(y, share < 0.5 ? THINNEST + (0.9 * (1.0 - share * 2.0) + 1.4 * foot(y, 4.0)) * size : Mth.lerp((share - 0.5) * 2.0, THINNEST, 0.5));
        }
        roots(tree, random, 6, 5.5 * size, 2.0);
        double lowest = height * 0.27;
        double angle = random.nextDouble() * CIRCLE;
        for (double y = lowest; y < height - 3; angle += GOLDEN_ANGLE) {
            double share = (y - lowest) / (height - lowest);
            double length = 9.5 * Math.pow(1.0 - share, 0.7) * Math.min(0.7 + share * 2.0, 1.0) * between(random, 0.8, 1.1) * size + 1.0;
            Vec3 start = new Vec3(0.0, y, 0.0);
            Vec3 end = around(angle, length).add(0.0, y + length * 0.75, 0.0);
            tree.branch(start, end, -0.6);
            tree.cloud(end, 1.0 + 1.6 * size, 0.9 + 1.0 * size, 0.3F);
            tree.cloud(GiantTree.along(start, end, -0.6, 0.6).add(0.0, 0.8, 0.0), 0.8 + 1.4 * size, 0.7 + 0.7 * size, 0.35F);
            y += 1.1;
        }
        tree.cloud(new Vec3(0.0, height, 0.0), 1.0 + 1.6 * size, 1.4 + 1.2 * size, 0.2F);
    }

    /** A cloud of blossoms to ride below. Its short trunk forks into a few limbs that carry everything, and none goes up to the top. */
    static void cherry(GiantTree tree, RandomSource random, int height) {
        double size = height / 25.0;
        int limbs = 3 + random.nextInt(3);
        int fork = (int) Math.round(4.5 + height * 0.26 + random.nextDouble() * 0.5);
        double turn = random.nextDouble() * CIRCLE;
        Vec3 lean = around(turn, between(random, 1.0, 3.0) * size);
        Vec3 middle = lean.scale(0.4);
        // Half of its width. Low ones have a wide roof as well.
        double wide = Math.min(16.0 * (0.3 + 0.7 * size) * between(random, 0.96, 1.08), 16.0 - middle.length());
        // Few limbs carry more each, or there would be a hole between them.
        double full = wide * (1.0 + 0.1 * (5 - limbs));
        for (int y = 0; y < fork + 1; y++) {
            double share = (double) y / fork;
            // Whole blocks only, like the ancient oak.
            tree.disc(y, Mth.clamp(2.02 * size, THINNEST, 2.0) + 2.0 * foot(y, 5.0) * size, Math.round(lean.x * share * share), Math.round(lean.z * share * share));
        }
        roots(tree, random, 5, 5.8 * size, 2.5);
        Vec3 start = lean.add(0.0, fork, 0.0);
        double lowest = fork - 3.2;
        Vec3 inner = start;
        for (int i = 0; i < limbs; i++) {
            double angle = turn + (i + 0.5) * CIRCLE / limbs + between(random, -0.2, 0.2);
            Vec3 knee = start.add(around(angle, 0.27 * wide)).add(0.0, between(random, 3.6, 4.6) * size, 0.0);
            tree.limb(start, knee, 1.45 * size, -0.4 * size);
            Vec3 shoulder = middle.add(around(angle, 0.6 * wide)).add(0.0, fork + between(random, 5.6, 7.4) * size, 0.0);
            tree.limb(knee, shoulder, size, 0.7 * size);
            blossoms(tree, random, shoulder.add(0.0, 0.8, 0.0), 0.33 * full, lowest);
            double half = CIRCLE / limbs / 4.0;
            Vec3 low = middle.add(around(angle - half, wide - 0.24 * full)).add(0.0, fork + between(random, 1.0, 2.8) * size, 0.0);
            tree.branch(knee, low, 2.2 * size);
            blossoms(tree, random, low.add(0.0, 0.4, 0.0), 0.24 * full, lowest);
            Vec3 outer = middle.add(around(angle + half, wide - 0.25 * full)).add(0.0, fork + between(random, 3.6, 5.2) * size, 0.0);
            tree.branch(shoulder, outer, 0.8 * size);
            blossoms(tree, random, outer.add(0.0, 0.4, 0.0), 0.25 * full, lowest);
            inner = middle.add(around(angle + 0.5, 0.3 * wide)).add(0.0, height - between(random, 2.6, 3.8) * size, 0.0);
            tree.branch(knee, inner, 0.0);
            blossoms(tree, random, inner.add(0.0, 0.6, 0.0), 0.33 * full, lowest);
        }
        Vec3 top = middle.add(0.0, height - 1.5 * size, 0.0);
        tree.branch(inner, top, 0.0);
        blossoms(tree, random, top, 0.38 * wide, lowest);
    }

    /** One flat layer on spokes of wood, with short strands that hang down from its edge, but no lower than that. */
    private static void blossoms(GiantTree tree, RandomSource random, Vec3 middle, double wide, double lowest) {
        double angle = random.nextDouble() * CIRCLE;
        for (int i = 0; i < 4; i++) {
            tree.branch(middle, middle.add(around(angle + i * CIRCLE / 4.0, wide * 0.5)), 0.0);
        }
        tree.cloud(middle, wide, 0.8 + 0.14 * wide, 0.3F);
        for (int i = 0; i < 4; i++) {
            Vec3 tip = middle.add(around(random.nextDouble() * CIRCLE, wide * between(random, 0.6, 0.85)));
            tree.hang(tip, Math.min(2 + random.nextInt(3), (int) (tip.y - lowest)));
        }
    }

    static void treeFern(GiantTree tree, RandomSource random, int height) {
        Vec3 lean = around(random.nextDouble() * CIRCLE, 1.6);
        BlockPos top = BlockPos.ZERO;
        for (int y = 0; y < height; y++) {
            double share = Mth.square((double) y / height);
            top = new BlockPos((int) Math.round(lean.x * share), y, (int) Math.round(lean.z * share));
            tree.log(top.getX(), y, top.getZ(), Direction.Axis.Y);
        }
        tree.crown(top, 1, 4, 2);
    }

    static void cycad(GiantTree tree, RandomSource random, int height) {
        for (int y = 0; y < height; y++) {
            tree.log(0.0, y, 0.0, Direction.Axis.Y);
        }
        tree.crown(new BlockPos(0, height, 0), 0, 2, 1);
        tree.crown(new BlockPos(0, height - 1, 0), 0, 3, 1);
    }

    static void burnt(GiantTree tree, RandomSource random, int height) {
        Vec3 lean = around(random.nextDouble() * CIRCLE, height * between(random, 0.02, 0.18));
        for (int y = 0; y < height; y++) {
            double share = (double) y / height;
            tree.disc(y, 1.3 - 0.7 * share + 0.8 * foot(y, 3.0), lean.x * share * share, lean.z * share * share);
        }
        for (int i = 2 + random.nextInt(4); i > 0; i--) {
            double share = between(random, 0.4, 0.95);
            Vec3 start = new Vec3(lean.x * share * share, height * share, lean.z * share * share);
            tree.branch(start, start.add(around(random.nextDouble() * CIRCLE, between(random, 2.0, 5.0))).add(0.0, between(random, 0.5, 3.0), 0.0), 0.0);
        }
    }

    static void fungus(GiantTree tree, RandomSource random, int height) {
        pillar(tree, random, Vec3.ZERO, height, 0.9 + height / 11.0);
        for (int i = random.nextInt(3); i > 0; i--) {
            pillar(tree, random, around(random.nextDouble() * CIRCLE, 2.0 + height / 6.0), (int) (height * between(random, 0.25, 0.55)), 0.7 + height / 22.0);
        }
    }

    private static void pillar(GiantTree tree, RandomSource random, Vec3 foot, int height, double radius) {
        Vec3 lean = around(random.nextDouble() * CIRCLE, height * between(random, 0.0, 0.14));
        for (int y = 0; y < height; y++) {
            double share = (double) y / height;
            // Blunt at the end, and uneven, as if it had grown in layers.
            double left = Math.min((height - y) / radius, 1.0);
            double wide = radius * (1.0 - 0.3 * share) * Math.sqrt(left * (2.0 - left)) + (y % 5 == 4 ? 0.35 : 0.0);
            tree.disc(y, Math.max(wide, 0.5), foot.x + lean.x * share * share, foot.z + lean.z * share * share);
        }
    }

    private static void roots(GiantTree tree, RandomSource random, int count, double length, double high) {
        for (int i = 0; i < count; i++) {
            Vec3 way = around(i * CIRCLE / count + random.nextDouble() * 0.5, length);
            tree.branch(new Vec3(way.x * 0.4, high, way.z * 0.4), way, -0.6);
        }
    }

    /** From 1 on the ground to 0 at this height. */
    private static double foot(int y, double high) {
        return Mth.square(Math.max(1.0 - y / high, 0.0));
    }

    private static double between(RandomSource random, double least, double most) {
        return Mth.lerp(random.nextDouble(), least, most);
    }

    private static Vec3 around(double angle, double length) {
        return new Vec3(Math.cos(angle) * length, 0.0, Math.sin(angle) * length);
    }
}
