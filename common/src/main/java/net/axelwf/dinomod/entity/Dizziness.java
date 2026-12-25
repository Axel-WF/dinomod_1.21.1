package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.registry.ModEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** After a blow to the head: hardly gets anywhere, staggers from side to side, and sees stars. Whoever runs into a wall himself plays {@link DinosaurAction#DAZED}. */
public final class Dizziness extends MobEffect {
    private static final double SPEED_LOSS = 0.65;
    private static final double JUMP_LOSS = 0.5;
    /** The view of a player takes a moment to start turning. */
    private static final int VIEW_TICKS = 60;
    /** Blocks per tick to the side, and ticks from one side to the other and back. */
    private static final double STAGGER = 0.05;
    private static final double STAGGER_TICKS = 24.0;
    private static final int STARS_INTERVAL = 3;
    private static final int STARS = 3;
    private static final double STARS_TURN = 0.45;

    public Dizziness() {
        super(MobEffectCategory.HARMFUL, 0xF2D65A);
        ResourceLocation id = DinoMod.id("effect.dizzy");
        addAttributeModifier(Attributes.MOVEMENT_SPEED, id, -SPEED_LOSS, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.JUMP_STRENGTH, id, -JUMP_LOSS, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    static void daze(LivingEntity target, int ticks, LivingEntity attacker) {
        target.addEffect(new MobEffectInstance(ModEffects.dizzy(), ticks, 0, false, false, true), attacker);
        if (target instanceof Player) {
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, ticks + VIEW_TICKS, 0, false, false, false), attacker);
        } else if (target instanceof DinosaurEntity dinosaur) {
            dinosaur.flinch();
        }
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!(entity.level() instanceof ServerLevel level) || !entity.isAlive()) {
            return true;
        }
        if (entity instanceof Mob mob && mob.onGround() && !mob.isVehicle()) {
            Vec3 side = Vec3.directionFromRotation(0.0F, mob.yBodyRot + 90.0F).scale(STAGGER * Math.sin(entity.tickCount * Math.TAU / STAGGER_TICKS));
            mob.setDeltaMovement(mob.getDeltaMovement().add(side));
        }
        if (entity.tickCount % STARS_INTERVAL == 0) {
            Vec3 head = entity.getEyePosition();
            double radius = 0.3 + entity.getBbWidth() / 2.0;
            for (int i = 0; i < STARS; i++) {
                double angle = entity.tickCount * STARS_TURN + i * Math.TAU / STARS;
                level.sendParticles(ParticleTypes.WAX_ON, head.x + Math.cos(angle) * radius, head.y + 0.35 + entity.getBbHeight() * 0.1, head.z + Math.sin(angle) * radius, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
        return true;
    }
}
