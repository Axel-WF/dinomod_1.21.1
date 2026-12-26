package net.axelwf.dinomod.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.networking.NetworkManager;
import dev.architectury.registry.client.keymappings.KeyMappingRegistry;
import net.axelwf.dinomod.client.screen.HerdWheelScreen;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.axelwf.dinomod.herd.Audience;
import net.axelwf.dinomod.herd.Herd;
import net.axelwf.dinomod.herd.HerdOrder;
import net.axelwf.dinomod.network.HerdOrderPayload;
import net.axelwf.dinomod.network.HerdPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The key for the herd: a tap sends it at what the player looks at, or calls it back. The one for everyone else: a tap tells them to stay. Held down,
 * each opens its {@link HerdWheelScreen}.
 */
public final class HerdKeys {
    public static final KeyMapping HERD = new KeyMapping("key.dinomod.herd", InputConstants.KEY_H, "key.categories.dinomod");
    public static final KeyMapping EVERYONE = new KeyMapping("key.dinomod.everyone", InputConstants.KEY_J, "key.categories.dinomod");
    /** How long it has to be held for the wheel, in ticks. */
    private static final int HOLD_TICKS = 5;
    /** How far off a target the player may aim, as the cosine of the angle. Small ones are hard to hit from far away. */
    private static final double AIM_HELP = Math.cos(Math.toRadians(3.0));

    private static final Press HERD_PRESS = new Press(HERD, Audience.HERD);
    private static final Press EVERYONE_PRESS = new Press(EVERYONE, Audience.EVERYONE);

    private static HerdPayload herd = HerdPayload.EMPTY;

    private HerdKeys() {
    }

    static void register() {
        KeyMappingRegistry.register(HERD);
        KeyMappingRegistry.register(EVERYONE);
        ClientTickEvent.CLIENT_POST.register(HERD_PRESS::tick);
        ClientTickEvent.CLIENT_POST.register(EVERYONE_PRESS::tick);
        NetworkManager.registerReceiver(NetworkManager.s2c(), HerdPayload.TYPE, HerdPayload.CODEC, (payload, context) -> context.queue(() -> herd = payload));
    }

    /** The player's own, as the server last told. */
    public static HerdPayload herd() {
        return herd;
    }

    public static void tell(Audience audience, HerdOrder order, @Nullable Entity target) {
        NetworkManager.sendToServer(new HerdOrderPayload(audience, order, target == null ? HerdOrderPayload.NOTHING : target.getId()));
    }

    /** Villagers, golems and pets take the wheel, so that nobody loses them by accident. Attacking with everyone always does. */
    private static HerdOrder tapped(Audience audience, LocalPlayer player, @Nullable LivingEntity target) {
        return switch (audience) {
            case HERD -> Herd.isEnemy(player, target) ? HerdOrder.ATTACK : HerdOrder.FOLLOW;
            case EVERYONE -> HerdOrder.STAY;
        };
    }

    /** One of the keys, and since when it is held. */
    private static final class Press {
        private final KeyMapping key;
        private final Audience audience;
        private int held;
        private @Nullable LivingEntity target;

        private Press(KeyMapping key, Audience audience) {
            this.key = key;
            this.audience = audience;
        }

        private void tick(Minecraft minecraft) {
            // Also when it was pressed and let go within one tick.
            boolean pressed = false;
            while (key.consumeClick()) {
                pressed = true;
            }
            if (minecraft.player == null || minecraft.screen != null) {
                // With the wheel of the other key open this is no tap any more.
                held = held == 0 ? 0 : HOLD_TICKS;
                return;
            }
            if (held == 0 && (pressed || key.isDown())) {
                target = lookedAt(minecraft.player);
            }
            if (key.isDown()) {
                if (++held == HOLD_TICKS) {
                    minecraft.setScreen(new HerdWheelScreen(audience, key, target));
                }
                return;
            }
            if (held < HOLD_TICKS && (pressed || held > 0)) {
                tell(audience, tapped(audience, minecraft.player, target), target);
            }
            held = 0;
        }
    }

    /** Whatever is right behind the crosshair, or else the one closest to it. */
    private static @Nullable LivingEntity lookedAt(LocalPlayer player) {
        LivingEntity hit = aimedAt(player);
        if (hit != null) {
            return hit;
        }
        Vec3 eyes = player.getEyePosition();
        Vec3 way = player.getViewVector(1.0F);
        LivingEntity best = null;
        double bestAim = AIM_HELP;
        for (LivingEntity other : player.level().getEntitiesOfClass(LivingEntity.class, new AABB(eyes, eyes).inflate(Herd.EARSHOT), other -> isAimable(player, other))) {
            Vec3 there = other.getBoundingBox().getCenter().subtract(eyes);
            double aim = there.normalize().dot(way);
            if (aim > bestAim && there.length() < Herd.EARSHOT && player.hasLineOfSight(other)) {
                best = other;
                bestAim = aim;
            }
        }
        return best;
    }

    private static boolean isAimable(LocalPlayer player, Entity other) {
        return other != player && other.isAlive() && !other.isSpectator() && !other.isPassengerOfSameVehicle(player);
    }

    private static @Nullable LivingEntity aimedAt(LocalPlayer player) {
        Vec3 eyes = player.getEyePosition();
        Vec3 way = player.getViewVector(1.0F).scale(Herd.EARSHOT);
        Vec3 end = player.level().clip(new ClipContext(eyes, eyes.add(way), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)).getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.level(), player, eyes, end, new AABB(eyes, end).inflate(1.0),
            entity -> entity.isPickable() && isAimable(player, entity), 0.0F);
        Entity found = hit == null ? null : hit.getEntity() instanceof DinosaurPart part ? part.dinosaur() : hit.getEntity();
        return found instanceof LivingEntity living ? living : null;
    }
}
