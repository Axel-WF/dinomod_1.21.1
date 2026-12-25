package net.axelwf.dinomod.entity.ai;

import java.util.Comparator;
import java.util.EnumSet;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.GrowthStage;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import org.jetbrains.annotations.Nullable;

/**
 * Two of about the same strength that want the same place fight when they meet. Who is a rival is in the entity type tag
 * {@code dinomod:<species>_rivals}. The one that is badly hurt runs, and the other one lets it go. Neither looks for the other from far away.
 */
public final class RivalGoal extends TargetGoal {
    private static final int LOOK_INTERVAL = 20;
    /** How much further away a rival gets out of the fight than into it. */
    private static final double LEASH = 1.8;
    /** Share of its health with which it has had enough. */
    private static final float BEATEN = 0.25F;
    /** How long it leaves rivals alone after a fight. */
    private static final int PEACE_TICKS = 2400;

    private final DinosaurEntity dinosaur;
    private final TagKey<EntityType<?>> rivals;
    private final double distance;
    private @Nullable DinosaurEntity rival;
    private int nextLook;

    /** @param distance how close they have to be, in blocks */
    public RivalGoal(DinosaurEntity dinosaur, double distance) {
        super(dinosaur, true);
        this.dinosaur = dinosaur;
        this.distance = distance;
        this.rivals = TagKey.create(Registries.ENTITY_TYPE, DinoMod.id(BuiltInRegistries.ENTITY_TYPE.getKey(dinosaur.getType()).getPath() + "_rivals"));
        setFlags(EnumSet.of(Flag.TARGET));
    }

    private static boolean isBeaten(DinosaurEntity dinosaur) {
        return dinosaur.getHealth() < dinosaur.getMaxHealth() * BEATEN;
    }

    private static boolean fights(DinosaurEntity dinosaur) {
        return dinosaur.isAlive() && !dinosaur.isTame() && !dinosaur.isKnockedOut() && dinosaur.threat() == null && dinosaur.growth().hasReached(GrowthStage.ADOLESCENT) && !isBeaten(dinosaur);
    }

    @Override
    public boolean canUse() {
        if (dinosaur.tickCount < nextLook || !fights(dinosaur) || dinosaur.isVehicle()) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        rival = ((DinosaurTracker) dinosaur.level()).dinomod$dinosaurs().stream()
            .filter(other -> other.getType().is(rivals) && other.closerThan(dinosaur, distance) && fights(other) && dinosaur.canAttack(other) && dinosaur.getSensing().hasLineOfSight(other))
            .min(Comparator.comparingDouble(dinosaur::distanceToSqr)).orElse(null);
        return rival != null;
    }

    @Override
    public boolean canContinueToUse() {
        return rival != null && fights(dinosaur) && fights(rival) && rival.closerThan(dinosaur, distance * LEASH) && dinosaur.canAttack(rival);
    }

    @Override
    public void start() {
        dinosaur.setTarget(rival);
        super.start();
    }

    @Override
    public void stop() {
        super.stop();
        nextLook = dinosaur.tickCount + PEACE_TICKS;
        if (rival != null && isBeaten(dinosaur) && dinosaur.isAlive() && !dinosaur.isTame()) {
            dinosaur.fleeFrom(rival);
        } else if (dinosaur.getLastHurtByMob() == rival) {
            // Or it would start all over again because of the last bite.
            dinosaur.setLastHurtByMob(null);
        }
        rival = null;
    }
}
