package net.axelwf.dinomod.registry;

import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.zoo.MetalSkull;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeTabs {
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(DinoMod.MOD_ID, Registries.CREATIVE_MODE_TAB);

    public static final RegistrySupplier<CreativeModeTab> MAIN = TABS.register(
        "main", () -> CreativeTabRegistry.create(tab -> tab.title(Component.translatable("itemGroup.dinomod.main"))
            .icon(() -> new ItemStack(ModItems.TYRANNOSAURUS_SPAWN_EGG.get()))
            .displayItems((parameters, output) -> {
                addEggs(output);
                for (int metal = 1; metal <= MetalSkull.METALS; metal++) {
                    output.accept(new MetalSkull(ModEntityTypes.TYRANNOSAURUS.get(), metal, "").toStack());
                }
            })));

    private ModCreativeTabs() {
    }

    public static void register() {
        TABS.register();
    }

    /** Eggs and skulls differ by what is in them. All others add themselves, see {@link ModItems}. */
    private static void addEggs(CreativeModeTab.Output output) {
        ModEntityTypes.dinosaurs().forEach(type -> {
            if (DinosaurSpecies.of(type.get()).eggs() != null) {
                output.accept(DinosaurEgg.plain(type.get()).toStack());
            }
        });
    }
}
