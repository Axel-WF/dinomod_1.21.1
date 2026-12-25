package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.registry.ModEffects;
import net.axelwf.dinomod.registry.ModTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * What a sting leaves in the blood. Dinosaurs get closer to passing out. Everybody else, players above all, only gets slower and weaker
 * with every further one, and never passes out. Vanilla's effects do that, and milk helps.
 */
public final class Venom {
    private static final int DURATION = 300;
    /** Amplifiers of slowness, for the first, the second and every further sting. */
    private static final int[] SLOWNESS = {0, 2, 2};
    private static final int LAST_STAGE = SLOWNESS.length - 1;

    private Venom() {
    }

    /** Whether it does anything to this one. */
    public static boolean harms(LivingEntity target) {
        return !target.getType().is(ModTags.BLOODLESS);
    }

    /** @param dose torpor, for dinosaurs. Where the needle went in is already in that */
    static void inject(LivingEntity target, LivingEntity attacker, float dose) {
        if (!target.isAlive() || !harms(target)) {
            return;
        }
        if (target instanceof DinosaurEntity dinosaur) {
            dinosaur.torpor().add(dose);
            return;
        }
        // Potions and silk make weak and slow as well, so an effect of its own counts the stings.
        MobEffectInstance venom = target.getEffect(ModEffects.venom());
        int stage = venom == null ? 0 : Math.min(venom.getAmplifier() + 1, LAST_STAGE);
        target.addEffect(new MobEffectInstance(ModEffects.venom(), DURATION, stage), attacker);
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, DURATION), attacker);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DURATION, SLOWNESS[stage]), attacker);
        if (stage == LAST_STAGE) {
            target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, DURATION), attacker);
        }
    }
}
