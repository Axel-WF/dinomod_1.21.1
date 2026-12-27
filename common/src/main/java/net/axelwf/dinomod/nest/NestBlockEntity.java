package net.axelwf.dinomod.nest;

import java.util.Comparator;
import java.util.function.ToDoubleFunction;
import java.util.stream.IntStream;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Talents;
import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.registry.ModComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Whose nest it is, and the eggs in it. They do not change in there. */
public class NestBlockEntity extends BlockEntity {
    public static final int MOST_EGGS = 3;
    /** Where the model has its eggs, from the middle to the side and to the back, compared to the width of an egg. */
    private static final double[][] SPOTS = {{0.253, -0.695}, {0.476, 0.567}, {-0.733, 0.103}};
    private static final String SPECIES_TAG = "Species";
    private static final String FAMILY_TAG = "Family";

    /** By spot. As items, so that they keep everything they went through. */
    private final NonNullList<ItemStack> eggs = NonNullList.withSize(MOST_EGGS, ItemStack.EMPTY);
    private @Nullable EntityType<?> species;
    /** How many live around it at most, or 0 if a player placed it. */
    private int family;

    public NestBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlocks.NEST_ENTITY.get(), pos, state);
    }

    NestBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    private EggTraits.Size size() {
        return getBlockState().getBlock() instanceof NestBlock nest ? nest.size() : EggTraits.Size.MEDIUM;
    }

    /** Null as long as nobody has lived in it. */
    public @Nullable EntityType<?> species() {
        return species;
    }

    public void setSpecies(EntityType<?> species) {
        this.species = species;
        show();
    }

    /** Makes it the wild nest of a family of this many. */
    public void settle(EntityType<?> species, int family) {
        this.family = family;
        setSpecies(species);
    }

    public int family() {
        return family;
    }

    /** Runs on the server. */
    void tick() {
        if (family > 0 && level instanceof ServerLevel world) {
            WildNests.of(world).tick(world, this);
        }
    }

    /** @param spot from 0 */
    public @Nullable DinosaurEgg egg(int spot) {
        return DinosaurEgg.from(eggs.get(spot));
    }

    public boolean isEmpty() {
        return eggs.stream().allMatch(ItemStack::isEmpty);
    }

    /** Whether a tame dinosaur would lay this one into it. Wild nests belong to somebody else. */
    public boolean hasRoomFor(DinosaurEgg egg) {
        return family == 0 && egg.traits().size() == size() && getBlockState().getBlock() instanceof NestBlock nest && nest.suits(egg) && (species == null || species == egg.species()) && first(false, spot -> spot) >= 0;
    }

    /** Puts one into the first spot without an egg. False if there is none. */
    public boolean lay(DinosaurEgg egg) {
        return put(egg.toStack(), spot -> spot);
    }

    /** Puts it into the closest spot without an egg. */
    boolean put(ItemStack egg, Vec3 clicked) {
        return put(egg, spot -> place(spot).distanceToSqr(clicked));
    }

    private boolean put(ItemStack stack, ToDoubleFunction<Integer> order) {
        int spot = first(false, order);
        DinosaurEgg egg = DinosaurEgg.from(stack);
        if (spot < 0 || egg == null) {
            return false;
        }
        eggs.set(spot, stack.copyWithCount(1));
        if (species == null) {
            species = egg.species();
        }
        show();
        return true;
    }

    /** Eggs from before there were levels get what the parents have by now. */
    void inherit(DinosaurEntity mother, DinosaurEntity father) {
        for (ItemStack stack : eggs) {
            DinosaurEgg egg = DinosaurEgg.from(stack);
            if (egg != null && egg.talents().isEmpty() && egg.species() == mother.getType()) {
                stack.set(ModComponents.EGG.get(), egg.with(Talents.child(mother.levels().talents(), father.levels().talents(), mother.getRandom())));
                setChanged();
            }
        }
    }

    /** The one in the first spot, or nothing. */
    ItemStack takeOldest() {
        int spot = first(true, taken -> taken);
        if (spot < 0) {
            return ItemStack.EMPTY;
        }
        ItemStack egg = eggs.set(spot, ItemStack.EMPTY);
        show();
        return egg;
    }

    /** Takes out the egg that is in the way between the two, or else the one closest to where somebody clicked. */
    ItemStack take(Vec3 eye, Vec3 clicked) {
        // Nothing in the nest is further away than this.
        double far = 100.0;
        int spot = first(true, taken -> bounds(taken).clip(eye, clicked).map(eye::distanceTo).orElseGet(() -> far + place(taken).distanceTo(clicked)));
        if (spot < 0) {
            return ItemStack.EMPTY;
        }
        ItemStack egg = eggs.set(spot, ItemStack.EMPTY);
        show();
        return egg;
    }

    /** The first spot with or without an egg, or -1. */
    private int first(boolean taken, ToDoubleFunction<Integer> order) {
        return IntStream.range(0, MOST_EGGS).boxed().filter(spot -> eggs.get(spot).isEmpty() != taken).min(Comparator.comparingDouble(order)).orElse(-1);
    }

    /** The way it faces, in degrees. */
    public float yaw() {
        return (Mth.getSeed(worldPosition) & 255L) * 360.0F / 256.0F;
    }

    /** The bottom of the egg in a spot. */
    Vec3 place(int spot) {
        double width = size().width() / 16.0;
        double floor = switch (size()) {
            case SMALL -> 3.4;
            case MEDIUM -> 4.4;
            case LARGE -> 6.4;
        };
        // Models of creatures are mirrored.
        return new Vec3(-SPOTS[spot][0] * width, floor / 16.0, SPOTS[spot][1] * width).yRot(yaw() * Mth.DEG_TO_RAD).add(Vec3.atBottomCenterOf(worldPosition));
    }

    private AABB bounds(int spot) {
        double width = size().width() / 16.0;
        double height = size().height() / 16.0;
        return AABB.ofSize(place(spot).add(0.0, height / 2.0, 0.0), width, height, width);
    }

    /** What is left of them when somebody breaks the nest. */
    void breakEggs(ServerLevel world) {
        for (int spot = 0; spot < MOST_EGGS; spot++) {
            if (!eggs.get(spot).isEmpty()) {
                Vec3 egg = bounds(spot).getCenter();
                double spread = size().width() / 64.0;
                world.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, eggs.get(spot)), egg.x, egg.y, egg.z, 20, spread, spread, spread, 0.05);
                world.playSound(null, egg.x, egg.y, egg.z, SoundEvents.TURTLE_EGG_BREAK, SoundSource.BLOCKS, 1.0F, 0.7F);
            }
        }
    }

    void show() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, eggs, registries);
        if (species != null) {
            tag.putString(SPECIES_TAG, BuiltInRegistries.ENTITY_TYPE.getKey(species).toString());
        }
        if (family > 0) {
            tag.putInt(FAMILY_TAG, family);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        eggs.clear();
        ContainerHelper.loadAllItems(tag, eggs, registries);
        family = tag.getInt(FAMILY_TAG);
        ResourceLocation id = tag.contains(SPECIES_TAG) ? ResourceLocation.tryParse(tag.getString(SPECIES_TAG)) : null;
        species = id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
