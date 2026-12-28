package net.axelwf.dinomod.client.compendium;

import dev.architectury.networking.NetworkManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import net.axelwf.dinomod.client.compendium.Canvas.Align;
import net.axelwf.dinomod.client.compendium.Canvas.Icon;
import net.axelwf.dinomod.client.renderer.HologramFigure;
import net.axelwf.dinomod.client.renderer.Portraits;
import net.axelwf.dinomod.client.renderer.Portraits.Shot;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.entity.Nature;
import net.axelwf.dinomod.entity.Stat;
import net.axelwf.dinomod.network.AskOwnedPayload;
import net.axelwf.dinomod.roster.OwnedView;
import net.axelwf.dinomod.zoo.Exhibit;
import net.axelwf.dinomod.zoo.StandPose;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** Everybody who belongs to the player: how strong they are, what they do, and on a map where they are. Also those that are not loaded. */
final class MinePage {
    private static final int LEFT = Glass.LEFT + 10;
    private static final int TOP = Glass.TOP + 28;
    private static final int WIDTH = 398;
    private static final int ROW = 25;
    private static final int ROWS = 10;
    private static final int PANEL = LEFT + WIDTH + 10;
    private static final int PANEL_WIDTH = Glass.LEFT + Glass.WIDTH - 10 - PANEL;
    private static final int MAP_Y = TOP + 122;
    private static final int MAP_HEIGHT = Glass.TOP + Glass.HEIGHT - 10 - MAP_Y;
    /** Blocks from the middle of the map to its outer circle, and pixels for that. */
    private static final int REACH = 64;
    private static final int RADIUS = 60;
    /** The level at which the bar of a row is full. */
    private static final int FULL_LEVEL = 250;
    /** Below this share of its health somebody is in trouble. */
    private static final float WEAK = 0.5F;
    /** Milliseconds until it asks again. */
    private static final long PATIENCE = 1500L;
    private static final float TURN = 24.0F;

    enum Order {
        LEVEL("level"),
        NAME("name"),
        DISTANCE("distance");

        private final String key;

        Order(String key) {
            this.key = key;
        }
    }

    /** What the server has said, or null as long as it has not. */
    private static @Nullable List<OwnedView> all;
    private static Order order = Order.LEVEL;
    private static @Nullable UUID chosen;

    private final ComputerScreen screen;
    private int first;
    private long asked;
    private @Nullable HologramFigure figure;
    private @Nullable OwnedView drawn;

    MinePage(ComputerScreen screen) {
        this.screen = screen;
    }

    static void receive(List<OwnedView> dinosaurs) {
        all = dinosaurs;
    }

    static void forget() {
        all = null;
        chosen = null;
    }

    static List<OwnedView> all() {
        return all == null ? List.of() : all;
    }

    void open() {
        asked = Util.getMillis();
        NetworkManager.sendToServer(new AskOwnedPayload());
    }

    void scroll(int step) {
        first += step;
    }

    private static Component text(String key, Object... details) {
        return Component.translatable("compendium.dinomod.mine." + key, details);
    }

    static Component name(OwnedView one) {
        return one.name().<Component>map(Component::literal).orElseGet(() -> one.species().getDescription());
    }

    /** In blocks, or less than 0 if nobody knows. */
    private static int distance(OwnedView one) {
        LocalPlayer player = Minecraft.getInstance().player;
        return one.isLoaded() && one.place().dimension() == player.level().dimension() ? (int) Math.round(Math.sqrt(player.blockPosition().distSqr(one.place().pos()))) : -1;
    }

    /** 0 is north, and then clockwise, in degrees. */
    private static double direction(OwnedView one) {
        LocalPlayer player = Minecraft.getInstance().player;
        return Math.toDegrees(Math.atan2(one.place().pos().getX() + 0.5 - player.getX(), player.getZ() - one.place().pos().getZ() - 0.5));
    }

    private List<OwnedView> shown() {
        Comparator<OwnedView> byLevel = Comparator.comparingInt(OwnedView::level).reversed();
        return all().stream().filter(one -> screen.matches(name(one)) || screen.matches(one.species().getDescription())).sorted(switch (order) {
            case LEVEL -> byLevel;
            case NAME -> Comparator.comparing((OwnedView one) -> name(one).getString(), String.CASE_INSENSITIVE_ORDER).thenComparing(byLevel);
            case DISTANCE -> Comparator.comparingInt((OwnedView one) -> distance(one) < 0 ? Integer.MAX_VALUE : distance(one)).thenComparing(byLevel);
        }).toList();
    }

    // ---- drawing

    void draw(Canvas canvas) {
        if (Util.getMillis() - asked > PATIENCE) {
            open();
        }
        if (all == null) {
            return;
        }
        List<OwnedView> list = shown();
        header(canvas, list);
        if (list.isEmpty()) {
            canvas.paragraph(all.isEmpty() ? Component.translatable("compendium.dinomod.family.none") : text("nobody"), LEFT + 60, TOP + 100, WIDTH - 120, Glass.AMBER[2], 3);
        }
        first = Math.clamp(first, 0, Math.max(list.size() - ROWS, 0));
        OwnedView star = list.stream().filter(one -> one.id().equals(chosen)).findFirst().orElse(list.isEmpty() ? null : list.getFirst());
        List<OwnedView> rows = list.subList(first, Math.min(first + ROWS, list.size()));
        for (int i = 0; i < rows.size(); i++) {
            background(canvas, rows.get(i), TOP + 15 + i * ROW, rows.get(i) == star);
        }
        for (int i = 0; i < rows.size(); i++) {
            pictures(canvas, rows.get(i), TOP + 15 + i * ROW);
        }
        for (int i = 0; i < rows.size(); i++) {
            words(canvas, rows.get(i), TOP + 15 + i * ROW);
        }
        if (list.size() > ROWS) {
            int length = ROWS * ROW - 2;
            int size = length * ROWS / list.size();
            canvas.fill(LEFT + WIDTH + 3, TOP + 15, 2, length, Glass.AMBER[4]);
            canvas.fill(LEFT + WIDTH + 3, TOP + 15 + (length - size) * first / (list.size() - ROWS), 2, size, Glass.AMBER[1]);
        }
        star(canvas, star);
        map(canvas, list, star);
    }

    private void header(Canvas canvas, List<OwnedView> list) {
        int x = LEFT + WIDTH;
        for (Order one : List.of(Order.DISTANCE, Order.NAME, Order.LEVEL)) {
            Component name = text("order." + one.key);
            int width = Glass.width(canvas, name, 80);
            x -= width;
            Glass.key(canvas, x, TOP - 2, width, name, one == order, Glass.AMBER, () -> {
                order = one;
                first = 0;
                screen.click();
            });
            x -= 3;
        }
        int width = canvas.font.width(text("order"));
        canvas.text(text("order"), x - width - 1, TOP + 1, Glass.AMBER[2]);
        long close = list.stream().filter(one -> distance(one) >= 0 && distance(one) <= REACH).count();
        canvas.text(text(list.size() == 1 ? "count.one" : "count", list.size(), close), LEFT, TOP + 1, Glass.AMBER[0], Align.LEFT, x - width - 12 - LEFT);
    }

    private void background(Canvas canvas, OwnedView one, int y, boolean on) {
        boolean over = canvas.isOver(LEFT, y, WIDTH, ROW - 2);
        canvas.fill(LEFT, y, WIDTH, ROW - 2, Glass.dim(Glass.AMBER[on ? 2 : 4], on ? 70 : over ? 110 : 60));
        canvas.fill(LEFT, y + ROW - 3, WIDTH, 1, Glass.AMBER[on ? 1 : 4]);
        if (on) {
            canvas.fill(LEFT, y, 2, ROW - 2, Glass.AMBER[1]);
        }
        canvas.button(LEFT, y, WIDTH, ROW - 2, () -> {
            chosen = one.id();
            screen.click();
        });
        // Its level: what it was born with, and what it has learned.
        boolean away = !one.isLoaded();
        canvas.fill(LEFT + 148, y + 14, 58, 5, Glass.AMBER[4]);
        canvas.fill(LEFT + 149, y + 15, 56, 3, Glass.DARK);
        int trained = one.trainedPoints();
        int born = Math.min(Math.round(56.0F * (one.level() - trained) / FULL_LEVEL), 56);
        int learned = Math.min(Math.round(56.0F * trained / FULL_LEVEL), 56 - born);
        canvas.fill(LEFT + 149, y + 15, born, 3, Glass.AMBER[away ? 3 : 1]);
        canvas.fill(LEFT + 149, y + 15, born, 1, Glass.AMBER[away ? 2 : 0]);
        canvas.fill(LEFT + 149 + born, y + 15, learned, 3, Glass.BLUE[away ? 3 : 1]);
        canvas.fill(LEFT + 149 + born, y + 15, learned, 1, Glass.BLUE[away ? 2 : 0]);
        if (!away) {
            boolean weak = one.health() < WEAK;
            Glass.bar(canvas, LEFT + 226, y + 14, 56, one.health(), weak ? 0xFFF0584C : 0xFFA8E070, weak ? 0xFFC42C24 : 0xFF5CA034);
        }
    }

    private void pictures(Canvas canvas, OwnedView one, int y) {
        boolean away = !one.isLoaded();
        Shot shot = Shot.of(one.species(), Portraits.YAW, 6.0F, 40 * canvas.scale, 21 * canvas.scale).of(one.female()).colored(one.colors());
        if (away) {
            canvas.portrait(Portraits.get(shot.flatten()), LEFT + 4, y + 1, Glass.AMBER[3]);
        } else {
            Glass.portrait(canvas, Portraits.get(shot), LEFT + 4, y + 1, Glass.BRIGHT);
        }
        Glass.nature(canvas, Nature.of(one.talents(), DinosaurSpecies.of(one.species()).stats().size()), LEFT + 214, y + 2, away ? 128 : 255);
        if (!away) {
            Glass.stat(canvas, Stat.HEALTH, LEFT + 214, y + 12);
        }
        switch (one.where()) {
            case HERD -> canvas.icon(Icon.FOOTPRINT, LEFT + 292, y + 2);
            case ANTENNA -> Glass.stat(canvas, Stat.WORK, LEFT + 292, y + 2);
            case PADDOCK -> Glass.stat(canvas, Stat.CARRYING, LEFT + 292, y + 2);
            case FREE -> canvas.icon(Icon.LAND, LEFT + 292, y + 2);
            case AWAY -> canvas.icon(Icon.EYE, LEFT + 292, y + 2, 0x80FFFFFF);
        }
    }

    private void words(Canvas canvas, OwnedView one, int y) {
        boolean away = !one.isLoaded();
        int light = Glass.AMBER[away ? 2 : 0];
        int middle = Glass.AMBER[away ? 2 : 1];
        int dark = Glass.AMBER[away ? 3 : 2];
        int end = LEFT + 50 + canvas.text(name(one), LEFT + 50, y + 3, light, Align.LEFT, 82);
        canvas.text(one.female() ? "\u2640" : "\u2642", end + 3, y + 3, (one.female() ? Glass.AMBER : Glass.BLUE)[away ? 2 : 1], Align.LEFT);
        canvas.text(one.species().getDescription(), LEFT + 50, y + 13, dark, Align.LEFT, 94);
        canvas.text(text("level"), LEFT + 148, y + 3, dark, Align.LEFT, 34);
        canvas.text(Integer.toString(one.level()), LEFT + 206, y + 3, light, Align.RIGHT);
        canvas.text(Nature.of(one.talents(), DinosaurSpecies.of(one.species()).stats().size()).title(), LEFT + 226, y + 3, middle, Align.LEFT, 62);
        int distance = distance(one);
        canvas.text(text("where." + one.where().name().toLowerCase(Locale.ROOT)), LEFT + 304, y + 3, away ? dark : light, Align.LEFT, distance < 0 ? 92 : 66);
        canvas.text(one.doing(), LEFT + 304, y + 13, away ? dark : middle, Align.LEFT, 92);
        if (distance >= 0) {
            canvas.text(Integer.toString(distance), LEFT + WIDTH - 10, y + 3, Glass.BLUE[1], Align.RIGHT);
            arrow(canvas, LEFT + WIDTH - 8, y + 4, direction(one), Glass.BLUE[1]);
        }
    }

    /** One of eight directions, 5 pixels wide. */
    private static void arrow(Canvas canvas, int x, int y, double angle, int color) {
        int direction = Math.floorMod(Math.round((float) angle / 45.0F), 8);
        String[] art = direction % 2 == 0 ? new String[] {"..o..", ".ooo.", "ooooo", "..o..", "..o.."} : new String[] {".oooo", "..ooo", ".oooo", "ooo.o", ".o..."};
        for (int row = 0; row < 5; row++) {
            for (int column = 0; column < 5; column++) {
                if (art[row].charAt(column) == 'o') {
                    // A quarter to the right for every second one.
                    int across = column;
                    int down = row;
                    for (int turn = 0; turn < direction / 2; turn++) {
                        int before = across;
                        across = 4 - down;
                        down = before;
                    }
                    canvas.fill(x + across, y + down, 1, 1, color);
                }
            }
        }
    }

    // ---- the chosen one, and the map

    private void star(Canvas canvas, @Nullable OwnedView star) {
        Glass.panel(canvas, PANEL, TOP, PANEL_WIDTH, 112, null, Glass.BLUE);
        int middle = PANEL + PANEL_WIDTH / 2;
        Glass.ring(canvas, middle, TOP + 78, 74, 11, Glass.BLUE[3], 0);
        Glass.ring(canvas, middle, TOP + 78, 68, 9, Glass.BLUE[2], 5);
        Glass.ring(canvas, middle, TOP + 78, 20, 3, Glass.BLUE[1], 0);
        if (star == null) {
            return;
        }
        if (figure == null || drawn == null || !drawn.id().equals(star.id()) || drawn.grown() != star.grown() || figure.isOutdated()) {
            Exhibit exhibit = new Exhibit(star.species(), DinosaurSpecies.of(star.species()), star.female(), star.grown(), star.colors(), Optional.empty(), false);
            figure = new HologramFigure(exhibit, StandPose.usual(exhibit, false), false, Minecraft.getInstance().level);
            drawn = star;
        }
        figure.advance(Util.getMillis() / 50.0, true);
        figure.draw(canvas.graphics(), middle, TOP + 81, figure.scaleFor(PANEL_WIDTH - 10, 76), 60.0F + figure.seconds() * 360.0F / TURN % 360.0F);
        Component tree = Component.translatable("compendium.dinomod.family");
        Component page = text("page");
        int treeWidth = Glass.width(canvas, tree, 70);
        int pageWidth = Glass.width(canvas, page, 40);
        int x = PANEL + PANEL_WIDTH - 6 - treeWidth;
        Glass.key(canvas, x, TOP + 93, treeWidth, tree, false, Glass.BLUE, () -> screen.showFamily(star.id()));
        x -= pageWidth + 3;
        Glass.key(canvas, x, TOP + 93, pageWidth, page, false, Glass.BLUE, () -> screen.showAnimal(star));
        canvas.text(name(star), PANEL + 7, TOP + 95, Glass.WHITE, Align.LEFT, x - PANEL - 11);
    }

    private void map(Canvas canvas, List<OwnedView> list, @Nullable OwnedView star) {
        Glass.panel(canvas, PANEL, MAP_Y, PANEL_WIDTH, MAP_HEIGHT, text("map"), Glass.BLUE);
        int x = PANEL + PANEL_WIDTH / 2;
        int y = MAP_Y + MAP_HEIGHT / 2 + 2;
        Glass.ring(canvas, x, y, RADIUS / 2, RADIUS / 2, Glass.BLUE[3], 0);
        Glass.ring(canvas, x, y, RADIUS, RADIUS, Glass.BLUE[2], 4);
        for (int i = 2 - RADIUS; i < RADIUS; i += 4) {
            canvas.fill(x + i, y, 1, 1, Glass.BLUE[4]);
            canvas.fill(x, y + i, 1, 1, Glass.BLUE[4]);
        }
        canvas.text(Integer.toString(REACH / 2), x + 3, y + RADIUS / 2 - 9, Glass.BLUE[2], Align.LEFT);
        canvas.text(Integer.toString(REACH), x + 3, y + RADIUS - 9, Glass.BLUE[2], Align.LEFT);
        canvas.fill(x - 3, y - RADIUS - 6, 8, 9, Glass.DARK);
        canvas.text("N", x + 1, y - RADIUS - 5, Glass.BLUE[1], Align.MIDDLE);
        arrow(canvas, x - 2, y - 2, Minecraft.getInstance().player.getYRot() + 180.0F, Glass.WHITE);

        // x, y and width of what names must not cover.
        List<int[]> taken = new ArrayList<>(List.of(new int[] {x - 4, y - RADIUS - 6, 10}, new int[] {x - 3, y - 3, 7}, new int[] {x - 3, y + 2, 7}, new int[] {x + 2, y + RADIUS / 2 - 9, 12}, new int[] {x + 2, y + RADIUS - 9, 12}));
        List<OwnedView> here = list.stream().filter(one -> distance(one) >= 0).sorted(Comparator.comparing((OwnedView one) -> one != star).thenComparingInt(MinePage::distance)).toList();
        for (OwnedView one : here) {
            int[] spot = spot(one, x, y);
            taken.add(new int[] {spot[0] - 3, spot[1] - 4, 7});
        }
        for (OwnedView one : here) {
            mark(canvas, one, one == star, spot(one, x, y), taken);
        }
    }

    /** Whoever is further away is at the edge. */
    private static int[] spot(OwnedView one, int x, int y) {
        LocalPlayer player = Minecraft.getInstance().player;
        double east = one.place().pos().getX() + 0.5 - player.getX();
        double south = one.place().pos().getZ() + 0.5 - player.getZ();
        double away = Math.sqrt(east * east + south * south);
        double size = (double) RADIUS / REACH * (away > REACH ? (REACH + 6) / away : 1.0);
        return new int[] {(int) Math.round(x + east * size), (int) Math.round(y + south * size), away > REACH ? 1 : 0};
    }

    /** A dot and a name in the first free place around it. When there are too many, some have only their dot. */
    private void mark(Canvas canvas, OwnedView one, boolean on, int[] spot, List<int[]> taken) {
        int x = spot[0];
        int y = spot[1];
        int color = on ? Glass.WHITE : Glass.AMBER[1];
        Component name = name(one);
        if (spot[2] == 1) {
            arrow(canvas, x - 2, y - 2, direction(one), color);
            name = Component.empty().append(name).append(" " + distance(one));
        } else {
            canvas.fill(x - 2, y - 2, 5, 5, Glass.DARK);
            canvas.fill(x - 1, y - 1, 3, 3, color);
        }
        canvas.hint(x - 3, y - 3, 7, 7, List.of(name(one), one.doing()));
        canvas.button(x - 3, y - 3, 7, 7, () -> {
            chosen = one.id();
            screen.click();
        });
        int width = Math.min(canvas.font.width(name) - 1, 70);
        int[][] places = {{x + 5, y - 3}, {x - 5 - width, y - 3}, {x - width / 2, y + 5}, {x - width / 2, y - 12}, {x + 5, y + 5}, {x - 5 - width, y + 5}, {x + 5, y - 12}, {x - 5 - width, y - 12}};
        for (int[] place : places) {
            boolean inside = place[0] >= PANEL + 3 && place[0] + width <= PANEL + PANEL_WIDTH - 3 && place[1] >= MAP_Y + 6 && place[1] + 8 <= MAP_Y + MAP_HEIGHT - 2;
            if (inside && taken.stream().allMatch(other -> place[0] >= other[0] + other[2] || other[0] >= place[0] + width || place[1] >= other[1] + 9 || other[1] >= place[1] + 9)) {
                taken.add(new int[] {place[0], place[1], width});
                canvas.text(name, place[0], place[1], color, Align.LEFT, width);
                return;
            }
        }
    }
}
