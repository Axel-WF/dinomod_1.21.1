package net.axelwf.dinomod.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.inventory.DinosaurMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public final class ModMenus {
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(DinoMod.MOD_ID, Registries.MENU);

    public static final RegistrySupplier<MenuType<DinosaurMenu>> DINOSAUR = MENUS.register("dinosaur", () -> new MenuType<>(DinosaurMenu::new, FeatureFlags.VANILLA_SET));

    private ModMenus() {
    }

    public static void register() {
        MENUS.register();
    }
}
