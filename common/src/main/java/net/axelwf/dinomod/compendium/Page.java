package net.axelwf.dinomod.compendium;

import com.google.common.collect.Sets;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.axelwf.dinomod.entity.DinosaurColor;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.Nullable;

/**
 * What a player knows about one species. Looking opens the parts of the page, but only pictures and what he does with the animals earn its
 * skulls: copper for half of the pictures it has places for, silver for that and an egg and a young one raised, and gold for all pictures, a
 * young one bred and its fossil. Whoever lays no egg and has no young needs none of that.
 *
 * @param moments all he has watched or taken a picture of
 * @param photos those of them that he has a picture of, which the {@link Photographer} has checked
 * @param coats up to {@link Coat#MOST} he has met, those from mutations first
 * @param first nothing if he knew it before there was a compendium
 * @param male whether he has met one
 * @param female the same
 * @param ridden whether he has been on its back
 * @param taken one bit for each metal whose skull he has taken out of the book
 */
public record Page(Set<Step> steps, Set<Moment> moments, Set<Moment> photos, List<Coat> coats, Optional<Sighting> first, boolean male, boolean female, boolean ridden, boolean fossil, boolean trophy, int taken) {
    /** Copper, silver and gold. */
    private static final int METALS = 3;
    public static final Page EMPTY = new Page(Set.of(), Set.of(), Set.of(), List.of(), Optional.empty(), false, false, false, false, false, 0);
    public static final Codec<Page> CODEC = RecordCodecBuilder.create(page -> page.group(
        Step.CODEC.listOf().<Set<Step>>xmap(Set::copyOf, List::copyOf).fieldOf("steps").forGetter(Page::steps),
        Moment.CODEC.listOf().<Set<Moment>>xmap(Set::copyOf, List::copyOf).optionalFieldOf("moments", Set.of()).forGetter(Page::moments),
        Moment.CODEC.listOf().<Set<Moment>>xmap(Set::copyOf, List::copyOf).optionalFieldOf("photos", Set.of()).forGetter(Page::photos),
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
        photos = Sets.immutableEnumSet(photos);
        coats = List.copyOf(coats);
    }

    public boolean has(Step step) {
        return steps.contains(step);
    }

    /** Places for pictures on the page of a species. */
    public static int places(DinosaurSpecies species) {
        return Moment.of(species).size();
    }

    /** How many of them have one. */
    public int pictures(DinosaurSpecies species) {
        return (int) Moment.of(species).stream().filter(photos::contains).count();
    }

    /** 0 for no skull yet, 1 for copper, 2 for silver and 3 for gold. */
    public int skulls(DinosaurSpecies species) {
        int metal = 0;
        while (metal < METALS && toGo(species, metal + 1) == 0) {
            metal++;
        }
        return metal;
    }

    /** Pictures and steps that are still missing for this metal, without what the ones before it need. */
    private int toGo(DinosaurSpecies species, int metal) {
        boolean young = species.offspring() != null;
        return switch (metal) {
            case 1 -> Math.max(half(species) - pictures(species), 0);
            case 2 -> lacks(Step.EGG) + (young ? lacks(Step.RAISED) : 0);
            default -> places(species) - Math.max(pictures(species), half(species)) + (young ? lacks(Step.BRED) : 0) + lacks(Step.FOUND);
        };
    }

    /** How far he is with what this metal needs on top of the ones before it, from 0 to 1. */
    public float progress(DinosaurSpecies species, int metal) {
        boolean young = species.offspring() != null;
        int all = switch (metal) {
            case 1 -> half(species);
            case 2 -> young ? 2 : 1;
            default -> places(species) - half(species) + (young ? 2 : 1);
        };
        return 1.0F - (float) toGo(species, metal) / all;
    }

    private static int half(DinosaurSpecies species) {
        return (places(species) + 1) / 2;
    }

    private int lacks(Step step) {
        return has(step) ? 0 : 1;
    }

    /** @param metal 1 for copper, 2 for silver, 3 for gold */
    public boolean hasTaken(int metal) {
        return (taken & 1 << metal) != 0;
    }

    /** Whether he has earned this skull, and it is still in the book. */
    public boolean offers(DinosaurSpecies species, int metal) {
        return metal >= 1 && metal <= skulls(species) && !hasTaken(metal);
    }

    public Page take(int metal) {
        return new Page(steps, moments, photos, coats, first, male, female, ridden, fossil, trophy, taken | 1 << metal);
    }

    public boolean isComplete(DinosaurSpecies species) {
        return skulls(species) == METALS;
    }

    /** What to do next for it, as the end of a translation key, or null if there is nothing left. */
    public @Nullable String missing(DinosaurSpecies species) {
        if (!has(Step.SEEN)) {
            return Step.SEEN.getSerializedName();
        }
        int metal = skulls(species) + 1;
        boolean young = species.offspring() != null;
        return switch (metal) {
            case 1 -> toGo(species, 1) == 1 ? "picture" : "pictures";
            case 2 -> !has(Step.EGG) ? Step.EGG.getSerializedName() : Step.RAISED.getSerializedName();
            case 3 -> pictures(species) < places(species) ? places(species) - pictures(species) == 1 ? "picture" : "pictures"
                : young && !has(Step.BRED) ? Step.BRED.getSerializedName() : fossil ? "trophy" : "fossil";
            default -> null;
        };
    }

    /** How many pictures {@link #missing} is about. */
    public int missingPictures(DinosaurSpecies species) {
        return (skulls(species) == 0 ? half(species) : places(species)) - pictures(species);
    }

    /** Whether one more thing brings the next skull. */
    public boolean isNearSkull(DinosaurSpecies species) {
        int metal = skulls(species) + 1;
        return metal <= METALS && has(Step.SEEN) && toGo(species, metal) == 1;
    }

    public Page with(Step step) {
        return has(step) ? this : new Page(plus(steps, step), moments, photos, coats, first, male, female, ridden, fossil, trophy, taken);
    }

    public Page with(Moment moment) {
        return moments.contains(moment) ? this : new Page(plus(steps, Step.WATCHED), plus(moments, moment), photos, coats, first, male, female, ridden, fossil, trophy, taken);
    }

    /** He has a picture of it doing this. */
    public Page photographed(Moment moment) {
        Page watched = with(moment);
        return photos.contains(moment) ? watched : new Page(watched.steps, watched.moments, plus(photos, moment), coats, first, male, female, ridden, fossil, trophy, taken);
    }

    private static <T> Set<T> plus(Set<T> set, T one) {
        return Sets.union(set, Set.of(one));
    }

    public Page seen(Sighting sighting) {
        return has(Step.SEEN) ? this : new Page(plus(steps, Step.SEEN), moments, photos, coats, Optional.of(sighting), male, female, ridden, fossil, trophy, taken);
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
        return new Page(steps, moments, photos, all, first, male, female, ridden, fossil, trophy, taken);
    }

    public boolean hasMet(boolean female) {
        return female ? this.female : male;
    }

    public Page met(boolean female) {
        return hasMet(female) ? this : new Page(steps, moments, photos, coats, first, male || !female, this.female || female, ridden, fossil, trophy, taken);
    }

    public Page rode() {
        return ridden ? this : new Page(steps, moments, photos, coats, first, male, female, true, fossil, trophy, taken);
    }

    /** @param leavesTrophy whether there is one of this species */
    public Page found(boolean fossil, boolean trophy, boolean leavesTrophy) {
        boolean bones = this.fossil || fossil;
        boolean prize = this.trophy || trophy;
        return new Page(bones && (prize || !leavesTrophy) ? plus(steps, Step.FOUND) : steps, moments, photos, coats, first, male, female, ridden, bones, prize, taken);
    }

    private static void write(FriendlyByteBuf buffer, Page page) {
        buffer.writeEnumSet(Sets.newEnumSet(page.steps, Step.class), Step.class);
        buffer.writeEnumSet(Sets.newEnumSet(page.moments, Moment.class), Moment.class);
        buffer.writeEnumSet(Sets.newEnumSet(page.photos, Moment.class), Moment.class);
        buffer.writeCollection(page.coats, (to, coat) -> to.writeEnum(coat.body()).writeEnum(coat.accent()).writeBoolean(coat.strange()));
        buffer.writeOptional(page.first, (to, first) -> to.writeVarInt(first.day()).writeResourceLocation(first.biome()).writeVarInt(first.distance()).writeBoolean(first.noticed()));
        buffer.writeByte((page.male ? 1 : 0) | (page.female ? 2 : 0) | (page.ridden ? 4 : 0) | (page.fossil ? 8 : 0) | (page.trophy ? 16 : 0));
        buffer.writeByte(page.taken);
    }

    private static Page read(FriendlyByteBuf buffer) {
        Set<Step> steps = buffer.readEnumSet(Step.class);
        Set<Moment> moments = buffer.readEnumSet(Moment.class);
        Set<Moment> photos = buffer.readEnumSet(Moment.class);
        List<Coat> coats = buffer.readList(from -> new Coat(from.readEnum(DinosaurColor.class), from.readEnum(DinosaurColor.class), from.readBoolean()));
        Optional<Sighting> first = buffer.readOptional(from -> new Sighting(from.readVarInt(), from.readResourceLocation(), from.readVarInt(), from.readBoolean()));
        int flags = buffer.readByte();
        return new Page(steps, moments, photos, coats, first, (flags & 1) != 0, (flags & 2) != 0, (flags & 4) != 0, (flags & 8) != 0, (flags & 16) != 0, buffer.readByte());
    }
}
