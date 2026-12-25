package net.axelwf.dinomod.recipe;

import com.mojang.serialization.MapCodec;
import dev.architectury.utils.GameInstance;
import net.axelwf.dinomod.registry.ModRecipes;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** Without a shape, and written like vanilla's. Every tool in it stays in the grid and wears out like by any other use. */
public final class ToolRecipe extends ShapelessRecipe {
    private ToolRecipe(ShapelessRecipe recipe) {
        super(recipe.getGroup(), recipe.category(), recipe.getResultItem(RegistryAccess.EMPTY), recipe.getIngredients());
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> left = super.getRemainingItems(input);
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.getMaxDamage() > 0) {
                left.set(slot, wear(stack.copyWithCount(1)));
            }
        }
        return left;
    }

    /** Players also run this in their own game, which cannot know whether an enchantment saves the tool. The server tells them. */
    private static ItemStack wear(ItemStack tool) {
        MinecraftServer server = GameInstance.getServer();
        if (!tool.isDamageableItem() || server == null || !server.isSameThread()) {
            return tool;
        }
        int damage = tool.getDamageValue() + EnchantmentHelper.processDurabilityChange(server.overworld(), tool, 1);
        if (damage >= tool.getMaxDamage()) {
            return ItemStack.EMPTY;
        }
        tool.setDamageValue(damage);
        return tool;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.WITH_TOOL.get();
    }

    public static final class Serializer implements RecipeSerializer<ToolRecipe> {
        private static final MapCodec<ToolRecipe> CODEC = RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(ToolRecipe::new, recipe -> recipe);
        private static final StreamCodec<RegistryFriendlyByteBuf, ToolRecipe> STREAM_CODEC = RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(ToolRecipe::new, recipe -> recipe);

        @Override
        public MapCodec<ToolRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ToolRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
