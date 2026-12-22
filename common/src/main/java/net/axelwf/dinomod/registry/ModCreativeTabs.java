package net.axelwf.dinomod.registry;

import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.axelwf.dinomod.DinoMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeTabs {
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(DinoMod.MOD_ID, Registries.CREATIVE_MODE_TAB);

    public static final RegistrySupplier<CreativeModeTab> MAIN = TABS.register(
        "main", () -> CreativeTabRegistry.create(Component.translatable("itemGroup.dinomod.main"),
            () -> new ItemStack(ModItems.TYRANNOSAURUS_SPAWN_EGG.get())));

    private ModCreativeTabs() {
    }

    public static void register() {
        TABS.register();
    }
}
