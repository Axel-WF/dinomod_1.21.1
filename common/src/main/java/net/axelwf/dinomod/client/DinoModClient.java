package net.axelwf.dinomod.client;

import dev.architectury.networking.NetworkManager;
import dev.architectury.registry.client.level.entity.EntityRendererRegistry;
import dev.architectury.registry.client.rendering.BlockEntityRendererRegistry;
import dev.architectury.registry.client.rendering.ColorHandlerRegistry;
import dev.architectury.registry.client.rendering.RenderTypeRegistry;
import dev.architectury.registry.item.ItemPropertiesRegistry;
import dev.architectury.registry.menu.MenuRegistry;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.client.compendium.CompendiumClient;
import net.axelwf.dinomod.client.renderer.DinosaurRenderer;
import net.axelwf.dinomod.client.renderer.EggRenderer;
import net.axelwf.dinomod.client.renderer.FallingTreeRenderer;
import net.axelwf.dinomod.client.renderer.HologramProjectorRenderer;
import net.axelwf.dinomod.client.renderer.MetalSkullRenderer;
import net.axelwf.dinomod.client.renderer.NestRenderer;
import net.axelwf.dinomod.client.renderer.Overlay;
import net.axelwf.dinomod.client.renderer.PaddockStationRenderer;
import net.axelwf.dinomod.client.renderer.SkeletonStandRenderer;
import net.axelwf.dinomod.client.renderer.SteelGateRenderer;
import net.axelwf.dinomod.client.renderer.TranquilizerArrowRenderer;
import net.axelwf.dinomod.client.renderer.TurtleNestRenderer;
import net.axelwf.dinomod.client.screen.DinosaurScreen;
import net.axelwf.dinomod.client.screen.HologramScreen;
import net.axelwf.dinomod.client.screen.RosterScreen;
import net.axelwf.dinomod.client.screen.SkeletonStandScreen;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.entity.AllosaurusEntity;
import net.axelwf.dinomod.entity.AnkylosaurusEntity;
import net.axelwf.dinomod.entity.ArchelonEntity;
import net.axelwf.dinomod.entity.ArgentavisEntity;
import net.axelwf.dinomod.entity.BrachiosaurusEntity;
import net.axelwf.dinomod.entity.ChimerarachneEntity;
import net.axelwf.dinomod.entity.CompsognathusEntity;
import net.axelwf.dinomod.entity.DeinosuchusEntity;
import net.axelwf.dinomod.entity.DinosaurColor;
import net.axelwf.dinomod.entity.DodoEntity;
import net.axelwf.dinomod.entity.DoedicurusEntity;
import net.axelwf.dinomod.entity.DunkleosteusEntity;
import net.axelwf.dinomod.entity.ElasmosaurusEntity;
import net.axelwf.dinomod.entity.GrowthStage;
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
import net.axelwf.dinomod.entity.SimpleAnimals;
import net.axelwf.dinomod.entity.SmilodonEntity;
import net.axelwf.dinomod.entity.SpinosaurusEntity;
import net.axelwf.dinomod.entity.StegosaurusEntity;
import net.axelwf.dinomod.entity.TriceratopsEntity;
import net.axelwf.dinomod.entity.TyrannosaurusEntity;
import net.axelwf.dinomod.entity.UtahraptorEntity;
import net.axelwf.dinomod.network.HologramPayload;
import net.axelwf.dinomod.network.RosterViewPayload;
import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.registry.ModEntityTypes;
import net.axelwf.dinomod.registry.ModItems;
import net.axelwf.dinomod.registry.ModMenus;
import net.axelwf.dinomod.roster.RosterMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.util.FastColor;

public final class DinoModClient {
    private static boolean initialized;

    private DinoModClient() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        EntityRendererRegistry.register(ModEntityTypes.TYRANNOSAURUS, context -> new DinosaurRenderer<>(context, TyrannosaurusEntity.SPECIES, 3.5F));
        EntityRendererRegistry.register(ModEntityTypes.UTAHRAPTOR, context -> new DinosaurRenderer<>(context, UtahraptorEntity.SPECIES, 1.5F));
        EntityRendererRegistry.register(ModEntityTypes.PTERANODON, context -> new DinosaurRenderer<>(context, PteranodonEntity.SPECIES, 1.5F));
        EntityRendererRegistry.register(ModEntityTypes.SPINOSAURUS, context -> new DinosaurRenderer<>(context, SpinosaurusEntity.SPECIES, 3.5F));
        EntityRendererRegistry.register(ModEntityTypes.MEGALODON, context -> new DinosaurRenderer<>(context, MegalodonEntity.SPECIES, 3.5F,
            new Overlay("scratches", "", dinosaur -> dinosaur instanceof MegalodonEntity shark && shark.hasScratches()),
            new Overlay("scars", "", dinosaur -> dinosaur instanceof MegalodonEntity shark && shark.hasScars())));
        EntityRendererRegistry.register(ModEntityTypes.ICHTHYOSAURUS, context -> new DinosaurRenderer<>(context, IchthyosaurusEntity.SPECIES, 1.2F));
        EntityRendererRegistry.register(ModEntityTypes.ARCHELON, context -> new DinosaurRenderer<>(context, ArchelonEntity.SPECIES, 2.8F,
            new Overlay("barnacles", "", dinosaur -> dinosaur instanceof ArchelonEntity archelon && archelon.hasBarnacles())));
        EntityRendererRegistry.register(ModEntityTypes.ELASMOSAURUS, context -> new DinosaurRenderer<>(context, ElasmosaurusEntity.SPECIES, 3.0F));
        EntityRendererRegistry.register(ModEntityTypes.DUNKLEOSTEUS, context -> new DinosaurRenderer<>(context, DunkleosteusEntity.SPECIES, 2.0F,
            new Overlay("scars", "", dinosaur -> dinosaur instanceof DunkleosteusEntity fish && fish.hasScars())));
        EntityRendererRegistry.register(ModEntityTypes.MOSASAURUS, context -> new DinosaurRenderer<>(context, MosasaurusEntity.SPECIES, 3.5F,
            new Overlay("scars", "", dinosaur -> dinosaur instanceof MosasaurusEntity king && king.hasScars())));
        EntityRendererRegistry.register(ModEntityTypes.TRICERATOPS, context -> new DinosaurRenderer<>(context, TriceratopsEntity.SPECIES, 3.0F));
        EntityRendererRegistry.register(ModEntityTypes.PARASAUROLOPHUS, context -> new DinosaurRenderer<>(context, ParasaurolophusEntity.SPECIES, 2.0F));
        EntityRendererRegistry.register(ModEntityTypes.ANKYLOSAURUS, context -> new DinosaurRenderer<>(context, AnkylosaurusEntity.SPECIES, 3.0F));
        EntityRendererRegistry.register(ModEntityTypes.STEGOSAURUS, context -> new DinosaurRenderer<>(context, StegosaurusEntity.SPECIES, 2.8F));
        EntityRendererRegistry.register(ModEntityTypes.ALLOSAURUS, context -> new DinosaurRenderer<>(context, AllosaurusEntity.SPECIES, 2.2F));
        EntityRendererRegistry.register(ModEntityTypes.ARGENTAVIS, context -> new DinosaurRenderer<>(context, ArgentavisEntity.SPECIES, 1.6F));
        EntityRendererRegistry.register(ModEntityTypes.CHIMERARACHNE, context -> new DinosaurRenderer<>(context, ChimerarachneEntity.SPECIES, 1.5F));
        EntityRendererRegistry.register(ModEntityTypes.PULMONOSCORPIUS, context -> new DinosaurRenderer<>(context, PulmonoscorpiusEntity.SPECIES, 1.5F));
        EntityRendererRegistry.register(ModEntityTypes.COMPSOGNATHUS, context -> new DinosaurRenderer<>(context, CompsognathusEntity.SPECIES, 0.5F));
        EntityRendererRegistry.register(ModEntityTypes.SMILODON, context -> new DinosaurRenderer<>(context, SmilodonEntity.SPECIES, 1.4F));
        EntityRendererRegistry.register(ModEntityTypes.MAMMOTH, context -> new DinosaurRenderer<>(context, MammothEntity.SPECIES, 3.0F));
        EntityRendererRegistry.register(ModEntityTypes.MEGALOCEROS, context -> new DinosaurRenderer<>(context, MegalocerosEntity.SPECIES, 1.5F,
            new Overlay("calf_spots", "", dinosaur -> dinosaur instanceof MegalocerosEntity calf && calf.hasSpots()),
            new Overlay("velvet", "antler_", dinosaur -> dinosaur.shedding().isGrowing())));
        EntityRendererRegistry.register(ModEntityTypes.DEINOSUCHUS, context -> new DinosaurRenderer<>(context, DeinosuchusEntity.SPECIES, 3.0F));
        EntityRendererRegistry.register(ModEntityTypes.BRACHIOSAURUS, context -> new DinosaurRenderer<>(context, BrachiosaurusEntity.SPECIES, 5.0F));
        EntityRendererRegistry.register(ModEntityTypes.QUETZALCOATLUS, context -> new DinosaurRenderer<>(context, QuetzalcoatlusEntity.SPECIES, 3.0F));
        EntityRendererRegistry.register(ModEntityTypes.PACHYCEPHALOSAURUS, context -> new DinosaurRenderer<>(context, PachycephalosaurusEntity.SPECIES, 1.4F));
        EntityRendererRegistry.register(ModEntityTypes.DOEDICURUS, context -> new DinosaurRenderer<>(context, DoedicurusEntity.SPECIES, 1.4F));
        EntityRendererRegistry.register(ModEntityTypes.DODO, context -> new DinosaurRenderer<>(context, DodoEntity.SPECIES, 0.5F,
            new Overlay("chick", "", dinosaur -> !dinosaur.growth().hasReached(GrowthStage.ADOLESCENT))));
        SimpleAnimals.ALL.forEach(animal -> EntityRendererRegistry.register(ModEntityTypes.of(animal), context -> new DinosaurRenderer<>(context, animal.species(), animal.box().width() * animal.box().scale() * 0.7F, animal.isSmallSwimmer())));
        EntityRendererRegistry.register(ModEntityTypes.FOOD_EGG, ThrownItemRenderer::new);
        EntityRendererRegistry.register(ModEntityTypes.TRANQUILIZER_ARROW, TranquilizerArrowRenderer::new);
        EntityRendererRegistry.register(ModEntityTypes.SILK_BALL, ThrownItemRenderer::new);
        EntityRendererRegistry.register(ModEntityTypes.FALLING_TREE, FallingTreeRenderer::new);
        ModBlocks.CLEAR_GLASS.listen(glass -> RenderTypeRegistry.register(RenderType.translucent(), glass));
        ModBlocks.AQUARIUM_GLASS.listen(glass -> RenderTypeRegistry.register(RenderType.translucent(), glass));
        ModBlocks.AMBER_GLASS.listen(glass -> RenderTypeRegistry.register(RenderType.translucent(), glass));
        ModBlocks.CLEAR_GLASS_PANE.listen(pane -> RenderTypeRegistry.register(RenderType.translucent(), pane));
        ModBlocks.EGG_ENTITY.listen(type -> BlockEntityRendererRegistry.register(type, EggRenderer::new));
        ModBlocks.NEST_ENTITY.listen(type -> BlockEntityRendererRegistry.register(type, NestRenderer::new));
        ModBlocks.TURTLE_TRACK.listen(track -> RenderTypeRegistry.register(RenderType.translucent(), track));
        ModBlocks.TURTLE_NEST_ENTITY.listen(type -> BlockEntityRendererRegistry.register(type, TurtleNestRenderer::new));
        ModBlocks.STEEL_GATE_ENTITY.listen(type -> BlockEntityRendererRegistry.register(type, SteelGateRenderer::new));
        ModBlocks.PADDOCK_STATION_ENTITY.listen(type -> BlockEntityRendererRegistry.register(type, PaddockStationRenderer::new));
        ModBlocks.SKELETON_STAND_ENTITY.listen(type -> BlockEntityRendererRegistry.register(type, SkeletonStandRenderer::new));
        ModBlocks.METAL_SKULL_ENTITY.listen(type -> BlockEntityRendererRegistry.register(type, MetalSkullRenderer::new));
        ModBlocks.HOLOGRAM_PROJECTOR_ENTITY.listen(type -> BlockEntityRendererRegistry.register(type, HologramProjectorRenderer::new));
        ColorHandlerRegistry.registerItemColors((stack, layer) -> {
            DinosaurEgg egg = DinosaurEgg.from(stack);
            return FastColor.ARGB32.opaque(egg == null ? DinosaurColor.CREAM.rgb() : egg.shellColor(layer + 1).rgb());
        }, ModItems.EGG);
        ModItems.EGG.listen(item -> ItemPropertiesRegistry.register(item, DinoMod.id("size"), (stack, level, holder, seed) -> {
            DinosaurEgg egg = DinosaurEgg.from(stack);
            return egg == null ? 0.0F : egg.traits().size().ordinal() / 2.0F;
        }));
        RiderKeys.register();
        HerdKeys.register();
        CompendiumClient.register();
        MountBars.register();
        SpyglassLabel.register();
        StationAim.register();
        CameraShake.register();
        SaddleLight.register();
        Ripples.register();
        Splashes.register();
        NetworkManager.registerReceiver(NetworkManager.s2c(), RosterViewPayload.TYPE, RosterViewPayload.CODEC, (payload, context) -> context.queue(() -> {
            if (context.getPlayer().containerMenu instanceof RosterMenu menu && menu.containerId == payload.menu()) {
                menu.show(payload.view());
            }
        }));
        NetworkManager.registerReceiver(NetworkManager.s2c(), HologramPayload.TYPE, HologramPayload.CODEC, (payload, context) -> context.queue(() -> Minecraft.getInstance().setScreen(new HologramScreen(payload))));
        // NeoForge creates the menu type after this runs, but still in time for screens.
        ModMenus.DINOSAUR.listen(type -> MenuRegistry.registerScreenFactory(type, DinosaurScreen::new));
        ModMenus.ROSTER.listen(type -> MenuRegistry.registerScreenFactory(type, RosterScreen::new));
        ModMenus.SKELETON_STAND.listen(type -> MenuRegistry.registerScreenFactory(type, SkeletonStandScreen::new));
    }
}
