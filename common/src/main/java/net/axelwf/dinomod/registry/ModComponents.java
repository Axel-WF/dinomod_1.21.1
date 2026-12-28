package net.axelwf.dinomod.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.egg.EggCare;
import net.axelwf.dinomod.remains.Remains;
import net.axelwf.dinomod.zoo.MetalSkull;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;

/** What items remember. */
public final class ModComponents {
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(DinoMod.MOD_ID, Registries.DATA_COMPONENT_TYPE);

    public static final RegistrySupplier<DataComponentType<DinosaurEgg>> EGG = COMPONENTS.register("egg",
        () -> DataComponentType.<DinosaurEgg>builder().persistent(DinosaurEgg.CODEC).networkSynchronized(DinosaurEgg.STREAM_CODEC).build());

    /** Only on eggs that somebody has looked after already. */
    public static final RegistrySupplier<DataComponentType<EggCare>> EGG_CARE = COMPONENTS.register("egg_care",
        () -> DataComponentType.<EggCare>builder().persistent(EggCare.CODEC).networkSynchronized(EggCare.STREAM_CODEC).build());

    public static final RegistrySupplier<DataComponentType<Remains>> REMAINS = COMPONENTS.register("remains",
        () -> DataComponentType.<Remains>builder().persistent(Remains.CODEC).networkSynchronized(Remains.STREAM_CODEC).build());

    public static final RegistrySupplier<DataComponentType<MetalSkull>> METAL_SKULL = COMPONENTS.register("metal_skull",
        () -> DataComponentType.<MetalSkull>builder().persistent(MetalSkull.CODEC).networkSynchronized(MetalSkull.STREAM_CODEC).build());

    private ModComponents() {
    }

    public static void register() {
        COMPONENTS.register();
    }
}
