package net.axelwf.dinomod.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.Bleeding;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class ModEffects {
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(DinoMod.MOD_ID, Registries.MOB_EFFECT);

    private static final RegistrySupplier<MobEffect> PINNED = EFFECTS.register("pinned", () -> {
        ResourceLocation id = DinoMod.id("effect.pinned");
        return new MobEffect(MobEffectCategory.HARMFUL, 0x7A2A20) { }
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, id, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.JUMP_STRENGTH, id, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, id, 1.0, AttributeModifier.Operation.ADD_VALUE);
    });

    private static final RegistrySupplier<MobEffect> WARY = EFFECTS.register("wary",
        () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xD8CB9E) { });

    private static final RegistrySupplier<MobEffect> BLEEDING = EFFECTS.register("bleeding", Bleeding::new);

    private ModEffects() {
    }

    public static void register() {
        EFFECTS.register();
    }

    /** Held down by a dinosaur: cannot walk, jump or be pushed around, but can still fight. Ends by itself. */
    public static Holder<MobEffect> pinned() {
        return holder(PINNED);
    }

    /** Was held down a moment ago, and will not fall for it again yet. */
    public static Holder<MobEffect> wary() {
        return holder(WARY);
    }

    /** Loses health every second. The amplifier counts the wounds. */
    public static Holder<MobEffect> bleeding() {
        return holder(BLEEDING);
    }

    /** Entities look their effects up by the registry's own holder, which the supplier is not equal to. */
    private static Holder<MobEffect> holder(RegistrySupplier<MobEffect> effect) {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect.get());
    }
}
