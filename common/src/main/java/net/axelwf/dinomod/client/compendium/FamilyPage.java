package net.axelwf.dinomod.client.compendium;

import dev.architectury.networking.NetworkManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.axelwf.dinomod.client.compendium.Canvas.Align;
import net.axelwf.dinomod.client.renderer.HologramFigure;
import net.axelwf.dinomod.client.renderer.Portraits;
import net.axelwf.dinomod.client.renderer.Portraits.Shot;
import net.axelwf.dinomod.client.renderer.Portraits.Subject;
import net.axelwf.dinomod.entity.DinosaurColor;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.entity.Nature;
import net.axelwf.dinomod.entity.Stat;
import net.axelwf.dinomod.entity.Talents;
import net.axelwf.dinomod.family.Families.Way;
import net.axelwf.dinomod.family.Family;
import net.axelwf.dinomod.family.Origin;
import net.axelwf.dinomod.family.Relative;
import net.axelwf.dinomod.family.Unborn;
import net.axelwf.dinomod.network.AskFamilyPayload;
import net.axelwf.dinomod.zoo.Exhibit;
import net.axelwf.dinomod.zoo.StandPose;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** A family in three rows: grandparents, parents and all their young. Blue is what comes from the father, amber what comes from the mother, and white what is new. */
final class FamilyPage {
    private static final int LEFT = Glass.LEFT + 10;
    private static final int TOP = Glass.TOP + 28;
    private static final int CARD_WIDTH = 106;
    private static final int CARD_HEIGHT = 66;
    private static final int STEP = CARD_WIDTH + 6;
    private static final int COLUMNS = 4;
    private static final int[] ROWS = {TOP + 16, TOP + 108, TOP + 200};
    /** Parents stand in the middle below theirs. */
    private static final int[] PARENTS = {LEFT + STEP / 2, LEFT + STEP * 5 / 2};
    /** Between the ends of the two wires, from the middle of a card. */
    private static final int PLUG = 14;
    private static final int DETAILS = LEFT + COLUMNS * STEP + 4;
    private static final int DETAILS_WIDTH = Glass.LEFT + Glass.WIDTH - 10 - DETAILS;
    private static final int DETAILS_HEIGHT = Glass.HEIGHT - 38;
    private static final int BOTTOM = Glass.TOP + Glass.HEIGHT - 10;
    /** A wild one is worth breeding for a stat with so many points. */
    private static final int GOOD = 30;
    private static final int[] HIS = Glass.BLUE;
    private static final int[] HERS = Glass.AMBER;
    /** Milliseconds until it asks again, because eggs hatch and animals learn. */
    private static final long PATIENCE = 5000L;
    private static final float TURN = 24.0F;

    /** What the server has said, or null as long as it has not. */
    private static @Nullable Optional<Family> answer;
    private static @Nullable UUID chosen;

    private final ComputerScreen screen;
    private int first;
    private long asked;
    private @Nullable HologramFigure figure;
    private @Nullable Relative drawn;

    FamilyPage(ComputerScreen screen) {
        this.screen = screen;
    }

    /** Somebody in a place, or the empty place. */
    private record Card(int x, int y, @Nullable Relative relative, @Nullable Unborn unborn) {
        private int middle() {
            return x + CARD_WIDTH / 2;
        }
    }

    static void receive(Optional<Family> family) {
        answer = family;
        family.ifPresent(now -> chosen = chosen != null && now.relative(chosen) != null ? chosen : now.chosen());
    }

    static void forget() {
        answer = null;
        chosen = null;
    }

    void open() {
        ask(Optional.ofNullable(chosen), Way.TO);
    }

    /** Shows the family of this one. */
    void show(UUID animal) {
        ask(Optional.of(animal), Way.TO);
        chosen = animal;
    }

    private void ask(Optional<UUID> animal, Way way) {
        asked = Util.getMillis();
        int number = answer == null ? 0 : answer.map(Family::number).orElse(0);
        NetworkManager.sendToServer(new AskFamilyPayload(animal, way, number));
    }

    private void go(Optional<UUID> animal, Way way) {
        chosen = animal.orElse(null);
        first = 0;
        screen.click();
        ask(animal, way);
    }

    void scroll(int step) {
        first += step;
    }

    private static Component text(String key, Object... details) {
        return Component.translatable("compendium.dinomod.family." + key, details);
    }

    // ---- drawing

    void draw(Canvas canvas) {
        if (Util.getMillis() - asked > PATIENCE) {
            ask(Optional.ofNullable(chosen), Way.STAY);
        }
        Family family = answer == null ? null : answer.orElse(null);
        if (family == null) {
            if (answer != null) {
                canvas.text(text("none"), Glass.LEFT + Glass.WIDTH / 2, Glass.TOP + Glass.HEIGHT / 2, Glass.AMBER[1], Align.MIDDLE, Glass.WIDTH - 40);
            }
            return;
        }
        Relative star = family.relative(chosen == null ? family.chosen() : chosen);
        if (star == null) {
            return;
        }
        header(canvas, family, star);
        List<Card> cards = cards(canvas, family);
        cards.forEach(card -> frame(canvas, family, card, card.relative != null && card.relative.id().equals(star.id())));
        cards.forEach(card -> pictures(canvas, family, card));
        cards.forEach(card -> words(canvas, family, card));
        details(canvas, family, star);
    }

    private void header(Canvas canvas, Family family, Relative star) {
        int right = LEFT + 3 * STEP + CARD_WIDTH;
        for (int i = 0; i < 2; i++) {
            Component whose = text(i == 0 ? "from_mother" : "from_father");
            int[] tones = i == 0 ? HERS : HIS;
            right -= canvas.font.width(whose) - 1;
            canvas.text(whose, right, TOP + 1, tones[1]);
            right -= 9;
            canvas.fill(right, TOP + 2, 5, 5, tones[1]);
            right -= 10;
        }
        canvas.text(text("title", family.species().getDescription(), name(family, star)), LEFT, TOP + 1, Glass.AMBER[0], Align.LEFT, right - LEFT);
        if (family.families() > 1) {
            Glass.arrow(canvas, LEFT, BOTTOM - 2, false, Glass.AMBER, () -> go(Optional.empty(), Way.PREVIOUS));
            Glass.arrow(canvas, LEFT + 16, BOTTOM - 2, true, Glass.AMBER, () -> go(Optional.empty(), Way.NEXT));
            canvas.text(family.number() == 0 ? text("families", family.families()) : text("number", family.number(), family.families()), LEFT + 35, BOTTOM + 1, Glass.AMBER[2], Align.LEFT, 150);
        }
    }

    private static Component name(Family family, Relative relative) {
        return relative.name().<Component>map(Component::literal).orElseGet(() -> family.species().getDescription());
    }

    /** Everybody in his place, and the wires between them. */
    private List<Card> cards(Canvas canvas, Family family) {
        List<Card> cards = new ArrayList<>();
        List<Optional<Relative>> parents = List.of(family.father(), family.mother());
        boolean alone = family.number() == 0;
        for (int i = 0; i < 2; i++) {
            Relative parent = parents.get(i).orElse(null);
            Card card = new Card(PARENTS[i], ROWS[1], parent, null);
            cards.add(card);
            Origin origin = parent == null ? null : parent.origin().orElse(null);
            for (int k = 0; k < 2 && parent != null; k++) {
                Relative grandparent = origin == null ? null : (k == 0 ? origin.father() : origin.mother()).orElse(null);
                Card above = new Card(LEFT + (2 * i + k) * STEP, ROWS[0], grandparent, null);
                cards.add(above);
                if (grandparent != null) {
                    Glass.wire(canvas, above.middle(), ROWS[0] + CARD_HEIGHT, card.middle() + (k == 0 ? -PLUG : PLUG), ROWS[1], ROWS[0] + CARD_HEIGHT + 12, k == 0 ? HIS : HERS);
                }
            }
        }
        int count = family.children().size() + family.unborn().size();
        int shown = Math.min(count, COLUMNS);
        first = Math.clamp(first, 0, count - shown);
        int left = LEFT + (COLUMNS - shown) * STEP / 2;
        List<Card> young = new ArrayList<>();
        for (int i = first; i < first + shown; i++) {
            boolean born = i < family.children().size();
            young.add(new Card(left + (i - first) * STEP, ROWS[2], born ? family.children().get(i) : null, born ? null : family.unborn().get(i - family.children().size())));
        }
        if (!alone) {
            // Hers first, so that his wires cross over them.
            for (int i = 1; i >= 0; i--) {
                if (parents.get(i).isPresent()) {
                    for (Card card : young) {
                        Glass.wire(canvas, PARENTS[i] + CARD_WIDTH / 2, ROWS[1] + CARD_HEIGHT, card.middle() + (i == 0 ? -PLUG : PLUG), ROWS[2], ROWS[1] + CARD_HEIGHT + (i == 0 ? 8 : 16), i == 0 ? HIS : HERS);
                    }
                }
            }
        }
        cards.addAll(young);
        if (count > shown) {
            int right = LEFT + 3 * STEP + CARD_WIDTH;
            Glass.arrow(canvas, right - 30, BOTTOM - 2, false, Glass.AMBER, () -> scroll(-1));
            Glass.arrow(canvas, right - 14, BOTTOM - 2, true, Glass.AMBER, () -> scroll(1));
            canvas.text(text("young", first + 1, first + shown, count), right - 35, BOTTOM + 1, Glass.AMBER[2], Align.RIGHT, 150);
        }
        return cards;
    }

    private void frame(Canvas canvas, Family family, Card card, boolean on) {
        int x = card.x;
        int y = card.y;
        canvas.fill(x, y, CARD_WIDTH, CARD_HEIGHT, Glass.DARK);
        if (card.unborn != null) {
            canvas.fill(x, y, CARD_WIDTH, CARD_HEIGHT, Glass.dim(Glass.BLUE[4], 90));
            canvas.dashed(x, y, CARD_WIDTH, CARD_HEIGHT, Glass.BLUE[2], 3, 2);
            return;
        }
        if (card.relative == null) {
            canvas.dashed(x, y, CARD_WIDTH, CARD_HEIGHT, Glass.AMBER[4], 3, 2);
            canvas.text("?", card.middle(), y + CARD_HEIGHT / 2 - 4, Glass.AMBER[3], Align.MIDDLE);
            canvas.hint(x, y, CARD_WIDTH, CARD_HEIGHT, text("unknown"));
            return;
        }
        Relative relative = card.relative;
        boolean isNew = relative.origin().filter(FamilyPage::isMutant).isPresent();
        boolean over = canvas.isOver(x, y, CARD_WIDTH, CARD_HEIGHT);
        canvas.fill(x, y, CARD_WIDTH, CARD_HEIGHT, Glass.dim(Glass.AMBER[4], on ? 150 : over ? 110 : 70));
        canvas.frame(x, y, CARD_WIDTH, CARD_HEIGHT, isNew ? Glass.WHITE : Glass.AMBER[on ? 1 : 4]);
        if (isNew || on) {
            canvas.frame(x - 1, y - 1, CARD_WIDTH + 2, CARD_HEIGHT + 2, Glass.dim(isNew ? Glass.WHITE : Glass.AMBER[1], 70));
        }
        Glass.corners(canvas, x, y, CARD_WIDTH, CARD_HEIGHT, 5, isNew ? Glass.WHITE : Glass.AMBER[1]);
        canvas.button(x, y, CARD_WIDTH, CARD_HEIGHT, () -> {
            chosen = relative.id();
            screen.click();
        });
        if (y == ROWS[0] && relative.origin().isPresent() && family.here().contains(relative.id())) {
            lead(canvas, x + CARD_WIDTH - 18, y - 7, true, relative.id());
        }
        if (family.parents().contains(relative.id())) {
            lead(canvas, x + CARD_WIDTH - 18, y + CARD_HEIGHT, false, relative.id());
        }
    }

    /** A small tab at the edge of a card that leads to another family. */
    private void lead(Canvas canvas, int x, int y, boolean up, UUID animal) {
        boolean over = canvas.isOver(x, y, 13, 7);
        canvas.fill(x, y, 13, 7, Glass.DARK);
        canvas.fill(x, y, 13, 7, Glass.dim(Glass.BLUE[2], over ? 200 : 110));
        for (int i = 0; i < 3; i++) {
            canvas.fill(x + 6 - i, up ? y + 2 + i : y + 4 - i, 1 + 2 * i, 1, Glass.BLUE[0]);
        }
        canvas.hint(x, y, 13, 7, text(up ? "up" : "down"));
        canvas.button(x, y, 13, 7, () -> go(Optional.of(animal), up ? Way.TO : Way.DOWN));
    }

    private static boolean isMutant(Origin origin) {
        return origin.mutated().isPresent() || origin.newColor().isPresent();
    }

    /** Icons and portraits, all behind each other, because each kind is drawn at once. */
    private void pictures(Canvas canvas, Family family, Card card) {
        int x = card.x;
        int y = card.y;
        if (card.unborn != null) {
            Shot shot = Shot.of(family.species(), 25.0F, 14.0F, 34 * canvas.scale, 46 * canvas.scale).colored(card.unborn.colors()).glowing();
            // Those that are born alive have no egg.
            canvas.portrait(Portraits.get(card.unborn.place() == Unborn.Place.MOTHER ? shot.from(Portraits.YAW, Portraits.PITCH).newborn() : shot.as(Subject.EGG)), x + 5, y + 7, Glass.WHITE);
        }
        if (card.relative == null) {
            return;
        }
        Relative relative = card.relative;
        boolean here = family.here().contains(relative.id());
        Glass.portrait(canvas, Portraits.get(Shot.of(family.species(), Portraits.YAW, 8.0F, 52 * canvas.scale, 34 * canvas.scale).of(relative.female()).colored(relative.colors())), x + 2, y + 3, here ? Glass.BRIGHT : Glass.FADED);
        List<Stat> stats = stats(family);
        Glass.nature(canvas, Nature.of(relative.talents(), stats.size()), x + CARD_WIDTH - 12, y + 15, 255);
        for (int i = 0; i < stats.size(); i++) {
            Glass.stat(canvas, stats.get(i), x + 4 + i % COLUMNS * 25, statY(y, i, stats.size()));
        }
    }

    private static int statY(int y, int number, int count) {
        return count > 2 * COLUMNS ? y + 38 + number / COLUMNS * 9 : y + 40 + number / COLUMNS * 12;
    }

    private static List<Stat> stats(Family family) {
        return DinosaurSpecies.of(family.species()).stats().stream().sorted(Comparator.comparingInt(Stat::ordinal)).toList();
    }

    private void words(Canvas canvas, Family family, Card card) {
        int x = card.x;
        int y = card.y;
        if (card.unborn != null) {
            Unborn unborn = card.unborn;
            canvas.paragraph(text(unborn.place().getSerializedName(), unborn.minutes(), unborn.count()), x + 44, y + 8, CARD_WIDTH - 47, Glass.BLUE[1], 4);
            canvas.fill(x + 6, y + CARD_HEIGHT - 9, CARD_WIDTH - 12, 3, Glass.BLUE[4]);
            canvas.fill(x + 6, y + CARD_HEIGHT - 9, Math.round((CARD_WIDTH - 12) * unborn.progress()), 3, Glass.BLUE[1]);
            return;
        }
        if (card.relative == null) {
            return;
        }
        Relative relative = card.relative;
        Origin origin = relative.origin().orElse(null);
        boolean here = family.here().contains(relative.id());
        boolean isNew = origin != null && isMutant(origin);
        canvas.text(name(family, relative), x + 56, y + 5, Glass.AMBER[here ? 0 : 2], Align.LEFT, 40);
        sign(canvas, relative.female(), x + CARD_WIDTH - 9, y + 5);
        canvas.text(text("level", relative.level()), x + 56, y + 16, isNew ? Glass.WHITE : Glass.AMBER[1], Align.LEFT, 37);
        if (origin == null) {
            // Those from before there were levels have no points from birth.
            if (relative.talents().total() > 0) {
                canvas.text(text("wild", relative.talents().total()), x + 56, y + 27, Glass.AMBER[2], Align.LEFT, 48);
            }
        } else {
            int i = 0;
            for (int region : relative.colors().keySet().stream().sorted().toList()) {
                boolean fresh = origin.newColor().filter(one -> one == region).isPresent();
                canvas.fill(x + 56 + i * 8, y + 28, 7, 7, fresh ? Glass.WHITE : Glass.AMBER[4]);
                canvas.fill(x + 57 + i * 8, y + 29, 5, 5, 0xFF000000 | relative.colors().get(region).rgb());
                i++;
            }
        }
        List<Stat> stats = stats(family);
        for (int i = 0; i < stats.size(); i++) {
            Stat stat = stats.get(i);
            int points = relative.talents().points(stat);
            canvas.text(Integer.toString(points), x + 15 + i % COLUMNS * 25, statY(y, i, stats.size()) + 1, color(origin, stat, points), Align.LEFT);
        }
        if (!here) {
            canvas.hint(x, y, CARD_WIDTH, CARD_HEIGHT, List.of(name(family, relative), text("gone").copy().withStyle(ChatFormatting.GRAY)));
        }
    }

    private static int color(@Nullable Origin origin, Stat stat, int points) {
        if (origin == null) {
            return Glass.AMBER[points >= GOOD ? 0 : 2];
        }
        return origin.mutated().filter(one -> one == stat).isPresent() ? Glass.WHITE : (origin.paternal().contains(stat) ? HIS : HERS)[1];
    }

    private static void sign(Canvas canvas, boolean female, int x, int y) {
        canvas.text(female ? "\u2640" : "\u2642", x, y, (female ? HERS : HIS)[1], Align.LEFT);
    }

    // ---- the chosen one

    private void details(Canvas canvas, Family family, Relative star) {
        int x = DETAILS;
        int y = TOP;
        int width = DETAILS_WIDTH;
        Glass.panel(canvas, x, y, width, DETAILS_HEIGHT, null, Glass.AMBER);
        Glass.ring(canvas, x + width / 2, y + 62, 54, 8, Glass.BLUE[3], 0);
        Glass.ring(canvas, x + width / 2, y + 62, 48, 6, Glass.BLUE[3], 4);
        hologram(canvas, family, star, x + width / 2, y + 65, width - 10, 58);
        Component name = name(family, star);
        Component level = text("level.long", star.level());
        int room = width - 24 - canvas.font.width(level);
        int end = x + 7 + canvas.text(name, x + 7, y + 74, Glass.AMBER[0], Align.LEFT, room);
        sign(canvas, star.female(), end + 3, y + 74);
        canvas.text(level, x + width - 7, y + 74, Glass.AMBER[1], Align.RIGHT, 70);
        List<Stat> stats = stats(family);
        Nature nature = Nature.of(star.talents(), stats.size());
        Glass.nature(canvas, nature, x + 7, y + 85, 255);
        canvas.text(nature.title(), x + 20, y + 86, Glass.AMBER[0], Align.LEFT, width - 28);
        Origin origin = star.origin().orElse(null);
        news(canvas, star, origin, x, y + 98, width);

        // From which of the two it has each of its points.
        boolean child = family.children().contains(star);
        Relative father = child ? family.father().orElse(null) : origin == null ? null : origin.father().orElse(null);
        Relative mother = child ? family.mother().orElse(null) : origin == null ? null : origin.mother().orElse(null);
        int[] columns = {x + 32, x + 62, x + 100};
        if (origin != null) {
            canvas.text("\u2642", columns[0] + 1, y + 127, HIS[1], Align.MIDDLE);
            canvas.text("\u2640", columns[1] + 1, y + 127, HERS[1], Align.MIDDLE);
        }
        canvas.text(name, columns[2] + 1, y + 127, Glass.AMBER[0], Align.MIDDLE, 48);
        int step = Math.min(126 / stats.size(), 15);
        for (int i = 0; i < stats.size(); i++) {
            int row = y + 140 + i * step;
            canvas.fill(x + 6, row + step - 4, width - 12, 1, Glass.AMBER[4]);
            inheritance(canvas, star.talents(), origin, father, mother, stats.get(i), columns, row);
        }
        for (int i = 0; i < stats.size(); i++) {
            Glass.stat(canvas, stats.get(i), x + 8, y + 140 + i * step);
            canvas.hint(x + 6, y + 139 + i * step, width - 12, step, Component.translatable("stat.dinomod." + stats.get(i).getSerializedName()));
        }
    }

    /** What is new about it, or how much is new in its whole line. */
    private static void news(Canvas canvas, Relative star, @Nullable Origin origin, int x, int y, int width) {
        int mutations = star.talents().mutations();
        if (origin == null) {
            if (star.talents().total() > 0) {
                canvas.text(text("wild.long", star.talents().total()), x + 7, y + 3, Glass.AMBER[2], Align.LEFT, width - 14);
            }
            canvas.text(text("unknown.short"), x + 7, y + 13, Glass.AMBER[3], Align.LEFT, width - 14);
            return;
        }
        if (!isMutant(origin)) {
            canvas.text(text(mutations == 0 ? "mutations.none" : "mutations", mutations, Talents.MOST_MUTATED), x + 7, y + 8, Glass.AMBER[2], Align.LEFT, width - 14);
            return;
        }
        canvas.fill(x + 6, y, width - 12, 24, 0x1AFFFFFF);
        canvas.fill(x + 6, y, 2, 24, Glass.WHITE);
        canvas.text(text("mutation", mutations, Talents.MOST_MUTATED), x + 12, y + 3, Glass.WHITE, Align.LEFT, width - 22);
        DinosaurColor color = origin.newColor().map(star.colors()::get).orElse(null);
        Component stat = origin.mutated().<Component>map(one -> Component.translatable("stat.dinomod." + one.getSerializedName())).orElse(Component.empty());
        canvas.text(color == null ? stat : origin.mutated().isEmpty() ? text("mutation.color") : text("mutation.both", stat), x + 12, y + 13, 0xFFC8D8E0, Align.LEFT, width - 32);
        if (color != null) {
            canvas.fill(x + width - 16, y + 13, 8, 8, Glass.WHITE);
            canvas.fill(x + width - 15, y + 14, 6, 6, 0xFF000000 | color.rgb());
        }
    }

    /** One row: his points, hers, and an arrow from those it has. */
    private static void inheritance(Canvas canvas, Talents talents, @Nullable Origin origin, @Nullable Relative father, @Nullable Relative mother, Stat stat, int[] columns, int y) {
        int points = talents.points(stat);
        if (origin == null) {
            canvas.text(Integer.toString(points), columns[2] + 1, y + 1, color(null, stat, points), Align.MIDDLE);
            return;
        }
        boolean his = origin.paternal().contains(stat);
        int[] tones = his ? HIS : HERS;
        int from = columns[his ? 0 : 1];
        canvas.fill(from - 9, y - 1, 19, 11, Glass.dim(tones[2], 110));
        canvas.frame(from - 9, y - 1, 19, 11, tones[1]);
        for (int i = 0; i < 2; i++) {
            Relative parent = i == 0 ? father : mother;
            canvas.text(parent == null ? "?" : Integer.toString(parent.talents().points(stat)), columns[i] + 1, y + 1, his == (i == 0) ? tones[0] : Glass.AMBER[3], Align.MIDDLE);
        }
        for (int x = from + 13; x < columns[2] - 13; x += 4) {
            if (!his || Math.abs(x - columns[1]) > 9) {
                canvas.fill(x, y + 4, 2, 1, tones[1]);
            }
        }
        for (int i = 0; i < 3; i++) {
            canvas.fill(columns[2] - 13 + i, y + 2 + i, 1, 5 - 2 * i, tones[1]);
        }
        boolean isNew = origin.mutated().filter(one -> one == stat).isPresent();
        canvas.text(Integer.toString(isNew ? points - 1 : points), columns[2] + 1, y + 1, isNew ? Glass.WHITE : tones[1], Align.MIDDLE);
        if (isNew) {
            canvas.text("+1", columns[2] + 9, y + 1, Glass.WHITE, Align.LEFT);
        }
    }

    private void hologram(Canvas canvas, Family family, Relative star, int x, int y, int width, int height) {
        if (figure == null || drawn == null || !drawn.id().equals(star.id()) || !drawn.colors().equals(star.colors()) || figure.isOutdated()) {
            Exhibit exhibit = new Exhibit(family.species(), DinosaurSpecies.of(family.species()), star.female(), 1.0F, star.colors(), Optional.empty(), false);
            figure = new HologramFigure(exhibit, StandPose.usual(exhibit, false), false, Minecraft.getInstance().level);
            drawn = star;
        }
        figure.advance(Util.getMillis() / 50.0, true);
        float scale = figure.scaleFor(width, height);
        figure.draw(canvas.graphics(), x, y, scale, 60.0F + figure.seconds() * 360.0F / TURN % 360.0F);
    }
}
