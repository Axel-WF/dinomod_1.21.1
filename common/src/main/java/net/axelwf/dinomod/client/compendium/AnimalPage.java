package net.axelwf.dinomod.client.compendium;

import static net.axelwf.dinomod.client.compendium.CompendiumScreen.LEFT;
import static net.axelwf.dinomod.client.compendium.CompendiumScreen.PAGE;
import static net.axelwf.dinomod.client.compendium.CompendiumScreen.RIGHT;
import static net.axelwf.dinomod.client.compendium.CompendiumScreen.TOP;

import dev.architectury.networking.NetworkManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.client.compendium.Canvas.Align;
import net.axelwf.dinomod.client.compendium.Canvas.Hold;
import net.axelwf.dinomod.client.compendium.Canvas.Icon;
import net.axelwf.dinomod.client.renderer.Portraits;
import net.axelwf.dinomod.client.renderer.Portraits.Model;
import net.axelwf.dinomod.client.renderer.Portraits.Picture;
import net.axelwf.dinomod.client.renderer.Portraits.Shot;
import net.axelwf.dinomod.client.renderer.Portraits.Subject;
import net.axelwf.dinomod.client.screen.StatIcons;
import net.axelwf.dinomod.compendium.Coat;
import net.axelwf.dinomod.compendium.Habitat;
import net.axelwf.dinomod.compendium.Moment;
import net.axelwf.dinomod.compendium.Page;
import net.axelwf.dinomod.compendium.Sighting;
import net.axelwf.dinomod.compendium.Step;
import net.axelwf.dinomod.compendium.Trophies;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.entity.Gestation;
import net.axelwf.dinomod.entity.HandFeeding;
import net.axelwf.dinomod.entity.Stat;
import net.axelwf.dinomod.network.TakeSkullPayload;
import net.axelwf.dinomod.zoo.MetalSkull;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/** The two pages about one animal. Their places never change, only what is in them: every {@link Step} opens its own part. */
final class AnimalPage {
    private static final int SCENE_Y = TOP + 47;
    private static final int SCENE_HEIGHT = 91;
    /** Where the ground is in the pictures of the lands, and where the water of a swamp begins. */
    private static final int GROUND = 75;
    private static final int SWAMP_WATER = 69;
    private static final int MODEL_WIDTH = 188;
    private static final int MODEL_HEIGHT = 68;
    private static final float FILL = 0.94F;
    /** Behind the strips of paper that lie over it, and in front of the page. */
    private static final float MODEL_DEPTH = 125.0F;
    /** Seconds until it has turned around once. */
    private static final float TURN = 24.0F;
    private static final float DRAG = 0.8F;
    private static final int FAVORITES = 3;
    /** Seconds until the next ones are shown, if it loves more than there is room for. */
    private static final float FAVORITES_TIME = 2.0F;
    private static final float PLAYER_HEIGHT = 1.8F;
    /** Pixels for a block next to a player, so that he is never taller than there is room. */
    private static final int LARGEST = 13;
    private static final int YELLOW = 0xFCDC78;
    /** Pixels until the gleam on a skull that he can take starts again. */
    private static final int GLEAM = 48;
    /** Light and normal, in the order of {@link Stat}. */
    private static final int[][] BARS = {{0xFFF0584C, 0xFFC42C24}, {0xFFC4CCD4, 0xFF8A949E}, {0xFF78B0F0, 0xFF3F7CC4}, {0xFFD8A064, 0xFFA06C38}, {0xFFE8A050, 0xFFB46A28}, {0xFFB48CF0, 0xFF8058C4}, {0xFFA8E070, 0xFF5CA034}, {0xFFE2B554, 0xFFA87C30}, {0xFF8AD0C0, 0xFF3F9484}};
    private static final int FEMALE = 0xFFA02C68;
    private static final int MALE = 0xFF2A5288;

    private final CompendiumScreen screen;
    private boolean female = true;
    private @Nullable Coat coat;
    /** What the player has turned it by, in degrees. */
    private float turned;
    private float since;
    private @Nullable Model model;
    private @Nullable EntityType<?> shown;

    AnimalPage(CompendiumScreen screen) {
        this.screen = screen;
    }

    void reset() {
        female = true;
        coat = null;
        turned = 0.0F;
        model = null;
    }

    static boolean isOnModel(double x, double y) {
        return x >= LEFT && x < LEFT + PAGE && y >= SCENE_Y && y < SCENE_Y + SCENE_HEIGHT;
    }

    void turnBy(float pixels) {
        turned -= pixels / DRAG;
    }

    private static Component text(String key, Object... details) {
        return Component.translatable("compendium.dinomod." + key, details);
    }

    void draw(Canvas canvas, EntityType<?> type) {
        DinosaurSpecies species = DinosaurSpecies.of(type);
        Page page = CompendiumClient.page(type);
        if (shown != type || model == null) {
            // Of some species only the males have antlers or a crest.
            female = shown == type ? female : !page.male();
            shown = type;
            since = screen.seconds();
            model = new Model(type, female, coat == null ? species.palette().defaultColors(female) : coat.on(species, female), Animals.stance(CompendiumClient.guide().home(type).scene()));
        }
        if (page.isComplete(species)) {
            canvas.picture("gold_frame", 0, 0, 466, 264);
        }
        header(canvas, type, page);
        if (page.has(Step.SEEN)) {
            scene(canvas, type, species, page);
        } else {
            canvas.fill(LEFT + 1, SCENE_Y + 1, PAGE - 2, SCENE_HEIGHT - 2, Canvas.PAPER[2]);
            canvas.dashed(LEFT, SCENE_Y, PAGE, SCENE_HEIGHT, Canvas.FAINT, 3, 2);
            canvas.portrait(Portraits.get(Shot.of(type, Portraits.YAW, Portraits.PITCH, MODEL_WIDTH * canvas.scale, 77 * canvas.scale).doing(Animals.stance(CompendiumClient.guide().home(type).scene())).flatten()), LEFT + 9, SCENE_Y + 7, Canvas.BLACK);
        }
        notes(canvas, type, page);
        size(canvas, type, page);
        loves(canvas, species, page);
        finds(canvas, type, page);
        strength(canvas, type, species, page);
        young(canvas, type, species, page);
        moments(canvas, type, species, page);
        int number = (OverviewPages.spreads(Animals.Filter.ALL) + Animals.all().indexOf(type)) * 2 + 1;
        screen.footer(canvas, number, screen.canTurn(-1), screen.canTurn(1), page.isComplete(species) ? 9 : 0);
    }

    // ---- left

    private void header(Canvas canvas, EntityType<?> type, Page page) {
        DinosaurSpecies species = DinosaurSpecies.of(type);
        boolean seen = page.has(Step.SEEN);
        boolean complete = page.isComplete(species);
        canvas.title(seen ? type.getDescription() : text("unknown"), LEFT, TOP - 3, complete ? PAGE - 20 : PAGE + 2);
        Component count = OverviewPages.pictures(page.pictures(species), Page.places(species));
        int counted = seen ? canvas.font.width(count) + 4 : 0;
        canvas.text(seen ? text(Animals.name(type) + ".kind") : OverviewPages.lives(type), LEFT, TOP + 14, Canvas.PALE_INK, Align.LEFT, PAGE - counted);
        if (seen) {
            canvas.text(count, LEFT + PAGE, TOP + 14, Canvas.INK, Align.RIGHT, counted);
        }
        if (complete) {
            canvas.picture("seal", LEFT + PAGE - 18, TOP - 4, 16, 16);
        }
        // Each third of the bar belongs to the skull at its end. The signs light up for their own.
        int y = TOP + 25;
        int width = (PAGE - 10) / OverviewPages.MARKS;
        for (int i = 0; i < OverviewPages.MARKS; i++) {
            canvas.fill(LEFT + i * width, y + 7, width + 1, 6, Canvas.PALE_INK);
            canvas.fill(LEFT + i * width + 1, y + 8, width - 1, 4, Canvas.PAPER[3]);
        }
        for (int metal = 1; metal <= 3; metal++) {
            int filled = Math.round(page.progress(species, metal) * (2 * width - 1));
            if (filled > 0) {
                canvas.fill(LEFT + (metal - 1) * 2 * width + 1, y + 8, filled, 4, 0xFFB8862C);
                canvas.fill(LEFT + (metal - 1) * 2 * width + 1, y + 8, filled, 1, 0xFFF2C64A);
            }
        }
        sign(canvas, Icon.CAMERA, page.progress(species, 1) >= 1.0F, LEFT + width, y);
        skull(canvas, type, 1, page, LEFT + 2 * width, y);
        sign(canvas, Icon.NEST, page.has(Step.EGG), LEFT + 3 * width, y);
        skull(canvas, type, 2, page, LEFT + 4 * width, y);
        sign(canvas, Icon.HEARTS, page.has(Step.BRED), LEFT + 5 * width, y);
        skull(canvas, type, 3, page, LEFT + 6 * width, y);
        if (canvas.isOver(LEFT, y, PAGE, 20)) {
            canvas.hint(LEFT, y, PAGE, 20, OverviewPages.requirements(type, page));
        }
        for (int metal = 1; metal <= page.skulls(species); metal++) {
            offer(canvas, type, metal, page, LEFT + 2 * metal * width - 9, y);
        }
    }

    private static void sign(Canvas canvas, Icon icon, boolean done, int x, int y) {
        canvas.fill(x - 6, y + 3, 13, 13, done ? Canvas.PALE_INK : Canvas.PAPER[5]);
        canvas.fill(x - 5, y + 4, 11, 11, done ? Canvas.CARD : Canvas.PAPER[2]);
        canvas.icon(icon, x - 4, y + 5, done ? 0xFFFFFFFF : 0x50FFFFFF);
    }

    private static void skull(Canvas canvas, EntityType<?> type, int metal, Page page, int x, int y) {
        boolean earned = page.skulls(DinosaurSpecies.of(type)) >= metal;
        canvas.fill(x - 9, y, 20, 20, earned ? Canvas.METAL[metal - 1] : Canvas.PAPER[5]);
        canvas.fill(x - 8, y + 1, 18, 18, earned ? Canvas.CARD : Canvas.PAPER[2]);
        canvas.art(earned ? IconArt.skull(type, metal) : IconArt.skullShape(type), x - 7, y + 2, earned ? 0xFFFFFFFF : Canvas.DARK);
    }

    /** A skull he has earned is still in the book until he takes it out. */
    private void offer(Canvas canvas, EntityType<?> type, int metal, Page page, int x, int y) {
        boolean there = page.offers(DinosaurSpecies.of(type), metal);
        canvas.hint(x, y, 20, 20, List.of(new MetalSkull(type, metal, "").title(), text(there ? "skull.take" : "skull.taken").copy().withColor(YELLOW)));
        if (!there) {
            return;
        }
        // Now and then a gleam runs along its frame.
        int gleam = (int) (screen.seconds() * 24.0F) % GLEAM;
        for (int i = Math.max(gleam - 5, 0); i < Math.min(gleam, 20); i++) {
            canvas.fill(x + i, y, 1, 1, 0xFFFFFFFF);
            canvas.fill(x + 19 - i, y + 19, 1, 1, 0xFFFFFFFF);
        }
        if (canvas.isOver(x, y, 20, 20)) {
            canvas.frame(x, y, 20, 20, Canvas.RED);
        }
        canvas.button(x, y, 20, 20, () -> NetworkManager.sendToServer(new TakeSkullPayload(type, metal)));
    }

    /** The living animal in its land. With its fossil its bones stand next to it, as big as they are compared to it. */
    private void scene(Canvas canvas, EntityType<?> type, DinosaurSpecies species, Page page) {
        Habitat scene = CompendiumClient.guide().home(type).scene();
        ResourceLocation picture = scene.picture();
        canvas.picture(picture, LEFT, SCENE_Y, PAGE, SCENE_HEIGHT);
        int middle = LEFT + PAGE / 2;
        float size = Math.min(FILL * MODEL_WIDTH / model.width(), FILL * MODEL_HEIGHT / model.height());
        if (page.has(Step.FOUND) && species.hasSkeleton()) {
            float mine = Math.min(FILL * 110.0F / model.width(), size);
            Picture bones = Portraits.get(Shot.of(type, Portraits.YAW, Portraits.PITCH, 92 * canvas.scale, MODEL_HEIGHT * canvas.scale).as(Subject.BONES).doing(Animals.stance(scene)).atMost(mine * canvas.scale));
            size = bones == null ? mine : bones.scale() / canvas.scale;
            middle = LEFT + 8 + Math.round(model.width() * size / 2.0F);
            if (bones != null) {
                float space = LEFT + PAGE - 6 - bones.wide() / canvas.scale / 2.0F - 46.0F;
                int down = scene.isOpen() ? SCENE_Y + 4 : SCENE_Y + GROUND - MODEL_HEIGHT + Math.round((MODEL_HEIGHT - bones.high() / canvas.scale) / 2.0F);
                canvas.portrait(bones, Math.round(space), down, 0xFFFFFFFF);
            }
        }
        float yaw = Portraits.YAW + turned + (screen.seconds() - since) * 360.0F / TURN;
        int feet = scene.isOpen() ? SCENE_Y + 38 : SCENE_Y + GROUND;
        float scale = size;
        int x = middle;
        canvas.graphics().flush();
        canvas.graphics().pose().pushPose();
        canvas.graphics().pose().translate(0.0F, 0.0F, MODEL_DEPTH);
        model.draw(canvas.graphics().pose(), x, feet, scale, yaw, screen.seconds());
        canvas.graphics().pose().popPose();
        canvas.aboveModel(() -> {
            if (scene == Habitat.SWAMP) {
                // The water goes over its feet.
                canvas.part(picture, LEFT, SCENE_Y + SWAMP_WATER, 0, SWAMP_WATER, PAGE, SCENE_HEIGHT - SWAMP_WATER, PAGE, SCENE_HEIGHT, 0xB8FFFFFF);
                canvas.fill(x - 22, SCENE_Y + SWAMP_WATER, 13, 1, 0xFFC2CFA4);
                canvas.fill(x - 6, SCENE_Y + SWAMP_WATER, 9, 1, 0xFFC2CFA4);
                canvas.fill(x + 8, SCENE_Y + SWAMP_WATER, 15, 1, 0xFFC2CFA4);
            }
            // One leans to the other side.
            canvas.mirrored(Canvas.texture("tape_corner"), LEFT - 6, SCENE_Y - 4, 30, 18);
            canvas.picture("tape_corner", LEFT + PAGE - 21, SCENE_Y - 4, 30, 18);
            sexes(canvas, page);
            coats(canvas, species, page);
        });
    }

    private void sexes(Canvas canvas, Page page) {
        boolean both = page.has(Step.WATCHED);
        for (int i = 0; i < 2; i++) {
            boolean hers = i == 0;
            boolean known = both || page.hasMet(hers);
            int x = LEFT + 3 + i * 14;
            int y = TOP + 121;
            canvas.fill(x, y, 13, 13, Canvas.PALE_INK);
            canvas.fill(x + 1, y + 1, 11, 11, female == hers ? Canvas.CARD : Canvas.PAPER[3]);
            canvas.text(known ? hers ? "\u2640" : "\u2642" : "?", x + 7, y + 3, hers ? FEMALE : MALE, Align.MIDDLE);
            canvas.hint(x, y, 13, 13, known ? text(hers ? "female" : "male") : text("coat.unknown"));
            if (known) {
                canvas.button(x, y, 13, 13, () -> {
                    female = hers;
                    model = null;
                });
            }
        }
    }

    /** A strip of paper with the looks he has met. Whoever has bred it knows the usual ones as well. */
    private void coats(Canvas canvas, DinosaurSpecies species, Page page) {
        List<Coat> known = page.has(Step.BRED) ? Coat.fill(species, page.coats()) : page.coats();
        Component title = text("colors");
        int titleWidth = Math.min(canvas.font.width(title) - 1, 70);
        int width = titleWidth + 12 + 13 * Coat.MOST;
        int x = LEFT + PAGE - width - 1;
        int y = TOP + 121;
        canvas.fill(x + 1, y + 1, width, 15, 0x5A3C2814);
        canvas.fill(x, y, width, 15, Canvas.CARD);
        canvas.fill(x, y + 14, width, 1, Canvas.PAPER[4]);
        canvas.text(title, x + 4, y + 4, Canvas.INK, Align.LEFT, 70);
        for (int i = 0; i < Coat.MOST; i++) {
            int left = x + titleWidth + 8 + i * 13;
            Coat one = i < known.size() ? known.get(i) : null;
            canvas.fill(left, y + 2, 11, 11, one != null && one.equals(coat) ? Canvas.RED : Canvas.PALE_INK);
            if (one == null) {
                canvas.fill(left + 1, y + 3, 9, 9, Canvas.PAPER[2]);
                canvas.text("?", left + 6, y + 4, Canvas.PALE_INK, Align.MIDDLE);
                canvas.hint(left, y + 2, 11, 11, text("coat.unknown"));
                continue;
            }
            canvas.fill(left + 1, y + 3, 9, 9, 0xFF000000 | one.accent().rgb());
            for (int row = 0; row < 9; row++) {
                canvas.fill(left + 1 + row, y + 11 - row, 9 - row, 1, 0xFF000000 | one.body().rgb());
            }
            if (one.strange()) {
                canvas.picture("star", left + 8, y, 5, 5);
            }
            List<Component> hint = new ArrayList<>(List.of(one.title()));
            if (one.strange()) {
                hint.add(text("coat.strange").copy().withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            canvas.hint(left, y + 2, 11, 11, hint);
            canvas.button(left, y + 2, 11, 11, () -> {
                coat = one.equals(coat) ? null : one;
                model = null;
            });
        }
    }

    /** Two facts, or how he met it for the first time, or nothing. */
    private void notes(Canvas canvas, EntityType<?> type, Page page) {
        int y = TOP + 141;
        if (page.has(Step.WATCHED)) {
            String key = "compendium.dinomod." + Animals.name(type) + ".fact.";
            for (int i = 1; i <= 2; i++) {
                canvas.fill(LEFT + 1, y + 2, 1, 1, Canvas.RED);
                canvas.fill(LEFT, y + 3, 3, 1, Canvas.RED);
                canvas.fill(LEFT + 1, y + 4, 1, 1, Canvas.RED);
                y = canvas.paragraph(Component.translatable(key + i), LEFT + 7, y, PAGE - 7, Canvas.INK, 2) + 2;
            }
            if (I18n.exists(key + 3)) {
                canvas.hint(LEFT, TOP + 139, PAGE, 45, Component.translatable(key + 3));
            }
        } else if (page.has(Step.SEEN)) {
            canvas.fill(LEFT + 1, y + 5, PAGE - 1, 35, 0x5A5A401E);
            canvas.fill(LEFT, y + 4, PAGE - 1, 34, 0xFFF6E6A4);
            canvas.fill(LEFT, y + 4, PAGE - 1, 1, 0xFFFFF6CC);
            canvas.fill(LEFT, y + 37, PAGE - 1, 1, 0xFFD8C070);
            canvas.fill(LEFT + 90, y, 26, 7, 0xAFE9D68C);
            canvas.icon(Icon.EYE, LEFT + 5, y + 8);
            Sighting first = page.first().orElse(null);
            canvas.text(first == null ? text("always_known") : text("first_seen", first.day()), LEFT + 18, y + 8, Canvas.INK, Align.LEFT, PAGE - 24);
            canvas.paragraph(first == null ? text("always_known.hint") : text(first.noticed() ? "first_seen.noticed" : "first_seen.unnoticed", Component.translatable(Util.makeDescriptionId("biome", first.biome())), first.distance()),
                LEFT + 18, y + 18, PAGE - 24, Canvas.PALE_INK, 2);
        } else {
            canvas.paragraph(text("never_seen"), LEFT, y + 5, PAGE, Canvas.PALE_INK, 3);
        }
    }

    /** How long it is, next to a player. */
    private void size(Canvas canvas, EntityType<?> type, Page page) {
        int line = TOP + 209;
        if (!page.has(Step.SEEN)) {
            canvas.fill(LEFT, line, 98, 1, Canvas.FAINT);
            canvas.text("?", LEFT + 49, TOP + 197, Canvas.PALE_INK, Align.MIDDLE);
            return;
        }
        canvas.fill(LEFT, line, 98, 1, Canvas.PALE_INK);
        Picture shape = Portraits.get(Shot.of(type, Portraits.SIDE, 0.0F, 84 * canvas.scale, 22 * canvas.scale).of(female).atMost(LARGEST * canvas.scale).flatten());
        if (shape != null) {
            int scale = canvas.scale;
            int long_ = Mth.ceil(shape.wide() / scale);
            // Its picture has room around it.
            canvas.fine(LEFT + 13, line, () -> canvas.portraitAt(shape, -Math.round((shape.width() - shape.wide()) / 2.0F), -Math.round((shape.height() + shape.high()) / 2.0F), Canvas.PALE_INK));
            // Of 32 parts: legs and body 24, the head 8.
            float part = PLAYER_HEIGHT * shape.scale() / 32.0F;
            canvas.fine(LEFT, line, () -> {
                int middle = 5 * scale;
                block(canvas, middle, part, -4, 24, 8, 8);
                block(canvas, middle, part, -2, 0, 4, 24);
            });
            Component label = text("blocks", String.format(Locale.ROOT, "%.1f", shape.wide() / shape.scale()));
            int width = canvas.font.width(label) - 1;
            int from = LEFT + 13;
            if (width + 14 > long_) {
                canvas.text(label, LEFT, line + 2, Canvas.INK, Align.LEFT, 98);
            } else {
                int middle = from + long_ / 2;
                canvas.fill(from, line + 3, 1, 5, Canvas.PALE_INK);
                canvas.fill(from + long_ - 1, line + 3, 1, 5, Canvas.PALE_INK);
                canvas.fill(from, line + 5, middle - width / 2 - 2 - from, 1, Canvas.PALE_INK);
                canvas.fill(middle + width / 2 + 3, line + 5, from + long_ - middle - width / 2 - 3, 1, Canvas.PALE_INK);
                canvas.text(label, middle, line + 2, Canvas.INK, Align.MIDDLE, 98);
            }
        }
    }

    /** In pixels of the screen. Nobody is so small that he disappears next to a giant. */
    private static void block(Canvas canvas, int middle, float part, int x, int y, int width, int height) {
        int top = -Math.round((y + height) * part);
        canvas.fill(middle + Math.round(x * part), top, Math.max(Math.round(width * part), 1), Math.max(-Math.round(y * part) - top, 1), Canvas.INK);
    }

    private void loves(Canvas canvas, DinosaurSpecies species, Page page) {
        boolean known = page.has(Step.WATCHED);
        canvas.text(text("loves"), LEFT + 108, TOP + 187, known ? Canvas.INK : Canvas.PALE_INK, Align.LEFT, 56);
        List<Item> favorites = new ArrayList<>();
        for (Holder<Item> item : BuiltInRegistries.ITEM.getTagOrEmpty(species.diet().favorites())) {
            favorites.add(item.value());
        }
        int first = favorites.size() <= FAVORITES ? 0 : (int) (screen.seconds() / FAVORITES_TIME);
        for (int i = 0; i < (known ? Math.min(favorites.size(), FAVORITES) : FAVORITES); i++) {
            int x = LEFT + 107 + 19 * i;
            int y = TOP + 198;
            canvas.slot(x, y);
            if (!known) {
                canvas.text("?", x + 10, y + 5, Canvas.PALE_INK, Align.MIDDLE);
            } else {
                Item item = favorites.get((first + i) % favorites.size());
                canvas.item(new ItemStack(item), x + 1, y + 1);
                canvas.hint(x, y, 18, 18, item.getDescription());
            }
        }
    }

    private static void finds(Canvas canvas, EntityType<?> type, Page page) {
        canvas.text(text("found"), LEFT + 169, TOP + 187, page.has(Step.FOUND) ? Canvas.INK : Canvas.PALE_INK, Align.LEFT, 38);
        int x = LEFT + 168;
        Item trophy = Trophies.of(type);
        if (trophy != null) {
            find(canvas, x, trophy, page.trophy(), page, page.has(Step.SEEN) ? OverviewPages.lives(type) : Component.empty());
            x += 19;
        }
        find(canvas, x, FossilPages.fossil(type), page.fossil(), page, FossilPages.digs(type));
    }

    private static void find(Canvas canvas, int x, Item item, boolean found, Page page, Component where) {
        int y = TOP + 198;
        if (found || page.has(Step.SEEN)) {
            FossilPages.find(canvas, x, y, item, found);
        } else {
            canvas.slot(x, y);
            canvas.text("?", x + 10, y + 5, Canvas.PALE_INK, Align.MIDDLE);
        }
        Component name = found || page.has(Step.SEEN) ? new ItemStack(item).getHoverName() : text("unknown");
        canvas.hint(x, y, 18, 18, found ? List.of(name) : List.of(name, where.copy().withColor(YELLOW)));
    }

    // ---- right

    private void strength(Canvas canvas, EntityType<?> type, DinosaurSpecies species, Page page) {
        boolean known = page.has(Step.RAISED);
        canvas.heading(text("strength"), RIGHT, TOP, PAGE, known || !page.has(Step.SEEN) ? null : text("strength.hint"));
        List<Stat> stats = species.stats().stream().sorted().toList();
        if (stats.isEmpty()) {
            canvas.paragraph(text("strength.tiny"), RIGHT, TOP + 14, PAGE, Canvas.PALE_INK, 2);
        }
        for (int i = 0; i < stats.size(); i++) {
            Stat stat = stats.get(i);
            int x = RIGHT + i % 3 * 70;
            int y = TOP + 11 + i / 3 * 19;
            canvas.graphics().flush();
            StatIcons.drawOutlined(canvas.graphics(), stat, x, y + 3);
            canvas.text(Component.translatable("stat.dinomod." + stat.getSerializedName()), x + 12, y, known ? Canvas.INK : Canvas.PALE_INK, Align.LEFT, 55);
            int amount = known ? Animals.value(model.dinosaur(), stat) : 0;
            String value = known ? StatIcons.value(stat, Animals.onThisServer(stat, amount)) : "?";
            canvas.text(value, x + 66, y + 9, known ? Canvas.INK : Canvas.PALE_INK, Align.RIGHT);
            int width = 53 - canvas.font.width(value) + 1;
            if (known) {
                canvas.bar(x + 12, y + 10, width, Animals.share(stat, amount), BARS[stat.ordinal()][0], BARS[stat.ordinal()][1], 3);
            } else {
                canvas.dashed(x + 12, y + 10, width, 5, Canvas.FAINT, 2, 2);
            }
            canvas.hint(x, y, 66, 18, known ? Component.translatable("stat.dinomod." + stat.getSerializedName() + ".hint") : text("raise_for_strength"));
        }
        if (known && species.wearsSaddle()) {
            ItemStack saddle = new ItemStack(BuiltInRegistries.ITEM.get(DinoMod.id(Animals.name(type) + "_saddle")));
            if (stats.size() < Stat.values().length) {
                canvas.slot(RIGHT + 140, TOP + 47);
                canvas.item(saddle, RIGHT + 141, TOP + 48);
                canvas.text(text(species.mount().seats().isEmpty() ? "basket" : "saddle"), RIGHT + 161, TOP + 53, Canvas.INK, Align.LEFT, 45);
                canvas.hint(RIGHT + 140, TOP + 47, 66, 18, saddle.getHoverName());
            } else {
                // No place is left for it.
                canvas.hint(RIGHT, TOP - 1, PAGE, 10, saddle.getHoverName());
            }
        }
    }

    /** What an egg needs, or how a young one is won over. */
    private void young(Canvas canvas, EntityType<?> type, DinosaurSpecies species, Page page) {
        int y = TOP + 68;
        EggTraits egg = species.eggs();
        boolean known = page.has(Step.EGG);
        Component title = text(egg != null ? "egg" : "young");
        canvas.heading(title, RIGHT + 72, y, PAGE - 72, known ? text(egg != null ? "tameable" : "by_hand") : null);
        Habitat scene = CompendiumClient.guide().home(type).scene();
        if (!known) {
            Shot shape = egg != null ? Shot.of(type, 25.0F, 12.0F, 34 * canvas.scale, 32 * canvas.scale).as(Subject.EGG).flatten()
                : Shot.of(type, Portraits.YAW, Portraits.PITCH, 50 * canvas.scale, 32 * canvas.scale).doing(Animals.stance(scene)).newborn().flatten();
            canvas.place(RIGHT, y + 1, 60, 40, null, Portraits.get(shape), page.has(Step.SEEN) ? Canvas.BLACK : Canvas.BROWN, 0);
            canvas.paragraph(page.has(Step.SEEN) ? text(egg != null ? "egg.hint" : "young.hint") : text("unknown"), RIGHT + 72, y + 12, PAGE - 72, Canvas.PALE_INK, 4, 9);
            return;
        }
        canvas.photo(RIGHT, y + 2, 60, 40, null, () -> youngPicture(canvas, type, egg, scene, RIGHT + 3, y + 5), Hold.CLIP);
        List<Line> lines = care(model.dinosaur());
        for (int i = 0; i < lines.size(); i++) {
            canvas.icon(lines.get(i).icon(), RIGHT + 72, y + 11 + i * 12);
            canvas.text(lines.get(i).text(), RIGHT + 84, y + 12 + i * 12, Canvas.INK, Align.LEFT, PAGE - 84);
        }
        if (egg != null) {
            canvas.hint(RIGHT, y + 2, 66, 46, text("egg.hatches", egg.hatchMinutes()));
        }
    }

    /** What an egg or a young one needs. */
    record Line(Icon icon, Component text) {
    }

    static List<Line> care(DinosaurEntity dinosaur) {
        EggTraits egg = dinosaur.species().eggs();
        return egg != null ? eggLines(egg, dinosaur) : youngLines(dinosaur);
    }

    private static List<Line> eggLines(EggTraits egg, DinosaurEntity dinosaur) {
        DinosaurSpecies species = dinosaur.species();
        int cold = Math.round(EggTraits.COLDEST);
        int hot = Math.round(EggTraits.HOTTEST);
        List<Line> lines = new ArrayList<>();
        if (egg.isAquatic()) {
            lines.add(new Line(Icon.SEA, text("egg.under_water")));
            lines.add(new Line(Icon.WARMTH, text("egg.magma", cold, hot)));
            lines.add(new Line(Icon.BRUSH, text("egg.brush")));
            return lines;
        }
        lines.add(new Line(Icon.WARMTH, text("egg.warmth", cold, hot)));
        lines.add(new Line(Icon.SEA, text("egg.moisture", Math.round(egg.driest()), Math.round(egg.wettest()))));
        HandFeeding feeding = dinosaur.handFeeding();
        lines.add(feeding.meals() > 0 ? new Line(Icon.HEARTS, meals("egg.or_by_hand", feeding.meals()))
            : species.diet().mealsToTame() > 0 ? new Line(Icon.HEARTS, text("egg.or_knocked_out", species.diet().mealsToTame())) : new Line(Icon.CLOCK, text("egg.hatches", egg.hatchMinutes())));
        return lines;
    }

    private static List<Line> youngLines(DinosaurEntity dinosaur) {
        HandFeeding feeding = dinosaur.handFeeding();
        List<Line> lines = new ArrayList<>(List.of(new Line(Icon.HEARTS, meals("young.meals", feeding.meals())), new Line(Icon.EYE, text(feeding.trustsAtAnyAge() ? "young.any_age" : "young.wild"))));
        if (dinosaur.species().offspring() instanceof Gestation gestation) {
            lines.add(new Line(Icon.CLOCK, text("young.born", gestation.minutes())));
        }
        return lines;
    }

    private static Component meals(String key, int meals) {
        return meals == 1 ? text(key + ".one") : text(key, meals);
    }

    private static void youngPicture(Canvas canvas, EntityType<?> type, @Nullable EggTraits egg, Habitat scene, int x, int y) {
        canvas.part(scene.picture(), x, y, 73, scene.isOpen() ? 48 : 45, 60, 40, PAGE, SCENE_HEIGHT, 0xFFFFFFFF);
        if (egg == null) {
            canvas.portrait(Portraits.get(Shot.of(type, Portraits.YAW, Portraits.PITCH, 50 * canvas.scale, 32 * canvas.scale).doing(Animals.stance(scene)).newborn()), x + 5, y + 4, 0xFFFFFFFF);
            return;
        }
        if (egg.isAquatic()) {
            canvas.part(ResourceLocation.withDefaultNamespace("textures/block/magma.png"), x + 40, y + 27, 0, 0, 16, 13, 16, 48, 0xFFFFFFFF);
            canvas.fill(x + 40, y + 27, 16, 1, 0xFFF4A040);
        } else {
            canvas.item(new ItemStack(Items.CAMPFIRE), x + 41, y + 21);
        }
        canvas.portrait(Portraits.get(Shot.of(type, 25.0F, 14.0F, 26 * canvas.scale, 32 * canvas.scale).as(Subject.EGG)), x + 10, y + 7, 0xFFFFFFFF);
    }

    /** His pictures. Where there is none yet it says what is worth a picture, and what of it he has watched. */
    private static void moments(Canvas canvas, EntityType<?> type, DinosaurSpecies species, Page page) {
        boolean seen = page.has(Step.SEEN);
        List<Moment> moments = Moment.of(species);
        for (int i = 0; i < moments.size(); i++) {
            Moment moment = moments.get(i);
            boolean watched = page.moments().contains(moment);
            int x = RIGHT + i % 3 * 70;
            int y = TOP + 119 + i / 3 * 53;
            Component caption = text("moment." + moment.getSerializedName());
            Pictures.Key key = new Pictures.Key(type, Optional.of(moment));
            if (Pictures.has(key)) {
                canvas.photo(x, y, 60, 34, caption, () -> canvas.portrait(Pictures.get(key, 60 * canvas.scale, 34 * canvas.scale), x + 3, y + 3, 0xFFFFFFFF), Hold.values()[i % Hold.values().length]);
                canvas.hint(x, y, 66, 49, page.photos().contains(moment) ? List.of(caption) : List.of(caption, text("moment.again").copy().withColor(YELLOW)));
                continue;
            }
            Picture shape = Animals.shape(type, moment, 46 * canvas.scale, 28 * canvas.scale);
            canvas.place(x, y, 60, 34, seen ? caption : text("unknown"), shape, watched ? Canvas.PALE_INK : Canvas.BROWN, watched ? Canvas.INK : Canvas.PALE_INK);
            boolean photographed = page.photos().contains(moment);
            if (watched) {
                canvas.icon(photographed ? Icon.CHECK : Icon.CAMERA, x + 55, y + 2);
            }
            if (seen) {
                canvas.hint(x, y, 66, 49, List.of(caption, text(photographed ? "moment.photographed" : watched ? "moment.watched" : "moment.missing").copy().withColor(YELLOW)));
            }
        }
    }
}
