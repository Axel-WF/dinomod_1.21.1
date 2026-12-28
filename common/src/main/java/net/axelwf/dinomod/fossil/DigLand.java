package net.axelwf.dinomod.fossil;

import java.util.List;
import java.util.Locale;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.nest.NestSpot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What a dig site looks like in each kind of land. Places are those of a {@link DigPlan}. The special lands come first, see {@link DigSiteStructure}. */
public enum DigLand implements StringRepresentable {
    /** A giant jaw. */
    SEA(NestSpot.SEABED) {
        @Override
        void furnish(DigPlan plan) {
            double wide = plan.other ? 5.0 : 4.0;
            double high = wide + 1.0;
            List<BlockPos> upper = plan.arch(angle -> new Vec3(-0.25 * high * Math.sin(angle), 1.0 + high * Math.sin(angle), wide * Math.cos(angle)));
            List<BlockPos> lower = plan.arch(angle -> new Vec3(1.0 + (wide + 1.0) * Math.sin(angle), 1.0, wide * Math.cos(angle)));
            plan.teeth(upper, Direction.DOWN);
            plan.teeth(lower, Direction.UP);
            plan.heap(0.0, wide + 1.0, 3.0);
        }

        @Override
        double tilt() {
            return 0.15;
        }

        @Override
        boolean isDigging(double x, double z) {
            return x >= 0.5 && x <= 4.0 && Math.abs(z) <= 2.6;
        }

        @Override
        double depth(double x, double z, double ragged) {
            return 1.4 * hollow((x - 2.0) / 7.0, z / 6.0, ragged);
        }

        @Override
        @Nullable BlockState cover(double x, double z, double ragged, BlockState surface, float noise) {
            return depth(x, z, ragged) > 0.0 && !surface.is(BlockTags.SAND) ? pick(noise, Blocks.GRAVEL, 0.8F, Blocks.STONE) : null;
        }
    },
    /** Tusks and ribs in broken ice, and a niche below it where no snow lies. */
    SNOW(NestSpot.SLOPE) {
        @Override
        void furnish(DigPlan plan) {
            // The brow of a mammoth: eyes on both sides, and lower between them the hole of its trunk.
            for (int z = -2; z <= 2; z++) {
                for (int y = 3; y <= 7; y++) {
                    boolean side = Math.abs(z) == 2;
                    if (side && (y == 3 || y == 7)) {
                        continue;
                    }
                    boolean hole = side ? y == 5 : z == 0 && y == 4;
                    if (hole) {
                        plan.socket(2.0, y, z);
                        continue;
                    }
                    plan.bone(2.0, y, z);
                    if (y == 7) {
                        plan.edge(3.0, y, z, Direction.WEST, Half.BOTTOM);
                    } else if (side && y == 6) {
                        plan.edge(3.0, y, z, z < 0 ? Direction.SOUTH : Direction.NORTH, Half.BOTTOM);
                    } else {
                        plan.bone(3.0, y, z);
                    }
                }
            }
            for (int side : new int[] {-1, 1}) {
                boolean broken = side > 0;
                plan.bend(broken ? 0.45 : 1.0, new Vec3(4.0, 4.0, side), new Vec3(7.0, 0.5, side * 3.5), new Vec3(11.5, 1.5, side * 8.0), new Vec3(10.0, plan.other ? 9.0 : 7.5, side * 2.5));
            }
            plan.bend(1.0, new Vec3(6.0, 1.0, 4.0), new Vec3(8.5, 1.0, 5.5), new Vec3(10.0, 1.0, 4.0));
            for (double x = 1.0; x <= 3.0; x += 1.0) {
                for (int z = -5; z <= 5; z++) {
                    if (Math.abs(z) > 2 && Math.hypot(x / 4.0, z / 5.5) < 0.75 + 0.25 * plan.random.nextDouble() || Math.abs(z) <= 2 && x < 2.0) {
                        plan.put(x, 3.0, z, pick(plan.random.nextFloat(), Blocks.PACKED_ICE, 0.75F, Blocks.BLUE_ICE));
                        plan.put(x, 4.0, z, pick(plan.random.nextFloat(), Blocks.PACKED_ICE, 0.5F, Blocks.SNOW_BLOCK));
                    }
                }
            }
        }

        @Override
        BlockState heap(BlockState surface) {
            return Blocks.SNOW_BLOCK.defaultBlockState();
        }

        @Override
        boolean isDigging(double x, double z) {
            return x >= 1.0 && x <= 3.2 && Math.abs(z) <= 3.2;
        }

        @Override
        double depth(double x, double z, double ragged) {
            return x > 0.4 ? 0.0 : -7.5 * hollow(x / 6.0, z / 7.0, ragged);
        }

        @Override
        @Nullable BlockState inside(int up, float noise) {
            return pick(noise, Blocks.PACKED_ICE, 0.65F, Blocks.BLUE_ICE);
        }

        @Override
        @Nullable BlockState cover(double x, double z, double ragged, BlockState surface, float noise) {
            if (x > 0.4) {
                return bowl((x - 1.5) / 3.5, z / 4.5, ragged) > 0.0 ? pick(noise, Blocks.GRAVEL, 0.75F, Blocks.PACKED_ICE) : null;
            }
            return depth(x, z, ragged) < 0.0 ? pick(noise, Blocks.SNOW_BLOCK, 0.45F, Blocks.PACKED_ICE) : null;
        }
    },
    /** The water has cut into the bank, and somebody lies in there. */
    WET(NestSpot.WATERSIDE, NestSpot.SLOPE) {
        private static final double BANK = 5.0;

        @Override
        void furnish(DigPlan plan) {
            int ribs = plan.other ? 5 : 4;
            plan.bend(0.99, new Vec3(1.0, 3.0, -7.0), new Vec3(1.8, 4.5, -1.0), new Vec3(1.0, 3.0, 6.0));
            int broken = plan.random.nextInt(ribs);
            for (int rib = 0; rib < ribs; rib++) {
                double z = 3 * rib - 5.0;
                double far = 4.8 - 0.5 * rib;
                plan.bend(rib == broken ? 0.55 : 1.0, new Vec3(1.0, 3.0, z), new Vec3(far - 0.5, 8.0 - 0.7 * rib, z), new Vec3(far + 1.2, 0.6, z));
            }
        }

        @Override
        boolean isDigging(double x, double z) {
            return x >= 1.8 && x <= 4.6 && Math.abs(z) <= 6.0;
        }

        private static double side(double z, double ragged) {
            return 1.0 - Mth.square(z / 9.0) - ragged;
        }

        /** In front of the edge. */
        private static boolean isCut(double x, double ragged) {
            return x + 2.0 * ragged > 1.0;
        }

        @Override
        boolean showsLayers(double x, double z, double ragged) {
            return x > -2.0 && !isCut(x, ragged) && side(z, ragged) > 0.0;
        }

        /** As high as the water next to it, or in a jungle without any as deep as a dry stream. */
        @Override
        int floor(int ground, int seaLevel) {
            return ground - seaLevel < 4 ? seaLevel - 1 : ground - 2;
        }

        @Override
        boolean followsSlope() {
            return false;
        }

        @Override
        double depth(double x, double z, double ragged) {
            return 0.0;
        }

        @Override
        int height(int ground, int floor, double x, double z, double ragged) {
            double side = side(z, ragged);
            if (side <= 0.0 || x > 8.0) {
                return ground;
            }
            if (isCut(x, ragged)) {
                return Math.min(ground, floor + (x < 3.0 ? 1 : 0));
            }
            // The land behind it goes up to the edge.
            return Math.max(ground, floor + (int) Math.round(Math.min(BANK, 7.0 * side) - Math.max(-x - 2.0, 0.0)));
        }

        @Override
        @Nullable BlockState inside(int up, float noise) {
            return up > 3 ? null : up == 1 ? pick(noise, Blocks.GRAVEL, 0.6F, Blocks.CLAY) : up == 2 ? pick(noise, Blocks.CLAY, 0.6F, Blocks.PACKED_MUD) : pick(noise, Blocks.PACKED_MUD, 0.5F, Blocks.COARSE_DIRT);
        }

        @Override
        @Nullable BlockState cover(double x, double z, double ragged, BlockState surface, float noise) {
            return isCut(x, ragged) && x < 6.5 && side(z, ragged) > 0.0 ? noise < 0.6F ? Blocks.GRAVEL.defaultBlockState() : pick(noise, Blocks.MUD, 0.8F, Blocks.CLAY) : null;
        }
    },
    /** A crack in the rock. */
    MOUNTAIN(NestSpot.SLOPE, NestSpot.HIGH) {
        @Override
        void furnish(DigPlan plan) {
            if (plan.other) {
                // The wing of a flier: the arm goes up, and from the wrist its long fingers spread to the other side.
                Vec3 wrist = new Vec3(-2.0, 8.0, -4.0);
                plan.bend(0.99, new Vec3(-1.0, -3.0, -1.0), new Vec3(-1.0, 1.0, 0.5), new Vec3(-2.0, 4.0, -4.0), wrist);
                plan.bend(1.0, wrist, new Vec3(-2.0, 11.0, 3.0), new Vec3(-2.0, 0.6, 11.0));
                plan.bend(1.0, wrist, new Vec3(2.0, 9.5, 2.0), new Vec3(4.0, 0.6, 8.0));
                plan.bend(1.0, wrist, new Vec3(4.0, 8.5, -2.0), new Vec3(8.0, 0.6, 3.0));
                plan.bend(1.0, wrist, new Vec3(-2.5, 10.0, -4.5), new Vec3(-3.0, 9.5, -7.0));
                return;
            }
            // A spine comes out of the rock and hangs over the crack, with a small skull at its end.
            plan.spikes(plan.bend(0.99, new Vec3(-9.0, -3.0, 0.0), new Vec3(-6.0, 8.0, 0.0), new Vec3(-1.0, 0.5, 0.0), new Vec3(3.0, 0.0, 0.0), new Vec3(7.0, 5.0, 0.0)));
            for (int pair = 0; pair < 4; pair++) {
                double x = 2.5 * pair - 4.0;
                double longer = pair == 0 || pair == 3 ? 0.0 : 1.0;
                for (int side : new int[] {-1, 1}) {
                    plan.bend(0.99, new Vec3(x, 2.4, side), new Vec3(x, 2.4, side * 3.0), new Vec3(x, -0.6 - longer, side * 2.0));
                }
            }
            for (int side = -1; side <= 1; side++) {
                plan.bone(7.0, 5.0, side);
                plan.bone(8.0, 5.0, side);
                plan.edge(8.0, 6.0, side, Direction.WEST, Half.BOTTOM);
            }
            plan.socket(7.0, 6.0, 0.0);
            plan.edge(6.0, 6.0, 0.0, Direction.EAST, Half.BOTTOM);
            plan.bone(7.0, 7.0, 0.0);
            plan.edge(9.0, 5.0, 0.0, Direction.WEST, Half.BOTTOM);
        }

        @Override
        boolean isDigging(double x, double z) {
            return Math.abs(x) <= 4.5 && Math.abs(z) <= 1.1;
        }

        @Override
        double depth(double x, double z, double ragged) {
            double wide = 2.0 * Math.min(1.7 - Math.abs(x) / 5.5, 1.0) + 0.9 * ragged;
            return Math.abs(z) < wide ? 4.0 : 0.0;
        }

        @Override
        @Nullable BlockState inside(int up, float noise) {
            return pick(noise, Blocks.COBBLESTONE, 0.5F, Blocks.ANDESITE);
        }

        @Override
        @Nullable BlockState cover(double x, double z, double ragged, BlockState surface, float noise) {
            double depth = depth(x, z, ragged);
            return depth > 0.0 ? pick(noise, Blocks.GRAVEL, 0.7F, Blocks.COBBLESTONE) : depth < 0.0 ? pick(noise, Blocks.STONE, 0.5F, Blocks.COBBLESTONE)
                : bowl(x / 9.0, z / 5.0, ragged) > 0.0 && noise > 0.45F ? pick(noise, Blocks.STONE, 0.7F, Blocks.GRAVEL) : null;
        }
    },
    /** Ribs in the sand. */
    DESERT(NestSpot.SLOPE) {
        @Override
        void furnish(DigPlan plan) {
            int ribs = plan.other ? 5 : 4;
            int broken = plan.random.nextInt(ribs);
            double first = 3.0;
            for (int rib = 0; rib < ribs; rib++) {
                double size = 1.0 - 0.13 * rib;
                plan.ribs(first - 3.0 * rib, 4.2 * size, 6.5 * size, 1.0, 1.0, rib == broken ? 0.45 : 1.0);
            }
            plan.bend(0.99, new Vec3(5.0, -1.0, 0.0), new Vec3(-4.0, -1.0, 0.0), new Vec3(first - 3.0 * ribs - 2.0, 0.6, plan.other ? 1.5 : -1.5));
            plan.hunter(6.0, plan.other ? 0.0 : -1.0, plan.other ? 1.0 : 0.0);
            plan.bend(1.0, new Vec3(first - 3.0 * broken, 1.0, 5.0), new Vec3(first - 3.0 * broken - 1.0, 1.4, 7.5), new Vec3(first - 3.0 * broken - 4.0, 1.0, 7.0));
            plan.heap(1.0, 5.0, 3.0);
        }

        @Override
        double tilt() {
            return 0.22;
        }

        @Override
        boolean isDigging(double x, double z) {
            return x >= -8.0 && x <= 4.0 && Math.abs(z) <= 2.4;
        }

        @Override
        double depth(double x, double z, double ragged) {
            return 1.6 * Math.min(2.0 * hollow((x + 2.0) / 9.5, z / 4.5, ragged), 1.0);
        }

        @Override
        @Nullable BlockState cover(double x, double z, double ragged, BlockState surface, float noise) {
            if (depth(x, z, ragged) <= 0.0) {
                return null;
            }
            boolean red = surface.is(Blocks.RED_SAND) || surface.is(BlockTags.TERRACOTTA);
            return red ? pick(noise, Blocks.RED_SAND, 0.75F, Blocks.RED_SANDSTONE) : pick(noise, Blocks.SAND, 0.75F, Blocks.SANDSTONE);
        }
    },
    /** Under the roots of a fallen tree. */
    FOREST(NestSpot.HIDDEN) {
        private static final double ROOTS = 3.6;

        @Override
        void furnish(DigPlan plan) {
            for (int rib = 0; rib < 2; rib++) {
                plan.ribs(-2.0 - 3.0 * rib, 2.8 - 0.4 * rib, 2.4 - 0.7 * rib, 3.0, 1.0, plan.other && rib == 1 ? 0.5 : 1.0);
            }
            plan.bend(0.99, new Vec3(0.0, -3.0, 0.0), new Vec3(-4.0, -3.0, 0.0), new Vec3(-7.0, -1.0, 0.0));
            BlockState log = plan.scenery.log().defaultBlockState().setValue(RotatedPillarBlock.AXIS, plan.along());
            for (double x = 0.0; x <= 11.0; x += 0.5) {
                double high = Mth.lerp(x / 11.0, 2.5, 1.2);
                for (double up = -1.0; up <= 1.0; up += 0.5) {
                    for (double side = -1.0; side <= 1.0; side += 0.5) {
                        if (Math.hypot(up, side) <= (x > 10.0 ? 0.6 : 1.2)) {
                            plan.put(x, high + up, side, log);
                        }
                    }
                }
            }
            for (double up = -2.0; up <= 6.5; up += 0.5) {
                for (double side = -ROOTS; side <= ROOTS; side += 0.5) {
                    double away = Math.hypot(up - 2.0, side) / ROOTS + 0.35 * plan.random.nextDouble();
                    if (away < 1.05) {
                        plan.put(0.0, up, side, away < 0.8 ? pick(plan.random.nextFloat(), Blocks.ROOTED_DIRT, 0.6F, Blocks.COARSE_DIRT) : Blocks.MANGROVE_ROOTS.defaultBlockState());
                    }
                }
            }
            for (int root = 0; root < 5; root++) {
                double angle = (root + plan.random.nextDouble()) * Math.TAU / 5.0;
                for (double out = ROOTS - 1.0; out <= ROOTS + 1.0; out += 0.5) {
                    plan.put(-0.4 * (out - ROOTS + 1.0), 2.0 + Math.sin(angle) * out, Math.cos(angle) * out, plan.scenery.log().defaultBlockState());
                }
            }
            // One bone hangs in the roots.
            plan.bend(0.99, new Vec3(-1.0, 1.0, -3.0), new Vec3(-1.6, 4.0, -1.0), new Vec3(-1.0, 4.0, 3.0));
        }

        @Override
        double tilt() {
            return 0.1;
        }

        @Override
        boolean isDigging(double x, double z) {
            return x >= -5.5 && x <= -1.2 && Math.abs(z) <= 2.4;
        }

        @Override
        double depth(double x, double z, double ragged) {
            return 4.4 * Math.min(1.4 * hollow((x + 2.5) / 5.0, z / 4.8, ragged), 1.0);
        }

        @Override
        @Nullable BlockState cover(double x, double z, double ragged, BlockState surface, float noise) {
            return depth(x, z, ragged) > 0.0 ? noise < 0.55F ? Blocks.GRAVEL.defaultBlockState() : pick(noise, Blocks.COARSE_DIRT, 0.8F, Blocks.ROOTED_DIRT) : null;
        }
    },
    /** A hollow in the grass. */
    PLAINS(NestSpot.SLOPE) {
        @Override
        void furnish(DigPlan plan) {
            double y = plan.other ? -1.0 : -0.6;
            // The frill is round and stands behind the face like a shield.
            for (int z = -2; z <= 2; z++) {
                boolean rim = Math.abs(z) == 2;
                for (int up = 1; up <= (rim ? 4 : 5); up++) {
                    plan.bone(-1.0, y + up, z);
                }
                if (rim) {
                    plan.edge(-1.0, y + 5.0, z, z < 0 ? Direction.SOUTH : Direction.NORTH, Half.BOTTOM);
                }
            }
            // A narrow face with a beak, and an eye on both sides below the horns.
            for (int z = -1; z <= 1; z++) {
                plan.bone(0.0, y + 1.0, z);
                plan.bone(0.0, y + 3.0, z);
            }
            plan.socket(0.0, y + 2.0, 0.0);
            for (double x = 1.0; x <= 2.0; x++) {
                plan.bone(x, y + 1.0, 0.0);
                plan.bone(x, y + 2.0, 0.0);
            }
            plan.edge(3.0, y + 2.0, 0.0, Direction.WEST, Half.BOTTOM);
            plan.bone(3.0, y + 1.0, 0.0);
            plan.edge(4.0, y + 1.0, 0.0, Direction.WEST, Half.BOTTOM);
            plan.edge(2.0, y + 3.0, 0.0, Direction.WEST, Half.BOTTOM);
            for (int side : new int[] {-1, 1}) {
                plan.bend(side > 0 && plan.other ? 0.6 : 1.0, new Vec3(0.0, y + 3.0, side), new Vec3(3.0, y + 3.0, side * 1.4), new Vec3(4.4, y + 5.4, side * 2.0));
            }
            plan.heap(-3.0, 3.0, 2.4);
        }

        @Override
        double tilt() {
            return 0.25;
        }

        @Override
        BlockState heap(BlockState surface) {
            return Blocks.COARSE_DIRT.defaultBlockState();
        }

        @Override
        boolean isDigging(double x, double z) {
            return x >= -3.0 && x <= 6.0 && Math.abs(z) <= 3.6;
        }

        @Override
        double depth(double x, double z, double ragged) {
            double bowl = bowl((x - 1.0) / 7.0, z / 5.5, ragged);
            return bowl > 0.0 ? 1.3 * Math.min(2.5 * bowl, 1.0) : 0.0;
        }

        @Override
        @Nullable BlockState cover(double x, double z, double ragged, BlockState surface, float noise) {
            double depth = depth(x, z, ragged);
            return depth > 0.0 ? noise < 0.5F ? Blocks.GRAVEL.defaultBlockState() : pick(noise, Blocks.COARSE_DIRT, 0.7F, Blocks.ROOTED_DIRT) : depth < 0.0 ? pick(noise, Blocks.COARSE_DIRT, 0.6F, Blocks.DIRT) : null;
        }
    },
    /** A dry corner. Its floor is up to {@link DigPlan}. */
    CAVE(NestSpot.CAVE) {
        @Override
        void furnish(DigPlan plan) {
            for (int x = -2; x <= 0; x++) {
                for (int z = -1; z <= 1; z++) {
                    boolean side = z != 0;
                    plan.bone(x, 1.0, z);
                    if (side && x == -1) {
                        plan.socket(x, 2.0, z);
                    } else if (!side || x < 0) {
                        plan.bone(x, 2.0, z);
                    }
                    if (side) {
                        plan.edge(x, 3.0, z, z < 0 ? Direction.SOUTH : Direction.NORTH, Half.BOTTOM);
                    } else {
                        plan.bone(x, 3.0, z);
                    }
                }
            }
            // The rock behind it, with amber in it.
            for (int x = -5; x < -2; x++) {
                for (int z = -3; z <= 3; z++) {
                    int high = (int) Math.round(3.6 - 0.45 * Math.abs(z) - 0.5 * Math.abs(x + 3.5) + plan.random.nextDouble() - 0.5);
                    for (int y = 1; y <= high; y++) {
                        plan.put(x, y, z, pick(plan.random.nextFloat(), Blocks.STONE, 0.7F, Blocks.TUFF));
                    }
                }
            }
            int side = plan.other ? 2 : -2;
            plan.put(-1.0, 1.0, side, Blocks.HONEY_BLOCK.defaultBlockState());
            plan.put(-2.0, 2.0, side, Blocks.HONEY_BLOCK.defaultBlockState());
            plan.put(-2.0, 1.0, side * 1.5, Blocks.HONEY_BLOCK.defaultBlockState());
            plan.put(-2.0, 1.0, side, Blocks.HONEY_BLOCK.defaultBlockState());
            plan.put(-1.0, 2.0, side, Blocks.COBWEB.defaultBlockState());
            plan.put(-2.0, 1.0, -side, Blocks.COBWEB.defaultBlockState());
            plan.put(-3.0, 3.0, -side * 0.5, Blocks.COBWEB.defaultBlockState());
        }

        @Override
        boolean isDigging(double x, double z) {
            return x >= -1.0 && Math.hypot(x, z) <= CAVE_ROOM - 0.4;
        }

        @Override
        double depth(double x, double z, double ragged) {
            return 0.0;
        }

        @Override
        @Nullable BlockState cover(double x, double z, double ragged, BlockState surface, float noise) {
            return null;
        }
    };

    public static final EnumCodec<DigLand> CODEC = StringRepresentable.fromEnum(DigLand::values);
    /** Has enough of its own, or nothing at all. */
    static final TagKey<Biome> WITHOUT = tag("no_dig_site");
    /** How much flat ground it wants, in blocks. */
    static final double RADIUS = 4.0;
    static final double CAVE_ROOM = 2.9;
    static final double CAVE_REACH = 6.0;

    private final List<NestSpot> spots;

    /** @param spots where it can be, the best one first */
    DigLand(NestSpot... spots) {
        this.spots = List.of(spots);
    }

    private static TagKey<Biome> tag(String name) {
        return TagKey.create(Registries.BIOME, DinoMod.id("has_structure/" + name));
    }

    /** The biomes that look like this. */
    public TagKey<Biome> biomes() {
        return tag("dig_site_" + getSerializedName());
    }

    List<NestSpot> spots() {
        return spots;
    }

    /** Puts down the bones and whatever else is there. */
    abstract void furnish(DigPlan plan);

    /** Whether there can be something to brush. */
    abstract boolean isDigging(double x, double z);

    /**
     * How many blocks it goes down, or up below 0.
     *
     * @param ragged about 0, different in every place, so that nothing has a straight edge
     */
    abstract double depth(double x, double z, double ragged);

    /** The highest block of the ground after that. */
    int height(int ground, int floor, double x, double z, double ragged) {
        return ground - (int) Math.round(depth(x, z, ragged));
    }

    /** What the highest block of the ground turns into, or null if it stays. */
    abstract @Nullable BlockState cover(double x, double z, double ragged, BlockState surface, float noise);

    /**
     * What the ground is filled up with, and the {@link #showsLayers layers} of a bank. Null for more of the same.
     *
     * @param up blocks above the floor of the plan
     */
    @Nullable BlockState inside(int up, float noise) {
        return null;
    }

    /** Whether one sees into the ground here, down to the floor of the plan. */
    boolean showsLayers(double x, double z, double ragged) {
        return false;
    }

    /** What piles up against the bones. */
    BlockState heap(BlockState surface) {
        return surface;
    }

    /** Blocks that one side is deeper for each block to the side. */
    double tilt() {
        return 0.0;
    }

    /** The height that all others are measured from. */
    int floor(int ground, int seaLevel) {
        return ground;
    }

    /** Whether its bones lean with the ground. */
    boolean followsSlope() {
        return true;
    }

    /** 1 in the middle, and below 0 outside. */
    private static double bowl(double x, double z, double ragged) {
        return 1.0 - x * x - z * z - ragged;
    }

    /** The same, but 0 outside. */
    private static double hollow(double x, double z, double ragged) {
        return Math.max(bowl(x, z, ragged), 0.0);
    }

    private static BlockState pick(float noise, Block often, float share, Block seldom) {
        return (noise < share ? often : seldom).defaultBlockState();
    }

    private static BlockState bone(Direction.Axis axis) {
        return Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
