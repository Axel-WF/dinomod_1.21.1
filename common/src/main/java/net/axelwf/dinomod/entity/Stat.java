package net.axelwf.dinomod.entity;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/** What a dinosaur can be good at. {@link DinosaurSpecies#stats} says which of these a species makes use of. Pictures of them are in this order. */
public enum Stat implements StringRepresentable {
    HEALTH("health", 0.02F),
    ATTACK("attack", 0.015F),
    STAMINA("stamina", 0.02F),
    /** On land, in the water and in the air. Small, because the world has to load in front of whoever flies. */
    SPEED("speed", 0.0025F),
    FOOD("food", 0.02F),
    TORPOR("torpor", 0.02F),
    /** How fast it heals, and how fast its stamina comes back. */
    RECOVERY("recovery", 0.02F),
    /** Opens more of its inventory, a row at a time. See {@link Levels#extraRows}. */
    CARRYING("carrying", 0.0F),
    /** How fast it works, and how much it brings back at once. */
    WORK("work", 0.01F);

    public static final Codec<Stat> CODEC = StringRepresentable.fromEnum(Stat::values);
    public static final StreamCodec<ByteBuf, Stat> STREAM_CODEC = ByteBufCodecs.idMapper(ByIdMap.continuous(Stat::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Stat::ordinal);

    private final String name;
    private final float perPoint;

    Stat(String name, float perPoint) {
        this.name = name;
        this.perPoint = perPoint;
    }

    /** What one point adds, as a share of what its species has without any. */
    public float perPoint() {
        return perPoint;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
