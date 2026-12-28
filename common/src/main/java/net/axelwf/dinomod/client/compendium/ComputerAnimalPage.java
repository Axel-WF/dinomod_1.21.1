package net.axelwf.dinomod.client.compendium;

import dev.architectury.networking.NetworkManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.client.compendium.AnimalPage.Line;
import net.axelwf.dinomod.client.compendium.Canvas.Align;
import net.axelwf.dinomod.client.compendium.Canvas.Icon;
import net.axelwf.dinomod.client.renderer.HologramFigure;
import net.axelwf.dinomod.client.renderer.Portraits;
import net.axelwf.dinomod.client.renderer.Portraits.Shot;
import net.axelwf.dinomod.client.renderer.Portraits.Subject;
import net.axelwf.dinomod.client.screen.StatIcons;
import net.axelwf.dinomod.compendium.Coat;
import net.axelwf.dinomod.compendium.Moment;
import net.axelwf.dinomod.compendium.Page;
import net.axelwf.dinomod.compendium.Step;
import net.axelwf.dinomod.compendium.Trophies;
import net.axelwf.dinomod.entity.DinosaurColor;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.entity.Levels;
import net.axelwf.dinomod.entity.Likeness;
import net.axelwf.dinomod.entity.Nature;
import net.axelwf.dinomod.entity.Stat;
import net.axelwf.dinomod.network.TakeSkullPayload;
import net.axelwf.dinomod.roster.OwnedView;
import net.axelwf.dinomod.zoo.Exhibit;
import net.axelwf.dinomod.zoo.MetalSkull;
import net.axelwf.dinomod.zoo.StandPose;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** One animal, with a big hologram that one can turn and pose. The same steps open its parts as in the book. Beside it the strengths of the species, or of one of his own. */
final class ComputerAnimalPage {
    private static final int LEFT = Glass.LEFT + 10;
    private static final int TOP = Glass.TOP + 30;
    private static final int WIDTH = 286;
    private static final int STAGE_Y = TOP + 50;
    private static final int STAGE_HEIGHT = 166;
    private static final int FLOOR = STAGE_Y + 126;
    private static final int MIDDLE = LEFT + WIDTH / 2 + 4;
    private static final int RIGHT_WIDTH = 280;
    private static final int RIGHT = Glass.LEFT + Glass.WIDTH - 10 - RIGHT_WIDTH;
    private static final int PHOTO_WIDTH = 88;
    private static final int PHOTO_HEIGHT = 34;
    private static final int YELLOW = 0xFCDC78;
    private static final float TURN = 24.0F;
    private static final float DRAG = 0.8F;
    private static final float PLAYER_HEIGHT = 1.8F;
    /** Blocks between two lines of the ruler. The first one with enough room between them is taken. */
    private static final float[] RULERS = {0.1F, 0.25F, 0.5F, 1.0F, 2.0F, 5.0F, 10.0F};
    private static final int RULER_HEIGHT = 104;
    private static final int FAVORITES = 3;
    private static final float FAVORITES_TIME = 2.0F;
    /** A full bar is as many points as its best stat has, but at least this many. */
    private static final int LEAST_FULL = 40;
    private static final int[] BORN = {0xFFFFD98A, 0xFFF0A02C};
    private static final int[] MUTATED = {0xFFFFFFFF, 0xFFFFFFFF};
    private static final int[] TRAINED = {0xFFB4ECFF, 0xFF4CB4E4};

    private final ComputerScreen screen;
    private @Nullable EntityType<?> type;
    /** Nobody for the species as such. */
    private @Nullable UUID own;
    private boolean female;
    private @Nullable Coat coat;
    private StandPose pose = StandPose.STANDING;
    private boolean turns = true;
    private boolean natural;
    private float angle;
    private float last;
    private @Nullable HologramFigure figure;
    private @Nullable Look drawn;
    private @Nullable DinosaurEntity likeness;

    /** Everything the hologram depends on. */
    private record Look(EntityType<?> type, boolean female, Map<Integer, DinosaurColor> colors, StandPose pose, float grown) {
    }

    ComputerAnimalPage(ComputerScreen screen) {
        this.screen = screen;
    }

    void show(EntityType<?> type, @Nullable UUID own) {
        this.type = type;
        this.own = own;
        coat = null;
        // Of some species only the males have antlers or a crest.
        female = !CompendiumClient.page(type).male();
        pose = StandPose.STANDING;
        angle = 60.0F;
        likeness = Likeness.of(type, false, Map.of(), 1.0F, Minecraft.getInstance().level);
    }

    static boolean isOnStage(double x, double y) {
        return x >= LEFT && x < LEFT + WIDTH && y >= STAGE_Y && y < STAGE_Y + STAGE_HEIGHT - 18;
    }

    void turnBy(float pixels) {
        turns = false;
        angle += pixels / DRAG;
    }

    private static Component text(String key, Object... details) {
        return Component.translatable("compendium.dinomod." + key, details);
    }

    void draw(Canvas canvas) {
        if (type == null || likeness == null) {
            return;
        }
        DinosaurSpecies species = DinosaurSpecies.of(type);
        Page page = CompendiumClient.page(type);
        List<OwnedView> mine = MinePage.all().stream().filter(one -> one.species() == type).sorted(Comparator.comparingInt(OwnedView::level).reversed()).toList();
        OwnedView star = mine.stream().filter(one -> one.id().equals(own)).findFirst().orElse(null);
        header(canvas, species, page);
        stage(canvas, species, page, star);
        notes(canvas, species, page);
        strength(canvas, species, page, mine, star);
        young(canvas, species, page);
        moments(canvas, species, page);
    }

    // ---- left

    private void header(Canvas canvas, DinosaurSpecies species, Page page) {
        boolean seen = page.has(Step.SEEN);
        canvas.title(seen ? type.getDescription() : text("unknown"), LEFT, TOP - 3, WIDTH - 40, Glass.AMBER[0]);
        Glass.arrow(canvas, LEFT + WIDTH - 30, TOP - 2, false, Glass.AMBER, () -> screen.turn(-1));
        Glass.arrow(canvas, LEFT + WIDTH - 14, TOP - 2, true, Glass.AMBER, () -> screen.turn(1));
        canvas.text(seen ? text(Animals.name(type) + ".kind") : OverviewPages.lives(type), LEFT, TOP + 15, Glass.AMBER[2], Align.LEFT, WIDTH - 80);
        if (seen) {
            canvas.text(OverviewPages.pictures(page.pictures(species), Page.places(species)), LEFT + WIDTH, TOP + 15, Glass.AMBER[1], Align.RIGHT, 80);
        }
        // Each third of the line belongs to the skull at its end. The signs light up for their own.
        int y = TOP + 26;
        int count = OverviewPages.MARKS;
        canvas.fill(LEFT, y + 9, WIDTH, 1, Glass.AMBER[4]);
        for (int metal = 1; metal <= 3; metal++) {
            int from = WIDTH * (metal - 1) / 3;
            int filled = Math.round(page.progress(species, metal) * (WIDTH * metal / 3 - from - 1));
            if (filled > 0) {
                Glass.glow(canvas, LEFT + from, y + 9, filled, 1, Glass.AMBER[1], Glass.AMBER[3]);
            }
        }
        Icon[] signs = {Icon.CAMERA, Icon.NEST, Icon.HEARTS};
        boolean[] got = {page.progress(species, 1) >= 1.0F, page.has(Step.EGG), page.has(Step.BRED)};
        for (int i = 0; i < count; i++) {
            int x = LEFT + (i + 1) * (WIDTH - 10) / count;
            if (i % 2 == 0) {
                canvas.fill(x - 6, y + 3, 13, 13, Glass.DARK);
                canvas.frame(x - 6, y + 3, 13, 13, Glass.AMBER[got[i / 2] ? 1 : 4]);
                canvas.icon(signs[i / 2], x - 4, y + 5, got[i / 2] ? Glass.WHITE : 0x50FFFFFF);
            } else {
                skull(canvas, page, i / 2 + 1, x - 9, y);
            }
        }
        if (canvas.isOver(LEFT, y, WIDTH, 20) && canvas.tooltip().isEmpty()) {
            canvas.hint(LEFT, y, WIDTH, 20, OverviewPages.requirements(type, page));
        }
    }

    private void skull(Canvas canvas, Page page, int metal, int x, int y) {
        boolean earned = page.skulls(DinosaurSpecies.of(type)) >= metal;
        boolean there = page.offers(DinosaurSpecies.of(type), metal);
        // One that he can take out calls for it.
        boolean blinks = there && (int) (screen.seconds() * 2.0F) % 4 == 0;
        canvas.fill(x, y, 20, 20, Glass.DARK);
        canvas.frame(x, y, 20, 20, blinks || there && canvas.isOver(x, y, 20, 20) ? Glass.WHITE : Glass.AMBER[earned ? 1 : 4]);
        canvas.art(earned ? IconArt.skull(type, metal) : IconArt.skullShape(type), x + 2, y + 2, earned ? Glass.WHITE : 0xFF3A2A14);
        if (earned) {
            canvas.hint(x, y, 20, 20, List.of(new MetalSkull(type, metal, "").title(), text(there ? "skull.take" : "skull.taken").copy().withColor(YELLOW)));
        }
        if (there) {
            EntityType<?> species = type;
            canvas.button(x, y, 20, 20, () -> NetworkManager.sendToServer(new TakeSkullPayload(species, metal)));
        }
    }

    /** The hologram on its rings, with a ruler and a player beside it. */
    private void stage(Canvas canvas, DinosaurSpecies species, Page page, @Nullable OwnedView star) {
        Glass.panel(canvas, LEFT, STAGE_Y, WIDTH, STAGE_HEIGHT, null, Glass.BLUE);
        Glass.ring(canvas, MIDDLE, FLOOR, 104, 17, Glass.BLUE[3], 0);
        Glass.ring(canvas, MIDDLE, FLOOR, 98, 15, Glass.BLUE[2], 5);
        Glass.ring(canvas, MIDDLE, FLOOR, 60, 9, Glass.BLUE[3], 0);
        Glass.ring(canvas, MIDDLE, FLOOR, 22, 3, Glass.BLUE[1], 0);
        if (!page.has(Step.SEEN) && star == null) {
            Shot shape = Shot.of(type, Portraits.YAW, Portraits.PITCH, 230 * canvas.scale, 112 * canvas.scale).flatten();
            canvas.portrait(Portraits.get(shape), MIDDLE - 115, STAGE_Y + 14, Glass.BLUE[4]);
            canvas.text(text("never_seen"), LEFT + WIDTH / 2, STAGE_Y + STAGE_HEIGHT - 14, Glass.BLUE[1], Align.MIDDLE, WIDTH - 16);
            return;
        }
        Exhibit exhibit = star != null ? new Exhibit(type, species, star.female(), star.grown(), star.colors(), Optional.empty(), false)
            : new Exhibit(type, species, female, 1.0F, coat == null ? species.palette().defaultColors(female) : coat.on(species, female), Optional.empty(), false);
        pose = pose.suits(exhibit) ? pose : StandPose.usual(exhibit, false);
        Look look = new Look(type, exhibit.female(), exhibit.colors(), pose, exhibit.grown());
        if (figure == null || !look.equals(drawn) || figure.isOutdated()) {
            figure = new HologramFigure(exhibit, pose, false, Minecraft.getInstance().level);
            drawn = look;
        }
        figure.setNatural(natural);
        figure.advance(Util.getMillis() / 50.0, true);
        float now = screen.seconds();
        if (turns) {
            angle += (now - last) * 360.0F / TURN;
        }
        last = now;
        float scale = figure.scaleFor(230.0F, 112.0F);
        ruler(canvas, scale * figure.size());
        figure.draw(canvas.graphics(), MIDDLE, FLOOR + 3, scale, angle % 360.0F);
        int y = STAGE_Y + STAGE_HEIGHT - 17;
        Glass.arrow(canvas, LEFT + 5, y, false, Glass.BLUE, () -> {
            pose = pose.next(exhibit, -1);
            screen.click();
        });
        canvas.text(Component.translatable("stand.dinomod.pose." + pose.getSerializedName()), LEFT + 45, y + 3, Glass.BLUE[1], Align.MIDDLE, 48);
        Glass.arrow(canvas, LEFT + 71, y, true, Glass.BLUE, () -> {
            pose = pose.next(exhibit, 1);
            screen.click();
        });
        Component turn = text("computer.turn");
        int width = Glass.width(canvas, turn, 50);
        Glass.key(canvas, LEFT + 90, y, width, turn, turns, Glass.BLUE, () -> {
            turns = !turns;
            screen.click();
        });
        canvas.text(Math.floorMod(Math.round(angle), 360) + "\u00B0", LEFT + 94 + width, y + 3, Glass.BLUE[2], Align.LEFT);
        Component skin = text("computer.skin");
        int skinWidth = Glass.width(canvas, skin, 60);
        Glass.key(canvas, LEFT + WIDTH - 6 - skinWidth, y, skinWidth, skin, natural, Glass.BLUE, () -> {
            natural = !natural;
            screen.click();
        });
        if (star == null) {
            sexes(canvas, page, LEFT + WIDTH - 12 - skinWidth, y);
            coats(canvas, species, page);
        } else {
            regions(canvas, star);
        }
    }

    /** How high it is in blocks, and a player beside it. */
    private void ruler(Canvas canvas, float block) {
        float step = RULERS[RULERS.length - 1];
        for (int i = RULERS.length - 1; i >= 0 && RULERS[i] * block >= 9.0F; i--) {
            step = RULERS[i];
        }
        int lines = (int) (RULER_HEIGHT / (step * block));
        canvas.fill(LEFT + 6, FLOOR - Math.round(lines * step * block), 1, Math.round(lines * step * block) + 1, Glass.BLUE[3]);
        for (int i = 0; i <= lines; i++) {
            int y = FLOOR - Math.round(i * step * block);
            canvas.fill(LEFT + 6, y, i % 2 == 0 ? 9 : 5, 1, Glass.BLUE[2]);
            if (i % 2 == 0) {
                float height = i * step;
                canvas.text(height == Math.round(height) ? Integer.toString(Math.round(height)) : String.format(Locale.ROOT, "%.1f", height), LEFT + 17, y - 3, Glass.BLUE[2], Align.LEFT);
            }
        }
        // Of 32 parts: legs and body 24, the head 8.
        float part = PLAYER_HEIGHT * block / 32.0F;
        if (part * 32.0F <= RULER_HEIGHT) {
            int middle = LEFT + 40;
            int head = Math.max(Math.round(8.0F * part), 1);
            int body = Math.max(Math.round(24.0F * part), 1);
            canvas.fill(middle - head / 2, FLOOR - body - head, head, head, Glass.AMBER[1]);
            canvas.fill(middle - Math.max(head / 2, 1) / 2, FLOOR - body, Math.max(head / 2, 1), body, Glass.AMBER[1]);
        }
    }

    private void sexes(Canvas canvas, Page page, int right, int y) {
        for (int i = 0; i < 2; i++) {
            boolean hers = i == 0;
            boolean known = page.has(Step.WATCHED) || page.hasMet(hers);
            int x = right - 32 + i * 16;
            Glass.key(canvas, x, y, 14, female == hers, Glass.BLUE, () -> {
                if (known) {
                    female = hers;
                    screen.click();
                }
            });
            canvas.text(known ? hers ? "\u2640" : "\u2642" : "?", x + 7, y + 3, hers ? Glass.AMBER[1] : Glass.BLUE[1], Align.MIDDLE);
            canvas.hint(x, y, 14, 13, known ? text(hers ? "female" : "male") : text("coat.unknown"));
        }
    }

    /** The looks he has met. */
    private void coats(Canvas canvas, DinosaurSpecies species, Page page) {
        List<Coat> known = page.has(Step.BRED) ? Coat.fill(species, page.coats()) : page.coats();
        for (int i = 0; i < Coat.MOST; i++) {
            int x = LEFT + WIDTH - 15;
            int y = STAGE_Y + 6 + i * 13;
            Coat one = i < known.size() ? known.get(i) : null;
            canvas.fill(x, y, 11, 11, one != null && one.equals(coat) ? Glass.WHITE : Glass.BLUE[3]);
            canvas.fill(x + 1, y + 1, 9, 9, one == null ? Glass.DARK : 0xFF000000 | one.accent().rgb());
            if (one == null) {
                canvas.text("?", x + 6, y + 2, Glass.BLUE[2], Align.MIDDLE);
                canvas.hint(x, y, 11, 11, text("coat.unknown"));
                continue;
            }
            for (int row = 0; row < 9; row++) {
                canvas.fill(x + 1 + row, y + 9 - row, 9 - row, 1, 0xFF000000 | one.body().rgb());
            }
            canvas.hint(x, y, 11, 11, one.strange() ? List.of(one.title(), text("coat.strange")) : List.of(one.title()));
            canvas.button(x, y, 11, 11, () -> {
                coat = one.equals(coat) ? null : one;
                screen.click();
            });
        }
    }

    /** The colors of one of his own, region by region. */
    private static void regions(Canvas canvas, OwnedView star) {
        List<Integer> regions = star.colors().keySet().stream().sorted().toList();
        for (int i = 0; i < regions.size(); i++) {
            canvas.fill(LEFT + WIDTH - 13, STAGE_Y + 6 + i * 12, 8, 10, Glass.BLUE[3]);
            canvas.fill(LEFT + WIDTH - 12, STAGE_Y + 7 + i * 12, 6, 8, 0xFF000000 | star.colors().get(regions.get(i)).rgb());
        }
    }

    private void notes(Canvas canvas, DinosaurSpecies species, Page page) {
        int y = STAGE_Y + STAGE_HEIGHT + 5;
        boolean watched = page.has(Step.WATCHED);
        if (watched) {
            String key = Animals.name(type) + ".fact.";
            // One after the other, because there is only room for one.
            canvas.paragraph(text(key + (1 + (int) (screen.seconds() / 10.0F) % 2)), LEFT, y, WIDTH, Glass.AMBER[1], 2);
        } else {
            canvas.paragraph(page.has(Step.SEEN) ? text("next", OverviewPages.todo(type, page)) : text("never_seen"), LEFT, y, WIDTH, Glass.AMBER[2], 2);
        }
        int row = y + 22;
        canvas.text(text("loves"), LEFT, row + 5, Glass.AMBER[2], Align.LEFT, 36);
        List<Item> favorites = new ArrayList<>();
        for (Holder<Item> item : BuiltInRegistries.ITEM.getTagOrEmpty(species.diet().favorites())) {
            favorites.add(item.value());
        }
        int first = favorites.size() <= FAVORITES ? 0 : (int) (screen.seconds() / FAVORITES_TIME);
        for (int i = 0; i < (watched ? Math.min(favorites.size(), FAVORITES) : FAVORITES); i++) {
            Item item = watched ? favorites.get((first + i) % favorites.size()) : null;
            Glass.pocket(canvas, LEFT + 40 + i * 20, row, item, watched);
            if (item != null) {
                canvas.hint(LEFT + 40 + i * 20, row, 18, 18, item.getDescription());
            }
        }
        canvas.text(text("found"), LEFT + 170, row + 5, Glass.AMBER[2], Align.LEFT, 40);
        int x = LEFT + 214;
        Item trophy = Trophies.of(type);
        if (trophy != null) {
            find(canvas, x, row, trophy, page.trophy(), page, page.has(Step.SEEN) ? OverviewPages.lives(type) : Component.empty());
            x += 20;
        }
        find(canvas, x, row, FossilPages.fossil(type), page.fossil(), page, FossilPages.digs(type));
        if (species.wearsSaddle()) {
            Item saddle = BuiltInRegistries.ITEM.get(DinoMod.id(Animals.name(type) + "_saddle"));
            Glass.pocket(canvas, x + 20, row, page.has(Step.RAISED) ? saddle : null, page.has(Step.RAISED));
            canvas.hint(x + 20, row, 18, 18, page.has(Step.RAISED) ? saddle.getDescription() : text("raise_for_strength"));
        }
    }

    private static void find(Canvas canvas, int x, int y, Item item, boolean found, Page page, Component where) {
        boolean known = found || page.has(Step.SEEN);
        Glass.pocket(canvas, x, y, known ? item : null, found);
        Component name = known ? item.getDescription() : text("unknown");
        canvas.hint(x, y, 18, 18, found ? List.of(name) : List.of(name, where.copy().withColor(YELLOW)));
    }

    // ---- right

    private void strength(Canvas canvas, DinosaurSpecies species, Page page, List<OwnedView> mine, @Nullable OwnedView star) {
        Glass.panel(canvas, RIGHT, TOP, RIGHT_WIDTH, 122, text("strength"), Glass.AMBER);
        int keys = owners(canvas, mine, star);
        List<Stat> stats = species.stats().stream().sorted().toList();
        if (star != null) {
            Nature nature = Nature.of(star.talents(), stats.size());
            int end = RIGHT + 8 + canvas.text(text("family.level.long", star.level()), RIGHT + 8, TOP + 9, Glass.AMBER[0], Align.LEFT, 70);
            Glass.nature(canvas, nature, end + 9, TOP + 8, 255);
            canvas.text(nature.title(), end + 21, TOP + 9, Glass.WHITE, Align.LEFT, keys - end - 25);
            // How much of what it can learn it has learned.
            canvas.fill(RIGHT + 8, TOP + 22, RIGHT_WIDTH - 16, 2, Glass.AMBER[4]);
            canvas.fill(RIGHT + 8, TOP + 22, (RIGHT_WIDTH - 16) * Math.min(star.trainedPoints(), Levels.MOST_TRAINED) / Levels.MOST_TRAINED, 2, Glass.BLUE[1]);
            canvas.hint(RIGHT + 8, TOP + 20, RIGHT_WIDTH - 16, 6, text("computer.trained", star.trainedPoints(), Levels.MOST_TRAINED));
            int x = RIGHT + 8;
            Component[] names = {text("computer.born"), text("computer.mutated", star.talents().mutations()), text("computer.learned", star.trainedPoints())};
            int[][] tones = {BORN, MUTATED, TRAINED};
            for (int i = 0; i < 3; i++) {
                canvas.fill(x, TOP + 29, 5, 5, tones[i][1]);
                x += 18 + canvas.text(names[i], x + 8, TOP + 28, tones[i][0], Align.LEFT, 70);
            }
        } else {
            boolean known = page.has(Step.RAISED);
            canvas.paragraph(stats.isEmpty() ? text("strength.tiny") : known ? text("computer.species") : text("raise_for_strength"), RIGHT + 8, TOP + 9, keys - RIGHT - 14, Glass.AMBER[2], 2);
        }
        int full = LEAST_FULL;
        if (star != null) {
            for (Stat stat : stats) {
                full = Math.max(full, star.talents().points(stat) + star.trained().getOrDefault(stat, 0));
            }
        }
        // Nine of them need a bit more room.
        int step = stats.size() > 8 ? 16 : 20;
        for (int i = 0; i < stats.size(); i++) {
            int x = RIGHT + 8 + i % 2 * 135;
            int y = TOP + 40 + i / 2 * step;
            Glass.stat(canvas, stats.get(i), x, y);
            if (star != null) {
                points(canvas, star, stats.get(i), x, y, full, step);
            } else {
                value(canvas, page.has(Step.RAISED), stats.get(i), x, y, step);
            }
            canvas.hint(x, y, 128, step, Component.translatable("stat.dinomod." + stats.get(i).getSerializedName() + ".hint"));
        }
    }

    /** A button for each of his own of this species, as many as fit. Returns where they begin. */
    private int owners(Canvas canvas, List<OwnedView> mine, @Nullable OwnedView star) {
        int x = RIGHT + RIGHT_WIDTH - 6;
        List<OwnedView> shown = new ArrayList<>(mine.stream().limit(2).toList());
        if (star != null && !shown.contains(star)) {
            shown.set(shown.size() - 1, star);
        }
        if (mine.size() > 2) {
            x -= 14;
            int next = (star == null ? 0 : mine.indexOf(star) + 1) % mine.size();
            Glass.arrow(canvas, x, TOP + 6, true, Glass.AMBER, () -> choose(mine.get(next).id()));
            canvas.hint(x, TOP + 6, 14, 13, text("computer.more", mine.size()));
            x -= 3;
        }
        for (OwnedView one : shown.reversed()) {
            Component name = Component.empty().append(MinePage.name(one)).append(" " + one.level());
            int width = Math.min(canvas.font.width(name) - 1, 62) + 20;
            x -= width;
            boolean on = one == star;
            Glass.key(canvas, x, TOP + 6, width, on, Glass.AMBER, () -> choose(on ? null : one.id()));
            canvas.text(name, x + 5, TOP + 9, Glass.AMBER[on ? 0 : 2], Align.LEFT, width - 18);
            canvas.text(one.female() ? "\u2640" : "\u2642", x + width - 10, TOP + 9, (one.female() ? Glass.AMBER : Glass.BLUE)[1], Align.LEFT);
            x -= 4;
        }
        return x;
    }

    private void choose(@Nullable UUID one) {
        own = one;
        screen.click();
    }

    /** What it comes to, and below it one bar with three parts: from birth, from mutations and from training. */
    private static void points(Canvas canvas, OwnedView star, Stat stat, int x, int y, int full, int step) {
        canvas.text(Component.translatable("stat.dinomod." + stat.getSerializedName()), x + 12, y, Glass.AMBER[1], Align.LEFT, 66);
        if (star.values().containsKey(stat)) {
            canvas.text(StatIcons.value(stat, star.values().get(stat)), x + 128, y, Glass.AMBER[0], Align.RIGHT);
        }
        int[] parts = {star.talents().born(stat), star.talents().mutated(stat), star.trained().getOrDefault(stat, 0)};
        int[][] tones = {BORN, MUTATED, TRAINED};
        int right = x + 128;
        for (int i = 2; i >= 0; i--) {
            if (i == 0 || parts[i] > 0) {
                String number = (i == 0 ? "" : "+") + parts[i];
                canvas.text(number, right, y + step / 2, tones[i][0], Align.RIGHT);
                right -= canvas.font.width(number) + 1;
            }
        }
        int width = right - x - 14;
        canvas.fill(x + 12, y + step / 2 + 1, width, 5, Glass.AMBER[4]);
        canvas.fill(x + 13, y + step / 2 + 2, width - 2, 3, Glass.DARK);
        int from = x + 13;
        for (int i = 0; i < 3; i++) {
            int wide = parts[i] == 0 ? 0 : Math.max(Math.round((float) (width - 2) * parts[i] / full), 1);
            wide = Math.min(wide, x + 11 + width - from);
            canvas.fill(from, y + step / 2 + 2, wide, 3, tones[i][1]);
            canvas.fill(from, y + step / 2 + 2, wide, 1, tones[i][0]);
            from += wide;
        }
    }

    /** Of a grown one without any points, compared to the best species. */
    private void value(Canvas canvas, boolean known, Stat stat, int x, int y, int step) {
        canvas.text(Component.translatable("stat.dinomod." + stat.getSerializedName()), x + 12, y, Glass.AMBER[known ? 1 : 3], Align.LEFT, 66);
        int amount = known ? Animals.value(likeness, stat) : 0;
        canvas.text(known ? StatIcons.value(stat, Animals.onThisServer(stat, amount)) : "?", x + 128, y, Glass.AMBER[known ? 0 : 3], Align.RIGHT);
        if (known) {
            Glass.bar(canvas, x + 12, y + step / 2 + 1, 116, Animals.share(stat, amount), BORN[0], BORN[1]);
        } else {
            canvas.dashed(x + 12, y + step / 2 + 1, 116, 5, Glass.AMBER[4], 2, 2);
        }
    }

    private void young(Canvas canvas, DinosaurSpecies species, Page page) {
        int y = TOP + 131;
        boolean egg = species.eggs() != null;
        Glass.panel(canvas, RIGHT, y, RIGHT_WIDTH, 46, text(egg ? "egg" : "young"), Glass.AMBER);
        boolean known = page.has(Step.EGG);
        Shot shot = egg ? Shot.of(type, 25.0F, 12.0F, 40 * canvas.scale, 36 * canvas.scale).as(Subject.EGG) : Shot.of(type, Portraits.YAW, Portraits.PITCH, 40 * canvas.scale, 36 * canvas.scale).newborn();
        Glass.ring(canvas, RIGHT + 26, y + 39, 18, 3, Glass.BLUE[known ? 2 : 4], 0);
        canvas.portrait(Portraits.get(known ? shot.glowing() : shot.flatten()), RIGHT + 6, y + 6, known ? Glass.WHITE : Glass.BLUE[4]);
        if (!known) {
            canvas.paragraph(page.has(Step.SEEN) ? text(egg ? "egg.hint" : "young.hint") : text("unknown"), RIGHT + 54, y + 9, RIGHT_WIDTH - 62, Glass.AMBER[2], 3);
            return;
        }
        List<Line> lines = AnimalPage.care(likeness);
        for (int i = 0; i < lines.size(); i++) {
            canvas.icon(lines.get(i).icon(), RIGHT + 54, y + 7 + i * 12);
            canvas.text(lines.get(i).text(), RIGHT + 67, y + 8 + i * 12, Glass.AMBER[1], Align.LEFT, RIGHT_WIDTH - 74);
        }
        if (egg) {
            canvas.hint(RIGHT, y, 50, 46, text("egg.hatches", species.eggs().hatchMinutes()));
        }
    }

    /** His pictures, and shapes of what is still missing. */
    private void moments(Canvas canvas, DinosaurSpecies species, Page page) {
        boolean seen = page.has(Step.SEEN);
        List<Moment> moments = Moment.of(species);
        for (int i = 0; i < moments.size(); i++) {
            Moment moment = moments.get(i);
            boolean watched = page.moments().contains(moment);
            int x = RIGHT + 1 + i % 3 * 95;
            int y = TOP + 183 + i / 3 * 48;
            Component caption = text("moment." + moment.getSerializedName());
            Pictures.Key key = new Pictures.Key(type, Optional.of(moment));
            boolean there = Pictures.has(key);
            Glass.frame(canvas, x, y, PHOTO_WIDTH, PHOTO_HEIGHT, there);
            boolean photographed = page.photos().contains(moment);
            if (there) {
                canvas.portrait(Pictures.get(key, PHOTO_WIDTH * canvas.scale, PHOTO_HEIGHT * canvas.scale), x, y, Glass.WHITE);
            } else {
                Portraits.Picture shape = Animals.shape(type, moment, 60 * canvas.scale, 30 * canvas.scale);
                if (shape != null) {
                    canvas.portrait(shape, x + (PHOTO_WIDTH - Mth.ceil((float) shape.width() / canvas.scale)) / 2, y + (PHOTO_HEIGHT - Mth.ceil((float) shape.height() / canvas.scale)) / 2, Glass.AMBER[watched ? 3 : 4]);
                }
                if (watched) {
                    canvas.icon(photographed ? Icon.CHECK : Icon.CAMERA, x + PHOTO_WIDTH - 11, y + 2);
                }
            }
            canvas.text(seen ? caption : text("unknown"), x + 1, y + PHOTO_HEIGHT + 3, Glass.AMBER[there || watched ? 1 : 3], Align.LEFT, PHOTO_WIDTH);
            if (seen) {
                canvas.hint(x, y, PHOTO_WIDTH, PHOTO_HEIGHT + 11, there && photographed ? List.of(caption) : List.of(caption, text(there ? "moment.again" : photographed ? "moment.photographed" : "moment." + moment.getSerializedName() + ".how").copy().withColor(YELLOW)));
            }
        }
    }
}
