package net.axelwf.dinomod.registry;

import dev.architectury.registry.level.entity.EntityAttributeRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.TyrannosaurusEntity;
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

    private ModEntityTypes() {
    }

    public static void register() {
        ENTITY_TYPES.register();
        EntityAttributeRegistry.register(TYRANNOSAURUS, TyrannosaurusEntity::createAttributes);
    }
}
