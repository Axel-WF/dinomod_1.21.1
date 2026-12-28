package net.axelwf.dinomod.family;

import java.util.HashMap;
import java.util.Map;
import net.axelwf.dinomod.entity.DinosaurColor;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.StringRepresentable;

/**
 * Somebody who is on its way.
 *
 * @param colors of the first one
 * @param progress from 0 to 1
 * @param minutes until it is there. Only while somebody looks after it
 */
public record Unborn(Place place, int count, Map<Integer, DinosaurColor> colors, float progress, int minutes) {
    public enum Place implements StringRepresentable {
        EGG("egg"),
        NEST("nest"),
        BAG("bag"),
        MOTHER("mother");

        private final String name;

        Place(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    static void write(FriendlyByteBuf buffer, Unborn unborn) {
        buffer.writeEnum(unborn.place);
        buffer.writeVarInt(unborn.count);
        buffer.writeMap(unborn.colors, FriendlyByteBuf::writeVarInt, FriendlyByteBuf::writeEnum);
        buffer.writeFloat(unborn.progress);
        buffer.writeVarInt(unborn.minutes);
    }

    static Unborn read(FriendlyByteBuf buffer) {
        return new Unborn(buffer.readEnum(Place.class), buffer.readVarInt(), buffer.readMap(HashMap::new, FriendlyByteBuf::readVarInt, from -> from.readEnum(DinosaurColor.class)), buffer.readFloat(), buffer.readVarInt());
    }
}
