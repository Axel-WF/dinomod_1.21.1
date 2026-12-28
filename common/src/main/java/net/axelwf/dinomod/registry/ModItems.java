package net.axelwf.dinomod.registry;

import dev.architectury.core.item.ArchitecturySpawnEggItem;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import java.util.LinkedHashMap;
import java.util.Map;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.egg.EggItem;
import net.axelwf.dinomod.entity.SimpleAnimal;
import net.axelwf.dinomod.entity.SimpleAnimals;
import net.axelwf.dinomod.item.AnimalBucketItem;
import net.axelwf.dinomod.item.CompendiumItem;
import net.axelwf.dinomod.item.DinosaurSaddleItem;
import net.axelwf.dinomod.item.FieldCameraItem;
import net.axelwf.dinomod.item.FoodEggItem;
import net.axelwf.dinomod.item.HintedItem;
import net.axelwf.dinomod.item.TranquilizerArrowItem;
import net.axelwf.dinomod.remains.RemainsItem;
import net.axelwf.dinomod.fossil.FossilItem;
import net.axelwf.dinomod.zoo.HintItem;
import net.axelwf.dinomod.zoo.MetalSkullItem;
import net.axelwf.dinomod.zoo.StackingItem;
import net.axelwf.dinomod.zoo.SteelGateBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;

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

    public static final RegistrySupplier<Item> ICHTHYOSAURUS_SPAWN_EGG = ITEMS.register(
        "ichthyosaurus_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.ICHTHYOSAURUS, 0x1F7F80, 0xE8EEF0,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> ARCHELON_SPAWN_EGG = ITEMS.register(
        "archelon_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.ARCHELON, 0x4E3426, 0x8FA24E,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> ELASMOSAURUS_SPAWN_EGG = ITEMS.register(
        "elasmosaurus_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.ELASMOSAURUS, 0x5E7288, 0x2E9A96,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> DUNKLEOSTEUS_SPAWN_EGG = ITEMS.register(
        "dunkleosteus_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.DUNKLEOSTEUS, 0x4A5560, 0x9A5232,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> MOSASAURUS_SPAWN_EGG = ITEMS.register(
        "mosasaurus_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.MOSASAURUS, 0x46525F, 0xB4C8D2,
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

    public static final RegistrySupplier<Item> STEGOSAURUS_SPAWN_EGG = ITEMS.register(
        "stegosaurus_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.STEGOSAURUS, 0x8A7A4E, 0xD85A3E,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> ALLOSAURUS_SPAWN_EGG = ITEMS.register(
        "allosaurus_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.ALLOSAURUS, 0xC4A588, 0x34343A,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> ARGENTAVIS_SPAWN_EGG = ITEMS.register(
        "argentavis_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.ARGENTAVIS, 0x5E4232, 0xDEAA32,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> CHIMERARACHNE_SPAWN_EGG = ITEMS.register(
        "chimerarachne_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.CHIMERARACHNE, 0x4A4542, 0xBFE4F5,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> PULMONOSCORPIUS_SPAWN_EGG = ITEMS.register(
        "pulmonoscorpius_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.PULMONOSCORPIUS, 0x1F2A52, 0x2A9C90,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> COMPSOGNATHUS_SPAWN_EGG = ITEMS.register(
        "compsognathus_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.COMPSOGNATHUS, 0x5A3E2A, 0xE07A28,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> SMILODON_SPAWN_EGG = ITEMS.register(
        "smilodon_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.SMILODON, 0xCC9C60, 0x4A3224,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> MAMMOTH_SPAWN_EGG = ITEMS.register(
        "mammoth_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.MAMMOTH, 0x8A6040, 0xFFF9E6,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> MEGALOCEROS_SPAWN_EGG = ITEMS.register(
        "megaloceros_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.MEGALOCEROS, 0x945A3C, 0xD6B89A,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> DEINOSUCHUS_SPAWN_EGG = ITEMS.register(
        "deinosuchus_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.DEINOSUCHUS, 0x827D5D, 0x333325,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> BRACHIOSAURUS_SPAWN_EGG = ITEMS.register(
        "brachiosaurus_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.BRACHIOSAURUS, 0x8E9FB0, 0x2C9A94,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> QUETZALCOATLUS_SPAWN_EGG = ITEMS.register(
        "quetzalcoatlus_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.QUETZALCOATLUS, 0xCC9C60, 0xEC3C28,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> PACHYCEPHALOSAURUS_SPAWN_EGG = ITEMS.register(
        "pachycephalosaurus_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.PACHYCEPHALOSAURUS, 0x91B749, 0x945A3C,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> DOEDICURUS_SPAWN_EGG = ITEMS.register(
        "doedicurus_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.DOEDICURUS, 0xD09860, 0x4A3224,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    /** Who is inside is in its components, see {@link net.axelwf.dinomod.egg.DinosaurEgg}. */
    public static final RegistrySupplier<Item> EGG = ITEMS.register(
        "egg", () -> new EggItem(ModBlocks.EGG.get(), new Item.Properties().stacksTo(1)));

    public static final RegistrySupplier<Item> THERMOMETER = ITEMS.register(
        "thermometer", () -> new Item(new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    static {
        ModBlocks.NESTS.forEach((size, nest) -> ITEMS.register("nest_" + size.getSerializedName(), () -> new BlockItem(nest.get(), new Item.Properties().arch$tab(ModCreativeTabs.MAIN))));
        ModBlocks.SEA_NESTS.forEach((look, nest) -> ITEMS.register("nest_" + look.getSerializedName(), () -> new BlockItem(nest.get(), new Item.Properties().arch$tab(ModCreativeTabs.MAIN))));
    }

    public static final RegistrySupplier<Item> WORK_ANTENNA = ITEMS.register(
        "work_antenna", () -> new BlockItem(ModBlocks.WORK_ANTENNA.get(), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> HERD_STATION = ITEMS.register(
        "herd_station", () -> new BlockItem(ModBlocks.HERD_STATION.get(), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> TAR = ITEMS.register(
        "tar", () -> new BlockItem(ModBlocks.TAR.get(), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> GEYSER = ITEMS.register(
        "geyser", () -> new BlockItem(ModBlocks.GEYSER.get(), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> CONCRETE_BASE = ITEMS.register(
        "concrete_base", () -> new BlockItem(ModBlocks.CONCRETE_BASE.get(), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> STEEL_POST = ITEMS.register(
        "steel_post", () -> new StackingItem(ModBlocks.STEEL_POST.get(), (state, side) -> state.is(ModBlocks.STEEL_POST.get()), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> STEEL_GATE = ITEMS.register(
        "steel_gate", () -> new StackingItem(ModBlocks.STEEL_GATE.get(),
            (state, side) -> state.is(ModBlocks.STEEL_GATE.get()) && SteelGateBlock.isFront(state, side), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> POST_LAMP = ITEMS.register(
        "post_lamp", () -> new StackingItem(ModBlocks.POST_LAMP.get(), (state, side) -> state.is(ModBlocks.STEEL_POST.get()), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> WARNING_SIGN = ITEMS.register(
        "warning_sign", () -> new BlockItem(ModBlocks.WARNING_SIGN.get(), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> CLEAR_GLASS = ITEMS.register(
        "clear_glass", () -> new BlockItem(ModBlocks.CLEAR_GLASS.get(), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> AQUARIUM_GLASS = ITEMS.register(
        "aquarium_glass", () -> new BlockItem(ModBlocks.AQUARIUM_GLASS.get(), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> PADDOCK_STATION = ITEMS.register(
        "paddock_station", () -> new HintItem(ModBlocks.PADDOCK_STATION.get(), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> FEEDING_TROUGH = ITEMS.register(
        "feeding_trough", () -> new HintItem(ModBlocks.FEEDING_TROUGH.get(), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> SKELETON_STAND = ITEMS.register(
        "skeleton_stand", () -> new HintItem(ModBlocks.SKELETON_STAND.get(), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    static {
        ModEntityTypes.dinosaurs().forEach(type -> ITEMS.register("fossil_" + type.getId().getPath(), () -> new FossilItem(type, new Item.Properties().arch$tab(ModCreativeTabs.MAIN))));
    }

    public static final RegistrySupplier<Item> CLEAR_GLASS_PANE = ITEMS.register(
        "clear_glass_pane", () -> new BlockItem(ModBlocks.CLEAR_GLASS_PANE.get(), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    /** Whose they are is in its components, see {@link net.axelwf.dinomod.remains.Remains}. */
    public static final RegistrySupplier<Item> REMAINS = ITEMS.register(
        "remains", () -> new RemainsItem(ModBlocks.REMAINS.get(), new Item.Properties().stacksTo(1).fireResistant()));

    public static final RegistrySupplier<Item> NARCOTIC = ITEMS.register(
        "narcotic", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> TRANQUILIZER_ARROW = ITEMS.register(
        "tranquilizer_arrow", () -> new TranquilizerArrowItem(30.0F, new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    /** The same arrow with venom in it. */
    public static final RegistrySupplier<Item> STRONG_TRANQUILIZER_ARROW = ITEMS.register(
        "strong_tranquilizer_arrow", () -> new TranquilizerArrowItem(60.0F, new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    /** From scorpions, dead or alive. The bottle comes back when it is used. */
    public static final RegistrySupplier<Item> VENOM = ITEMS.register(
        "venom", () -> new Item(new Item.Properties().craftRemainder(Items.GLASS_BOTTLE).arch$tab(ModCreativeTabs.MAIN)));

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

    public static final RegistrySupplier<Item> ICHTHYOSAURUS_SADDLE = ITEMS.register(
        "ichthyosaurus_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.ICHTHYOSAURUS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    /** A raft with a palm tree and a treasure chest. */
    public static final RegistrySupplier<Item> ARCHELON_SADDLE = ITEMS.register(
        "archelon_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.ARCHELON, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> ELASMOSAURUS_SADDLE = ITEMS.register(
        "elasmosaurus_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.ELASMOSAURUS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> DUNKLEOSTEUS_SADDLE = ITEMS.register(
        "dunkleosteus_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.DUNKLEOSTEUS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> MOSASAURUS_SADDLE = ITEMS.register(
        "mosasaurus_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.MOSASAURUS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> TRICERATOPS_SADDLE = ITEMS.register(
        "triceratops_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.TRICERATOPS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> PARASAUROLOPHUS_SADDLE = ITEMS.register(
        "parasaurolophus_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.PARASAUROLOPHUS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> ANKYLOSAURUS_SADDLE = ITEMS.register(
        "ankylosaurus_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.ANKYLOSAURUS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> STEGOSAURUS_SADDLE = ITEMS.register(
        "stegosaurus_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.STEGOSAURUS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> ALLOSAURUS_SADDLE = ITEMS.register(
        "allosaurus_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.ALLOSAURUS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> ARGENTAVIS_SADDLE = ITEMS.register(
        "argentavis_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.ARGENTAVIS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> CHIMERARACHNE_SADDLE = ITEMS.register(
        "chimerarachne_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.CHIMERARACHNE, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> PULMONOSCORPIUS_SADDLE = ITEMS.register(
        "pulmonoscorpius_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.PULMONOSCORPIUS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    /** Nobody rides it, so this is a basket. */
    public static final RegistrySupplier<Item> COMPSOGNATHUS_SADDLE = ITEMS.register(
        "compsognathus_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.COMPSOGNATHUS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> SMILODON_SADDLE = ITEMS.register(
        "smilodon_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.SMILODON, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> MAMMOTH_SADDLE = ITEMS.register(
        "mammoth_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.MAMMOTH, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> MEGALOCEROS_SADDLE = ITEMS.register(
        "megaloceros_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.MEGALOCEROS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> DEINOSUCHUS_SADDLE = ITEMS.register(
        "deinosuchus_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.DEINOSUCHUS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    /** A platform with four seats and everything to live on. */
    public static final RegistrySupplier<Item> BRACHIOSAURUS_SADDLE = ITEMS.register(
        "brachiosaurus_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.BRACHIOSAURUS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> QUETZALCOATLUS_SADDLE = ITEMS.register(
        "quetzalcoatlus_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.QUETZALCOATLUS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> PACHYCEPHALOSAURUS_SADDLE = ITEMS.register(
        "pachycephalosaurus_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.PACHYCEPHALOSAURUS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> DOEDICURUS_SADDLE = ITEMS.register(
        "doedicurus_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.DOEDICURUS, new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> RAW_MEAT = ITEMS.register(
        "raw_meat", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> COOKED_MEAT = ITEMS.register(
        "cooked_meat", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.8F).build()).arch$tab(ModCreativeTabs.MAIN)));

    /** Only from big ones. */
    public static final RegistrySupplier<Item> RAW_PRIME_MEAT = ITEMS.register(
        "raw_prime_meat", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.4F).build()).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> COOKED_PRIME_MEAT = ITEMS.register(
        "cooked_prime_meat", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(12).saturationModifier(0.9F).build()).arch$tab(ModCreativeTabs.MAIN)));

    /** Makes saddles, like leather. */
    public static final RegistrySupplier<Item> THICK_HIDE = ITEMS.register(
        "thick_hide", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    /** Trophies. They only drop for players and their dinosaurs. */
    public static final RegistrySupplier<Item> TYRANNOSAURUS_TOOTH = ITEMS.register(
        "tyrannosaurus_tooth", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> UTAHRAPTOR_CLAW = ITEMS.register(
        "utahraptor_claw", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> SPINOSAURUS_SPINE = ITEMS.register(
        "spinosaurus_spine", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> TRICERATOPS_HORN = ITEMS.register(
        "triceratops_horn", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> PTERANODON_WING_SKIN = ITEMS.register(
        "pteranodon_wing_skin", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> MEGALODON_TOOTH = ITEMS.register(
        "megalodon_tooth", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> ICHTHYOSAURUS_EYE_RING = ITEMS.register(
        "ichthyosaurus_eye_ring", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> ARCHELON_BEAK = ITEMS.register(
        "archelon_beak", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> ELASMOSAURUS_STOMACH_STONES = ITEMS.register(
        "elasmosaurus_stomach_stones", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> DUNKLEOSTEUS_BLADE = ITEMS.register(
        "dunkleosteus_blade", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> MOSASAURUS_TOOTH = ITEMS.register(
        "mosasaurus_tooth", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> PARASAUROLOPHUS_CREST = ITEMS.register(
        "parasaurolophus_crest", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> ANKYLOSAURUS_CLUB = ITEMS.register(
        "ankylosaurus_club", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> STEGOSAURUS_SPIKE = ITEMS.register(
        "stegosaurus_spike", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> ALLOSAURUS_CLAW = ITEMS.register(
        "allosaurus_claw", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> ARGENTAVIS_PLUME = ITEMS.register(
        "argentavis_plume", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> CHIMERARACHNE_FANG = ITEMS.register(
        "chimerarachne_fang", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> PULMONOSCORPIUS_STINGER = ITEMS.register(
        "pulmonoscorpius_stinger", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));
    public static final RegistrySupplier<Item> COMPSOGNATHUS_QUILL = ITEMS.register(
        "compsognathus_quill", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> SMILODON_SABER = ITEMS.register(
        "smilodon_saber", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> MAMMOTH_TUSK = ITEMS.register(
        "mammoth_tusk", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> MEGALOCEROS_ANTLER = ITEMS.register(
        "megaloceros_antler", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> DEINOSUCHUS_SCUTE = ITEMS.register(
        "deinosuchus_scute", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> BRACHIOSAURUS_CREST = ITEMS.register(
        "brachiosaurus_crest", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> QUETZALCOATLUS_CREST = ITEMS.register(
        "quetzalcoatlus_crest", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    /** Only males have one. */
    public static final RegistrySupplier<Item> PACHYCEPHALOSAURUS_DOME = ITEMS.register(
        "pachycephalosaurus_dome", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> DOEDICURUS_SPIKE = ITEMS.register(
        "doedicurus_spike", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> DODO_SPAWN_EGG = ITEMS.register(
        "dodo_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.DODO, 0x8E6A52, 0xF0C860,
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> DODO_EGG = ITEMS.register(
        "dodo_egg", () -> new FoodEggItem(new Item.Properties().stacksTo(16).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> RAW_DODO = ITEMS.register(
        "raw_dodo", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> COOKED_DODO = ITEMS.register(
        "cooked_dodo", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.6F).build()).arch$tab(ModCreativeTabs.MAIN)));

    /** By the name of the species, see {@link AnimalBucketItem}. */
    private static final Map<String, RegistrySupplier<Item>> BUCKETS = new LinkedHashMap<>();

    static {
        SimpleAnimals.ALL.stream().filter(SimpleAnimal::isSmallSwimmer).forEach(animal -> BUCKETS.put(animal.name(), ITEMS.register(animal.name() + "_bucket",
            () -> new AnimalBucketItem(() -> ModEntityTypes.of(animal).get(), new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)))));
    }

    /** Only for species that have one. */
    public static Item bucketOf(EntityType<?> species) {
        return BUCKETS.get(BuiltInRegistries.ENTITY_TYPE.getKey(species).getPath()).get();
    }

    static {
        SimpleAnimals.ALL.forEach(animal -> ITEMS.register(animal.name() + "_spawn_egg", () -> new ArchitecturySpawnEggItem(ModEntityTypes.of(animal), animal.spawnEgg().shell(), animal.spawnEgg().spots(),
            new Item.Properties().arch$tab(ModCreativeTabs.MAIN))));
    }

    public static final RegistrySupplier<Item> AUROCHS_SADDLE = ITEMS.register(
        "aurochs_saddle", () -> new DinosaurSaddleItem(ModEntityTypes.of(SimpleAnimals.AUROCHS), new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> COMPENDIUM = ITEMS.register(
        "compendium", () -> new CompendiumItem(new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> AMBER = ITEMS.register(
        "amber", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> AMBER_INSECT = ITEMS.register(
        "amber_insect", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    /** Raises the chance of a mutation, see {@link net.axelwf.dinomod.entity.Breeding}. */
    public static final RegistrySupplier<Item> AMBER_DEINOCROTON = ITEMS.register(
        "amber_deinocroton", () -> new HintedItem(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> AMBER_ORE = ITEMS.register(
        "amber_ore", () -> new BlockItem(ModBlocks.AMBER_ORE.get(), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> DEEPSLATE_AMBER_ORE = ITEMS.register(
        "deepslate_amber_ore", () -> new BlockItem(ModBlocks.DEEPSLATE_AMBER_ORE.get(), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> AMBER_BLOCK = ITEMS.register(
        "amber_block", () -> new BlockItem(ModBlocks.AMBER_BLOCK.get(), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> AMBER_GLASS = ITEMS.register(
        "amber_glass", () -> new BlockItem(ModBlocks.AMBER_GLASS.get(), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> CAMERA_LENS = ITEMS.register(
        "camera_lens", () -> new Item(new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> FIELD_CAMERA = ITEMS.register(
        "field_camera", () -> new FieldCameraItem(new Item.Properties().stacksTo(1).arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> HOLOGRAM_PROJECTOR = ITEMS.register(
        "hologram_projector", () -> new HintItem(ModBlocks.HOLOGRAM_PROJECTOR.get(), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    public static final RegistrySupplier<Item> COMPUTER = ITEMS.register(
        "computer", () -> new HintItem(ModBlocks.COMPUTER.get(), new Item.Properties().arch$tab(ModCreativeTabs.MAIN)));

    /** Only out of a compendium. The creative tab has those of one species, as a sample. */
    public static final RegistrySupplier<Item> METAL_SKULL = ITEMS.register(
        "metal_skull", () -> new MetalSkullItem(ModBlocks.METAL_SKULL.get(), new Item.Properties().stacksTo(1).fireResistant()));

    private ModItems() {
    }

    public static void register() {
        ITEMS.register();
        DODO_EGG.listen(DispenserBlock::registerProjectileBehavior);
    }
}
