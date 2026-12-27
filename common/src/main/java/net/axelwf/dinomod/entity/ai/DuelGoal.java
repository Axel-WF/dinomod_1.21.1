package net.axelwf.dinomod.entity.ai;

import java.util.Comparator;
import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Duel;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/**
 * Grown wild rivals who meet in deep water fight a {@link Duel}, but not every time. Who is a rival is in the entity type tag
 * {@code dinomod:<species>_rivals}. A tame one without a rider fights like that as well once it goes for one of them, or one of them for it. Both have
 * this goal, before the one for hunting. One of them starts it, and the other one joins in.
 */
public final class DuelGoal extends Goal {
    private static final int LOOK_INTERVAL = 40;
    /** How close they have to be, in blocks, and how much water there has to be in between. */
    private static final double DISTANCE = 48.0;
    private static final int DEPTH = 12;
    /** How often it comes to a duel when two of them meet, and how long they leave everybody of that kind alone after that, in ticks. */
    private static final float CHANCE = 0.4F;
    private static final int PEACE_TICKS = 24000;
    /** A wild one with less than this share of its health does not start any. */
    private static final float HEALTHY = 0.75F;

    private final DinosaurEntity dinosaur;
    private @Nullable Duel duel;
    private int nextLook;

    public DuelGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        duel = dinosaur.pack().duel();
        if (duel != null) {
            return true;
        }
        if (dinosaur.getTarget() instanceof DinosaurEntity target && dinosaur.isRival(target) && isAble(dinosaur) && isAble(target) && target.closerThan(dinosaur, DISTANCE)) {
            begin(target);
            return true;
        }
        if (dinosaur.tickCount < nextLook || !isWilling(dinosaur)) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        DinosaurEntity rival = ((DinosaurTracker) dinosaur.level()).dinomod$dinosaurs().stream().filter(other -> dinosaur.isRival(other) && other.closerThan(dinosaur, DISTANCE) && isWilling(other))
            .min(Comparator.comparingDouble(dinosaur::distanceToSqr)).orElse(null);
        if (rival == null || !isDeep(rival)) {
            return false;
        }
        if (dinosaur.getRandom().nextFloat() >= CHANCE) {
            // They let each other pass this time.
            makePeace(dinosaur);
            makePeace(rival);
            return false;
        }
        begin(rival);
        return true;
    }

    private void begin(DinosaurEntity rival) {
        duel = new Duel(dinosaur, rival);
        dinosaur.pack().setDuel(duel);
        rival.pack().setDuel(duel);
        forgetOthers(dinosaur, rival);
        forgetOthers(rival, dinosaur);
        dinosaur.stopIdling();
        rival.stopIdling();
        dinosaur.perform(DinosaurAction.ROAR);
    }

    private static void forgetOthers(DinosaurEntity dinosaur, DinosaurEntity rival) {
        if (!dinosaur.isTame() && dinosaur.getTarget() != rival) {
            dinosaur.setTarget(null);
        }
    }

    private static boolean isAble(DinosaurEntity dinosaur) {
        return dinosaur.duelStyle() != null && dinosaur.pack().duel() == null && dinosaur.isAlive() && dinosaur.growth().isAdult() && dinosaur.isDiving() && !dinosaur.isKnockedOut() && dinosaur.threat() == null && dinosaur.riding().rider() == null;
    }

    private static boolean isWilling(DinosaurEntity dinosaur) {
        return isAble(dinosaur) && dinosaur.isWildHunter() && dinosaur.getTarget() == null && !dinosaur.isActing() && dinosaur.tickCount >= dinosaur.pack().peaceUntil()
            && dinosaur.getHealth() >= dinosaur.getMaxHealth() * HEALTHY;
    }

    private static void makePeace(DinosaurEntity dinosaur) {
        dinosaur.pack().keepPeace(dinosaur.tickCount + PEACE_TICKS);
    }

    private boolean isDeep(DinosaurEntity rival) {
        BlockPos middle = BlockPos.containing(dinosaur.position().add(rival.position()).scale(0.5));
        return dinosaur.level().hasChunkAt(middle)
            && dinosaur.level().getHeight(Heightmap.Types.WORLD_SURFACE, middle.getX(), middle.getZ()) - dinosaur.level().getHeight(Heightmap.Types.OCEAN_FLOOR, middle.getX(), middle.getZ()) >= DEPTH;
    }

    @Override
    public boolean canContinueToUse() {
        return duel != null && dinosaur.pack().duel() == duel && !duel.isOver();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (duel != null) {
            duel.tick(dinosaur);
        }
    }

    @Override
    public void stop() {
        if (duel == null) {
            return;
        }
        DinosaurEntity rival = duel.rivalOf(dinosaur);
        dinosaur.pack().setDuel(null);
        rival.pack().setDuel(null);
        makePeace(dinosaur);
        dinosaur.stopIdling();
        if (dinosaur.getTarget() == rival) {
            dinosaur.setTarget(null);
        }
        if (dinosaur.isAlive() && duel.isBeaten(dinosaur)) {
            dinosaur.fleeFrom(rival);
        } else if (dinosaur.isAlive() && (!rival.isAlive() || duel.isBeaten(rival))) {
            dinosaur.perform(DinosaurAction.ROAR);
        }
        duel = null;
    }
}
