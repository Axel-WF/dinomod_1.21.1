package net.axelwf.dinomod.compendium;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.config.DinoModConfig;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.fossil.DigLand;
import net.axelwf.dinomod.fossil.FossilItem;
import net.axelwf.dinomod.registry.ModEntityTypes;
import net.axelwf.dinomod.spawning.SpawnRule;
import net.axelwf.dinomod.spawning.SpawnRules;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import org.slf4j.Logger;

/**
 * What the book says about all species that only the server knows. It comes from the spawn rules and from what dig sites hold, so a new species
 * needs nothing for it.
 *
 * @param homes where each of them lives
 * @param digs whose fossils are common in which land, in the order of its loot table
 * @param health what the config of the server multiplies the health of tame ones with
 * @param damage the same for what they do to others
 */
public record Guide(Map<EntityType<?>, Home> homes, Map<DigLand, List<EntityType<?>>> digs, float health, float damage) {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Places the text names. */
    private static final int MOST = 2;
    public static final Guide EMPTY = new Guide(Map.of(), Map.of(), 1.0F, 1.0F);
    private static final StreamCodec<RegistryFriendlyByteBuf, EntityType<?>> TYPE = ByteBufCodecs.registry(Registries.ENTITY_TYPE);
    public static final StreamCodec<RegistryFriendlyByteBuf, Guide> STREAM_CODEC = StreamCodec.of((buffer, guide) -> {
        buffer.writeMap(guide.homes, (to, type) -> TYPE.encode(buffer, type), (to, home) -> {
            to.writeEnum(home.scene());
            to.writeCollection(home.lands(), FriendlyByteBuf::writeEnum);
        });
        buffer.writeMap(guide.digs, FriendlyByteBuf::writeEnum, (to, species) -> to.writeCollection(species, (all, type) -> TYPE.encode(buffer, type)));
        buffer.writeFloat(guide.health);
        buffer.writeFloat(guide.damage);
    }, buffer -> new Guide(
        buffer.readMap(from -> TYPE.decode(buffer), from -> new Home(from.readEnum(Habitat.class), from.readList(all -> all.readEnum(Habitat.class)))),
        buffer.readMap(from -> from.readEnum(DigLand.class), from -> from.readList(all -> TYPE.decode(buffer))),
        buffer.readFloat(), buffer.readFloat()));

    /** The last one, and the rules it was made of. Those are new ones whenever data packs reload. */
    private static Guide known = EMPTY;
    private static List<SpawnRule> source = List.of();

    /**
     * @param scene the land its page shows
     * @param lands where it lives, the most common one first
     */
    public record Home(Habitat scene, List<Habitat> lands) {
        public static final Home UNKNOWN = new Home(Habitat.PLAINS, List.of());
    }

    public Home home(EntityType<?> species) {
        return homes.getOrDefault(species, Home.UNKNOWN);
    }

    /** Only for the server. */
    static Guide of(MinecraftServer server) {
        DinoModConfig.Fighting fighting = DinoModConfig.get().fighting();
        if (source != SpawnRules.all()) {
            source = SpawnRules.all();
            Map<EntityType<?>, Home> homes = new HashMap<>();
            ModEntityTypes.dinosaurs().forEach(type -> homes.put(type.get(), home(server, type.get())));
            known = new Guide(homes, digs(server), fighting.tameHealth(), fighting.tameDamage());
        } else if (known.health != fighting.tameHealth() || known.damage != fighting.tameDamage()) {
            known = new Guide(known.homes, known.digs, fighting.tameHealth(), fighting.tameDamage());
        }
        return known;
    }

    private static Home home(MinecraftServer server, EntityType<?> species) {
        Map<Habitat, Integer> lands = new EnumMap<>(Habitat.class);
        Habitat chosen = null;
        for (SpawnRule rule : SpawnRules.of(species)) {
            // Young ones that live alone are not at home yet.
            if (rule.grown().isPresent()) {
                continue;
            }
            chosen = rule.home().orElse(chosen);
            if (rule.place() == SpawnRule.Place.CAVE) {
                lands.merge(Habitat.CAVE, 1, Integer::sum);
                continue;
            }
            for (Holder<Biome> biome : server.registryAccess().registryOrThrow(Registries.BIOME).holders().toList()) {
                Habitat habitat = rule.livesIn(biome) ? Habitat.of(biome) : null;
                if (habitat != null) {
                    lands.merge(habitat, 1, Integer::sum);
                }
            }
        }
        List<Habitat> sorted = lands.entrySet().stream().sorted(Map.Entry.<Habitat, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey, Comparator.naturalOrder()))
            .map(Map.Entry::getKey).toList();
        DinosaurSpecies known = DinosaurSpecies.of(species);
        Habitat scene = chosen != null ? chosen : known.flight() != null ? Habitat.SKY : sorted.isEmpty() ? Home.UNKNOWN.scene() : sorted.getFirst();
        return new Home(scene, sorted.stream().limit(MOST).toList());
    }

    /** Loot tables do not tell what is in them, so this reads their files. */
    private static Map<DigLand, List<EntityType<?>>> digs(MinecraftServer server) {
        Map<DigLand, List<EntityType<?>>> digs = new EnumMap<>(DigLand.class);
        for (DigLand land : DigLand.values()) {
            ResourceLocation table = DinoMod.id("loot_table/archaeology/fossil_" + land.getSerializedName() + ".json");
            List<EntityType<?>> found = new ArrayList<>();
            try (Reader reader = server.getResourceManager().openAsReader(table)) {
                for (JsonElement pool : GsonHelper.getAsJsonArray(GsonHelper.parse(reader), "pools")) {
                    for (JsonElement entry : GsonHelper.getAsJsonArray(pool.getAsJsonObject(), "entries")) {
                        species(entry.getAsJsonObject()).ifPresent(found::add);
                    }
                }
            } catch (IOException | JsonParseException problem) {
                LOGGER.error("Could not read what is found in {}", table, problem);
            }
            digs.put(land, found);
        }
        return digs;
    }

    private static Optional<EntityType<? extends DinosaurEntity>> species(JsonObject entry) {
        ResourceLocation item = ResourceLocation.tryParse(GsonHelper.getAsString(entry, "name", ""));
        return item != null && BuiltInRegistries.ITEM.get(item) instanceof FossilItem fossil ? Optional.of(fossil.species()) : Optional.empty();
    }
}
