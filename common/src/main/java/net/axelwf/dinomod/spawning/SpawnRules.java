package net.axelwf.dinomod.spawning;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import dev.architectury.registry.ReloadListenerRegistry;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.axelwf.dinomod.DinoMod;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** Reads every {@link SpawnRule}. A file with a mistake only takes out itself. */
public final class SpawnRules extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String FOLDER = "spawns";

    private static List<SpawnRule> all = List.of();
    private static Map<EntityType<?>, List<SpawnRule>> bySpecies = Map.of();
    /** Which kinds of land are sea. Asked for a lot of places at once, and looking through the rules takes a while. */
    private static final Map<Biome, Boolean> SEAS = new IdentityHashMap<>();

    private SpawnRules() {
        super(new Gson(), FOLDER);
    }

    public static void register() {
        ReloadListenerRegistry.register(PackType.SERVER_DATA, new SpawnRules(), DinoMod.id(FOLDER));
    }

    /** A new list whenever data packs reload. */
    public static List<SpawnRule> all() {
        return all;
    }

    /** Most species have just one. */
    public static List<SpawnRule> of(EntityType<?> species) {
        return bySpecies.getOrDefault(species, List.of());
    }

    /** Whether anybody lives in the sea there. Only for the server. */
    static boolean isSea(Holder<Biome> biome) {
        return SEAS.computeIfAbsent(biome.value(), land -> all.stream().anyMatch(rule -> rule.place().isSea() && rule.livesIn(biome)));
    }

    /** Whether this species appears in the sea there. */
    public static boolean livesInSea(EntityType<?> species, Holder<Biome> biome) {
        return of(species).stream().anyMatch(rule -> rule.place().isSea() && rule.livesIn(biome));
    }

    /** How deep this species swims in the sea, or null if it does not care or does not live there. */
    public static SpawnRule.@Nullable Depth depth(EntityType<?> species) {
        for (SpawnRule rule : of(species)) {
            // Young ones that live alone do not go anywhere.
            if (rule.depth().isPresent() && rule.grown().isEmpty()) {
                return rule.depth().get();
            }
        }
        return null;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resources, ProfilerFiller profiler) {
        // Other mods may have a folder of that name as well.
        all = files.entrySet().stream().filter(file -> file.getKey().getNamespace().equals(DinoMod.MOD_ID))
            .flatMap(file -> SpawnRule.CODEC.parse(JsonOps.INSTANCE, file.getValue())
                .resultOrPartial(problem -> LOGGER.error("Could not read {} from the folder {}: {}", file.getKey(), FOLDER, problem)).stream())
            .filter(rule -> rule.weight() > 0).toList();
        bySpecies = all.stream().collect(Collectors.groupingBy(SpawnRule::species));
        SEAS.clear();
    }
}
