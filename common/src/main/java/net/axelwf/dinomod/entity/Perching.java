package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Sitting on the shoulder of its owner. It stays an entity of its own in the world and every side puts it where the player is, so it is
 * saved like any other and can neither get lost nor exist twice. Nothing can hit it up there. When its owner leaves, it waits right there
 * and climbs up again as soon as he is back. {@link Perch} has the numbers of a species.
 */
public final class Perching {
    static final int NOBODY = -1;
    /** How close it has to be to climb up, and to somebody who comes back, in blocks. */
    private static final double REACH = 4.0;
    private static final double WAITING_REACH = 6.0;
    private static final int CHECK_INTERVAL = 10;
    /** How much lower the shoulders of somebody who sneaks are. */
    private static final double SNEAKING = 0.3125;
    /** Turning the head this far does not touch it yet, and how much further takes all of the room, in degrees. */
    private static final float FREE_TURN = 15.0F;
    private static final float FULL_TURN = 35.0F;
    /** With wings it lies on the back of its owner instead: how far towards the head, and how high above that. */
    private static final double GLIDING_AHEAD = 1.2;
    private static final double GLIDING_ABOVE = 0.15;
    private static final double HOP = 0.2;
    private static final String TAG = "Perched";

    private final DinosaurEntity dinosaur;
    /** Whether its owner is gone, and it will climb up again. */
    private boolean waiting;

    Perching(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Known on every side. */
    public boolean isActive() {
        return dinosaur.host() != NOBODY;
    }

    /** Whose shoulder it sits on, or null if on none, or if that player is not here. */
    public @Nullable Player host() {
        return isActive() && dinosaur.level().getEntity(dinosaur.host()) instanceof Player player ? player : null;
    }

    /** Whoever sits on the shoulder of this player. There is never more than one. */
    public static @Nullable DinosaurEntity on(Player player) {
        return ((DinosaurTracker) player.level()).dinomod$dinosaurs().stream().filter(dinosaur -> dinosaur.host() == player.getId()).findFirst().orElse(null);
    }

    /** A player pressed the key for that. Whoever sits up there gets down, or else the one he looks at climbs up. */
    public static void toggle(ServerPlayer player, @Nullable Entity lookedAt) {
        DinosaurEntity pet = on(player);
        if (pet != null) {
            pet.perching().end();
        } else if (lookedAt instanceof DinosaurEntity dinosaur && dinosaur.perch() != null && dinosaur.isOwnedBy(player) && dinosaur.closerThan(player, REACH)) {
            if (!dinosaur.growth().isAdult()) {
                player.displayClientMessage(Component.translatable("perching.dinomod.too_young", dinosaur.getName()), true);
            } else if (dinosaur.perching().canStart(player)) {
                dinosaur.perching().start(player);
            }
        }
    }

    private boolean canStart(Player player) {
        return dinosaur.perch() != null && !isActive() && dinosaur.isAlive() && dinosaur.growth().isAdult() && dinosaur.isOwnedBy(player) && !dinosaur.isKnockedOut()
            && dinosaur.threat() == null && !dinosaur.isLeashed() && !dinosaur.isPassenger() && !dinosaur.work().isEmployed() && !dinosaur.residing().isResident() && holds(player) && on(player) == null;
    }

    /** Whether a player can carry somebody right now. */
    private static boolean holds(Player player) {
        return player.isAlive() && !player.isSpectator() && !player.isSleeping() && !player.isSwimming() && !player.isVisuallyCrawling() && !player.isUnderWater();
    }

    private void start(Player player) {
        waiting = false;
        dinosaur.setOrderedToSit(false);
        dinosaur.setTarget(null);
        dinosaur.halt();
        dinosaur.start(DinosaurAction.NONE);
        dinosaur.setHost(player.getId());
        follow();
    }

    /** Hops down. Does nothing if it sits nowhere. */
    public void end() {
        if (!isActive()) {
            return;
        }
        Player host = host();
        dinosaur.setHost(NOBODY);
        if (!dinosaur.level().noBlockCollision(dinosaur, dinosaur.getBoundingBox()) && host != null) {
            dinosaur.appearAt(host.position());
        }
        dinosaur.setDeltaMovement(right(dinosaur.yBodyRot).scale(HOP).add(0.0, HOP, 0.0));
    }

    /** On both sides, whenever {@link #host} changes. */
    void changed() {
        dinosaur.noPhysics = isActive();
        // Or its owner could not build next to his own head.
        dinosaur.blocksBuilding = !isActive();
        dinosaur.resetFallDistance();
    }

    /** Runs on the server. */
    void tick() {
        if (isActive()) {
            Player host = host();
            if (host == null) {
                // He logged out, or went to another dimension.
                end();
                sitAndWait();
            } else if (!holds(host) || !dinosaur.isOwnedBy(host)) {
                end();
            }
        } else if (waiting && dinosaur.tickCount % CHECK_INTERVAL == 0) {
            waiting = dinosaur.isOrderedToSit();
            if (waiting && dinosaur.getOwner() instanceof Player owner && dinosaur.closerThan(owner, WAITING_REACH) && canStart(owner)) {
                start(owner);
            }
        }
    }

    private void sitAndWait() {
        waiting = true;
        dinosaur.setOrderedToSit(true);
        dinosaur.setDeltaMovement(Vec3.ZERO);
    }

    /** Goes where its owner is. Runs on every side. */
    void follow() {
        Player host = host();
        if (host == null) {
            return;
        }
        dinosaur.setPos(place(host, 1.0F));
        dinosaur.setDeltaMovement(Vec3.ZERO);
        dinosaur.setOnGround(false);
        dinosaur.resetFallDistance();
        dinosaur.setYRot(host.yBodyRot);
        face(host);
    }

    /** It looks where the player's body does. For drawing as well, because it may have ticked before the player. */
    public void face(Player host) {
        dinosaur.yBodyRotO = dinosaur.yHeadRotO = host.yBodyRotO;
        dinosaur.yBodyRot = dinosaur.yHeadRot = host.yBodyRot;
        dinosaur.xRotO = 0.0F;
        dinosaur.setXRot(0.0F);
    }

    /** Where it sits. */
    public Vec3 place(Player host, float partialTick) {
        Perch perch = dinosaur.perch();
        Vec3 feet = host.getPosition(partialTick);
        float body = Mth.rotLerp(partialTick, host.yBodyRotO, host.yBodyRot);
        if (host.isFallFlying()) {
            float pitch = host.getViewXRot(partialTick);
            return feet.add(Vec3.directionFromRotation(pitch, body).scale(GLIDING_AHEAD)).add(Vec3.directionFromRotation(pitch - 90.0F, body).scale(GLIDING_ABOVE))
                .add(right(body).scale(perch.right()));
        }
        float turned = Mth.abs(Mth.wrapDegrees(host.getViewYRot(partialTick) - body));
        double out = perch.right() + perch.dodge() * Mth.clamp((turned - FREE_TURN) / FULL_TURN, 0.0F, 1.0F);
        return feet.add(right(body).scale(out)).subtract(Vec3.directionFromRotation(0.0F, body).scale(perch.back()))
            .add(0.0, (perch.up() - (host.isCrouching() ? SNEAKING : 0.0)) * host.getScale(), 0.0);
    }

    private static Vec3 right(float yaw) {
        return Vec3.directionFromRotation(0.0F, yaw + 90.0F);
    }

    void save(CompoundTag tag) {
        if (isActive() || waiting) {
            tag.putBoolean(TAG, true);
        }
    }

    /** Whoever sat on a shoulder waits for that player. */
    void load(CompoundTag tag) {
        if (tag.getBoolean(TAG)) {
            waiting = true;
            dinosaur.setOrderedToSit(true);
        }
    }
}
