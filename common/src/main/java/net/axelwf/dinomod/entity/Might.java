package net.axelwf.dinomod.entity;

import java.util.List;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.config.DinoModConfig;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;

/** What the config makes of its health and damage. That can change at any time: when it is tamed, and when the config is loaded again. */
final class Might {
    private static final ResourceLocation MODIFIER = DinoMod.id("config");

    private final DinosaurEntity dinosaur;

    Might(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Runs on the server. It stays as hurt as it was. */
    void tick() {
        if (!dinosaur.isAlive()) {
            return;
        }
        DinoModConfig.Fighting fighting = DinoModConfig.get().fighting();
        multiply(Attributes.ATTACK_DAMAGE, fighting.damage(dinosaur.isTame()));
        float health = dinosaur.getHealth() / dinosaur.getMaxHealth();
        if (multiply(Attributes.MAX_HEALTH, fighting.health(dinosaur.isTame()))) {
            dinosaur.setHealth(health * dinosaur.getMaxHealth());
        }
    }

    /** What a hit of an adult is multiplied with. Its bite does not need this, that goes by {@link Attributes#ATTACK_DAMAGE}. */
    float damage() {
        return dinosaur.strength() * dinosaur.levels().factor(Stat.ATTACK) * DinoModConfig.get().fighting().damage(dinosaur.isTame());
    }

    /** The most health it would have without the config and its points. That says how big it is. */
    float naturalHealth() {
        return (float) dinosaur.getAttributeBaseValue(Attributes.MAX_HEALTH) * dinosaur.strength();
    }

    /** A save brings back the health and damage its species had back then. This gives it those of today. */
    @SuppressWarnings("unchecked")
    void renew() {
        AttributeSupplier species = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) dinosaur.getType());
        for (Holder<Attribute> attribute : List.of(Attributes.MAX_HEALTH, Attributes.ATTACK_DAMAGE)) {
            dinosaur.getAttribute(attribute).setBaseValue(species.getBaseValue(attribute));
        }
    }

    /** Returns whether that changed anything. */
    private boolean multiply(Holder<Attribute> attribute, float factor) {
        AttributeInstance instance = dinosaur.getAttribute(attribute);
        if (instance == null) {
            return false;
        }
        AttributeModifier modifier = instance.getModifier(MODIFIER);
        double amount = factor - 1.0;
        if (amount == (modifier == null ? 0.0 : modifier.amount())) {
            return false;
        }
        instance.removeModifier(MODIFIER);
        if (amount != 0.0) {
            // Saved, because its health is loaded before the first tick and would be cut off at the normal maximum.
            instance.addPermanentModifier(new AttributeModifier(MODIFIER, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        return true;
    }
}
