package net.axelwf.dinomod.remains;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.entity.ColorPalette;
import net.axelwf.dinomod.entity.DinosaurColor;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.registry.ModComponents;
import net.axelwf.dinomod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
 * @param name the one its owner gave it
 */
public record Remains(EntityType<?> species, Map<Integer, DinosaurColor> colors, boolean female, float care, Optional<Component> name) {
    public static final Codec<Remains> CODEC = RecordCodecBuilder.create(remains -> remains.group(
        BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("species").forGetter(Remains::species),
        DinosaurEgg.COLORS_CODEC.fieldOf("colors").forGetter(Remains::colors),
        Codec.BOOL.fieldOf("female").forGetter(Remains::female),
        Codec.floatRange(0.0F, 1.0F).fieldOf("care").forGetter(Remains::care),
        ComponentSerialization.CODEC.optionalFieldOf("name").forGetter(Remains::name)
    ).apply(remains, Remains::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Remains> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC);
    /** How far to the side there may be a place for them, in blocks. */
    private static final int SEARCH = 6;

    public Remains {
        colors = Map.copyOf(colors);
    }

    /** Nothing destroys them while they lie around as an item, and they never disappear. */
    public static void register() {
        EntityEvent.ADD.register((entity, level) -> {
            if (entity instanceof ItemEntity item && from(item.getItem()) != null) {
                item.setUnlimitedLifetime();
                item.setInvulnerable(true);
            }
            return EventResult.pass();
        });
    }

    public static Remains of(DinosaurEntity dinosaur) {
        Map<Integer, DinosaurColor> colors = new HashMap<>();
        for (int region = 1; region <= ColorPalette.REGIONS; region++) {
            if (dinosaur.palette().uses(region)) {
                colors.put(region, dinosaur.color(region));
            }
        }
        return new Remains(dinosaur.getType(), colors, dinosaur.isFemale(), DinosaurEgg.careOf(dinosaur), Optional.ofNullable(dinosaur.getCustomName()));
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

    /** The nearest free place on solid ground at this height or below, or null. */
    private static @Nullable BlockPos findPlace(ServerLevel level, BlockPos from) {
        for (int distance = 0; distance <= SEARCH; distance++) {
            for (BlockPos column : BlockPos.betweenClosed(from.offset(-distance, 0, -distance), from.offset(distance, 0, distance))) {
                if (Math.max(Math.abs(column.getX() - from.getX()), Math.abs(column.getZ() - from.getZ())) == distance && level.isLoaded(column)) {
                    BlockPos ground = findGround(level, column);
                    if (ground != null) {
                        return ground;
                    }
                }
            }
        }
        return null;
    }

    private static @Nullable BlockPos findGround(ServerLevel level, BlockPos from) {
        BlockPos.MutableBlockPos pos = from.mutable().setY(Math.min(from.getY() + 1, level.getMaxBuildHeight() - 1));
        for (; pos.getY() > level.getMinBuildHeight(); pos.move(Direction.DOWN)) {
            BlockState state = level.getBlockState(pos);
            if (state.getFluidState().is(FluidTags.LAVA)) {
                return null;
            }
            if (state.canBeReplaced() && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                return pos.immutable();
            }
        }
        return null;
    }
}
