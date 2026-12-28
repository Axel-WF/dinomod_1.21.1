package net.axelwf.dinomod.zoo;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.axelwf.dinomod.registry.ModComponents;
import net.axelwf.dinomod.registry.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The skull of a species in metal, which a player gets for his page about it.
 *
 * @param metal 1 for copper, 2 for silver, 3 for gold
 * @param finder the name of the player
 */
public record MetalSkull(EntityType<?> species, int metal, String finder) {
    public static final int METALS = 3;
    public static final Codec<MetalSkull> CODEC = RecordCodecBuilder.create(skull -> skull.group(
        BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("species").forGetter(MetalSkull::species),
        Codec.intRange(1, METALS).fieldOf("metal").forGetter(MetalSkull::metal),
        Codec.STRING.optionalFieldOf("finder", "").forGetter(MetalSkull::finder)
    ).apply(skull, MetalSkull::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, MetalSkull> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.registry(Registries.ENTITY_TYPE), MetalSkull::species, ByteBufCodecs.VAR_INT, MetalSkull::metal, ByteBufCodecs.STRING_UTF8, MetalSkull::finder, MetalSkull::new);

    /** What is in this item, or null if there is none. */
    public static @Nullable MetalSkull from(ItemStack stack) {
        return stack.get(ModComponents.METAL_SKULL.get());
    }

    public ItemStack toStack() {
        ItemStack stack = new ItemStack(ModItems.METAL_SKULL.get());
        stack.set(ModComponents.METAL_SKULL.get(), this);
        return stack;
    }

    public Component title() {
        return Component.translatable("block.dinomod.metal_skull." + metal, species.getDescription());
    }

    /** Who it is from, or nothing if nobody has earned it. */
    public Component description() {
        return finder.isEmpty() ? Component.empty() : Component.translatable("block.dinomod.metal_skull.finder", finder);
    }
}
