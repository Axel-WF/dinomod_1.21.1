package net.axelwf.dinomod.nest;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.entity.BeachNester;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Up to three eggs that somebody can take, between small ones that are only there to look at. In the second night after that the young ones dig themselves out and run to the sea. */
public final class TurtleNestBlockEntity extends NestBlockEntity {
    /** Strokes of a brush for each layer of sand. */
    private static final int STROKES = 3;
    private static final int INTERVAL = 20;
    /** Nights until they hatch, and when in that night, in ticks after dusk: at least, and at most that much later. */
    private static final int NIGHTS = 2;
    private static final int EARLIEST = 1500;
    private static final int LATER = 4000;
    /** Without anybody this close they have simply been gone when he comes, in blocks. */
    private static final double SEEN = 64.0;
    /** With somebody this close the empty nest stays for a while longer. */
    private static final double WATCHED = 32.0;
    /** How many hatch for every egg that is left, how many ticks there are between two of them, and one in how many stays in this sea. */
    private static final int LITTER = 3;
    private static final int PAUSE = 14;
    private static final int STAYING = 5;
    /** Its mother comes back if she is not further away than this, in blocks. */
    private static final double MOTHER = 24.0;
    /** Where the eggs lie, from the middle to the side and to the back, in pixels. They are stuck in the sand, so they start below the ground, in blocks. */
    private static final double[][] SPOTS = {{0.0, -4.6}, {-4.4, 3.2}, {4.5, 3.0}};
    private static final double FLOOR = -0.24;
    private static final String FULL_TAG = "Full";
    private static final String LAID_TAG = "Laid";
    private static final String MOTHER_TAG = "Mother";
    private static final String SEA_TAG = "Sea";

    /** Whether the small ones are still in there. */
    private boolean full;
    /** The night it is from, see {@link BeachNights#night}. */
    private long laid = Long.MIN_VALUE;
    private @Nullable UUID mother;
    private @Nullable BlockPos sea;
    private int strokes;
    /** Who is still on the way out of the sand. */
    private final Deque<DinosaurEgg> hatching = new ArrayDeque<>();

    public TurtleNestBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.TURTLE_NEST_ENTITY.get(), pos, state);
    }

    /** @param sea where the young ones have to go, or null if nobody knows */
    public void dig(long night, @Nullable UUID mother, @Nullable BlockPos sea) {
        this.laid = night;
        this.mother = mother;
        this.sea = sea;
        setChanged();
    }

    /** Puts the small eggs into it. */
    public void fill() {
        full = true;
        show();
    }

    public boolean isFull() {
        return full;
    }

    /** Layers of sand that are gone. */
    public int brushed() {
        return getBlockState().getValue(TurtleNestBlock.BRUSHED);
    }

    public boolean isRed() {
        return getBlockState().getValue(TurtleNestBlock.RED);
    }

    /** Its middle, on the ground. */
    private Vec3 middle() {
        return new Vec3(worldPosition.getX() + 1.0, worldPosition.getY(), worldPosition.getZ() + 1.0);
    }

    /** One stroke of a brush. Returns whether that opened it. */
    public boolean brush(Player player) {
        if (level == null || brushed() == TurtleNestBlock.LAYERS || !hatching.isEmpty()) {
            return false;
        }
        alarm(player);
        if (++strokes < STROKES) {
            return false;
        }
        strokes = 0;
        uncover();
        return brushed() == TurtleNestBlock.LAYERS;
    }

    private void uncover() {
        TurtleNestBlock.brush(level, worldPosition, brushed() + 1);
        Vec3 middle = middle();
        level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.BRUSH_SAND_COMPLETED, SoundSource.BLOCKS, 1.0F, 0.9F);
        if (level instanceof ServerLevel world) {
            world.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, getBlockState()), middle.x, middle.y + 0.4, middle.z, 24, 0.4, 0.1, 0.4, 0.1);
        }
    }

    /** She pushes the sand back over it. */
    public void cover() {
        TurtleNestBlock.brush(level, worldPosition, Math.max(brushed() - 1, 0));
    }

    /** She attacks whoever is at her eggs, as long as she is still there. */
    void alarm(Player thief) {
        if (mother != null && level instanceof ServerLevel world && world.getEntity(mother) instanceof DinosaurEntity here && here.isAlive() && here.closerThan(thief, MOTHER)) {
            here.nesting().chase(thief);
        }
    }

    @Override
    public boolean hasRoomFor(DinosaurEgg egg) {
        return false;
    }

    @Override
    Vec3 place(int spot) {
        return middle().add(-SPOTS[spot][0] / 16.0, FLOOR, SPOTS[spot][1] / 16.0);
    }

    /** Every egg that somebody can take, and where it stands compared to this block. */
    public void eggs(BiConsumer<DinosaurEgg, Vec3> visitor) {
        for (int spot = 0; spot < MOST_EGGS; spot++) {
            DinosaurEgg egg = egg(spot);
            if (egg != null) {
                visitor.accept(egg, place(spot).subtract(Vec3.atLowerCornerOf(worldPosition)));
            }
        }
    }

    // ---- hatching

    @Override
    void tick() {
        if (!(level instanceof ServerLevel world)) {
            return;
        }
        long time = world.getGameTime();
        if (!hatching.isEmpty()) {
            if (time % PAUSE == 0) {
                hatchNext(world);
            }
            return;
        }
        if ((time + worldPosition.hashCode()) % INTERVAL != 0 || laid == Long.MIN_VALUE) {
            return;
        }
        long now = world.getDayTime();
        long nights = BeachNights.night(now) - laid;
        if (nights < 0) {
            // Somebody has turned back the time.
            dig(BeachNights.night(now), mother, sea);
        } else if (nights >= NIGHTS) {
            int dusk = BeachNights.sinceDusk(now);
            boolean late = nights > NIGHTS || dusk > BeachNights.NIGHT_LENGTH;
            if (late || !full) {
                if (!world.hasNearbyAlivePlayer(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), WATCHED)) {
                    vanish();
                }
            } else if (dusk >= EARLIEST + Math.floorMod(worldPosition.hashCode(), LATER) && world.hasNearbyAlivePlayer(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), SEEN)) {
                hatch();
            }
        }
    }

    /** All who are left dig themselves out, one after the other. */
    public void hatch() {
        for (DinosaurEgg egg = DinosaurEgg.from(takeOldest()); egg != null; egg = DinosaurEgg.from(takeOldest())) {
            for (int i = 0; i < LITTER; i++) {
                hatching.add(egg);
            }
        }
        if (hatching.isEmpty()) {
            full = false;
            show();
        }
    }

    private void hatchNext(ServerLevel world) {
        if (brushed() < TurtleNestBlock.LAYERS) {
            uncover();
            return;
        }
        if (full) {
            full = false;
            show();
        }
        Vec3 place = middle().add((world.random.nextDouble() - 0.5) * 0.6, 0.3, (world.random.nextDouble() - 0.5) * 0.6);
        DinosaurEntity child = hatching.remove().hatch(world, place, 0.0F);
        if (child == null) {
            return;
        }
        boolean stays = world.random.nextInt(STAYING) == 0;
        child.visit().start(!stays);
        if (child instanceof BeachNester swimmer && sea != null) {
            swimmer.landfall().runTo(sea, stays);
        }
        world.playSound(null, place.x, place.y, place.z, SoundEvents.TURTLE_EGG_HATCH, SoundSource.NEUTRAL, 0.8F, 0.9F + world.random.nextFloat() * 0.2F);
        world.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, getBlockState()), place.x, place.y, place.z, 10, 0.2, 0.1, 0.2, 0.1);
    }

    /** The wind has levelled it, and nothing in it breaks. */
    private void vanish() {
        while (!takeOldest().isEmpty()) {
        }
        level.removeBlock(worldPosition, false);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean(FULL_TAG, full);
        tag.putLong(LAID_TAG, laid);
        if (mother != null) {
            tag.putUUID(MOTHER_TAG, mother);
        }
        if (sea != null) {
            tag.put(SEA_TAG, NbtUtils.writeBlockPos(sea));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        full = tag.getBoolean(FULL_TAG);
        laid = tag.contains(LAID_TAG) ? tag.getLong(LAID_TAG) : Long.MIN_VALUE;
        mother = tag.hasUUID(MOTHER_TAG) ? tag.getUUID(MOTHER_TAG) : null;
        sea = NbtUtils.readBlockPos(tag, SEA_TAG).orElse(null);
    }
}
