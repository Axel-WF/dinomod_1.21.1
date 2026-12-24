package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.registry.ModEffects;
import net.axelwf.dinomod.registry.ModTags;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;

/** A wound that keeps bleeding for a while. Every further one makes it worse. */
public final class Bleeding extends MobEffect {
    private static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, DinoMod.id("bleeding"));
    private static final int DURATION = 200;
    private static final int INTERVAL = 20;
    private static final int MOST_WOUNDS = 3;
    private static final int DROPS = 5;

    public Bleeding() {
        super(MobEffectCategory.HARMFUL, 0x8E1414);
    }

    /** Opens this many more wounds, and all of them bleed for the full time again. */
    static void wound(LivingEntity target, LivingEntity attacker, int more) {
        if (!target.isAlive() || target.getType().is(ModTags.BLOODLESS)) {
            return;
        }
        MobEffectInstance current = target.getEffect(ModEffects.bleeding());
        int wounds = Math.min((current == null ? 0 : current.getAmplifier() + 1) + more, MOST_WOUNDS);
        target.addEffect(new MobEffectInstance(ModEffects.bleeding(), DURATION, wounds - 1), attacker);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % INTERVAL == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!entity.isAlive()) {
            return false;
        }
        if (entity.level() instanceof ServerLevel level) {
            entity.hurt(new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE)), amplifier + 1.0F);
            double spread = entity.getBbWidth() / 4.0;
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()), entity.getX(), entity.getY(0.4), entity.getZ(),
                DROPS * (amplifier + 1), spread, entity.getBbHeight() / 8.0, spread, 0.0);
        }
        return true;
    }
}
