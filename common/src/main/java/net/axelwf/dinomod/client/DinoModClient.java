package net.axelwf.dinomod.client;

import dev.architectury.registry.client.level.entity.EntityRendererRegistry;
import net.axelwf.dinomod.client.renderer.DinosaurRenderer;
import net.axelwf.dinomod.client.renderer.TranquilizerArrowRenderer;
import net.axelwf.dinomod.entity.TyrannosaurusEntity;
import net.axelwf.dinomod.registry.ModEntityTypes;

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
        EntityRendererRegistry.register(ModEntityTypes.TRANQUILIZER_ARROW, TranquilizerArrowRenderer::new);
    }
}
