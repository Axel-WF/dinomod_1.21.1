package net.axelwf.dinomod.client;

import dev.architectury.registry.client.level.entity.EntityRendererRegistry;
import dev.architectury.registry.menu.MenuRegistry;
import net.axelwf.dinomod.client.renderer.DinosaurRenderer;
import net.axelwf.dinomod.client.renderer.TranquilizerArrowRenderer;
import net.axelwf.dinomod.client.screen.DinosaurScreen;
import net.axelwf.dinomod.entity.AnkylosaurusEntity;
import net.axelwf.dinomod.entity.MegalodonEntity;
import net.axelwf.dinomod.entity.ParasaurolophusEntity;
import net.axelwf.dinomod.entity.PteranodonEntity;
import net.axelwf.dinomod.entity.SpinosaurusEntity;
import net.axelwf.dinomod.entity.TriceratopsEntity;
import net.axelwf.dinomod.entity.TyrannosaurusEntity;
import net.axelwf.dinomod.entity.UtahraptorEntity;
import net.axelwf.dinomod.registry.ModEntityTypes;
import net.axelwf.dinomod.registry.ModMenus;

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
        EntityRendererRegistry.register(ModEntityTypes.MEGALODON, context -> new DinosaurRenderer<>(context, MegalodonEntity.SPECIES, 3.5F));
        EntityRendererRegistry.register(ModEntityTypes.TRICERATOPS, context -> new DinosaurRenderer<>(context, TriceratopsEntity.SPECIES, 3.0F));
        EntityRendererRegistry.register(ModEntityTypes.PARASAUROLOPHUS, context -> new DinosaurRenderer<>(context, ParasaurolophusEntity.SPECIES, 2.0F));
        EntityRendererRegistry.register(ModEntityTypes.ANKYLOSAURUS, context -> new DinosaurRenderer<>(context, AnkylosaurusEntity.SPECIES, 3.0F));
        EntityRendererRegistry.register(ModEntityTypes.TRANQUILIZER_ARROW, TranquilizerArrowRenderer::new);
        RiderKeys.register();
        MountBars.register();
        // NeoForge creates the menu type after this runs, but still in time for screens.
        ModMenus.DINOSAUR.listen(type -> MenuRegistry.registerScreenFactory(type, DinosaurScreen::new));
    }
}
