package net.axelwf.dinomod.registry;

import dev.architectury.core.item.ArchitecturySpawnEggItem;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.axelwf.dinomod.DinoMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;

public final class ModItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(DinoMod.MOD_ID, Registries.ITEM);

    public static final RegistrySupplier<Item> TYRANNOSAURUS_SPAWN_EGG = ITEMS.register(
        "tyrannosaurus_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.TYRANNOSAURUS, 0x5E5538, 0x22231A,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    private ModItems() {
    }

    public static void register() {
        ITEMS.register();
    }
}
