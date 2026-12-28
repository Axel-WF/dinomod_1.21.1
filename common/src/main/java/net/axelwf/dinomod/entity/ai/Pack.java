package net.axelwf.dinomod.entity.ai;

import java.util.ArrayList;
import java.util.List;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Duel;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** One dinosaur's ties to the others of its kind: who they are, and what they hunt together. */
public final class Pack {
    /** How far a call for help carries, in blocks. */
    static final double CALL_DISTANCE = 32.0;

    private final DinosaurEntity dinosaur;
    private final boolean social;
    private @Nullable PackHunt hunt;
    private SparGoal.@Nullable Bout bout;
    private @Nullable Shoal shoal;
    private LeapTogetherGoal.@Nullable Turn turn;
    private @Nullable Duel duel;
    private int peaceUntil;
    /** The prey it could not get at, and until when it leaves him alone, in its own ticks. */
    private @Nullable LivingEntity givenUp;
    private int givenUpUntil;
    private boolean lyingInWait;
    /** Where it walks with the others while they are calm, and until when. */
    private @Nullable Vec3 way;
    private int walkUntil;

    /** @param social whether its species lives in packs. Otherwise it never has any mates */
    public Pack(DinosaurEntity dinosaur, boolean social) {
        this.dinosaur = dinosaur;
        this.social = social;
    }

    /** Wild ones stick together, and so do those with the same owner. */
    public boolean isMate(Entity other) {
        return social && other != dinosaur && other.getType() == dinosaur.getType() && other instanceof DinosaurEntity mate
            && (dinosaur.isTame() ? dinosaur.hasSameOwner(mate) : !mate.isTame());
    }

    /** Mates within this many blocks that are awake. */
    public List<DinosaurEntity> mates(double distance) {
        List<DinosaurEntity> mates = new ArrayList<>();
        if (social) {
            ((DinosaurTracker) dinosaur.level()).dinomod$grid().forEach(dinosaur.getBoundingBox().inflate(distance), other -> {
                if (isMate(other) && other.isAlive() && !other.isKnockedOut() && other.closerThan(dinosaur, distance)) {
                    mates.add(other);
                }
            });
        }
        return mates;
    }

    /** Whether one of its mates has just been hurt by this enemy, or is after it openly. */
    boolean isFighting(LivingEntity enemy) {
        return mates(CALL_DISTANCE).stream().anyMatch(mate -> mate.getLastHurtByMob() == enemy || mate.pack().hunt != null && mate.pack().hunt.target() == enemy);
    }

    /** The way it walks with its herd, level with the ground and of length 1, or null while it rests. */
    @Nullable Vec3 way() {
        return way;
    }

    int ticksToWalk() {
        return Math.max(walkUntil - dinosaur.tickCount, 0);
    }

    /** @param until in its own ticks */
    void walk(Vec3 way, int until) {
        this.way = way;
        walkUntil = until;
    }

    void rest() {
        way = null;
    }

    void giveUpOn(LivingEntity prey, int ticks) {
        givenUp = prey;
        givenUpUntil = dinosaur.tickCount + ticks;
    }

    boolean hasGivenUpOn(LivingEntity prey) {
        return prey == givenUp && dinosaur.tickCount < givenUpUntil;
    }

    /** Whether it gets into place for a surprise, which {@link net.axelwf.dinomod.entity.Hiding} does not know about. */
    boolean isLyingInWait() {
        return lyingInWait;
    }

    void setLyingInWait(boolean lyingInWait) {
        this.lyingInWait = lyingInWait;
    }

    /** Whether others of the pack attack this prey right now, and it has to stay back. */
    boolean waitsForTurn(LivingEntity prey) {
        return hunt != null && hunt.target() == prey && !hunt.mayAttack(dinosaur);
    }

    /** The friendly fight it takes part in, or null. */
    SparGoal.@Nullable Bout bout() {
        return bout;
    }

    void setBout(SparGoal.@Nullable Bout bout) {
        this.bout = bout;
    }

    /** Those it swims with, or null. */
    @Nullable Shoal shoal() {
        return shoal;
    }

    void setShoal(@Nullable Shoal shoal) {
        this.shoal = shoal;
    }

    /** The fight with a rival it takes part in, or null. */
    @Nullable Duel duel() {
        return duel;
    }

    /** Whether it fights a duel in which this one has no part. */
    public boolean isInDuelWithout(LivingEntity other) {
        return duel != null && duel.rivalOf(dinosaur) != other;
    }

    void setDuel(@Nullable Duel duel) {
        this.duel = duel;
    }

    /** In its own ticks: until when it lets its rivals pass. */
    int peaceUntil() {
        return peaceUntil;
    }

    void keepPeace(int until) {
        peaceUntil = until;
    }

    /** When it leaps out of the water with the others, or null. */
    LeapTogetherGoal.@Nullable Turn turn() {
        return turn;
    }

    void setTurn(LeapTogetherGoal.@Nullable Turn turn) {
        this.turn = turn;
    }

    /** The hunt for this target. Joins the one its mates have started, or starts one. */
    PackHunt hunt(LivingEntity target) {
        if (hunt == null || hunt.target() != target) {
            leaveHunt();
            hunt = mates(CALL_DISTANCE * 2.0).stream().map(mate -> mate.pack().hunt)
                .filter(other -> other != null && other.target() == target).findFirst().orElseGet(() -> new PackHunt(target));
            hunt.join(dinosaur);
        }
        return hunt;
    }

    void leaveHunt() {
        if (hunt != null) {
            hunt.leave(dinosaur);
            hunt = null;
        }
    }
}
