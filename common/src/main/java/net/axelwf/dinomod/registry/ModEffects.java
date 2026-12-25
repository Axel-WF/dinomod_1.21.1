package net.axelwf.dinomod.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.Bleeding;
import net.axelwf.dinomod.entity.Dizziness;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class ModEffects {
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(DinoMod.MOD_ID, Registries.MOB_EFFECT);

    private static final RegistrySupplier<MobEffect> PINNED = EFFECTS.register("pinned", () -> held("pinned"));
    private static final RegistrySupplier<MobEffect> SEIZED = EFFECTS.register("seized", () -> held("seized"));

    private static final RegistrySupplier<MobEffect> WARY = EFFECTS.register("wary",
        () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xD8CB9E) { });

    private static final RegistrySupplier<MobEffect> BLEEDING = EFFECTS.register("bleeding", Bleeding::new);
    private static final RegistrySupplier<MobEffect> VENOM = EFFECTS.register("venom", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x5FD63A) { });

    private static final RegistrySupplier<MobEffect> DIZZY = EFFECTS.register("dizzy", Dizziness::new);

    private ModEffects() {
    }

    private static MobEffect held(String name) {
        ResourceLocation id = DinoMod.id("effect." + name);
        return new MobEffect(MobEffectCategory.HARMFUL, 0x7A2A20) { }
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, id, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.JUMP_STRENGTH, id, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, id, 1.0, AttributeModifier.Operation.ADD_VALUE);
    }

    public static void register() {
        EFFECTS.register();
    }

    /** Whether a dinosaur holds it, lying or standing. */
    public static boolean isHeld(LivingEntity entity) {
        return entity.hasEffect(pinned()) || entity.hasEffect(seized());
    }

    /** Held down by a dinosaur: cannot walk, jump or be pushed around, but can still fight. Ends by itself. */
    public static Holder<MobEffect> pinned() {
        return holder(PINNED);
    }

    /** The same, but it stands. */
    public static Holder<MobEffect> seized() {
        return holder(SEIZED);
    }

    /** Was held a moment ago, and will not fall for it again yet. */
    public static Holder<MobEffect> wary() {
        return holder(WARY);
    }

    /** Loses health every second. The amplifier counts the wounds. */
    public static Holder<MobEffect> bleeding() {
        return holder(BLEEDING);
    }

    /** Does nothing by itself. The amplifier counts the stings, see {@link net.axelwf.dinomod.entity.Venom}. */
    public static Holder<MobEffect> venom() {
        return holder(VENOM);
    }

    /** Was hit on the head, see {@link Dizziness}. */
    public static Holder<MobEffect> dizzy() {
        return holder(DIZZY);
    }

    /** Entities look their effects up by the registry's own holder, which the supplier is not equal to. */
    private static Holder<MobEffect> holder(RegistrySupplier<MobEffect> effect) {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect.get());
    }
}
