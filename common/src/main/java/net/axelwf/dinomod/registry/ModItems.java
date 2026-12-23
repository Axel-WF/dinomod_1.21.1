package net.axelwf.dinomod.registry;

import dev.architectury.core.item.ArchitecturySpawnEggItem;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.item.DinosaurSaddleItem;
import net.axelwf.dinomod.item.TranquilizerArrowItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;

public final class ModItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(DinoMod.MOD_ID, Registries.ITEM);

    public static final RegistrySupplier<Item> TYRANNOSAURUS_SPAWN_EGG = ITEMS.register(
        "tyrannosaurus_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.TYRANNOSAURUS, 0x5E5538, 0x22231A,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> UTAHRAPTOR_SPAWN_EGG = ITEMS.register(
        "utahraptor_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.UTAHRAPTOR, 0x8A6040, 0xD8CB9E,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> PTERANODON_SPAWN_EGG = ITEMS.register(
        "pteranodon_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.PTERANODON, 0x6E7A3C, 0xC86020,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> SPINOSAURUS_SPAWN_EGG = ITEMS.register(
        "spinosaurus_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.SPINOSAURUS, 0x8C9298, 0x96482A,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> MEGALODON_SPAWN_EGG = ITEMS.register(
        "megalodon_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.MEGALODON, 0x39485A, 0xE4E3D4,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> TRICERATOPS_SPAWN_EGG = ITEMS.register(
        "triceratops_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.TRICERATOPS, 0x7A5A40, 0xD0582A,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> PARASAUROLOPHUS_SPAWN_EGG = ITEMS.register(
        "parasaurolophus_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.PARASAUROLOPHUS, 0x6E7A3C, 0x9C2F34,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> ANKYLOSAURUS_SPAWN_EGG = ITEMS.register(
        "ankylosaurus_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.ANKYLOSAURUS, 0xA98A56, 0x8E3420,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> NARCOTIC = ITEMS.register(
        "narcotic", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> TRANQUILIZER_ARROW = ITEMS.register(
        "tranquilizer_arrow", () -> new TranquilizerArrowItem(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> TYRANNOSAURUS_SADDLE = ITEMS.register(
        "tyrannosaurus_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.TYRANNOSAURUS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> UTAHRAPTOR_SADDLE = ITEMS.register(
        "utahraptor_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.UTAHRAPTOR, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> PTERANODON_SADDLE = ITEMS.register(
        "pteranodon_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.PTERANODON, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> SPINOSAURUS_SADDLE = ITEMS.register(
        "spinosaurus_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.SPINOSAURUS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> MEGALODON_SADDLE = ITEMS.register(
        "megalodon_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.MEGALODON, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> TRICERATOPS_SADDLE = ITEMS.register(
        "triceratops_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.TRICERATOPS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> PARASAUROLOPHUS_SADDLE = ITEMS.register(
        "parasaurolophus_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.PARASAUROLOPHUS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> ANKYLOSAURUS_SADDLE = ITEMS.register(
        "ankylosaurus_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.ANKYLOSAURUS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    private ModItems() {
    }

    public static void register() {
        ITEMS.register();
    }
}
