package net.axelwf.dinomod.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.inventory.DinosaurMenu;
import net.axelwf.dinomod.roster.RosterMenu;
import net.axelwf.dinomod.zoo.SkeletonStandMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public final class ModMenus {
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(DinoMod.MOD_ID, Registries.MENU);

    public static final RegistrySupplier<MenuType<DinosaurMenu>> DINOSAUR = MENUS.register("dinosaur", () -> new MenuType<>(DinosaurMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistrySupplier<MenuType<RosterMenu>> ROSTER = MENUS.register("roster", () -> new MenuType<>(RosterMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistrySupplier<MenuType<SkeletonStandMenu>> SKELETON_STAND = MENUS.register("skeleton_stand", () -> new MenuType<>(SkeletonStandMenu::new, FeatureFlags.VANILLA_SET));

    private ModMenus() {
    }

    public static void register() {
        MENUS.register();
    }
}
