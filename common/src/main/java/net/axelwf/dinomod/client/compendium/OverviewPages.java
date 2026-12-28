package net.axelwf.dinomod.client.compendium;

import static net.axelwf.dinomod.client.compendium.CompendiumScreen.LEFT;
import static net.axelwf.dinomod.client.compendium.CompendiumScreen.PAGE;
import static net.axelwf.dinomod.client.compendium.CompendiumScreen.RIGHT;
import static net.axelwf.dinomod.client.compendium.CompendiumScreen.TOP;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.axelwf.dinomod.client.compendium.Animals.Filter;
import net.axelwf.dinomod.client.compendium.Canvas.Align;
import net.axelwf.dinomod.client.compendium.Canvas.Icon;
import net.axelwf.dinomod.client.renderer.Portraits;
import net.axelwf.dinomod.client.renderer.Portraits.Shot;
import net.axelwf.dinomod.compendium.Page;
import net.axelwf.dinomod.compendium.Step;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;

/** All animals as cards, 32 at once. */
final class OverviewPages {
    /** On both pages together. */
    static final int CARDS = 32;
    private static final int COLUMNS = 4;
    private static final int PER_PAGE = CARDS / 2;
    private static final int WIDTH = 46;
    private static final int HEIGHT = 42;
    private static final int STEP_X = 53;
    private static final int STEP_Y = 45;
    private static final int SPECIES_PER_PRINT = 3;
    /** The frame of a card: without a skull, with copper, silver and gold. */
    private static final int[][] FRAMES = {{0xFFD8C494, 0xFFF6ECCA, 0xFFB59C6C, 0xFF8F7549}, {0xFFFFB796, 0xFFD67B5B, 0xFFA75A40, 0xFF5A271A}, {0xFFFFFFFF, 0xFFB4BEC5, 0xFF7D8A94, 0xFF424C55}, {0xFFFFF0A8, 0xFFF2C64A, 0xFFCF942A, 0xFF8D5A18}};
    private static final int HOVER = 0xFFC0392B;
    /** Two for each metal. */
    static final int MARKS = 6;
    private static final int YELLOW = 0xFCDC78;

    private OverviewPages() {
    }

    static int spreads(Filter filter) {
        return Math.max((Animals.of(filter).size() + CARDS - 1) / CARDS, 1);
    }

    static void draw(Canvas canvas, CompendiumScreen screen) {
        List<EntityType<?>> all = Animals.all();
        int seen = (int) all.stream().filter(type -> CompendiumClient.page(type).has(Step.SEEN)).count();
        canvas.title(Component.translatable("compendium.dinomod.animals"), LEFT, TOP - 1, PAGE * 2 / 3);
        canvas.text(Component.translatable("compendium.dinomod.animals.seen", seen, all.size()), LEFT + PAGE, TOP + 5, Canvas.PALE_INK, Align.RIGHT, 90);
        filters(canvas, screen);
        skulls(canvas, all);
        // The way so far: one footprint for every three animals.
        int prints = (all.size() + SPECIES_PER_PRINT - 1) / SPECIES_PER_PRINT;
        for (int i = 0; i < prints; i++) {
            canvas.icon(Icon.FOOTPRINT, RIGHT + i * 10 + 2, TOP + 18 + 7 * (i % 2), i < seen / SPECIES_PER_PRINT || seen == all.size() ? 0xFFFFFFFF : 0x40FFFFFF);
        }
        List<EntityType<?>> shown = Animals.of(screen.filter());
        int first = screen.spread() * CARDS;
        for (int i = 0; i < Math.min(CARDS, shown.size() - first); i++) {
            int place = i % PER_PAGE;
            card(canvas, screen, shown.get(first + i), (i < PER_PAGE ? LEFT : RIGHT) + place % COLUMNS * STEP_X, TOP + 40 + place / COLUMNS * STEP_Y);
        }
        screen.footer(canvas, screen.spread() * 2 + 1, screen.canTurn(-1), screen.canTurn(1), 0);
    }

    private static void filters(Canvas canvas, CompendiumScreen screen) {
        int taken = 0;
        for (Filter filter : Filter.values()) {
            taken += canvas.font.width(name(filter)) + 16;
        }
        int gap = Math.min(Math.max(PAGE - taken, 0) / (Filter.values().length - 1), 6);
        // Long words of other languages get less room each.
        int tooMuch = Math.max(taken + gap * (Filter.values().length - 1) - PAGE, 0);
        int x = LEFT;
        for (Filter filter : Filter.values()) {
            int width = canvas.font.width(name(filter)) + 16 - (tooMuch + Filter.values().length - 1) / Filter.values().length;
            if (filter == screen.filter()) {
                canvas.plate(x, TOP + 19, width, 15, Canvas.PAPER[0], Canvas.CARD, Canvas.PAPER[3], Canvas.INK);
            } else {
                canvas.plate(x, TOP + 19, width, 15, Canvas.PAPER[1], Canvas.PAPER[3], Canvas.PAPER[4], Canvas.PAPER[5]);
            }
            canvas.icon(filter.icon, x + 3, TOP + 22);
            canvas.text(name(filter), x + 14, TOP + 23, Canvas.INK, Align.LEFT, width - 16);
            canvas.button(x, TOP + 19, width, 15, () -> screen.choose(filter));
            x += width + gap;
        }
    }

    private static Component name(Filter filter) {
        return Component.translatable("compendium.dinomod.filter." + filter.name().toLowerCase(Locale.ROOT));
    }

    private static void skulls(Canvas canvas, List<EntityType<?>> all) {
        for (int metal = 1; metal <= 3; metal++) {
            int x = RIGHT + (metal - 1) * 44;
            canvas.art(IconArt.skull(all.getFirst(), metal), x, TOP - 3, 0xFFFFFFFF);
            canvas.text(Integer.toString(TrophyPages.count(metal)), x + 20, TOP + 3, Canvas.INK, Align.LEFT);
            canvas.hint(x, TOP - 3, 36, 16, Component.translatable("compendium.dinomod.metal." + metal));
        }
        canvas.text(Component.translatable("compendium.dinomod.skulls"), RIGHT + PAGE, TOP + 3, Canvas.PALE_INK, Align.RIGHT, 70);
    }

    private static void card(Canvas canvas, CompendiumScreen screen, EntityType<?> type, int x, int y) {
        Page page = CompendiumClient.page(type);
        boolean seen = page.has(Step.SEEN);
        canvas.fill(x + 1, y + 1, WIDTH, HEIGHT, Canvas.SHADOW);
        if (seen) {
            int[] frame = FRAMES[page.skulls(DinosaurSpecies.of(type))];
            canvas.plate(x, y, WIDTH, HEIGHT, frame);
            canvas.fill(x + 2, y + 2, WIDTH - 4, HEIGHT - 4, frame[3]);
            canvas.fill(x + 3, y + 3, WIDTH - 6, HEIGHT - 6, Canvas.CARD);
            canvas.portrait(Portraits.get(Shot.of(type, Portraits.YAW + 2.0F, Portraits.PITCH, (WIDTH - 8) * canvas.scale, (HEIGHT - 14) * canvas.scale)), x + 4, y + 4, 0xFFFFFFFF);
        } else {
            canvas.fill(x, y, WIDTH, HEIGHT, Canvas.PAPER[4]);
            canvas.fill(x + 1, y + 1, WIDTH - 2, HEIGHT - 2, Canvas.PAPER[3]);
            canvas.portrait(Portraits.get(Shot.of(type, Portraits.YAW + 2.0F, Portraits.PITCH, (WIDTH - 6) * canvas.scale, (HEIGHT - 15) * canvas.scale).flatten()), x + 3, y + 3, Canvas.BLACK);
        }
        if (seen) {
            DinosaurSpecies species = DinosaurSpecies.of(type);
            for (int i = 0; i < MARKS; i++) {
                boolean done = isMarked(species, page, i);
                canvas.fill(x + 6 + i * 6, y + HEIGHT - 7, 4, 3, done ? Canvas.PALE_INK : Canvas.PAPER[3]);
                if (done) {
                    canvas.fill(x + 6 + i * 6, y + HEIGHT - 7, 4, 2, 0xFFD9A032);
                }
            }
        } else {
            canvas.text("???", x + WIDTH / 2 + 1, y + HEIGHT - 10, Canvas.INK, Align.MIDDLE);
        }
        if (canvas.isOver(x, y, WIDTH, HEIGHT)) {
            canvas.frame(x - 1, y - 1, WIDTH + 2, HEIGHT + 2, HOVER);
            canvas.hint(x, y, WIDTH, HEIGHT, tooltip(type, page));
        }
        canvas.button(x, y, WIDTH, HEIGHT, () -> screen.show(type));
    }

    /** Its name if he knows it, how many of its pictures he has, and what is missing next. */
    static List<Component> tooltip(EntityType<?> type, Page page) {
        DinosaurSpecies species = DinosaurSpecies.of(type);
        List<Component> lines = new ArrayList<>();
        lines.add(page.has(Step.SEEN) ? type.getDescription() : Component.translatable("compendium.dinomod.unknown"));
        if (page.has(Step.SEEN)) {
            lines.add(pictures(page.pictures(species), Page.places(species)).copy().withStyle(ChatFormatting.GRAY));
        }
        lines.add(page.isComplete(species) ? Component.translatable("compendium.dinomod.complete").withStyle(ChatFormatting.GOLD)
            : page.has(Step.SEEN) ? Component.translatable("compendium.dinomod.next", todo(type, page)).withColor(YELLOW) : lives(type).copy().withColor(YELLOW));
        return lines;
    }

    static Component todo(EntityType<?> type, Page page) {
        DinosaurSpecies species = DinosaurSpecies.of(type);
        return Component.translatable("compendium.dinomod.todo." + page.missing(species), page.missingPictures(species));
    }

    static Component pictures(int taken, int places) {
        return Component.translatable("compendium.dinomod.pictures", taken, places);
    }

    /** Whether this one of the two marks for each metal is filled. */
    static boolean isMarked(DinosaurSpecies species, Page page, int mark) {
        return page.progress(species, mark / 2 + 1) * 2.0F >= mark % 2 + 1;
    }

    /** How far he is with a page, for those that are closest to their next skull. */
    static float progress(EntityType<?> type) {
        DinosaurSpecies species = DinosaurSpecies.of(type);
        Page page = CompendiumClient.page(type);
        return page.progress(species, 1) + page.progress(species, 2) + page.progress(species, 3);
    }

    /** What each skull of this page needs, and what of that is done. */
    static List<Component> requirements(EntityType<?> type, Page page) {
        DinosaurSpecies species = DinosaurSpecies.of(type);
        int places = Page.places(species);
        int half = (places + 1) / 2;
        int taken = page.pictures(species);
        boolean young = species.offspring() != null;
        List<Component> lines = new ArrayList<>();
        lines.add(metal(1));
        lines.add(line(pictures(Math.min(taken, half), half), taken >= half));
        lines.add(metal(2));
        lines.add(line(step(Step.EGG), page.has(Step.EGG)));
        if (young) {
            lines.add(line(step(Step.RAISED), page.has(Step.RAISED)));
        }
        lines.add(metal(3));
        lines.add(line(pictures(taken, places), taken >= places));
        if (young) {
            lines.add(line(step(Step.BRED), page.has(Step.BRED)));
        }
        lines.add(line(step(Step.FOUND), page.has(Step.FOUND)));
        return lines;
    }

    private static Component metal(int metal) {
        return Component.translatable("compendium.dinomod.metal." + metal).withColor(Canvas.METAL[metal - 1] & 0xFFFFFF);
    }

    private static Component step(Step step) {
        return Component.translatable("compendium.dinomod.step." + step.getSerializedName());
    }

    private static Component line(Component text, boolean done) {
        return Component.literal("  ").append(text).withStyle(done ? ChatFormatting.GREEN : ChatFormatting.GRAY);
    }

    static Component lives(EntityType<?> type) {
        List<Component> lands = CompendiumClient.guide().home(type).lands().stream().<Component>map(land -> Component.translatable("compendium.dinomod.habitat." + land.getSerializedName())).toList();
        return lands.isEmpty() ? Component.empty() : lands.size() == 1 ? Component.translatable("compendium.dinomod.lives", lands.getFirst()) : Component.translatable("compendium.dinomod.lives.two", lands.getFirst(), lands.get(1));
    }
}
