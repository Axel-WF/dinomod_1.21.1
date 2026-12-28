package net.axelwf.dinomod.compendium;

import dev.architectury.networking.NetworkManager;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.axelwf.dinomod.item.FieldCameraItem;
import net.axelwf.dinomod.network.SubjectPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Decides who is in the pictures of a player, and what it does there. The pictures themselves are on his computer and never come here, so
 * nobody can cheat with one.
 */
public final class Photographer {
    /** Ticks between two times that it tells him who is in front of his camera. */
    private static final int INTERVAL = 5;
    /** Ticks between two pictures. */
    private static final int PAUSE = 8;
    private static final double FAR = 96.0;
    /** Width for each block of its height. */
    private static final double WIDE = 16.0 / 9.0;
    /** How much of the picture somebody has to fill, from its middle to its edge. */
    private static final double SMALLEST = 0.12;
    /** Somebody who does something is worth more than somebody who only stands in front of it. */
    private static final double WORTH = 1.5;
    private static final float LEAST_OPENING = 0.02F;
    private static final float MOST_OPENING = 1.5F;

    /** Whoever looks through his camera right now. */
    private static final Map<ServerPlayer, View> VIEWS = new WeakHashMap<>();

    private static final class View {
        private float opening = 0.5F;
        private int nextPicture;
        private @Nullable SubjectPayload told;
    }

    private record Subject(DinosaurEntity dinosaur, double distance, List<Moment> moments) {
    }

    private Photographer() {
    }

    /** Called for every player in every tick. */
    static void tick(ServerPlayer player) {
        if (!FieldCameraItem.isLookingThrough(player)) {
            VIEWS.remove(player);
        } else if ((player.server.getTickCount() + player.getId()) % INTERVAL == 0) {
            View view = VIEWS.computeIfAbsent(player, looking -> new View());
            Subject subject = find(player, view.opening);
            SubjectPayload now = payload(player, subject, choose(player, subject), false);
            if (!now.equals(view.told)) {
                view.told = now;
                NetworkManager.sendToPlayer(player, now);
            }
        }
    }

    /** He has zoomed, or presses the button. */
    public static void aim(ServerPlayer player, float opening, boolean picture) {
        if (!FieldCameraItem.isLookingThrough(player) || !Float.isFinite(opening)) {
            return;
        }
        View view = VIEWS.computeIfAbsent(player, looking -> new View());
        view.opening = Mth.clamp(opening, LEAST_OPENING, MOST_OPENING);
        if (!picture) {
            return;
        }
        Subject subject = player.server.getTickCount() < view.nextPicture ? null : find(player, view.opening);
        view.nextPicture = player.server.getTickCount() + PAUSE;
        // Chosen before the page has the picture.
        List<Moment> chosen = choose(player, subject);
        if (subject != null) {
            Compendiums.of(player).change(subject.dinosaur.getType(), page -> {
                Page after = Observer.met(page, player, subject.dinosaur, subject.distance);
                for (Moment moment : subject.moments) {
                    after = after.with(moment);
                }
                for (Moment moment : chosen) {
                    after = after.photographed(moment);
                }
                return after;
            });
        }
        NetworkManager.sendToPlayer(player, payload(player, subject, chosen, true));
    }

    /** A picture is of one thing: the first it does that he has no picture of, or else the first. Nothing if it only stands there. */
    private static List<Moment> choose(ServerPlayer player, @Nullable Subject subject) {
        if (subject == null || subject.moments.isEmpty()) {
            return List.of();
        }
        Set<Moment> photos = Compendiums.of(player).page(subject.dinosaur.getType()).photos();
        return List.of(subject.moments.stream().filter(moment -> !photos.contains(moment)).findFirst().orElse(subject.moments.getFirst()));
    }

    private static SubjectPayload payload(ServerPlayer player, @Nullable Subject subject, List<Moment> chosen, boolean picture) {
        return new SubjectPayload(Optional.ofNullable(subject).map(one -> one.dinosaur.getType()), subject == null ? 0 : subject.dinosaur.levels().level(), chosen, picture, Compendiums.of(player.server).album(player.getUUID()));
    }

    /** The one that his picture would be of, or null if nobody is big enough in it. */
    private static @Nullable Subject find(ServerPlayer player, float opening) {
        Vec3 eye = player.getEyePosition();
        Vec3 ahead = player.getViewVector(1.0F);
        Vec3 up = player.getUpVector(1.0F);
        Vec3 right = ahead.cross(up);
        Subject[] best = new Subject[1];
        double[] most = new double[1];
        ((DinosaurTracker) player.level()).dinomod$grid().forEach(AABB.ofSize(eye, 2.0 * FAR, 2.0 * FAR, 2.0 * FAR), dinosaur -> {
            if (dinosaur.isRemoved() || !dinosaur.isAlive() || dinosaur.isCarcass() || dinosaur.isInvisible() || dinosaur.hiding().isBuried() || dinosaur == player.getVehicle()) {
                return;
            }
            AABB body = dinosaur.partBounds();
            Vec3 way = body.getCenter().subtract(eye);
            double depth = way.dot(ahead);
            // In halves of the picture, from its middle.
            double x = Math.abs(way.dot(right)) / (depth * opening * WIDE);
            double y = Math.abs(way.dot(up)) / (depth * opening);
            if (depth <= 0.0 || depth > FAR || x > 1.0 || y > 1.0) {
                return;
            }
            double share = Math.max(body.getYsize(), Math.max(body.getXsize(), body.getZsize()) / WIDE) / 2.0 / (depth * opening);
            if (share < SMALLEST) {
                return;
            }
            double value = Math.min(share, 1.0) * (2.0 - Math.max(x, y));
            if (value * WORTH <= most[0]) {
                return;
            }
            List<Moment> moments = Moment.of(dinosaur.species()).stream().filter(moment -> moment.isHappening(dinosaur)).toList();
            value *= moments.isEmpty() ? 1.0 : WORTH;
            if (value > most[0] && Observer.isVisible(player, eye, dinosaur)) {
                most[0] = value;
                best[0] = new Subject(dinosaur, Math.sqrt(body.distanceToSqr(eye)), moments);
            }
        });
        return best[0];
    }
}
