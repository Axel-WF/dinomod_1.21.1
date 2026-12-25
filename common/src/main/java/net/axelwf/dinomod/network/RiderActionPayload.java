package net.axelwf.dinomod.network;

import dev.architectury.networking.NetworkManager;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.ByIdMap;

/** What a rider wants its dinosaur to do, apart from walking. */
public record RiderActionPayload(Order order) implements CustomPacketPayload {
    private static final Type<RiderActionPayload> TYPE = new Type<>(DinoMod.id("rider_action"));
    private static final StreamCodec<RegistryFriendlyByteBuf, RiderActionPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.idMapper(ByIdMap.continuous(Order::ordinal, Order.values(), ByIdMap.OutOfBoundsStrategy.ZERO), Order::ordinal),
        RiderActionPayload::order, RiderActionPayload::new);

    public static void register() {
        NetworkManager.registerReceiver(NetworkManager.c2s(), TYPE, CODEC, (payload, context) -> context.queue(() -> {
            if (context.getPlayer().getVehicle() instanceof DinosaurEntity dinosaur && dinosaur.riding().rider() == context.getPlayer()) {
                switch (payload.order()) {
                    case BITE -> dinosaur.riding().bite();
                    case ROAR -> dinosaur.riding().roar();
                    case POUNCE -> dinosaur.riding().pounce();
                    case TAKE_OFF -> dinosaur.flying().takeOff(context.getPlayer());
                    case TOUCH_DOWN -> dinosaur.flying().touchDown(false);
                    case SLAM -> dinosaur.flying().touchDown(true);
                    case SINK -> dinosaur.diving().setSinking(true);
                    case STOP_SINKING -> dinosaur.diving().setSinking(false);
                    case CHARGE -> dinosaur.charging().setWanted(true);
                    case STOP_CHARGING -> dinosaur.charging().setWanted(false);
                    case ROLL -> dinosaur.rolling().setWanted(true);
                    case STOP_ROLLING -> dinosaur.rolling().setWanted(false);
                }
            }
        }));
    }

    @Override
    public Type<RiderActionPayload> type() {
        return TYPE;
    }

    public enum Order {
        BITE,
        ROAR,
        POUNCE,
        TAKE_OFF,
        TOUCH_DOWN,
        SLAM,
        /** While its rider holds the key to dive. */
        SINK,
        STOP_SINKING,
        /** While its rider holds the key to charge. */
        CHARGE,
        STOP_CHARGING,
        /** As long as its rider holds the key, or until he taps it again. */
        ROLL,
        STOP_ROLLING
    }
}
