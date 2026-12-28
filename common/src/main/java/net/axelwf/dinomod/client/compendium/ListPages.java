package net.axelwf.dinomod.client.compendium;

import java.util.Comparator;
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
import net.axelwf.dinomod.compendium.Trophies;
import net.axelwf.dinomod.compendium.goal.GoalsView;
import net.axelwf.dinomod.fossil.DigLand;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** What the book shows on its pages of goals, animals, trophies and fossils, here all at once on the glass. */
final class ListPages {
    private static final int LEFT = Glass.LEFT + 10;
    private static final int TOP = Glass.TOP + 28;
    private static final int WIDTH = Glass.WIDTH - 20;
    /** Two columns on most of them. */
    private static final int HALF = 285;
    private static final int RIGHT = LEFT + WIDTH - HALF;
    private static final int BOTTOM = Glass.TOP + Glass.HEIGHT - 8;
    private static final int YELLOW = 0xFCDC78;
    /** Of a skull: copper, silver and gold. */
    private static final int[] METAL = {0xFFE58A68, 0xFFBCC6CC, 0xFFFCD840};

    private ListPages() {
    }

    private static Component text(String key, Object... details) {
        return Component.translatable("compendium.dinomod." + key, details);
    }

    private static Component name(EntityType<?> type) {
        return CompendiumClient.page(type).has(Step.SEEN) ? type.getDescription() : text("unknown");
    }

    /** Nobody finds out the name of an animal that he has not seen. */
    private static boolean isWanted(ComputerScreen screen, EntityType<?> type) {
        return !screen.isSearching() || CompendiumClient.page(type).has(Step.SEEN) && screen.matches(type.getDescription());
    }

    // ---- all animals

    private static final int CARDS = 10;
    private static final int CARD_WIDTH = 55;
    private static final int CARD_HEIGHT = 40;

    static void animals(Canvas canvas, ComputerScreen screen) {
        List<EntityType<?>> all = Animals.all();
        long seen = all.stream().filter(type -> CompendiumClient.page(type).has(Step.SEEN)).count();
        canvas.text(text("animals.seen", seen, all.size()), LEFT, TOP + 1, Glass.AMBER[0], Align.LEFT, 130);
        int x = LEFT + 140;
        for (Filter filter : Filter.values()) {
            Component name = text("filter." + filter.name().toLowerCase(Locale.ROOT));
            int width = Glass.width(canvas, name, 70);
            Glass.key(canvas, x, TOP - 2, width, name, filter == screen.filter(), Glass.AMBER, () -> screen.choose(filter));
            x += width + 3;
        }
        x = LEFT + WIDTH - 3 * 44 + 8;
        for (int metal = 1; metal <= 3; metal++) {
            canvas.art(IconArt.skull(all.getFirst(), metal), x, TOP - 4, Glass.WHITE);
            canvas.text(Integer.toString(TrophyPages.count(metal)), x + 19, TOP + 1, METAL[metal - 1], Align.LEFT);
            canvas.hint(x, TOP - 4, 36, 16, text("metal." + metal));
            x += 44;
        }
        List<EntityType<?>> shown = Animals.of(screen.filter()).stream().filter(type -> isWanted(screen, type)).toList();
        if (shown.isEmpty()) {
            canvas.text(text("mine.nobody"), LEFT + WIDTH / 2, TOP + 120, Glass.AMBER[2], Align.MIDDLE, WIDTH);
        }
        for (int i = 0; i < Math.min(shown.size(), 6 * CARDS); i++) {
            card(canvas, screen, shown.get(i), LEFT + i % CARDS * 58 + 1, TOP + 17 + i / CARDS * 43);
        }
    }

    private static void card(Canvas canvas, ComputerScreen screen, EntityType<?> type, int x, int y) {
        Page page = CompendiumClient.page(type);
        boolean seen = page.has(Step.SEEN);
        boolean over = canvas.isOver(x, y, CARD_WIDTH, CARD_HEIGHT);
        int skulls = page.skulls(DinosaurSpecies.of(type));
        int color = skulls == 0 ? Glass.AMBER[seen ? 3 : 4] : METAL[skulls - 1];
        canvas.fill(x, y, CARD_WIDTH, CARD_HEIGHT, Glass.dim(Glass.AMBER[4], over ? 150 : seen ? 80 : 35));
        canvas.frame(x, y, CARD_WIDTH, CARD_HEIGHT, over ? Glass.AMBER[1] : Glass.dim(color, 150));
        Glass.corners(canvas, x, y, CARD_WIDTH, CARD_HEIGHT, 5, over ? Glass.AMBER[0] : color);
        Shot shot = Shot.of(type, Portraits.YAW + 2.0F, Portraits.PITCH, (CARD_WIDTH - 6) * canvas.scale, (CARD_HEIGHT - 11) * canvas.scale);
        if (seen) {
            Glass.portrait(canvas, Portraits.get(shot), x + 3, y + 3, Glass.BRIGHT);
        } else {
            canvas.portrait(Portraits.get(shot.flatten()), x + 3, y + 3, Glass.AMBER[4]);
        }
        for (int i = 0; seen && i < OverviewPages.MARKS; i++) {
            canvas.fill(x + 7 + i * 7, y + CARD_HEIGHT - 6, 5, 2, OverviewPages.isMarked(DinosaurSpecies.of(type), page, i) ? Glass.AMBER[1] : Glass.AMBER[4]);
        }
        canvas.hint(x, y, CARD_WIDTH, CARD_HEIGHT, OverviewPages.tooltip(type, page));
        canvas.button(x, y, CARD_WIDTH, CARD_HEIGHT, () -> screen.show(type));
    }

    // ---- goals and album

    private static final int PICTURE_WIDTH = 88;
    private static final int PICTURE_HEIGHT = 50;
    private static final int PICTURES = 9;

    static int albumRows() {
        return Math.max((Pictures.all().size() + 2) / 3 - 3, 0);
    }

    static void goals(Canvas canvas, ComputerScreen screen) {
        GoalsView view = CompendiumClient.goals();
        Glass.panel(canvas, LEFT, TOP + 2, HALF, BOTTOM - TOP - 2, text("goals"), Glass.AMBER);
        for (int i = 0; i < view.stages().size(); i++) {
            int number = i + 1;
            int x = LEFT + 14 + i * 52;
            boolean reached = number <= view.stage();
            if (number < view.stages().size()) {
                boolean passed = number < view.stage();
                Glass.glow(canvas, x + 20, TOP + 23, 30, 1, Glass.AMBER[passed ? 1 : 4], Glass.AMBER[passed ? 3 : 4]);
            }
            canvas.fill(x, TOP + 14, 18, 18, Glass.DARK);
            canvas.frame(x, TOP + 14, 18, 18, Glass.AMBER[number == view.stage() ? 0 : reached ? 1 : 4]);
            canvas.item(new ItemStack(view.stages().get(i)), x + 1, TOP + 15);
            if (!reached) {
                canvas.above(() -> canvas.fill(x + 1, TOP + 15, 16, 16, Glass.dim(Glass.DARK, 170)));
            }
            canvas.hint(x, TOP + 14, 18, 18, GoalsPages.name(number));
        }
        canvas.text(GoalsPages.name(view.stage()), LEFT + 14, TOP + 38, Glass.AMBER[0], Align.LEFT, HALF - 28);
        if (view.goals().isEmpty()) {
            canvas.paragraph(text("goals.none"), LEFT + 14, TOP + 60, HALF - 28, Glass.AMBER[1], 4);
        }
        for (int i = 0; i < view.goals().size(); i++) {
            goal(canvas, screen, view.goals().get(i), TOP + 54 + i * 70);
        }
        album(canvas, screen);
    }

    private static void goal(Canvas canvas, ComputerScreen screen, GoalsView.Entry goal, int y) {
        int x = LEFT + 10;
        int width = HALF - 20;
        canvas.fill(x, y, width, 63, Glass.dim(Glass.AMBER[4], 70));
        canvas.fill(x, y + 62, width, 1, Glass.AMBER[3]);
        canvas.fill(x + 6, y + 6, PICTURE_WIDTH, PICTURE_HEIGHT, Glass.dim(Glass.BLUE[4], 120));
        Glass.frame(canvas, x + 6, y + 6, PICTURE_WIDTH, PICTURE_HEIGHT, true);
        goal.animal().ifPresent(animal -> {
            Pictures.Key mine = Pictures.newest(animal);
            if (mine != null) {
                canvas.portrait(Pictures.get(mine, PICTURE_WIDTH * canvas.scale, PICTURE_HEIGHT * canvas.scale), x + 6, y + 6, Glass.WHITE);
            } else {
                Shot shot = Shot.of(animal, Portraits.YAW, Portraits.PITCH, (PICTURE_WIDTH - 8) * canvas.scale, (PICTURE_HEIGHT - 6) * canvas.scale).doing(Animals.stance(CompendiumClient.guide().home(animal).scene()));
                boolean seen = CompendiumClient.page(animal).has(Step.SEEN);
                canvas.portrait(Portraits.get(seen ? shot.glowing() : shot.flatten()), x + 10, y + 9, seen ? Glass.WHITE : Glass.BLUE[3]);
            }
            canvas.button(x + 6, y + 6, PICTURE_WIDTH, PICTURE_HEIGHT, () -> screen.show(animal));
        });
        goal.item().ifPresent(item -> canvas.large(new ItemStack(item), x + 6 + PICTURE_WIDTH / 2 - 16, y + 15));
        int left = x + PICTURE_WIDTH + 16;
        canvas.text(goal.title(), left, y + 8, Glass.AMBER[0], Align.LEFT, width - PICTURE_WIDTH - 22);
        canvas.paragraph(goal.hint(), left, y + 21, width - PICTURE_WIDTH - 22, Glass.AMBER[1], 4, 9);
    }

    private static void album(Canvas canvas, ComputerScreen screen) {
        List<Pictures.Key> pictures = Pictures.all();
        Component count = text(pictures.size() == 1 ? "album.picture" : "album.pictures", pictures.size());
        Glass.panel(canvas, RIGHT, TOP + 2, HALF, BOTTOM - TOP - 2, text("album"), Glass.AMBER);
        int wide = Math.min(canvas.font.width(count) - 1, 100);
        canvas.fill(RIGHT + HALF - 18 - wide, TOP + 2, wide + 8, 1, Glass.DARK);
        canvas.text(count, RIGHT + HALF - 14, TOP - 1, Glass.AMBER[2], Align.RIGHT, 100);
        int first = screen.scrolled(albumRows()) * 3;
        for (int i = 0; i < PICTURES; i++) {
            int x = RIGHT + 7 + i % 3 * 92;
            int y = TOP + 14 + i / 3 * 86;
            boolean there = first + i < pictures.size();
            int height = PICTURE_HEIGHT + 11;
            Glass.frame(canvas, x, y, PICTURE_WIDTH - 1, height, there);
            if (!there) {
                canvas.icon(Icon.CAMERA, x + PICTURE_WIDTH / 2 - 5, y + height / 2 - 4, 0x60FFFFFF);
                canvas.hint(x, y, PICTURE_WIDTH, height, text("album.hint"));
                continue;
            }
            Pictures.Key key = pictures.get(first + i);
            canvas.portrait(Pictures.get(key, (PICTURE_WIDTH - 1) * canvas.scale, height * canvas.scale), x, y, Glass.WHITE);
            canvas.text(key.moment().isPresent() ? Viewfinder.name(key) : key.species().getDescription(), x + 1, y + height + 3, Glass.AMBER[1], Align.LEFT, PICTURE_WIDTH - 2);
            canvas.text(key.species().getDescription(), x + 1, y + height + 12, Glass.AMBER[3], Align.LEFT, PICTURE_WIDTH - 2);
            canvas.hint(x, y, PICTURE_WIDTH, height + 20, List.of(key.species().getDescription(), Viewfinder.name(key).copy().withStyle(ChatFormatting.GRAY)));
            canvas.button(x, y, PICTURE_WIDTH, height + 20, () -> screen.show(key.species()));
        }
    }

    // ---- trophies and skulls

    static void trophies(Canvas canvas, ComputerScreen screen) {
        int all = 0;
        int found = 0;
        Glass.panel(canvas, LEFT, TOP + 2, HALF, BOTTOM - TOP - 2, text("trophies"), Glass.AMBER);
        int step = (BOTTOM - TOP - 14) / Trophies.values().length;
        for (Trophies group : Trophies.values()) {
            List<Item> items = group.items();
            int mine = (int) items.stream().filter(TrophyPages::has).count();
            all += items.size();
            found += mine;
            int y = TOP + 13 + group.ordinal() * step;
            heading(canvas, text("trophies." + group.key()), LEFT + 10, y, HALF - 20, mine + " / " + items.size());
            for (int i = 0; i < items.size(); i++) {
                trophy(canvas, screen, items.get(i), LEFT + 12 + i * 38, y + 13);
            }
        }
        count(canvas, LEFT, found, all);
        skulls(canvas, screen);
    }

    private static void count(Canvas canvas, int left, int found, int all) {
        Component count = text("count", found, all);
        int wide = canvas.font.width(count) - 1;
        canvas.fill(left + HALF - 18 - wide, TOP + 2, wide + 8, 1, Glass.DARK);
        canvas.text(count, left + HALF - 14, TOP - 1, Glass.AMBER[2], Align.RIGHT, 100);
    }

    /** With a line behind it. */
    private static void heading(Canvas canvas, Component text, int x, int y, int width, String right) {
        int taken = canvas.font.width(right) + 4;
        canvas.text(right, x + width, y, Glass.AMBER[2], Align.RIGHT);
        int end = x + canvas.text(text, x, y, Glass.AMBER[1], Align.LEFT, width - taken - 10) + 5;
        canvas.fill(end, y + 4, Math.max(x + width - taken - end, 0), 1, Glass.AMBER[4]);
    }

    private static void trophy(Canvas canvas, ComputerScreen screen, Item trophy, int x, int y) {
        EntityType<?> species = Trophies.species(trophy);
        Page page = CompendiumClient.page(species);
        boolean met = page.has(Step.SEEN);
        boolean lit = isWanted(screen, species);
        Glass.pocket(canvas, x + 5, y, trophy, page.trophy());
        Shot shape = Shot.of(species, Portraits.SIDE, 0.0F, 28 * canvas.scale, 10 * canvas.scale).flatten();
        if (met) {
            canvas.portrait(Portraits.get(shape), x, y + 21, Glass.AMBER[!lit ? 4 : page.trophy() ? 1 : 3]);
        }
        if (canvas.isOver(x, y, 28, 32)) {
            Component name = page.trophy() || met ? trophy.getDescription() : text("unknown");
            canvas.hint(x, y, 28, 32, page.trophy() || !met ? List.of(name) : List.of(name, OverviewPages.lives(species).copy().withColor(YELLOW)));
        }
        canvas.button(x, y, 28, 32, () -> screen.show(species));
    }

    /** Every species has its place, in the order of the book. */
    private static void skulls(Canvas canvas, ComputerScreen screen) {
        List<EntityType<?>> all = Animals.all();
        Glass.panel(canvas, RIGHT, TOP + 2, HALF, 174, text("skulls"), Glass.AMBER);
        count(canvas, RIGHT, TrophyPages.earned().size(), all.size());
        for (int metal = 1; metal <= 3; metal++) {
            int x = RIGHT + 10 + (metal - 1) * 90;
            canvas.text(text("metal." + metal), x, TOP + 12, METAL[metal - 1], Align.LEFT, 60);
            canvas.text(Integer.toString(TrophyPages.count(metal)), x + 82, TOP + 12, Glass.AMBER[0], Align.RIGHT);
            Glass.bar(canvas, x, TOP + 22, 82, (float) TrophyPages.count(metal) / all.size(), Glass.WHITE, METAL[metal - 1]);
        }
        for (int i = 0; i < all.size(); i++) {
            EntityType<?> species = all.get(i);
            Page page = CompendiumClient.page(species);
            int x = RIGHT + 10 + i % 12 * 22;
            int y = TOP + 34 + i / 12 * 27;
            boolean lit = isWanted(screen, species);
            int skulls = page.skulls(DinosaurSpecies.of(species));
            canvas.fill(x, y + 18, 18, 1, Glass.AMBER[skulls > 0 && lit ? 2 : 4]);
            canvas.art(skulls > 0 ? IconArt.skull(species, skulls) : IconArt.skullShape(species), x + 1, y + 1, skulls > 0 ? lit ? Glass.WHITE : 0x50FFFFFF : 0xFF2A1C0C);
            canvas.hint(x, y, 18, 19, OverviewPages.tooltip(species, page));
            canvas.button(x, y, 18, 19, () -> screen.show(species));
        }
        near(canvas, screen);
    }

    /** Those with only one step to go for the next skull. */
    private static void near(Canvas canvas, ComputerScreen screen) {
        int y = TOP + 187;
        Glass.panel(canvas, RIGHT, y, HALF, BOTTOM - y, text("near"), Glass.BLUE);
        List<EntityType<?>> near = Animals.all().stream().filter(type -> CompendiumClient.page(type).isNearSkull(DinosaurSpecies.of(type)))
            .sorted(Comparator.comparingDouble((EntityType<?> type) -> -OverviewPages.progress(type))).limit(4).toList();
        if (near.isEmpty()) {
            canvas.paragraph(text("near.none"), RIGHT + 10, y + 12, HALF - 20, Glass.BLUE[1], 3);
        }
        for (int i = 0; i < near.size(); i++) {
            EntityType<?> species = near.get(i);
            Page page = CompendiumClient.page(species);
            int row = y + 8 + i * 18;
            canvas.art(IconArt.skullShape(species), RIGHT + 8, row, Glass.dim(METAL[page.skulls(DinosaurSpecies.of(species))], 200));
            int end = canvas.text(text("near.name", name(species)), RIGHT + 30, row + 5, Glass.BLUE[0], Align.LEFT, 120);
            canvas.text(OverviewPages.todo(species, page), RIGHT + 35 + end, row + 5, Glass.BLUE[1], Align.LEFT, HALF - 45 - end);
            canvas.button(RIGHT + 4, row, HALF - 8, 17, () -> screen.show(species));
        }
    }

    // ---- fossils

    static void fossils(Canvas canvas, ComputerScreen screen) {
        List<EntityType<?>> all = Animals.all();
        canvas.text(text("count", all.stream().filter(type -> CompendiumClient.page(type).fossil()).count(), all.size()), LEFT, TOP + 1, Glass.AMBER[0], Align.LEFT, 80);
        canvas.text(text("fossils.hint"), LEFT + WIDTH, TOP + 1, Glass.AMBER[2], Align.RIGHT, WIDTH - 90);
        for (int i = 0; i < FossilPages.LANDS.size(); i++) {
            land(canvas, screen, i, i % 2 == 0 ? LEFT : RIGHT, TOP + 18 + i / 2 * 65);
        }
    }

    private static void land(Canvas canvas, ComputerScreen screen, int number, int x, int y) {
        DigLand land = FossilPages.LANDS.get(number);
        List<EntityType<?>> species = CompendiumClient.guide().digs().getOrDefault(land, List.of());
        String key = "dig." + land.getSerializedName();
        Glass.panel(canvas, x, y, HALF, 60, text(key), Glass.AMBER);
        String count = species.stream().filter(type -> CompendiumClient.page(type).fossil()).count() + " / " + species.size();
        int wide = canvas.font.width(count) - 1;
        canvas.fill(x + HALF - 18 - wide, y, wide + 8, 1, Glass.DARK);
        canvas.text(count, x + HALF - 14, y - 3, Glass.AMBER[2], Align.RIGHT);
        canvas.frame(x + 7, y + 8, 32, 21, Glass.AMBER[3]);
        canvas.part(Canvas.texture("dig_sites"), x + 8, y + 9, number * 30, 0, 30, 19, FossilPages.LANDS.size() * 30, 19, 0xFFD8C8A8);
        canvas.paragraph(text(key + ".sign"), x + 7, y + 33, 62, Glass.AMBER[2], 3, 8);
        // Up to 20 fit.
        for (int i = 0; i < species.size(); i++) {
            EntityType<?> type = species.get(i);
            Page page = CompendiumClient.page(type);
            int slotX = x + 76 + i % 10 * 20;
            int slotY = y + 9 + i / 10 * 21;
            Item fossil = FossilPages.fossil(type);
            Glass.pocket(canvas, slotX, slotY, fossil, page.fossil());
            if (screen.isSearching() && isWanted(screen, type)) {
                canvas.frame(slotX - 1, slotY - 1, 20, 20, Glass.WHITE);
            }
            if (canvas.isOver(slotX, slotY, 18, 18)) {
                Component name = page.fossil() ? type.getDescription() : name(type);
                canvas.hint(slotX, slotY, 18, 18, page.fossil() ? List.of(name) : List.of(name, FossilPages.digs(type).copy().withColor(YELLOW)));
            }
            canvas.button(slotX, slotY, 18, 18, () -> screen.show(type));
        }
    }
}
