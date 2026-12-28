package net.axelwf.dinomod.client.compendium;

import static net.axelwf.dinomod.client.compendium.CompendiumScreen.LEFT;
import static net.axelwf.dinomod.client.compendium.CompendiumScreen.PAGE;
import static net.axelwf.dinomod.client.compendium.CompendiumScreen.RIGHT;
import static net.axelwf.dinomod.client.compendium.CompendiumScreen.TOP;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.axelwf.dinomod.client.compendium.Canvas.Align;
import net.axelwf.dinomod.client.compendium.Canvas.Hold;
import net.axelwf.dinomod.client.renderer.Portraits;
import net.axelwf.dinomod.client.renderer.Portraits.Shot;
import net.axelwf.dinomod.compendium.Page;
import net.axelwf.dinomod.compendium.Step;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.compendium.Trophies;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Every trophy there is, found or only as a sketch, and the skulls he has earned with his pages. */
final class TrophyPages {
    private static final int PER_SHELF = 9;
    private static final int SHELVES = 2;
    private static final int PENCIL = 0xFFB3A07C;
    private static final int PENCIL_DARK = 0xFF8B7A62;
    private static final int PENCIL_PALE = 0xFFCBB88E;
    private static final int YELLOW = 0xFCDC78;
    private static final int[][] METAL_BARS = {{0xFFFFB796, 0xFFC4674A}, {0xFFEEF3F4, 0xFF929DA6}, {0xFFFFF0A8, 0xFFE3A322}};
    private static final String[] PHOTOS = {"photo_copper", "photo_silver", "photo_gold"};

    private TrophyPages() {
    }

    /** How many species have at least this skull. */
    private static int skulls(EntityType<?> type) {
        return CompendiumClient.page(type).skulls(DinosaurSpecies.of(type));
    }

    static int count(int metal) {
        return (int) Animals.all().stream().filter(type -> skulls(type) >= metal).count();
    }

    /** Each species once with its best metal, gold first. */
    static List<EntityType<?>> earned() {
        return Animals.all().stream().filter(type -> skulls(type) > 0).sorted(Comparator.comparingInt((EntityType<?> type) -> -skulls(type))).toList();
    }

    static int spreads() {
        return Math.max((earned().size() + PER_SHELF * SHELVES - 1) / (PER_SHELF * SHELVES), 1);
    }

    static void draw(Canvas canvas, CompendiumScreen screen) {
        trophies(canvas, screen);
        skulls(canvas, screen);
        screen.footer(canvas, screen.spread() * 2 + 1, screen.canTurn(-1), screen.canTurn(1), 0);
    }

    static boolean has(Item trophy) {
        EntityType<?> species = Trophies.species(trophy);
        return species != null && CompendiumClient.page(species).trophy();
    }

    private static void trophies(Canvas canvas, CompendiumScreen screen) {
        int all = 0;
        int found = 0;
        for (Trophies group : Trophies.values()) {
            List<Item> items = group.items();
            int mine = (int) items.stream().filter(TrophyPages::has).count();
            all += items.size();
            found += mine;
            int y = TOP + 19 + group.ordinal() * 50;
            canvas.heading(Component.translatable("compendium.dinomod.trophies." + group.key()), LEFT, y, PAGE, Component.literal(mine + " / " + items.size()));
            for (int i = 0; i < items.size(); i++) {
                place(canvas, screen, items.get(i), LEFT + i * 30, y + 11);
            }
        }
        canvas.title(Component.translatable("compendium.dinomod.trophies"), LEFT, TOP - 1, PAGE * 2 / 3);
        canvas.text(Component.translatable("compendium.dinomod.count", found, all), LEFT + PAGE, TOP + 5, Canvas.PALE_INK, Align.RIGHT, 60);
    }

    private static void place(Canvas canvas, CompendiumScreen screen, Item trophy, int x, int y) {
        EntityType<?> species = Trophies.species(trophy);
        Page page = CompendiumClient.page(species);
        boolean met = page.has(Step.SEEN);
        Shot shape = Shot.of(species, Portraits.SIDE, 0.0F, 20 * canvas.scale, 8 * canvas.scale).flatten();
        if (page.trophy()) {
            canvas.fill(x + 1, y + 1, 26, 34, 0x5A5A401E);
            canvas.fill(x, y, 26, 34, 0xFFF8F0D6);
            canvas.fill(x, y + 33, 26, 1, Canvas.PAPER[4]);
            canvas.fill(x + 25, y, 1, 34, Canvas.PAPER[3]);
            canvas.fill(x + 3, y + 22, 20, 1, Canvas.PAPER[3]);
            canvas.art(IconArt.shape(trophy), x + 6, y + 6, 0x505A401E);
            canvas.item(new ItemStack(trophy), x + 5, y + 5);
            canvas.above(() -> canvas.picture("pin", x + 11, y + 1, 4, 4));
            canvas.portrait(Portraits.get(shape), x + 3, y + 24, Canvas.PALE_INK);
        } else {
            canvas.dashed(x, y, 26, 34, PENCIL_PALE, 2, 2);
            canvas.art(IconArt.sketch(trophy), x + 5, y + 5, 0xFFFFFFFF);
            if (met) {
                canvas.portrait(Portraits.get(shape), x + 3, y + 24, PENCIL);
            } else {
                canvas.text("?", x + 14, y + 24, PENCIL_DARK, Align.MIDDLE);
            }
        }
        if (canvas.isOver(x, y, 26, 34)) {
            List<Component> lines = new ArrayList<>();
            lines.add(page.trophy() || met ? trophy.getDescription() : Component.translatable("compendium.dinomod.unknown"));
            if (!page.trophy() && met) {
                lines.add(OverviewPages.lives(species).copy().withColor(YELLOW));
            }
            canvas.hint(x, y, 26, 34, lines);
        }
        canvas.button(x, y, 26, 34, () -> screen.show(species));
    }

    private static void skulls(Canvas canvas, CompendiumScreen screen) {
        int all = Animals.all().size();
        canvas.title(Component.translatable("compendium.dinomod.skulls"), RIGHT, TOP - 1, PAGE * 2 / 3);
        canvas.text(Component.translatable("compendium.dinomod.skulls.hint"), RIGHT + PAGE, TOP + 5, Canvas.PALE_INK, Align.RIGHT, 80);
        for (int metal = 1; metal <= 3; metal++) {
            int x = RIGHT + (metal - 1) * 70;
            String photo = PHOTOS[metal - 1];
            canvas.photo(x, TOP + 21, 60, 48, null, () -> canvas.photograph(photo, x + 3, TOP + 24, 60, 48), metal == 2 ? Hold.CORNERS : Hold.TAPE);
            canvas.text(Component.translatable("compendium.dinomod.metal." + metal), x + 1, TOP + 80, Canvas.INK, Align.LEFT, 48);
            canvas.text(Integer.toString(count(metal)), x + 66, TOP + 80, Canvas.INK, Align.RIGHT);
            canvas.bar(x, TOP + 90, 66, (float) count(metal) / all, METAL_BARS[metal - 1][0], METAL_BARS[metal - 1][1], 2);
        }
        canvas.heading(Component.translatable("compendium.dinomod.shelf"), RIGHT, TOP + 100, PAGE, null);
        List<EntityType<?>> earned = earned();
        int first = screen.spread() * PER_SHELF * SHELVES;
        for (int shelf = 0; shelf < SHELVES; shelf++) {
            int y = TOP + 128 + shelf * 23;
            canvas.picture("shelf", RIGHT, y, 207, 7);
            for (int i = 0; i < PER_SHELF && first + shelf * PER_SHELF + i < earned.size(); i++) {
                EntityType<?> species = earned.get(first + shelf * PER_SHELF + i);
                int x = RIGHT + 4 + i * 22;
                canvas.art(IconArt.skull(species, skulls(species)), x, y - 16, 0xFFFFFFFF);
                canvas.hint(x, y - 16, 16, 16, OverviewPages.tooltip(species, CompendiumClient.page(species)));
                canvas.button(x, y - 16, 16, 16, () -> screen.show(species));
            }
        }
        if (earned.isEmpty()) {
            canvas.text(Component.translatable("compendium.dinomod.shelf.empty"), RIGHT, TOP + 117, Canvas.PALE_INK, Align.LEFT, PAGE);
        }
        near(canvas, screen);
    }

    /** Those with only one step to go for the next skull. */
    private static void near(Canvas canvas, CompendiumScreen screen) {
        int y = TOP + 162;
        canvas.heading(Component.translatable("compendium.dinomod.near"), RIGHT, y, PAGE, null);
        List<EntityType<?>> near = Animals.all().stream().filter(type -> CompendiumClient.page(type).isNearSkull(DinosaurSpecies.of(type)))
            .sorted(Comparator.comparingDouble((EntityType<?> type) -> -OverviewPages.progress(type))).limit(3).toList();
        if (near.isEmpty()) {
            canvas.paragraph(Component.translatable("compendium.dinomod.near.none"), RIGHT, y + 14, PAGE, Canvas.PALE_INK, 2);
        }
        for (int i = 0; i < near.size(); i++) {
            EntityType<?> species = near.get(i);
            Page page = CompendiumClient.page(species);
            int row = y + 11 + i * 17;
            canvas.art(IconArt.skullShape(species), RIGHT, row, Canvas.DARK);
            canvas.fill(RIGHT + 15, row + 10, 4, 4, Canvas.METAL[skulls(species)]);
            Component name = page.has(Step.SEEN) ? species.getDescription() : Component.translatable("compendium.dinomod.unknown");
            int end = canvas.text(Component.translatable("compendium.dinomod.near.name", name), RIGHT + 23, row + 5, Canvas.INK, Align.LEFT, 110);
            canvas.text(OverviewPages.todo(species, page), RIGHT + 23 + end + 5, row + 5, Canvas.PALE_INK, Align.LEFT, PAGE - 28 - end);
            canvas.button(RIGHT, row, PAGE, 16, () -> screen.show(species));
        }
    }
}
