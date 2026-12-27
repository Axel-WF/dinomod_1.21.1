package net.axelwf.dinomod.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.architectury.platform.Platform;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.GsonHelper;
import org.slf4j.Logger;

/**
 * What server owners can change, in {@code config/dinomod.json}. Most settings are factors where 1 is normal, so species can still be
 * balanced without breaking anyone's file.
 * <p>Only ask for it on the server. A player on somebody else's server has a file of his own, which does not count there.
 */
public record DinoModConfig(Hunger hunger, Stamina stamina, Taming taming, Breeding breeding, Fighting fighting, Work work, World world, Levels levels) {
    public static final String FILE = "dinomod.json";

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final float MOST = 100.0F;
    /** For what must not be 0. */
    private static final float LEAST = 0.1F;
    private static final int HIGHEST_LEVEL = 100;
    private static final Codec<DinoModConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Hunger.CODEC.fieldOf("hunger").forGetter(DinoModConfig::hunger),
        Stamina.CODEC.fieldOf("stamina").forGetter(DinoModConfig::stamina),
        Taming.CODEC.fieldOf("taming").forGetter(DinoModConfig::taming),
        Breeding.CODEC.fieldOf("breeding").forGetter(DinoModConfig::breeding),
        Fighting.CODEC.fieldOf("fighting").forGetter(DinoModConfig::fighting),
        Work.CODEC.fieldOf("work").forGetter(DinoModConfig::work),
        World.CODEC.fieldOf("world").forGetter(DinoModConfig::world),
        Levels.CODEC.fieldOf("levels").forGetter(DinoModConfig::levels)).apply(instance, DinoModConfig::new));
    private static final DinoModConfig NORMAL = new DinoModConfig(new Hunger(1.0F, true), new Stamina(1.0F, 1.0F), new Taming(1.0F, 1.0F), new Breeding(1.0F),
        new Fighting(1.0F, 1.0F, 1.0F, 1.0F), new Work(1.0F), new World(true, 1.0F), new Levels(1.0F, 1.0F, HIGHEST_LEVEL));

    private static DinoModConfig current = NORMAL;

    public static DinoModConfig get() {
        return current;
    }

    /**
     * Reads the file, and adds what is missing in it. When something in it is wrong, everything stays as it was.
     *
     * @return what is wrong with it
     */
    public static List<String> load() {
        Path file = Platform.getConfigFolder().resolve(FILE);
        List<String> problems = new ArrayList<>();
        try {
            JsonObject settings = Files.exists(file) ? read(file) : new JsonObject();
            JsonObject before = settings.deepCopy();
            complete(settings, CODEC.encodeStart(JsonOps.INSTANCE, NORMAL).getOrThrow().getAsJsonObject(), "", problems);
            current = CODEC.parse(JsonOps.INSTANCE, settings).getOrThrow(JsonParseException::new);
            if (!settings.equals(before)) {
                Files.writeString(file, GSON.toJson(settings) + "\n");
            }
        } catch (IOException | JsonParseException e) {
            problems.add(e.getMessage());
        }
        problems.forEach(problem -> LOGGER.warn("{}: {}", FILE, problem));
        return problems;
    }

    private static JsonObject read(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file)) {
            return GsonHelper.parse(reader);
        }
    }

    private static void complete(JsonObject settings, JsonObject normal, String path, List<String> problems) {
        for (String name : settings.keySet()) {
            if (!normal.has(name)) {
                problems.add("There is no setting " + path + name);
            }
        }
        normal.asMap().forEach((name, value) -> {
            if (!settings.has(name)) {
                settings.add(name, value);
            } else if (value instanceof JsonObject group && settings.get(name) instanceof JsonObject own) {
                complete(own, group, path + name + ".", problems);
            }
        });
    }

    private static MapCodec<Float> factor(String group, String name, float least) {
        return Codec.FLOAT.validate(value -> value >= least && value <= MOST ? DataResult.success(value)
            : DataResult.error(() -> group + "." + name + " has to be from " + least + " to " + MOST + ", not " + value)).fieldOf(name);
    }

    /**
     * @param speed    how fast they get hungry
     * @param starving whether tame ones with an empty stomach lose health
     */
    public record Hunger(float speed, boolean starving) {
        private static final Codec<Hunger> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            factor("hunger", "speed", 0.0F).forGetter(Hunger::speed),
            Codec.BOOL.fieldOf("starving").forGetter(Hunger::starving)).apply(instance, Hunger::new));
    }

    /**
     * @param sprintCost what sprinting and charging cost
     * @param recovery   how fast it comes back
     */
    public record Stamina(float sprintCost, float recovery) {
        private static final Codec<Stamina> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            factor("stamina", "sprint_cost", 0.0F).forGetter(Stamina::sprintCost),
            factor("stamina", "recovery", 0.0F).forGetter(Stamina::recovery)).apply(instance, Stamina::new));
    }

    /**
     * @param speed     how much every meal counts
     * @param sleepTime how long they stay knocked out
     */
    public record Taming(float speed, float sleepTime) {
        private static final Codec<Taming> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            factor("taming", "speed", 0.0F).forGetter(Taming::speed),
            factor("taming", "sleep_time", LEAST).forGetter(Taming::sleepTime)).apply(instance, Taming::new));
    }

    /** @param mutations how often a baby has a color of its own */
    public record Breeding(float mutations) {
        private static final Codec<Breeding> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            factor("breeding", "mutations", 0.0F).forGetter(Breeding::mutations)).apply(instance, Breeding::new));
    }

    public record Fighting(float wildHealth, float wildDamage, float tameHealth, float tameDamage) {
        private static final Codec<Fighting> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            factor("fighting", "wild_health", LEAST).forGetter(Fighting::wildHealth),
            factor("fighting", "wild_damage", 0.0F).forGetter(Fighting::wildDamage),
            factor("fighting", "tame_health", LEAST).forGetter(Fighting::tameHealth),
            factor("fighting", "tame_damage", 0.0F).forGetter(Fighting::tameDamage)).apply(instance, Fighting::new));

        public float health(boolean tame) {
            return tame ? tameHealth : wildHealth;
        }

        public float damage(boolean tame) {
            return tame ? tameDamage : wildDamage;
        }
    }

    /** @param speed how often dinosaurs at a work antenna find something */
    public record Work(float speed) {
        private static final Codec<Work> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            factor("work", "speed", LEAST).forGetter(Work::speed)).apply(instance, Work::new));
    }

    /**
     * @param breakTrees whether big ones run through trees. The game rule {@code mobGriefing} has to allow it as well
     * @param dinosaurs  how many wild ones there are
     */
    public record World(boolean breakTrees, float dinosaurs) {
        private static final Codec<World> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.fieldOf("break_trees").forGetter(World::breakTrees),
            factor("world", "dinosaurs", 0.0F).forGetter(World::dinosaurs)).apply(instance, World::new));
    }

    /**
     * @param experience  how much tame ones learn from what they do. Not from what players give them
     * @param birthCost   how much more a level costs whoever was born with a high one. With 1 that is twice as much at 100, with 0 it is the same for all
     * @param highestWild the highest level of wild ones
     */
    public record Levels(float experience, float birthCost, int highestWild) {
        private static final Codec<Levels> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            factor("levels", "experience", 0.0F).forGetter(Levels::experience),
            factor("levels", "birth_cost", 0.0F).forGetter(Levels::birthCost),
            Codec.INT.validate(level -> level >= 1 && level <= HIGHEST_LEVEL ? DataResult.success(level)
                : DataResult.error(() -> "levels.highest_wild has to be from 1 to " + HIGHEST_LEVEL + ", not " + level)).fieldOf("highest_wild").forGetter(Levels::highestWild)).apply(instance, Levels::new));
    }
}
