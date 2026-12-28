package net.axelwf.dinomod.compendium;

import com.google.common.collect.Sets;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.axelwf.dinomod.entity.DinosaurColor;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.Nullable;

/**
 * What a player knows about one species.
 *
 * @param coats up to {@link Coat#MOST} he has met, those from mutations first
 * @param first nothing if he knew it before there was a compendium
 * @param male whether he has met one
 * @param female the same
 * @param ridden whether he has been on its back
 * @param taken one bit for each metal whose skull he has taken out of the book
 */
public record Page(Set<Step> steps, Set<Moment> moments, List<Coat> coats, Optional<Sighting> first, boolean male, boolean female, boolean ridden, boolean fossil, boolean trophy, int taken) {
    public static final Page EMPTY = new Page(Set.of(), Set.of(), List.of(), Optional.empty(), false, false, false, false, false, 0);
    public static final Codec<Page> CODEC = RecordCodecBuilder.create(page -> page.group(
        Step.CODEC.listOf().<Set<Step>>xmap(Set::copyOf, List::copyOf).fieldOf("steps").forGetter(Page::steps),
        Moment.CODEC.listOf().<Set<Moment>>xmap(Set::copyOf, List::copyOf).optionalFieldOf("moments", Set.of()).forGetter(Page::moments),
        Coat.CODEC.listOf().optionalFieldOf("coats", List.of()).forGetter(Page::coats),
        Sighting.CODEC.optionalFieldOf("first").forGetter(Page::first),
        Codec.BOOL.optionalFieldOf("male", false).forGetter(Page::male),
        Codec.BOOL.optionalFieldOf("female", false).forGetter(Page::female),
        Codec.BOOL.optionalFieldOf("ridden", false).forGetter(Page::ridden),
        Codec.BOOL.optionalFieldOf("fossil", false).forGetter(Page::fossil),
        Codec.BOOL.optionalFieldOf("trophy", false).forGetter(Page::trophy),
        Codec.INT.optionalFieldOf("taken", 0).forGetter(Page::taken)
    ).apply(page, Page::new));
    /** All of them together are sent whenever the book opens. */
    public static final StreamCodec<FriendlyByteBuf, Page> STREAM_CODEC = StreamCodec.of(Page::write, Page::read);

    public Page {
        steps = Sets.immutableEnumSet(steps);
        moments = Sets.immutableEnumSet(moments);
        coats = List.copyOf(coats);
    }

    public boolean has(Step step) {
        return steps.contains(step);
    }

    /** 0 for no skull yet, 1 for copper, 2 for silver and 3 for gold. */
    public int skulls() {
        return steps.size() / Step.PER_SKULL;
    }

    /** @param metal 1 for copper, 2 for silver, 3 for gold */
    public boolean hasTaken(int metal) {
        return (taken & 1 << metal) != 0;
    }

    /** Whether he has earned this skull, and it is still in the book. */
    public boolean offers(int metal) {
        return metal >= 1 && metal <= skulls() && !hasTaken(metal);
    }

    public Page take(int metal) {
        return new Page(steps, moments, coats, first, male, female, ridden, fossil, trophy, taken | 1 << metal);
    }

    public boolean isComplete() {
        return steps.size() == Step.values().length;
    }

    /** What to do next for it, as the end of a translation key, or null if there is nothing left. */
    public @Nullable String missing() {
        for (Step step : Step.values()) {
            if (!has(step)) {
                return step == Step.FOUND ? fossil ? "trophy" : "fossil" : step.getSerializedName();
            }
        }
        return null;
    }

    /** Whether the next step brings a skull. */
    public boolean isNearSkull() {
        return steps.size() % Step.PER_SKULL == Step.PER_SKULL - 1;
    }

    public Page with(Step step) {
        return has(step) ? this : new Page(plus(steps, step), moments, coats, first, male, female, ridden, fossil, trophy, taken);
    }

    public Page with(Moment moment) {
        return moments.contains(moment) ? this : new Page(plus(steps, Step.WATCHED), plus(moments, moment), coats, first, male, female, ridden, fossil, trophy, taken);
    }

    private static <T> Set<T> plus(Set<T> set, T one) {
        return Sets.union(set, Set.of(one));
    }

    public Page seen(Sighting sighting) {
        return has(Step.SEEN) ? this : new Page(plus(steps, Step.SEEN), moments, coats, Optional.of(sighting), male, female, ridden, fossil, trophy, taken);
    }

    /** Whether this look is something new, and there is room for it. Mutations take the place of ordinary ones. */
    public boolean wants(Coat coat) {
        return !coats.contains(coat) && (coats.size() < Coat.MOST || coat.strange() && !coats.getLast().strange());
    }

    public Page with(Coat coat) {
        if (!wants(coat)) {
            return this;
        }
        List<Coat> all = new ArrayList<>(coats);
        if (all.size() == Coat.MOST) {
            all.removeLast();
        }
        all.add(coat.strange() ? (int) all.stream().filter(Coat::strange).count() : all.size(), coat);
        return new Page(steps, moments, all, first, male, female, ridden, fossil, trophy, taken);
    }

    public boolean hasMet(boolean female) {
        return female ? this.female : male;
    }

    public Page met(boolean female) {
        return hasMet(female) ? this : new Page(steps, moments, coats, first, male || !female, this.female || female, ridden, fossil, trophy, taken);
    }

    public Page rode() {
        return ridden ? this : new Page(steps, moments, coats, first, male, female, true, fossil, trophy, taken);
    }

    /** @param leavesTrophy whether there is one of this species */
    public Page found(boolean fossil, boolean trophy, boolean leavesTrophy) {
        boolean bones = this.fossil || fossil;
        boolean prize = this.trophy || trophy;
        return new Page(bones && (prize || !leavesTrophy) ? plus(steps, Step.FOUND) : steps, moments, coats, first, male, female, ridden, bones, prize, taken);
    }

    private static void write(FriendlyByteBuf buffer, Page page) {
        buffer.writeEnumSet(Sets.newEnumSet(page.steps, Step.class), Step.class);
        buffer.writeEnumSet(Sets.newEnumSet(page.moments, Moment.class), Moment.class);
        buffer.writeCollection(page.coats, (to, coat) -> to.writeEnum(coat.body()).writeEnum(coat.accent()).writeBoolean(coat.strange()));
        buffer.writeOptional(page.first, (to, first) -> to.writeVarInt(first.day()).writeResourceLocation(first.biome()).writeVarInt(first.distance()).writeBoolean(first.noticed()));
        buffer.writeByte((page.male ? 1 : 0) | (page.female ? 2 : 0) | (page.ridden ? 4 : 0) | (page.fossil ? 8 : 0) | (page.trophy ? 16 : 0));
        buffer.writeByte(page.taken);
    }

    private static Page read(FriendlyByteBuf buffer) {
        Set<Step> steps = buffer.readEnumSet(Step.class);
        Set<Moment> moments = buffer.readEnumSet(Moment.class);
        List<Coat> coats = buffer.readList(from -> new Coat(from.readEnum(DinosaurColor.class), from.readEnum(DinosaurColor.class), from.readBoolean()));
        Optional<Sighting> first = buffer.readOptional(from -> new Sighting(from.readVarInt(), from.readResourceLocation(), from.readVarInt(), from.readBoolean()));
        int flags = buffer.readByte();
        return new Page(steps, moments, coats, first, (flags & 1) != 0, (flags & 2) != 0, (flags & 4) != 0, (flags & 8) != 0, (flags & 16) != 0, buffer.readByte());
    }
}
