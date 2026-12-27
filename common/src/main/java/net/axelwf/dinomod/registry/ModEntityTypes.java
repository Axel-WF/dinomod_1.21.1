package net.axelwf.dinomod.registry;

import dev.architectury.registry.level.entity.EntityAttributeRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.AllosaurusEntity;
import net.axelwf.dinomod.entity.AnkylosaurusEntity;
import net.axelwf.dinomod.entity.ArchelonEntity;
import net.axelwf.dinomod.entity.ArgentavisEntity;
import net.axelwf.dinomod.entity.BrachiosaurusEntity;
import net.axelwf.dinomod.entity.ChimerarachneEntity;
import net.axelwf.dinomod.entity.CompsognathusEntity;
import net.axelwf.dinomod.entity.DeinosuchusEntity;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DodoEntity;
import net.axelwf.dinomod.entity.DoedicurusEntity;
import net.axelwf.dinomod.entity.DunkleosteusEntity;
import net.axelwf.dinomod.entity.ElasmosaurusEntity;
import net.axelwf.dinomod.entity.FallingTreeEntity;
import net.axelwf.dinomod.entity.IchthyosaurusEntity;
import net.axelwf.dinomod.entity.MammothEntity;
import net.axelwf.dinomod.entity.MegalocerosEntity;
import net.axelwf.dinomod.entity.MegalodonEntity;
import net.axelwf.dinomod.entity.MosasaurusEntity;
import net.axelwf.dinomod.entity.PachycephalosaurusEntity;
import net.axelwf.dinomod.entity.ParasaurolophusEntity;
import net.axelwf.dinomod.entity.PteranodonEntity;
import net.axelwf.dinomod.entity.PulmonoscorpiusEntity;
import net.axelwf.dinomod.entity.QuetzalcoatlusEntity;
import net.axelwf.dinomod.entity.SimpleAnimal;
import net.axelwf.dinomod.entity.SimpleAnimalEntity;
import net.axelwf.dinomod.entity.SimpleAnimals;
import net.axelwf.dinomod.entity.SmilodonEntity;
import net.axelwf.dinomod.entity.SpinosaurusEntity;
import net.axelwf.dinomod.entity.StegosaurusEntity;
import net.axelwf.dinomod.entity.TriceratopsEntity;
import net.axelwf.dinomod.entity.TyrannosaurusEntity;
import net.axelwf.dinomod.entity.UtahraptorEntity;
import net.axelwf.dinomod.entity.projectile.SilkBall;
import net.axelwf.dinomod.entity.projectile.ThrownFoodEgg;
import net.axelwf.dinomod.entity.projectile.TranquilizerArrow;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntityTypes {
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(DinoMod.MOD_ID, Registries.ENTITY_TYPE);

    /** Only for standing and collision, so it is just wide enough to reach the middle of each foot. */
    public static final RegistrySupplier<EntityType<TyrannosaurusEntity>> TYRANNOSAURUS = ENTITY_TYPES.register(
        "tyrannosaurus", () -> EntityType.Builder.of(TyrannosaurusEntity::new, MobCategory.CREATURE)
            .sized(2.5F, 10.0F)
            .eyeHeight(9.8F)
            .clientTrackingRange(10)
            .build("tyrannosaurus"));

    /** At scale 1. Its normal scale makes it about 1 block wide and 2.1 high. The head is above the box, and so is the name. */
    public static final RegistrySupplier<EntityType<UtahraptorEntity>> UTAHRAPTOR = ENTITY_TYPES.register(
        "utahraptor", () -> EntityType.Builder.of(UtahraptorEntity::new, MobCategory.CREATURE)
            .sized(1.45F, 3.0F)
            .eyeHeight(2.85F)
            .nameTagOffset(4.8F)
            .clientTrackingRange(10)
            .build("utahraptor"));

    /** Its head and folded wings reach out of the box, and so does the name. */
    public static final RegistrySupplier<EntityType<PteranodonEntity>> PTERANODON = ENTITY_TYPES.register(
        "pteranodon", () -> EntityType.Builder.of(PteranodonEntity::new, MobCategory.CREATURE)
            .sized(1.6F, 2.5F)
            .eyeHeight(2.4F)
            .nameTagOffset(4.4F)
            .clientTrackingRange(10)
            .build("pteranodon"));

    /** Its sail is higher than the box, and so is the name. */
    public static final RegistrySupplier<EntityType<SpinosaurusEntity>> SPINOSAURUS = ENTITY_TYPES.register(
        "spinosaurus", () -> EntityType.Builder.of(SpinosaurusEntity::new, MobCategory.CREATURE)
            .sized(2.5F, 10.0F)
            .eyeHeight(7.6F)
            .nameTagOffset(12.5F)
            .clientTrackingRange(10)
            .build("spinosaurus"));

    /** Its trunk without the ends. A bit higher than that, to know when all of it is under water. */
    public static final RegistrySupplier<EntityType<MegalodonEntity>> MEGALODON = ENTITY_TYPES.register(
        "megalodon", () -> EntityType.Builder.of(MegalodonEntity::new, MobCategory.CREATURE)
            .sized(3.4F, 5.9F)
            .eyeHeight(3.8F)
            .nameTagOffset(8.8F)
            .clientTrackingRange(10)
            .build("megalodon"));

    /** Its trunk without the ends, and higher than its back, like the box of the Megalodon. */
    public static final RegistrySupplier<EntityType<IchthyosaurusEntity>> ICHTHYOSAURUS = ENTITY_TYPES.register(
        "ichthyosaurus", () -> EntityType.Builder.of(IchthyosaurusEntity::new, MobCategory.CREATURE)
            .sized(1.4F, 2.5F)
            .eyeHeight(1.25F)
            .nameTagOffset(3.4F)
            .clientTrackingRange(8)
            .build("ichthyosaurus"));

    /** Only its trunk. The neck in front of it is four times as long. */
    public static final RegistrySupplier<EntityType<ElasmosaurusEntity>> ELASMOSAURUS = ENTITY_TYPES.register(
        "elasmosaurus", () -> EntityType.Builder.of(ElasmosaurusEntity::new, MobCategory.CREATURE)
            .sized(3.2F, 2.7F)
            .eyeHeight(1.4F)
            .nameTagOffset(3.6F)
            .clientTrackingRange(10)
            .build("elasmosaurus"));

    /** Its trunk without the fins, and higher than its back, like the box of the Megalodon. */
    public static final RegistrySupplier<EntityType<DunkleosteusEntity>> DUNKLEOSTEUS = ENTITY_TYPES.register(
        "dunkleosteus", () -> EntityType.Builder.of(DunkleosteusEntity::new, MobCategory.CREATURE)
            .sized(3.1F, 4.5F)
            .eyeHeight(2.44F)
            .nameTagOffset(6.6F)
            .clientTrackingRange(10)
            .build("dunkleosteus"));

    /** Its trunk with room for the flippers below it. Head and tail are far outside of it. */
    public static final RegistrySupplier<EntityType<MosasaurusEntity>> MOSASAURUS = ENTITY_TYPES.register(
        "mosasaurus", () -> EntityType.Builder.of(MosasaurusEntity::new, MobCategory.CREATURE)
            .sized(3.4F, 5.5F)
            .eyeHeight(4.0F)
            .nameTagOffset(8.0F)
            .clientTrackingRange(10)
            .build("mosasaurus"));

    /** Reaches the middle of each foot and up to its back. The frill is higher, and so is the name. */
    public static final RegistrySupplier<EntityType<TriceratopsEntity>> TRICERATOPS = ENTITY_TYPES.register(
        "triceratops", () -> EntityType.Builder.of(TriceratopsEntity::new, MobCategory.CREATURE)
            .sized(3.0F, 7.0F)
            .eyeHeight(5.6F)
            .nameTagOffset(9.0F)
            .clientTrackingRange(10)
            .build("triceratops"));

    /** At scale 1. Its normal scale makes it about 1.3 blocks wide and 3.4 high, up to its back. The crest is higher, and so is the name. */
    public static final RegistrySupplier<EntityType<ParasaurolophusEntity>> PARASAUROLOPHUS = ENTITY_TYPES.register(
        "parasaurolophus", () -> EntityType.Builder.of(ParasaurolophusEntity::new, MobCategory.CREATURE)
            .sized(1.9F, 4.9F)
            .eyeHeight(3.6F)
            .nameTagOffset(6.2F)
            .clientTrackingRange(10)
            .build("parasaurolophus"));

    public static final RegistrySupplier<EntityType<AnkylosaurusEntity>> ANKYLOSAURUS = ENTITY_TYPES.register(
        "ankylosaurus", () -> EntityType.Builder.of(AnkylosaurusEntity::new, MobCategory.CREATURE)
            .sized(3.2F, 4.7F)
            .eyeHeight(3.0F)
            .nameTagOffset(6.2F)
            .clientTrackingRange(10)
            .build("ankylosaurus"));

    /** Up to its back. The plates are higher, and so is the name. */
    public static final RegistrySupplier<EntityType<StegosaurusEntity>> STEGOSAURUS = ENTITY_TYPES.register(
        "stegosaurus", () -> EntityType.Builder.of(StegosaurusEntity::new, MobCategory.CREATURE)
            .sized(3.0F, 6.8F)
            .eyeHeight(3.8F)
            .nameTagOffset(9.8F)
            .clientTrackingRange(10)
            .build("stegosaurus"));

    public static final RegistrySupplier<EntityType<AllosaurusEntity>> ALLOSAURUS = ENTITY_TYPES.register(
        "allosaurus", () -> EntityType.Builder.of(AllosaurusEntity::new, MobCategory.CREATURE)
            .sized(2.0F, 5.6F)
            .eyeHeight(5.2F)
            .nameTagOffset(7.0F)
            .clientTrackingRange(10)
            .build("allosaurus"));

    public static final RegistrySupplier<EntityType<ArgentavisEntity>> ARGENTAVIS = ENTITY_TYPES.register(
        "argentavis", () -> EntityType.Builder.of(ArgentavisEntity::new, MobCategory.CREATURE)
            .sized(2.2F, 4.6F)
            .eyeHeight(4.5F)
            .nameTagOffset(5.6F)
            .clientTrackingRange(12)
            .build("argentavis"));

    /** Only its body. The legs reach much further, so that it still fits into caves. */
    public static final RegistrySupplier<EntityType<ChimerarachneEntity>> CHIMERARACHNE = ENTITY_TYPES.register(
        "chimerarachne", () -> EntityType.Builder.of(ChimerarachneEntity::new, MobCategory.CREATURE)
            .sized(2.0F, 1.75F)
            .eyeHeight(1.4F)
            .nameTagOffset(3.2F)
            .clientTrackingRange(10)
            .build("chimerarachne"));

    /** Only its body, like the spider's. The tail is much higher, and so is the name. */
    public static final RegistrySupplier<EntityType<PulmonoscorpiusEntity>> PULMONOSCORPIUS = ENTITY_TYPES.register(
        "pulmonoscorpius", () -> EntityType.Builder.of(PulmonoscorpiusEntity::new, MobCategory.CREATURE)
            .sized(2.0F, 1.9F)
            .eyeHeight(1.5F)
            .nameTagOffset(5.4F)
            .clientTrackingRange(10)
            .build("pulmonoscorpius"));

    public static final RegistrySupplier<EntityType<CompsognathusEntity>> COMPSOGNATHUS = ENTITY_TYPES.register(
        "compsognathus", () -> EntityType.Builder.of(CompsognathusEntity::new, MobCategory.CREATURE)
            .sized(0.9F, 1.4F)
            .eyeHeight(1.3F)
            .nameTagOffset(2.4F)
            .clientTrackingRange(6)
            .build("compsognathus"));

    /** Only its trunk. The head is above the box, and so is the name. */
    public static final RegistrySupplier<EntityType<SmilodonEntity>> SMILODON = ENTITY_TYPES.register(
        "smilodon", () -> EntityType.Builder.of(SmilodonEntity::new, MobCategory.CREATURE)
            .sized(2.0F, 3.5F)
            .eyeHeight(3.4F)
            .nameTagOffset(4.6F)
            .clientTrackingRange(10)
            .build("smilodon"));

    /** Up to the back. The hump and the head are above the box, and so is the name. */
    public static final RegistrySupplier<EntityType<MammothEntity>> MAMMOTH = ENTITY_TYPES.register(
        "mammoth", () -> EntityType.Builder.of(MammothEntity::new, MobCategory.CREATURE)
            .sized(3.0F, 5.6F)
            .eyeHeight(5.0F)
            .nameTagOffset(6.6F)
            .clientTrackingRange(10)
            .build("mammoth"));

    /** Only its trunk. The head is above the box, and so is the name, which has to be above the antlers. */
    public static final RegistrySupplier<EntityType<MegalocerosEntity>> MEGALOCEROS = ENTITY_TYPES.register(
        "megaloceros", () -> EntityType.Builder.of(MegalocerosEntity::new, MobCategory.CREATURE)
            .sized(2.0F, 4.4F)
            .eyeHeight(4.3F)
            .nameTagOffset(9.0F)
            .clientTrackingRange(10)
            .build("megaloceros"));

    /** Up to its plates, which is just high enough to know when the water carries it. */
    public static final RegistrySupplier<EntityType<DeinosuchusEntity>> DEINOSUCHUS = ENTITY_TYPES.register(
        "deinosuchus", () -> EntityType.Builder.of(DeinosuchusEntity::new, MobCategory.CREATURE)
            .sized(3.9F, 4.0F)
            .eyeHeight(2.8F)
            .nameTagOffset(4.4F)
            .clientTrackingRange(10)
            .build("deinosuchus"));

    /** Reaches the feet and up to its shoulders. Everything from the neck on is above the box, and so is the name. */
    public static final RegistrySupplier<EntityType<BrachiosaurusEntity>> BRACHIOSAURUS = ENTITY_TYPES.register(
        "brachiosaurus", () -> EntityType.Builder.of(BrachiosaurusEntity::new, MobCategory.CREATURE)
            .sized(6.5F, 13.0F)
            .eyeHeight(21.5F)
            .nameTagOffset(24.5F)
            .clientTrackingRange(12)
            .build("brachiosaurus"));

    /** At scale 1, for a male. Up to his back. The head is above the box, and so is the name. */
    public static final RegistrySupplier<EntityType<PachycephalosaurusEntity>> PACHYCEPHALOSAURUS = ENTITY_TYPES.register(
        "pachycephalosaurus", () -> EntityType.Builder.of(PachycephalosaurusEntity::new, MobCategory.CREATURE)
            .sized(2.1F, 3.8F)
            .eyeHeight(3.55F)
            .nameTagOffset(5.1F)
            .clientTrackingRange(10)
            .build("pachycephalosaurus"));

    public static final RegistrySupplier<EntityType<TranquilizerArrow>> TRANQUILIZER_ARROW = ENTITY_TYPES.register(
        "tranquilizer_arrow", () -> EntityType.Builder.<TranquilizerArrow>of(TranquilizerArrow::new, MobCategory.MISC)
            .sized(0.5F, 0.5F)
            .eyeHeight(0.13F)
            .clientTrackingRange(4)
            .updateInterval(20)
            .build("tranquilizer_arrow"));

    public static final RegistrySupplier<EntityType<SilkBall>> SILK_BALL = ENTITY_TYPES.register(
        "silk_ball", () -> EntityType.Builder.<SilkBall>of(SilkBall::new, MobCategory.MISC)
            .sized(0.4F, 0.4F)
            .clientTrackingRange(4)
            .updateInterval(10)
            .build("silk_ball"));

    /** Only for a moment, so it is never saved. */
    public static final RegistrySupplier<EntityType<FallingTreeEntity>> FALLING_TREE = ENTITY_TYPES.register(
        "falling_tree", () -> EntityType.Builder.<FallingTreeEntity>of(FallingTreeEntity::new, MobCategory.MISC)
            .sized(0.5F, 0.5F)
            .noSave()
            .noSummon()
            .fireImmune()
            .clientTrackingRange(16)
            .updateInterval(Integer.MAX_VALUE)
            .build("falling_tree"));

    /** Its neck and its head reach high above that, so that it still gets under a branch. */
    public static final RegistrySupplier<EntityType<QuetzalcoatlusEntity>> QUETZALCOATLUS = ENTITY_TYPES.register(
        "quetzalcoatlus", () -> EntityType.Builder.of(QuetzalcoatlusEntity::new, MobCategory.CREATURE)
            .sized(3.0F, 6.0F)
            .eyeHeight(5.8F)
            .nameTagOffset(10.8F)
            .clientTrackingRange(14)
            .build("quetzalcoatlus"));

    /** Its shell. */
    public static final RegistrySupplier<EntityType<DoedicurusEntity>> DOEDICURUS = ENTITY_TYPES.register(
        "doedicurus", () -> EntityType.Builder.of(DoedicurusEntity::new, MobCategory.CREATURE)
            .sized(2.4F, 2.5F)
            .eyeHeight(1.3F)
            .nameTagOffset(3.4F)
            .clientTrackingRange(10)
            .build("doedicurus"));

    /** At scale 1. Its normal scale makes it 0.7 blocks wide and 1.3 high. */
    public static final RegistrySupplier<EntityType<DodoEntity>> DODO = ENTITY_TYPES.register(
        "dodo", () -> EntityType.Builder.of(DodoEntity::new, MobCategory.CREATURE)
            .sized(1.0F, 1.86F)
            .eyeHeight(1.64F)
            .clientTrackingRange(8)
            .build("dodo"));

    public static final RegistrySupplier<EntityType<ThrownFoodEgg>> FOOD_EGG = ENTITY_TYPES.register(
        "food_egg", () -> EntityType.Builder.<ThrownFoodEgg>of(ThrownFoodEgg::new, MobCategory.MISC)
            .sized(0.25F, 0.25F)
            .clientTrackingRange(4)
            .updateInterval(10)
            .build("food_egg"));

    /** Her shell without the flippers. A bit higher than that, to know when the water carries her. */
    public static final RegistrySupplier<EntityType<ArchelonEntity>> ARCHELON = ENTITY_TYPES.register(
        "archelon", () -> EntityType.Builder.of(ArchelonEntity::new, MobCategory.CREATURE)
            .sized(4.6F, 3.2F)
            .eyeHeight(1.3F)
            .nameTagOffset(4.2F)
            .clientTrackingRange(10)
            .build("archelon"));

    /** By name, see {@link SimpleAnimals}. */
    private static final Map<String, RegistrySupplier<EntityType<SimpleAnimalEntity>>> SIMPLE_ANIMALS = new LinkedHashMap<>();

    static {
        SimpleAnimals.ALL.forEach(animal -> SIMPLE_ANIMALS.put(animal.name(), ENTITY_TYPES.register(animal.name(), () -> EntityType.Builder.of(SimpleAnimalEntity::new, MobCategory.CREATURE)
            .sized(animal.box().width(), animal.box().height())
            .eyeHeight(animal.box().eyes())
            .nameTagOffset(animal.box().name())
            .clientTrackingRange(animal.trackingRange())
            .build(animal.name()))));
    }

    public static RegistrySupplier<EntityType<SimpleAnimalEntity>> of(SimpleAnimal animal) {
        return SIMPLE_ANIMALS.get(animal.name());
    }

    private static final List<RegistrySupplier<? extends EntityType<? extends DinosaurEntity>>> DINOSAURS = Stream.concat(
        Stream.<RegistrySupplier<? extends EntityType<? extends DinosaurEntity>>>of(TYRANNOSAURUS, UTAHRAPTOR, PTERANODON, SPINOSAURUS, MEGALODON, TRICERATOPS, PARASAUROLOPHUS, ANKYLOSAURUS, STEGOSAURUS, ALLOSAURUS, ARGENTAVIS, CHIMERARACHNE, PULMONOSCORPIUS, COMPSOGNATHUS, SMILODON, MAMMOTH, MEGALOCEROS, DEINOSUCHUS, BRACHIOSAURUS, QUETZALCOATLUS, PACHYCEPHALOSAURUS, DOEDICURUS, DODO, ICHTHYOSAURUS, ARCHELON, ELASMOSAURUS, DUNKLEOSTEUS, MOSASAURUS),
        SIMPLE_ANIMALS.values().stream()).toList();

    public static List<RegistrySupplier<? extends EntityType<? extends DinosaurEntity>>> dinosaurs() {
        return DINOSAURS;
    }

    private ModEntityTypes() {
    }

    public static void register() {
        ENTITY_TYPES.register();
        EntityAttributeRegistry.register(TYRANNOSAURUS, TyrannosaurusEntity::createAttributes);
        EntityAttributeRegistry.register(UTAHRAPTOR, UtahraptorEntity::createAttributes);
        EntityAttributeRegistry.register(PTERANODON, PteranodonEntity::createAttributes);
        EntityAttributeRegistry.register(SPINOSAURUS, SpinosaurusEntity::createAttributes);
        EntityAttributeRegistry.register(MEGALODON, MegalodonEntity::createAttributes);
        EntityAttributeRegistry.register(TRICERATOPS, TriceratopsEntity::createAttributes);
        EntityAttributeRegistry.register(PARASAUROLOPHUS, ParasaurolophusEntity::createAttributes);
        EntityAttributeRegistry.register(ANKYLOSAURUS, AnkylosaurusEntity::createAttributes);
        EntityAttributeRegistry.register(STEGOSAURUS, StegosaurusEntity::createAttributes);
        EntityAttributeRegistry.register(ALLOSAURUS, AllosaurusEntity::createAttributes);
        EntityAttributeRegistry.register(ARGENTAVIS, ArgentavisEntity::createAttributes);
        EntityAttributeRegistry.register(CHIMERARACHNE, ChimerarachneEntity::createAttributes);
        EntityAttributeRegistry.register(PULMONOSCORPIUS, PulmonoscorpiusEntity::createAttributes);
        EntityAttributeRegistry.register(COMPSOGNATHUS, CompsognathusEntity::createAttributes);
        EntityAttributeRegistry.register(SMILODON, SmilodonEntity::createAttributes);
        EntityAttributeRegistry.register(MAMMOTH, MammothEntity::createAttributes);
        EntityAttributeRegistry.register(MEGALOCEROS, MegalocerosEntity::createAttributes);
        EntityAttributeRegistry.register(DEINOSUCHUS, DeinosuchusEntity::createAttributes);
        EntityAttributeRegistry.register(BRACHIOSAURUS, BrachiosaurusEntity::createAttributes);
        EntityAttributeRegistry.register(QUETZALCOATLUS, QuetzalcoatlusEntity::createAttributes);
        EntityAttributeRegistry.register(PACHYCEPHALOSAURUS, PachycephalosaurusEntity::createAttributes);
        EntityAttributeRegistry.register(DOEDICURUS, DoedicurusEntity::createAttributes);
        EntityAttributeRegistry.register(DODO, DodoEntity::createAttributes);
        EntityAttributeRegistry.register(ICHTHYOSAURUS, IchthyosaurusEntity::createAttributes);
        EntityAttributeRegistry.register(ARCHELON, ArchelonEntity::createAttributes);
        EntityAttributeRegistry.register(ELASMOSAURUS, ElasmosaurusEntity::createAttributes);
        EntityAttributeRegistry.register(DUNKLEOSTEUS, DunkleosteusEntity::createAttributes);
        EntityAttributeRegistry.register(MOSASAURUS, MosasaurusEntity::createAttributes);
        SimpleAnimals.ALL.forEach(animal -> EntityAttributeRegistry.register(of(animal), animal::attributes));
    }
}
