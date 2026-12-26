package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.herd.Herd;
import net.axelwf.dinomod.herd.HerdOrder.Mood;
import net.axelwf.dinomod.herd.Herds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** One dinosaur's part in the {@link Herd} of its owner. Only known on the server. */
public final class Herding {
    private static final int CHECK_INTERVAL = 20;
    /** This much further away than it should be it is lost, in blocks. */
    private static final double LOST = 12.0;
    /** How long it tries to get back by itself, in checks. */
    private static final int PATIENCE = 10;
    /** So long after its owner was hurt it counts as a fight, in ticks. */
    private static final int FIGHT_TICKS = 100;
    private static final String HOME_BOUND_TAG = "HomeBound";

    private final DinosaurEntity dinosaur;
    private final Company company;
    private @Nullable Herd herd;
    /** What it was told to attack. */
    private @Nullable LivingEntity target;
    private boolean homeBound;
    /** What it does in a moment, and in which of its ticks. */
    private @Nullable Runnable order;
    private int orderAt;
    /** For how many checks it has been lost. */
    private int lost;

    public Herding(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        this.company = new Company(dinosaur);
    }

    public boolean isMember() {
        return herd != null;
    }

    /** Looks up whether it is in one. */
    public void refresh() {
        Herd before = herd;
        Herd owners = dinosaur.isTame() && dinosaur.getOwnerUUID() != null && dinosaur.getServer() != null ? Herds.of(dinosaur.getServer()).herd(dinosaur.getOwnerUUID()) : null;
        herd = owners != null && owners.contains(dinosaur.getUUID()) ? owners : null;
        if (herd == null) {
            // Those without a herd are told whom to attack as well.
            target = before == null ? target : null;
            homeBound = false;
            lost = 0;
        }
    }

    public void leave() {
        if (herd != null) {
            herd.remove(dinosaur.getUUID());
            refresh();
        }
    }

    /** Runs on the server. */
    public void tick() {
        if (order != null && dinosaur.tickCount >= orderAt) {
            Runnable now = order;
            order = null;
            now.run();
        }
        if (target != null && !target.isAlive()) {
            target = null;
        }
        if ((dinosaur.tickCount + dinosaur.getId()) % CHECK_INTERVAL != 0) {
            return;
        }
        refresh();
        if (herd != null) {
            herd.update(dinosaur);
            keepTogether();
        }
    }

    // ---- orders

    /** Does this so many ticks later, unless it is told something else until then. */
    public void soon(int ticks, Runnable order) {
        this.order = order;
        orderAt = dinosaur.tickCount + ticks;
    }

    public void forgetOrder() {
        order = null;
    }

    public void attack(LivingEntity target) {
        this.target = target;
    }

    /** The same, but if it was told to stay it comes back afterwards. One that wanders does that anyway. */
    public void attackAndReturn(LivingEntity target) {
        dinosaur.residing().leavePost();
        attack(target);
    }

    public void stopFighting() {
        target = null;
        dinosaur.setTarget(null);
    }

    public void follow() {
        stopFighting();
        homeBound = false;
        dinosaur.setOrderedToSit(false);
    }

    public void stay() {
        stopFighting();
        homeBound = false;
        dinosaur.setOrderedToSit(true);
        dinosaur.getNavigation().stop();
    }

    public void wander() {
        stopFighting();
        homeBound = false;
        dinosaur.residing().wander();
    }

    public void goHome() {
        stopFighting();
        homeBound = !dinosaur.diving().isAquatic();
        dinosaur.setOrderedToSit(!homeBound);
    }

    /** Whether it is on its way there. */
    public boolean isHomeBound() {
        return homeBound;
    }

    /** Null when there is none, or not in this dimension. */
    @Nullable BlockPos home() {
        GlobalPos home = herd == null ? null : herd.home();
        return home != null && home.dimension() == dinosaur.level().dimension() ? home.pos() : null;
    }

    /** What it was told to attack, or null. */
    @Nullable LivingEntity target() {
        return target;
    }

    void forgetTarget() {
        target = null;
    }

    /** Whether it may fight this one. */
    public boolean allows(LivingEntity enemy) {
        return herd == null || herd.mood() != Mood.PASSIVE || enemy == target;
    }

    boolean isAggressive() {
        return herd != null && herd.mood() == Mood.AGGRESSIVE;
    }

    /** For the screen of the station. */
    public Component status() {
        String doing = dinosaur.isKnockedOut() ? "asleep" : dinosaur.getTarget() != null ? "fighting" : homeBound ? "going_home" : dinosaur.isOrderedToSit() ? "staying" : "following";
        return Component.translatable("herd.dinomod.status." + doing);
    }

    // ---- staying together

    /** Whether its owner has gone on without it, so there is no time for anything else. */
    boolean isLost() {
        return lost > 0;
    }

    /** Whoever cannot get back to its owner in time turns up there. Only those in a herd do that, and never in a fight. */
    private void keepTogether() {
        LivingEntity owner = company.owner();
        if (owner == null || dinosaur.isVehicle() || dinosaur.isFree() || dinosaur.diving().isAquatic() || isFighting(owner) || company.missing(owner) < LOST) {
            lost = 0;
            return;
        }
        if (++lost > PATIENCE && !dinosaur.isRooted() && owner.getRootVehicle().onGround()) {
            Vec3 place = company.placeToAppear(owner.getRootVehicle().position(), company.distance(owner), owner.getYRot() + 180.0F);
            if (place != null) {
                dinosaur.appearAt(place);
                lost = 0;
            }
        }
    }

    private boolean isFighting(LivingEntity owner) {
        return dinosaur.getTarget() != null || dinosaur.threat() != null
            || owner.getLastHurtByMob() != null && owner.tickCount - owner.getLastHurtByMobTimestamp() < FIGHT_TICKS;
    }

    // ---- saving

    public void save(CompoundTag tag) {
        if (homeBound) {
            tag.putBoolean(HOME_BOUND_TAG, true);
        }
    }

    public void load(CompoundTag tag) {
        homeBound = tag.getBoolean(HOME_BOUND_TAG);
    }
}
