package net.axelwf.dinomod.compendium;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.UnaryOperator;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Notices what a player sees. Once a second for each of them, only those close to him, and of those only the ones that would be something new
 * for his {@link Compendium}. So it costs nothing where he knows everybody, however many there are.
 */
public final class Observer {
    private static final int INTERVAL = 20;
    /** From how far away one sees somebody well enough, in blocks: this much, and more for big ones. */
    private static final double NEAR = 12.0;
    private static final double PER_RADIUS = 5.0;
    private static final double FAR = 48.0;
    /** How far from the middle of the view somebody may be, in blocks for each block he is away. */
    private static final double SIDEWAYS = 0.6;
    /** Rays in one look. Whoever is left has his turn next time. */
    private static final int MOST_RAYS = 8;
    private static final long DAY = 24000L;

    private Observer() {
    }

    static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Photographer.tick(player);
            // Not all of them in the same tick.
            if ((server.getTickCount() + player.getId()) % INTERVAL == 0) {
                look(player);
            }
        }
    }

    private record Sight(DinosaurEntity dinosaur, double distance, UnaryOperator<Page> news) {
    }

    /** What this player notices right now. */
    public static void look(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        Compendium compendium = Compendiums.of(player);
        Vec3 eye = player.getEyePosition();
        Vec3 view = player.getViewVector(1.0F);
        UUID id = player.getUUID();
        List<Sight> sights = new ArrayList<>();
        ((DinosaurTracker) player.level()).dinomod$grid().forEach(AABB.ofSize(eye, 2.0 * FAR, 2.0 * FAR, 2.0 * FAR), dinosaur -> {
            if (dinosaur.isRemoved() || !dinosaur.isAlive() || dinosaur.isCarcass()) {
                return;
            }
            if (id.equals(dinosaur.getOwnerUUID())) {
                own(compendium, player, dinosaur);
            }
            UnaryOperator<Page> news = news(compendium.page(dinosaur.getType()), dinosaur);
            if (news == null) {
                return;
            }
            AABB body = dinosaur.partBounds();
            double distance = Math.sqrt(body.distanceToSqr(eye));
            if (distance <= Math.min(NEAR + PER_RADIUS * dinosaur.bodyRadius(), FAR) && isInView(body, eye, view, distance) && !dinosaur.isInvisible() && !dinosaur.hiding().isBuried()) {
                sights.add(new Sight(dinosaur, distance, news));
            }
        });
        sights.sort(Comparator.comparingDouble(Sight::distance));
        for (Sight sight : sights.subList(0, Math.min(sights.size(), MOST_RAYS))) {
            if (isVisible(player, eye, sight.dinosaur)) {
                compendium.change(sight.dinosaur.getType(), page -> sight.news.apply(page.seen(sighting(player, sight.dinosaur, sight.distance))));
            }
        }
    }

    /** Nobody has to look at his own to know them. */
    private static void own(Compendium compendium, ServerPlayer player, DinosaurEntity dinosaur) {
        Page page = compendium.page(dinosaur.getType());
        if (page.ridden() && page.has(Step.EGG) && page.has(Step.RAISED) && page.has(Step.BRED)) {
            return;
        }
        boolean rides = player.getVehicle() == dinosaur;
        compendium.change(dinosaur.getType(), before -> Compendiums.owns(rides ? before.rode() : before, dinosaur));
    }

    /** What the page does not have yet, or null if it has all of it. */
    private static @Nullable UnaryOperator<Page> news(Page page, DinosaurEntity dinosaur) {
        DinosaurSpecies species = dinosaur.species();
        UnaryOperator<Page> news = null;
        if (!page.has(Step.SEEN) || !page.hasMet(dinosaur.isFemale())) {
            news = before -> before.met(dinosaur.isFemale());
        }
        // Once it is full there is only room for mutations, and wild ones have none.
        if (page.coats().size() < Coat.MOST || dinosaur.isTame()) {
            Coat coat = Coat.of(species, dinosaur.colors(), !dinosaur.isTame());
            if (page.wants(coat)) {
                news = and(news, before -> before.with(coat));
            }
        }
        for (Moment moment : Moment.of(species)) {
            if (!page.moments().contains(moment) && moment.isHappening(dinosaur)) {
                news = and(news, before -> before.with(moment));
            }
        }
        return news;
    }

    private static UnaryOperator<Page> and(@Nullable UnaryOperator<Page> news, UnaryOperator<Page> more) {
        return news == null ? more : page -> more.apply(news.apply(page));
    }

    /** Whether the player looks past it at most this far. */
    private static boolean isInView(AABB body, Vec3 eye, Vec3 view, double distance) {
        AABB around = body.inflate(1.0 + distance * SIDEWAYS);
        return around.contains(eye) || around.clip(eye, eye.add(view.scale(2.0 * FAR))).isPresent();
    }

    /** Its middle or its head, because the ground is often in front of the feet. */
    static boolean isVisible(ServerPlayer player, Vec3 eye, DinosaurEntity dinosaur) {
        return reaches(player, eye, dinosaur.getBoundingBox().getCenter()) || reaches(player, eye, dinosaur.getEyePosition());
    }

    private static boolean reaches(ServerPlayer player, Vec3 eye, Vec3 place) {
        return player.level().clip(new ClipContext(eye, place, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }

    /** What a page says once he has seen this one. */
    static Page met(Page page, ServerPlayer player, DinosaurEntity dinosaur, double distance) {
        Coat coat = Coat.of(dinosaur.species(), dinosaur.colors(), !dinosaur.isTame());
        Page after = page.seen(sighting(player, dinosaur, distance)).met(dinosaur.isFemale());
        return after.wants(coat) ? after.with(coat) : after;
    }

    private static Sighting sighting(ServerPlayer player, DinosaurEntity dinosaur, double distance) {
        Level level = player.level();
        ResourceLocation biome = level.getBiome(dinosaur.blockPosition()).unwrapKey().map(ResourceKey::location).orElseGet(() -> ResourceLocation.withDefaultNamespace("plains"));
        return new Sighting((int) (level.getDayTime() / DAY) + 1, biome, (int) Math.round(distance), dinosaur.getTarget() == player || dinosaur.threat() == player);
    }
}
