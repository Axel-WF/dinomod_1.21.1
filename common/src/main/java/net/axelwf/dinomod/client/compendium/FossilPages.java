package net.axelwf.dinomod.client.compendium;

import static net.axelwf.dinomod.client.compendium.CompendiumScreen.LEFT;
import static net.axelwf.dinomod.client.compendium.CompendiumScreen.PAGE;
import static net.axelwf.dinomod.client.compendium.CompendiumScreen.RIGHT;
import static net.axelwf.dinomod.client.compendium.CompendiumScreen.TOP;

import java.util.List;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.client.compendium.Canvas.Align;
import net.axelwf.dinomod.compendium.Page;
import net.axelwf.dinomod.compendium.Step;
import net.axelwf.dinomod.fossil.DigLand;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Whose bones lie in which land. Whoever is common in two of them is in both, and counts once. */
final class FossilPages {
    /** Page by page. The pictures in {@code dig_sites.png} are in the same order. */
    private static final List<DigLand> LANDS = List.of(DigLand.FOREST, DigLand.PLAINS, DigLand.DESERT, DigLand.MOUNTAIN, DigLand.WET, DigLand.SNOW, DigLand.SEA, DigLand.CAVE);
    private static final int PER_PAGE = 4;
    private static final int PER_ROW = 12;
    private static final int STEP = 17;
    private static final int YELLOW = 0xFCDC78;

    private FossilPages() {
    }

    static Item fossil(EntityType<?> species) {
        return BuiltInRegistries.ITEM.get(DinoMod.id("fossil_" + Animals.name(species)));
    }

    static void draw(Canvas canvas, CompendiumScreen screen) {
        List<EntityType<?>> all = Animals.all();
        canvas.title(Component.translatable("compendium.dinomod.fossils"), LEFT, TOP - 1, PAGE * 2 / 3);
        canvas.text(Component.translatable("compendium.dinomod.count", all.stream().filter(type -> CompendiumClient.page(type).fossil()).count(), all.size()), LEFT + PAGE, TOP + 5, Canvas.PALE_INK, Align.RIGHT, 60);
        canvas.paragraph(Component.translatable("compendium.dinomod.fossils.hint"), RIGHT, TOP - 3, PAGE, Canvas.PALE_INK, 2);
        int y = 0;
        for (int i = 0; i < LANDS.size(); i++) {
            y = i % PER_PAGE == 0 ? TOP + 20 : y;
            y += land(canvas, screen, i, i < PER_PAGE ? LEFT : RIGHT, y);
        }
        screen.footer(canvas, 1, false, false, 0);
    }

    /** Returns how high it is. */
    private static int land(Canvas canvas, CompendiumScreen screen, int number, int x, int y) {
        DigLand land = LANDS.get(number);
        List<EntityType<?>> species = CompendiumClient.guide().digs().getOrDefault(land, List.of());
        String key = "compendium.dinomod.dig." + land.getSerializedName();
        canvas.fill(x + 1, y + 1, 32, 21, 0x5A3C2814);
        canvas.fill(x, y, 32, 21, 0xFFFBF6E6);
        canvas.part(Canvas.texture("dig_sites"), x + 1, y + 1, number * 30, 0, 30, 19, LANDS.size() * 30, 19, 0xFFFFFFFF);
        canvas.fill(x + 9, y - 2, 13, 4, 0xAFE9D68C);
        canvas.heading(Component.translatable(key), x + 38, y + 1, PAGE - 38, Component.literal(species.stream().filter(type -> CompendiumClient.page(type).fossil()).count() + " / " + species.size()));
        canvas.text(Component.translatable(key + ".sign"), x + 38, y + 12, Canvas.PALE_INK, Align.LEFT, PAGE - 38);
        for (int i = 0; i < species.size(); i++) {
            EntityType<?> type = species.get(i);
            Page page = CompendiumClient.page(type);
            int slotX = x + i % PER_ROW * STEP;
            int slotY = y + 24 + i / PER_ROW * STEP;
            find(canvas, slotX, slotY, fossil(type), page.fossil());
            if (canvas.isOver(slotX, slotY, STEP, STEP)) {
                Component name = page.has(Step.SEEN) || page.fossil() ? type.getDescription() : Component.translatable("compendium.dinomod.unknown");
                canvas.hint(slotX, slotY, STEP, STEP, page.fossil() ? List.of(name) : List.of(name, digs(type).copy().withColor(YELLOW)));
            }
            canvas.button(slotX, slotY, STEP, STEP, () -> screen.show(type));
        }
        return 47 + STEP * (Math.max(species.size() - 1, 0) / PER_ROW);
    }

    /** One of our items in its pocket, or only its shape as long as it is missing. */
    static void find(Canvas canvas, int x, int y, Item item, boolean found) {
        canvas.slot(x, y);
        if (found) {
            canvas.item(new ItemStack(item), x + 1, y + 1);
        } else {
            canvas.art(IconArt.shape(item), x + 1, y + 1, Canvas.PAPER[4]);
            canvas.text("?", x + 10, y + 5, Canvas.INK, Align.MIDDLE);
        }
    }

    /** In which lands it is common. */
    static Component digs(EntityType<?> species) {
        List<Component> lands = LANDS.stream().filter(land -> CompendiumClient.guide().digs().getOrDefault(land, List.of()).contains(species))
            .<Component>map(land -> Component.translatable("compendium.dinomod.dig." + land.getSerializedName())).toList();
        return lands.isEmpty() ? Component.empty() : lands.size() == 1 ? Component.translatable("compendium.dinomod.digs", lands.getFirst()) : Component.translatable("compendium.dinomod.digs.two", lands.getFirst(), lands.get(1));
    }
}
