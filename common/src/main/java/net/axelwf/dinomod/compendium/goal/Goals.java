package net.axelwf.dinomod.compendium.goal;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import dev.architectury.registry.ReloadListenerRegistry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.compendium.Compendium;
import net.axelwf.dinomod.compendium.Page;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** Reads every {@link Stage} and every {@link Goal} from {@code data/dinomod/compendium}. A file with a mistake only takes out itself. */
public final class Goals extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String FOLDER = "compendium";
    private static final String STAGES = "stages/";
    private static final String GOALS = "goals/";
    private static final int SHOWN = 3;

    private static List<Stage> stages = List.of();
    /** By name, in the order in which they are shown. */
    private static List<Map.Entry<String, Goal>> goals = List.of();

    private Goals() {
        super(new Gson(), FOLDER);
    }

    public static void register() {
        ReloadListenerRegistry.register(PackType.SERVER_DATA, new Goals(), DinoMod.id(FOLDER));
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resources, ProfilerFiller profiler) {
        stages = read(files, STAGES, Stage.CODEC).values().stream().sorted(Comparator.comparingInt(Stage::number)).toList();
        goals = read(files, GOALS, Goal.CODEC).entrySet().stream().sorted(Comparator.comparingInt(goal -> goal.getValue().order())).toList();
    }

    private static <T> Map<String, T> read(Map<ResourceLocation, JsonElement> files, String folder, Codec<T> codec) {
        Map<String, T> read = new TreeMap<>();
        files.forEach((file, json) -> {
            if (file.getNamespace().equals(DinoMod.MOD_ID) && file.getPath().startsWith(folder)) {
                codec.parse(JsonOps.INSTANCE, json).resultOrPartial(problem -> LOGGER.error("Could not read {} from the folder {}: {}", file.getPath(), FOLDER, problem))
                    .ifPresent(one -> read.put(file.getPath().substring(folder.length()), one));
            }
        });
        return read;
    }

    /** The furthest stage he has reached, and up to three of its goals. When there are not enough left, those of the others follow, the next stage first. */
    public static GoalsView view(ServerPlayer player, Compendium compendium) {
        int stage = 1;
        for (Stage one : stages) {
            Optional<Requirement> reached = one.reached();
            if (reached.isEmpty() || reached.get().isMet(player, compendium)) {
                stage = Math.max(stage, one.number());
            }
        }
        int now = stage;
        List<Map.Entry<String, Goal>> open = goals.stream().filter(goal -> goal.getValue().needs().map(needs -> needs.isMet(player, compendium)).orElse(true)
            && !goal.getValue().done().map(done -> done.isMet(player, compendium)).orElse(false)).toList();
        List<GoalsView.Entry> always = open.stream().filter(goal -> goal.getValue().stage() == 0).map(goal -> entry(goal, compendium)).filter(Objects::nonNull).limit(1).toList();
        List<GoalsView.Entry> shown = new ArrayList<>(open.stream().filter(goal -> goal.getValue().stage() != 0)
            .sorted(Comparator.comparingInt(goal -> distance(goal.getValue().stage(), now))).map(goal -> entry(goal, compendium)).filter(Objects::nonNull).limit(SHOWN - always.size()).toList());
        shown.addAll(always);
        return new GoalsView(now, stages.stream().map(Stage::icon).toList(), shown);
    }

    /** Null if there is nothing to say. */
    private static GoalsView.@Nullable Entry entry(Map.Entry<String, Goal> named, Compendium compendium) {
        Goal goal = named.getValue();
        String key = "goal.dinomod." + named.getKey();
        if (goal.done().isPresent()) {
            return new GoalsView.Entry(Component.translatable(key), Component.translatable(key + ".hint"), goal.animal(), goal.item());
        }
        // The best page of those that are only one thing away from a skull: the one for the highest metal.
        Map.Entry<EntityType<?>, Page> next = compendium.pages().entrySet().stream().filter(page -> page.getValue().isNearSkull(DinosaurSpecies.of(page.getKey())))
            .max(Comparator.comparingInt((Map.Entry<EntityType<?>, Page> page) -> page.getValue().skulls(DinosaurSpecies.of(page.getKey()))).thenComparing(page -> page.getKey().getDescriptionId())).orElse(null);
        if (next == null) {
            return null;
        }
        DinosaurSpecies species = DinosaurSpecies.of(next.getKey());
        return new GoalsView.Entry(Component.translatable(key + "." + (next.getValue().skulls(species) + 1)),
            Component.translatable(key + ".hint", next.getKey().getDescription(), Component.translatable("compendium.dinomod.todo." + next.getValue().missing(species), next.getValue().missingPictures(species))), Optional.of(next.getKey()), Optional.empty());
    }

    /** 0 for his own stage, then those after it, and last those he has left behind. */
    private static int distance(int stage, int now) {
        return stage >= now ? stage - now : stages.size() + now - stage;
    }
}
