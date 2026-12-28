package net.axelwf.dinomod.client.compendium;

import static net.axelwf.dinomod.client.compendium.CompendiumScreen.LEFT;
import static net.axelwf.dinomod.client.compendium.CompendiumScreen.PAGE;
import static net.axelwf.dinomod.client.compendium.CompendiumScreen.RIGHT;
import static net.axelwf.dinomod.client.compendium.CompendiumScreen.TOP;

import net.axelwf.dinomod.client.compendium.Canvas.Align;
import net.axelwf.dinomod.client.compendium.Canvas.Hold;
import net.axelwf.dinomod.client.compendium.Canvas.Icon;
import net.axelwf.dinomod.client.renderer.Portraits;
import net.axelwf.dinomod.client.renderer.Portraits.Shot;
import net.axelwf.dinomod.compendium.Habitat;
import net.axelwf.dinomod.compendium.Step;
import net.axelwf.dinomod.compendium.goal.GoalsView;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

/** What could come next, and the album, which stays empty until there is a camera. */
final class GoalsPages {
    private static final int STEP = 54;
    private static final int WIDTH = 60;
    private static final int HEIGHT = 36;

    private GoalsPages() {
    }

    static void draw(Canvas canvas) {
        GoalsView view = CompendiumClient.goals();
        canvas.title(Component.translatable("compendium.dinomod.goals"), LEFT, TOP - 1, PAGE);
        stages(canvas, view);
        if (view.goals().isEmpty()) {
            canvas.paragraph(Component.translatable("compendium.dinomod.goals.none"), LEFT, TOP + 58, PAGE, Canvas.PALE_INK, 3);
        }
        for (int i = 0; i < view.goals().size(); i++) {
            goal(canvas, view.goals().get(i), TOP + 54 + i * STEP, i == 1 ? Hold.CLIP : Hold.TAPE);
        }
        album(canvas);
        canvas.text("1", LEFT + 14, TOP + 226, Canvas.PALE_INK, Align.LEFT);
        canvas.text("2", RIGHT + PAGE - 14, TOP + 226, Canvas.PALE_INK, Align.RIGHT);
    }

    /** Stops on a trail. */
    private static void stages(Canvas canvas, GoalsView view) {
        for (int i = 0; i < view.stages().size(); i++) {
            int number = i + 1;
            int x = LEFT + i * 47;
            boolean here = number == view.stage();
            boolean reached = number <= view.stage();
            for (int dash = 0; dash < 5 && number < view.stages().size(); dash++) {
                canvas.fill(x + 20 + 5 * dash, TOP + 27, 3, 2, number < view.stage() ? Canvas.RED : Canvas.FAINT);
            }
            canvas.fill(x, TOP + 18, 18, 18, here ? Canvas.INK : reached ? Canvas.PALE_INK : Canvas.PAPER[4]);
            canvas.fill(x + 1, TOP + 19, 16, 16, here ? 0xFFFFF2B8 : Canvas.PAPER[reached ? 1 : 3]);
            canvas.item(new ItemStack(view.stages().get(i)), x + 1, TOP + 19);
            if (!reached) {
                canvas.above(() -> canvas.fill(x + 1, TOP + 19, 16, 16, 0x8CCFBA8A));
            } else if (!here) {
                canvas.above(() -> canvas.icon(Icon.CHECK, x + 11, TOP + 14));
            }
            canvas.hint(x, TOP + 18, 18, 18, name(number));
        }
        canvas.text(name(view.stage()), LEFT, TOP + 40, Canvas.INK, Align.LEFT, PAGE);
    }

    private static Component name(int stage) {
        return Component.translatable("compendium.dinomod.goals.stage", stage, Component.translatable("compendium.dinomod.stage." + stage));
    }

    private static void goal(Canvas canvas, GoalsView.Entry goal, int y, Hold hold) {
        canvas.card(LEFT, y, PAGE - 1, 49);
        canvas.photo(LEFT + 4, y + 4, WIDTH, HEIGHT, null, () -> picture(canvas, goal, LEFT + 7, y + 7), hold);
        int width = canvas.text(goal.title(), LEFT + 76, y + 6, Canvas.INK, Align.LEFT, PAGE - 80);
        canvas.fill(LEFT + 76, y + 15, width, 1, Canvas.RED);
        canvas.paragraph(goal.hint(), LEFT + 76, y + 19, PAGE - 80, Canvas.PALE_INK, 3, 9);
    }

    /** The animal in its land, black as long as he has not met it, or an item. */
    private static void picture(Canvas canvas, GoalsView.Entry goal, int x, int y) {
        goal.animal().ifPresent(animal -> animal(canvas, animal, x, y));
        goal.item().ifPresent(item -> {
            canvas.fill(x, y, WIDTH, HEIGHT, Canvas.PAPER[1]);
            canvas.fill(x, y + HEIGHT - 10, WIDTH, 10, Canvas.PAPER[3]);
            canvas.fill(x, y + HEIGHT - 10, WIDTH, 1, Canvas.PAPER[4]);
            canvas.large(new ItemStack(item), x + WIDTH / 2 - 16, y + 1);
        });
    }

    private static void animal(Canvas canvas, EntityType<?> animal, int x, int y) {
        boolean seen = CompendiumClient.page(animal).has(Step.SEEN);
        Habitat scene = CompendiumClient.guide().home(animal).scene();
        canvas.part(scene.picture(), x, y, 73, scene.isOpen() ? 28 : 47, WIDTH, HEIGHT, PAGE, 91, 0xFFFFFFFF);
        Shot shot = Shot.of(animal, Portraits.YAW, Portraits.PITCH, 54 * canvas.scale, 30 * canvas.scale).doing(Animals.stance(scene));
        canvas.portrait(Portraits.get(seen ? shot : shot.flatten()), x + 3, y + 3, seen ? 0xFFFFFFFF : Canvas.BLACK);
    }

    private static void album(Canvas canvas) {
        canvas.title(Component.translatable("compendium.dinomod.album"), RIGHT, TOP - 1, PAGE * 2 / 3);
        canvas.text(Component.translatable("compendium.dinomod.album.pictures", 0), RIGHT + PAGE, TOP + 5, Canvas.PALE_INK, Align.RIGHT, 80);
        for (int i = 0; i < 6; i++) {
            int x = RIGHT + i % 2 * 108;
            int y = TOP + 20 + i / 2 * 66 + i % 2 * 2;
            canvas.place(x, y, 92, 50, Component.empty(), null, 0, 0);
            canvas.icon(Icon.CAMERA, x + 45, y + 27, 0x60FFFFFF);
            canvas.hint(x, y, 98, 65, Component.translatable("compendium.dinomod.album.hint"));
        }
    }
}
