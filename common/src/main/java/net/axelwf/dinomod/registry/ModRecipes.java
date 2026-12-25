package net.axelwf.dinomod.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.recipe.ToolRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;

public final class ModRecipes {
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(DinoMod.MOD_ID, Registries.RECIPE_SERIALIZER);

    public static final RegistrySupplier<RecipeSerializer<ToolRecipe>> WITH_TOOL = SERIALIZERS.register("shapeless_with_tool", ToolRecipe.Serializer::new);

    private ModRecipes() {
    }

    public static void register() {
        SERIALIZERS.register();
    }
}
