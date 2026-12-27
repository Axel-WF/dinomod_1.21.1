package net.axelwf.dinomod.client;

import dev.architectury.event.events.client.ClientTickEvent;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.Map;
import net.axelwf.dinomod.client.particle.FoamParticle;
import net.axelwf.dinomod.client.particle.RippleParticle;
import net.axelwf.dinomod.client.particle.SprayParticle;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The water that big swimmers throw up when they leap out of the sea, and above all when they dive back in: a column of spray, foam and rings, as big as the
 * animal and its speed. The small ones have {@link Ripples}.
 */
final class Splashes {
    private static final double SEEN = 96.0;
    /** Coming up faster than this it leaves the water, and falling slower than the other nobody hears or sees much, in blocks per tick. */
    private static final double LEAVING = 0.26;
    private static final double FALLING = 0.15;
    /** How far above the water a leap is looked for, in blocks. */
    private static final double HIGHEST = 16.0;
    /** Pieces of the column and single drops in each step, while the body slides through the surface. */
    private static final int[] PIECES = {4, 5, 6, 5, 3};
    private static final int[] DROPS = {1, 2, 2, 1, 1};
    private static final int FOAM = 8;
    private static final int FOAM_STEP = 1;
    /** The second ring follows in this step. */
    private static final int SECOND_RING = 3;
    /** From one step to the next for one as wide as a block, in ticks. A bigger one is longer as well. */
    private static final float STEP = 0.7F;
    /** Share of all that when it leaves the water. */
    private static final float OUTWARDS = 0.6F;
    /** Height of the column for one as wide as a block, in blocks: at least, and more for each block per tick of its speed. */
    private static final double LOWEST = 0.8;
    private static final double HIGHER = 2.4;

    private static final Map<DinosaurEntity, Leap> LEAPS = new Reference2ObjectOpenHashMap<>();

    private Splashes() {
    }

    static void register() {
        ClientTickEvent.CLIENT_LEVEL_POST.register(Splashes::tick);
    }

    private static void tick(ClientLevel level) {
        Minecraft minecraft = Minecraft.getInstance();
        ParticleStatus status = minecraft.options.particles().get();
        if (minecraft.isPaused() || minecraft.getCameraEntity() == null || status == ParticleStatus.MINIMAL) {
            return;
        }
        LEAPS.keySet().removeIf(dinosaur -> dinosaur.isRemoved() || dinosaur.level() != level);
        for (DinosaurEntity dinosaur : ((DinosaurTracker) level).dinomod$dinosaurs()) {
            if (!dinosaur.diving().isAquatic() || dinosaur.isSmallSwimmer()) {
                continue;
            }
            Leap leap = LEAPS.get(dinosaur);
            if (leap == null) {
                if (dinosaur.moved().y < LEAVING || dinosaur.distanceToSqr(minecraft.getCameraEntity()) > Mth.square(SEEN)) {
                    continue;
                }
                Vec3 middle = dinosaur.diving().center();
                double surface = Ripples.surface(level, middle, dinosaur.getBbWidth() / 2.0, HIGHEST);
                if (surface == Double.NEGATIVE_INFINITY) {
                    continue;
                }
                leap = new Leap(level, dinosaur, status == ParticleStatus.DECREASED ? 0.5F : 1.0F);
                leap.start(surface, OUTWARDS);
                LEAPS.put(dinosaur, leap);
            }
            if (leap.tick()) {
                LEAPS.remove(dinosaur);
            }
        }
    }

    /** One leap of one animal, with a splash at each end. */
    private static final class Leap {
        private final ClientLevel level;
        private final DinosaurEntity dinosaur;
        private final float amount;
        private final float size;
        private final int pause;
        private double surface;
        private double height;
        private float share;
        private int age;
        private boolean back;

        Leap(ClientLevel level, DinosaurEntity dinosaur, float amount) {
            this.level = level;
            this.dinosaur = dinosaur;
            this.amount = amount;
            this.size = dinosaur.getBbWidth();
            this.pause = Math.max(Math.round(size * STEP), 1);
        }

        void start(double surface, float share) {
            this.surface = surface;
            this.share = share * amount;
            height = size * (LOWEST + HIGHER * Math.abs(dinosaur.moved().y));
            age = 0;
        }

        /** Returns whether it is over. */
        boolean tick() {
            if (age < PIECES.length * pause) {
                if (age % pause == 0) {
                    Vec3 place = opening();
                    if (place != null) {
                        splash(place, age / pause);
                    }
                }
                age++;
                return false;
            }
            if (back || dinosaur.onGround()) {
                return true;
            }
            if (dinosaur.moved().y > 0.0) {
                return false;
            }
            Vec3 middle = dinosaur.diving().center();
            double below = Ripples.surface(level, middle, dinosaur.getBbWidth(), HIGHEST);
            if (below == Double.NEGATIVE_INFINITY) {
                return true;
            }
            surface = below;
            if (opening() == null) {
                return middle.y < surface;
            }
            if (dinosaur.moved().y > -FALLING) {
                return middle.y < surface;
            }
            back = true;
            start(surface, 1.0F);
            return false;
        }

        /** Where its body goes through the surface right now, or null if it does not. */
        private @Nullable Vec3 opening() {
            double x = 0.0;
            double z = 0.0;
            int parts = 0;
            for (DinosaurPart part : dinosaur.parts()) {
                AABB box = part.getBoundingBox();
                if (box.minY < surface && box.maxY > surface) {
                    x += (box.minX + box.maxX) / 2.0;
                    z += (box.minZ + box.maxZ) / 2.0;
                    parts++;
                }
            }
            return parts == 0 ? null : new Vec3(x / parts, surface, z / parts);
        }

        private void splash(Vec3 place, int step) {
            RandomSource random = level.random;
            if (step == 0 || step == SECOND_RING) {
                add(new RippleParticle(level, place.x, place.y, place.z, size * (step == 0 ? 6.0F : 4.0F)));
            }
            for (int i = 0; i < PIECES[step] + DROPS[step]; i++) {
                if (random.nextFloat() < share) {
                    double angle = random.nextDouble() * Mth.TWO_PI;
                    // The middle of the column is its highest part.
                    double out = random.nextDouble();
                    Vec3 from = place.add(Math.cos(angle) * out * size * 0.6, 0.0, Math.sin(angle) * out * size * 0.6);
                    double share = (1.0 - 0.65 * out) * (0.45 + 0.55 * random.nextDouble());
                    // The higher a piece flies, the thinner it is.
                    add(new SprayParticle(level, from, angle, height * share, (float) (size * (1.2 - 0.6 * share)), i < PIECES[step]));
                }
            }
            for (int i = 0; step == FOAM_STEP && i < FOAM; i++) {
                if (random.nextFloat() < share) {
                    add(new FoamParticle(level, place, (i + random.nextDouble()) * Mth.TWO_PI / FOAM, size));
                }
            }
        }

        private static void add(Particle particle) {
            Minecraft.getInstance().particleEngine.add(particle);
        }
    }
}
