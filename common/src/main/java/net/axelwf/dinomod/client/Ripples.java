package net.axelwf.dinomod.client;

import dev.architectury.event.events.client.ClientTickEvent;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import java.util.Set;
import net.axelwf.dinomod.client.particle.RippleParticle;
import net.axelwf.dinomod.client.particle.SprayParticle;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * What small swimmers right under the surface do to it: rings, and drops when one jumps out or falls back in. From above the water hides nearly all of
 * them, but that shows where a shoal is.
 */
final class Ripples {
    /** How far its middle may be under the surface, in blocks. */
    private static final double DEEPEST = 1.8;
    /** On average so many ticks from one ring of the same animal to the next. */
    private static final int PAUSE = 14;
    private static final float DROP_CHANCE = 0.25F;
    private static final int FEW_DROPS = 3;
    private static final int SPLASH_DROPS = 12;
    private static final double SEEN = 48.0;
    private static final double ABOVE_WATER = 0.02;

    /** Those that are in the air right now. */
    private static final Set<DinosaurEntity> JUMPING = new ReferenceOpenHashSet<>();

    private Ripples() {
    }

    static void register() {
        ClientTickEvent.CLIENT_LEVEL_POST.register(Ripples::tick);
    }

    private static void tick(ClientLevel level) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.isPaused() || minecraft.getCameraEntity() == null || minecraft.options.particles().get() == ParticleStatus.MINIMAL) {
            return;
        }
        JUMPING.removeIf(dinosaur -> dinosaur.isRemoved() || dinosaur.level() != level);
        for (DinosaurEntity dinosaur : ((DinosaurTracker) level).dinomod$dinosaurs()) {
            if (dinosaur.isSmallSwimmer() && dinosaur.isDiving()) {
                boolean splashes = dinosaur.isInWater() ? JUMPING.remove(dinosaur) : JUMPING.add(dinosaur);
                if ((splashes || level.random.nextInt(PAUSE) == 0) && dinosaur.distanceToSqr(minecraft.getCameraEntity()) < Mth.square(SEEN)) {
                    stir(minecraft, level, dinosaur.diving().center(), splashes);
                }
            }
        }
    }

    private static void stir(Minecraft minecraft, ClientLevel level, Vec3 middle, boolean splashes) {
        double surface = surface(level, middle, DEEPEST, DEEPEST);
        if (surface == Double.NEGATIVE_INFINITY) {
            return;
        }
        RandomSource random = level.random;
        minecraft.particleEngine.add(new RippleParticle(level, middle.x, surface, middle.z));
        int drops = splashes ? SPLASH_DROPS : random.nextFloat() < DROP_CHANCE ? FEW_DROPS : 0;
        for (int i = 0; i < drops; i++) {
            minecraft.particleEngine.add(new SprayParticle(level, middle.x + random.nextGaussian() * 0.12, surface, middle.z + random.nextGaussian() * 0.12,
                random.nextGaussian() * 0.04, 0.12 + 0.12 * random.nextDouble(), random.nextGaussian() * 0.04));
        }
    }

    /** The height of the water with air on top, at most so many blocks above or below this place, or the lowest number there is. */
    static double surface(ClientLevel level, Vec3 middle, double above, double below) {
        BlockPos pos = BlockPos.containing(middle.x, middle.y + above, middle.z);
        while (level.getBlockState(pos).isAir() && pos.getY() > middle.y - below) {
            pos = pos.below();
            if (level.getFluidState(pos).is(FluidTags.WATER)) {
                return pos.getY() + level.getFluidState(pos).getHeight(level, pos) + ABOVE_WATER;
            }
        }
        return Double.NEGATIVE_INFINITY;
    }
}
