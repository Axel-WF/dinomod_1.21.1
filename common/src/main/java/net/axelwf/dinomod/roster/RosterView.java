package net.axelwf.dinomod.roster;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Everything the screen shows, as the server sees it.
 *
 * @param rows in how many the places are shown
 * @param members everyone who is registered
 * @param others tame dinosaurs around that are not
 */
public record RosterView(List<Component> info, int places, int rows, List<Entry> members, List<Entry> others) {
    public static final RosterView EMPTY = new RosterView(List.of(), 0, 1, List.of(), List.of());
    private static final Codec<RosterView> CODEC = RecordCodecBuilder.create(view -> view.group(
        ComponentSerialization.CODEC.listOf().fieldOf("info").forGetter(RosterView::info),
        Codec.INT.fieldOf("places").forGetter(RosterView::places),
        Codec.INT.fieldOf("rows").forGetter(RosterView::rows),
        Entry.CODEC.listOf().fieldOf("members").forGetter(RosterView::members),
        Entry.CODEC.listOf().fieldOf("others").forGetter(RosterView::others)).apply(view, RosterView::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, RosterView> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC);

    /**
     * One dinosaur.
     *
     * @param health from 0 to 1, or {@link #UNKNOWN} while it is not loaded
     * @param distance in blocks, or {@link #UNKNOWN}
     * @param note what it is doing, or why it does not fit
     * @param access whether this player can move it
     */
    public record Entry(Member dinosaur, float health, int distance, Optional<Component> note, Access access) {
        public static final int UNKNOWN = -1;
        private static final Codec<Entry> CODEC = RecordCodecBuilder.create(entry -> entry.group(
            Member.CODEC.fieldOf("dinosaur").forGetter(Entry::dinosaur),
            Codec.FLOAT.fieldOf("health").forGetter(Entry::health),
            Codec.INT.fieldOf("distance").forGetter(Entry::distance),
            ComponentSerialization.CODEC.optionalFieldOf("note").forGetter(Entry::note),
            Codec.INT.xmap(id -> Access.values()[id], Access::ordinal).fieldOf("access").forGetter(Entry::access)).apply(entry, Entry::new));
    }

    public enum Access {
        FREE,
        /** Only after asking once more. */
        TAKEN,
        NONE
    }
}
