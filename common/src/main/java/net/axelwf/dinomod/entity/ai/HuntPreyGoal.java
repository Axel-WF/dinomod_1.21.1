package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Noticing;
import net.axelwf.dinomod.entity.Stat;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;

/** Hunts animals and other dinosaurs while it is hungry, also those that belong to somebody. Leaves alone what is too strong for it and its pack. */
public final class HuntPreyGoal extends PreyGoal {
    /** On average, in ticks. */
    private static final int LOOK_INTERVAL = 40;
    private static final double DISTANCE = 32.0;
    /** How long it keeps hunting what it lost sight of. */
    private static final int MEMORY_TICKS = 200;
    /** How much health prey may have for each point of its own and its pack's. */
    private static final float PREY_STRENGTH = 0.8F;
    /** The same for dinosaurs that fight back. A half-grown Triceratops already kills a Tyrannosaurus. */
    private static final float FIGHTER_STRENGTH = 0.33F;
    /** Whoever has more health than this, without any points, does not run after insects. */
    private static final float SMALL = 20.0F;

    /** Its own and its pack's, added up before each look. */
    private float strength;

    public HuntPreyGoal(DinosaurEntity dinosaur) {
        super(dinosaur, LOOK_INTERVAL, true);
        setUnseenMemoryTicks(MEMORY_TICKS);
    }

    @Override
    public boolean canUse() {
        if (!isLooking()) {
            return false;
        }
        strength = strength(dinosaur);
        return super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return isLooking() && super.canContinueToUse();
    }

    /** Not while a body lies around, or it would kill one after the other and never eat, and not while it guards its nest. */
    private boolean isLooking() {
        return dinosaur.isWildHunter() && dinosaur.food().isHunting() && !dinosaur.nesting().isGuard() && dinosaur.food().findBody() == null;
    }

    /** Once the hunt is on, prey has to get much farther away to escape. */
    @Override
    protected double getFollowDistance() {
        return mob.getTarget() == null ? DISTANCE : super.getFollowDistance();
    }

    @Override
    protected boolean isPrey(LivingEntity target) {
        if (!(target instanceof Animal) || target instanceof Enemy || target.getType() == dinosaur.getType() || !dinosaur.canHuntIn(target) || dinosaur.food().spurns(target) || Noticing.slipsPast(dinosaur, target, DISTANCE)) {
            return false;
        }
        if (target instanceof DinosaurEntity other) {
            return (!other.species().isTiny() || dinosaur.getAttributeBaseValue(Attributes.MAX_HEALTH) <= SMALL) && strength(other) <= strength * (other.defendsMates() ? FIGHTER_STRENGTH : PREY_STRENGTH);
        }
        return !isPet(target) && target.getMaxHealth() <= strength * PREY_STRENGTH;
    }

    /** Dogs, cats and horses. */
    private static boolean isPet(LivingEntity target) {
        return target instanceof OwnableEntity pet && pet.getOwnerUUID() != null;
    }

    /** What this one, and everyone who would fight at its side, can take. Whoever bites harder than others of its species is worth as much as one with more health. */
    private static float strength(DinosaurEntity dinosaur) {
        float strength = ownStrength(dinosaur);
        if (dinosaur.defendsMates()) {
            for (DinosaurEntity mate : dinosaur.pack().mates(Pack.CALL_DISTANCE)) {
                strength += ownStrength(mate);
            }
        }
        return strength;
    }

    private static float ownStrength(DinosaurEntity dinosaur) {
        return dinosaur.getMaxHealth() * dinosaur.levels().factor(Stat.ATTACK);
    }
}
