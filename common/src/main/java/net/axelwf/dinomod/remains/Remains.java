package net.axelwf.dinomod.remains;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.entity.DinosaurColor;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Talents;
import net.axelwf.dinomod.family.Origin;
import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.registry.ModComponents;
import net.axelwf.dinomod.registry.ModItems;
import net.axelwf.dinomod.zoo.MetalSkull;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/**
 * What is left of a tame dinosaur: everything it was born with, so that it can be brought back as a baby one day.
 *
 * @param care share of the time in which its egg had everything it needs, see {@link DinosaurEgg}
 * @param grown how far it had grown up when it died, from 0 to 1. Whoever comes back starts as a baby anyway
 * @param name the one its owner gave it
 * @param talents the points it was born with. What it was trained is gone
 * @param id who it was. Nobody knows that any more of those from before there were computers
 * @param origin its line, if it was bred
 */
public record Remains(EntityType<?> species, Map<Integer, DinosaurColor> colors, boolean female, float care, float grown, Optional<Component> name, Talents talents, Optional<UUID> id, Optional<Origin> origin) {
    public static final Codec<Remains> CODEC = RecordCodecBuilder.create(remains -> remains.group(
        BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("species").forGetter(Remains::species),
        DinosaurEgg.COLORS_CODEC.fieldOf("colors").forGetter(Remains::colors),
        Codec.BOOL.fieldOf("female").forGetter(Remains::female),
        Codec.floatRange(0.0F, 1.0F).fieldOf("care").forGetter(Remains::care),
        // Those from before this was saved count as adults.
        Codec.floatRange(0.0F, 1.0F).optionalFieldOf("grown", 1.0F).forGetter(Remains::grown),
        ComponentSerialization.CODEC.optionalFieldOf("name").forGetter(Remains::name),
        Talents.CODEC.optionalFieldOf("talents", Talents.NONE).forGetter(Remains::talents),
        UUIDUtil.CODEC.optionalFieldOf("id").forGetter(Remains::id),
        Origin.CODEC.optionalFieldOf("origin").forGetter(Remains::origin)
    ).apply(remains, Remains::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Remains> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC);
    /** How far to the side there may be a place for them, in blocks. */
    private static final int SEARCH = 6;
    /** How far up it may be, in blocks. */
    private static final int STEP = 2;

    public Remains {
        colors = Map.copyOf(colors);
    }

    /** Nothing destroys them while they lie around as an item, and they never disappear. The same goes for skulls of metal, because there is only one of each. */
    public static void register() {
        EntityEvent.ADD.register((entity, level) -> {
            if (entity instanceof ItemEntity item && (from(item.getItem()) != null || MetalSkull.from(item.getItem()) != null)) {
                item.setUnlimitedLifetime();
                item.setInvulnerable(true);
            }
            return EventResult.pass();
        });
    }

    public static Remains of(DinosaurEntity dinosaur) {
        return new Remains(dinosaur.getType(), dinosaur.colors(), dinosaur.isFemale(), DinosaurEgg.careOf(dinosaur), dinosaur.growth().share(), Optional.ofNullable(dinosaur.getCustomName()), dinosaur.levels().talents(),
            Optional.of(dinosaur.getUUID()), dinosaur.breeding().origin());
    }

    /** What is in this item, or null if there are none. */
    public static @Nullable Remains from(ItemStack stack) {
        return stack.get(ModComponents.REMAINS.get());
    }

    public ItemStack toStack() {
        ItemStack stack = new ItemStack(ModItems.REMAINS.get());
        stack.set(ModComponents.REMAINS.get(), this);
        return stack;
    }

    public Component title() {
        return Component.translatable("item.dinomod.remains.of", name.orElseGet(species::getDescription));
    }

    /** Its species, and whether it was male or female. */
    public Component description() {
        return Component.translatable("remains.dinomod.description", species.getDescription(), female ? "\u2640" : "\u2642");
    }

    /**
     * Puts the remains of a tame dinosaur on the ground where it died. Where there is none, its owner gets them, and if he is not here
     * they wait at the spawn point of the world. Runs on the server.
     */
    public static void leave(DinosaurEntity dinosaur) {
        if (!dinosaur.isTame() || !(dinosaur.level() instanceof ServerLevel level)) {
            return;
        }
        Remains remains = of(dinosaur);
        ServerPlayer owner = dinosaur.getOwnerUUID() == null ? null : level.getServer().getPlayerList().getPlayer(dinosaur.getOwnerUUID());
        BlockPos place = findPlace(level, dinosaur.blockPosition());
        if (place == null && owner != null) {
            ItemStack stack = remains.toStack();
            if (!owner.addItem(stack)) {
                owner.drop(stack, false);
            }
            owner.sendSystemMessage(Component.translatable("remains.dinomod.rescued", dinosaur.getName()));
            return;
        }
        if (place == null) {
            level = level.getServer().overworld();
            place = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, level.getSharedSpawnPos());
        }
        boolean flooded = level.getFluidState(place).is(FluidTags.WATER);
        level.setBlockAndUpdate(place, ModBlocks.REMAINS.get().defaultBlockState().setValue(RemainsBlock.WATERLOGGED, flooded)
            .setValue(RemainsBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(level.random)));
        if (level.getBlockEntity(place) instanceof RemainsBlockEntity block) {
            block.setRemains(remains);
        }
        if (owner != null) {
            owner.sendSystemMessage(Component.translatable("remains.dinomod.left", dinosaur.getName(), place.getX(), place.getY(), place.getZ()));
        }
    }

    /** The nearest free place on solid ground that is not behind walls, or null. It spreads from column to column, so it never ends up in a cave next to it or below. */
    private static @Nullable BlockPos findPlace(ServerLevel level, BlockPos died) {
        BlockPos from = died.atY(Math.min(died.getY(), level.getMaxBuildHeight() - 1 - STEP));
        Queue<BlockPos> columns = new ArrayDeque<>(List.of(from));
        Set<BlockPos> known = new HashSet<>(columns);
        while (!columns.isEmpty()) {
            BlockPos column = columns.remove();
            BlockPos entrance = findEntrance(level, column);
            BlockPos ground = entrance == null ? null : findGround(level, entrance);
            if (ground != null) {
                return ground;
            }
            // It may have died with its middle in a block, so that one is no wall.
            if (entrance != null || column.equals(from)) {
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    BlockPos next = column.relative(side);
                    if (Math.max(Math.abs(next.getX() - from.getX()), Math.abs(next.getZ() - from.getZ())) <= SEARCH && level.isLoaded(next) && known.add(next)) {
                        columns.add(next);
                    }
                }
            }
        }
        return null;
    }

    /** Where one gets into this column, up to {@link #STEP} blocks higher, or null if it is a wall. */
    private static @Nullable BlockPos findEntrance(ServerLevel level, BlockPos column) {
        for (int up = 0; up <= STEP; up++) {
            BlockPos pos = column.above(up);
            if (isOpen(level, pos, level.getBlockState(pos))) {
                return pos;
            }
        }
        return null;
    }

    /** Where they land when they fall from here, or null if they cannot stay there. */
    private static @Nullable BlockPos findGround(ServerLevel level, BlockPos from) {
        BlockPos.MutableBlockPos pos = from.mutable();
        for (; pos.getY() > level.getMinBuildHeight(); pos.move(Direction.DOWN)) {
            BlockState state = level.getBlockState(pos);
            if (state.getFluidState().is(FluidTags.LAVA) || !isOpen(level, pos, state)) {
                return null;
            }
            if (state.canBeReplaced() && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                return pos.immutable();
            }
        }
        return null;
    }

    /** Whether they fall through it: air, water, plants and the leaves of trees. Other remains are no wall either. */
    private static boolean isOpen(ServerLevel level, BlockPos pos, BlockState state) {
        return state.canBeReplaced() || state.is(BlockTags.LEAVES) || state.is(ModBlocks.REMAINS.get()) || state.getCollisionShape(level, pos).isEmpty();
    }
}
