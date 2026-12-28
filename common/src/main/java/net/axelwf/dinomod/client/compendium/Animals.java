package net.axelwf.dinomod.client.compendium;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.axelwf.dinomod.compendium.Habitat;
import net.axelwf.dinomod.compendium.Moment;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.entity.Likeness;
import net.axelwf.dinomod.entity.Stat;
import net.axelwf.dinomod.client.renderer.Portraits;
import net.axelwf.dinomod.client.renderer.Portraits.Picture;
import net.axelwf.dinomod.client.renderer.Portraits.Shot;
import net.axelwf.dinomod.client.renderer.Portraits.Stance;
import net.axelwf.dinomod.client.renderer.Portraits.Subject;
import net.axelwf.dinomod.registry.ModEntityTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import org.jetbrains.annotations.Nullable;

/** All species in the order of the book, and what it needs to know about them. */
final class Animals {
    /** Whoever is narrower than this is a small one, in blocks. */
    private static final double SMALL = 0.9;
    private static List<EntityType<?>> all = List.of();
    private static Map<Stat, Integer> most = Map.of();

    private Animals() {
    }

    enum Filter {
        ALL(Canvas.Icon.ALL),
        LAND(Canvas.Icon.LAND),
        SEA(Canvas.Icon.SEA),
        AIR(Canvas.Icon.AIR),
        SMALL(Canvas.Icon.SMALL);

        final Canvas.Icon icon;

        Filter(Canvas.Icon icon) {
            this.icon = icon;
        }

        boolean shows(EntityType<?> type) {
            DinosaurSpecies species = DinosaurSpecies.of(type);
            boolean swims = species.dive() != null && species.dive().aquatic();
            boolean flies = species.flight() != null || species.animations().has("fly");
            return switch (this) {
                case ALL -> true;
                case LAND -> !swims && !flies;
                case SEA -> swims;
                case AIR -> flies;
                case SMALL -> isSmall(type);
            };
        }
    }

    static String name(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
    }

    @SuppressWarnings("unchecked")
    private static boolean isSmall(EntityType<?> type) {
        return type.getWidth() * DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type).getBaseValue(Attributes.SCALE) < SMALL;
    }

    /** Big ones first: on land, in the air and in the sea. Then all small ones in the same way. */
    static List<EntityType<?>> all() {
        if (all.isEmpty()) {
            List<EntityType<?>> sorted = new ArrayList<>();
            ModEntityTypes.dinosaurs().forEach(type -> sorted.add(type.get()));
            sorted.sort(Comparator.comparingInt(type -> (isSmall(type) ? 3 : 0) + (Filter.LAND.shows(type) ? 0 : Filter.AIR.shows(type) ? 1 : 2)));
            all = List.copyOf(sorted);
        }
        return all;
    }

    static List<EntityType<?>> of(Filter filter) {
        return all().stream().filter(filter::shows).toList();
    }

    /** What a grown one without any points has, with its saddle. */
    static int value(DinosaurEntity dinosaur, Stat stat) {
        return stat == Stat.CARRYING ? dinosaur.openSlots(dinosaur.species().wearsSaddle()) : dinosaur.levels().value(stat);
    }

    /** The same, but for this server, whose config can make all of them stronger. */
    static int onThisServer(Stat stat, int value) {
        return stat == Stat.HEALTH ? Math.round(value * CompendiumClient.guide().health()) : stat == Stat.ATTACK ? Math.round(value * CompendiumClient.guide().damage()) : value;
    }

    /** Compared to the best species, for the length of a bar. Those that start at the same value everywhere are in the middle, and slots are compared to the most there can ever be. */
    static float share(Stat stat, int value) {
        if (stat == Stat.RECOVERY || stat == Stat.WORK) {
            return 0.5F;
        }
        if (stat == Stat.CARRYING) {
            return (float) value / DinosaurEntity.MOST_SLOTS;
        }
        if (most.isEmpty()) {
            Map<Stat, Integer> best = new EnumMap<>(Stat.class);
            for (EntityType<?> type : all()) {
                DinosaurSpecies species = DinosaurSpecies.of(type);
                DinosaurEntity dinosaur = Likeness.of(type, false, Map.of(), 1.0F, Minecraft.getInstance().level);
                species.stats().forEach(one -> best.merge(one, value(dinosaur, one), Math::max));
            }
            most = best;
        }
        return (float) value / most.get(stat);
    }

    /** How it is in its land. */
    static Stance stance(Habitat scene) {
        return scene == Habitat.SKY ? Stance.FLYING : scene.isOpen() ? Stance.SWIMMING : Stance.STANDING;
    }

    /** A shape that fills more of its box than this does not look like anybody. */
    private static final float LUMP = 0.6F;
    /** Yaw and pitch: from the front, and from above. */
    private static final float[][] OTHER_SIDES = {{0.0F, 8.0F}, {30.0F, 35.0F}, {60.0F, 35.0F}};
    private static final Stance ROARING = new Stance(List.of("roar", "warn"), 0.4F, true);
    private static final Stance LEAPING = new Stance(List.of("breach"), 0.5F, false);
    private static final Stance SWIMMING = new Stance(List.of("dive", "swim"), 0.0F, false);
    private static final Stance PLAYING = new Stance(List.of("somersault", "dance", "spar", "leap"), 0.4F, true);
    private static final Stance SLEEPING = new Stance(List.of("roost", "sleep"), 0.0F, true);
    private static final Stance EATING = new Stance(List.of("graze", "graze_low", "pick_up", "eat"), 0.4F, true);

    /** Which text says how to get this picture. A species has its own if it does that for another reason than the others. */
    static String how(DinosaurSpecies species, Moment moment) {
        String usual = "moment." + moment.getSerializedName() + ".how";
        String own = usual + "." + species.name();
        return I18n.exists("compendium.dinomod." + own) ? own : usual;
    }

    /** Its shape while it does this, or null while it is not its turn yet. */
    static @Nullable Picture shape(EntityType<?> type, Moment moment, int width, int height) {
        Picture best = Portraits.get(shot(type, moment, width, height));
        if (moment != Moment.SLEEP || best == null || best.solid() <= LUMP) {
            return best;
        }
        // Whoever curls up looks like a stone from the side.
        for (float[] angle : OTHER_SIDES) {
            Picture other = Portraits.get(shot(type, moment, width, height).from(angle[0], angle[1]));
            if (other == null) {
                return null;
            }
            best = other.solid() < best.solid() ? other : best;
        }
        return best;
    }

    private static Shot shot(EntityType<?> type, Moment moment, int width, int height) {
        DinosaurSpecies species = DinosaurSpecies.of(type);
        // The young one is smaller than the others.
        int part = moment == Moment.BABY ? 3 : 4;
        Shot shot = Shot.of(type, switch (moment) {
            case BABY -> 105.0F;
            case SLEEP -> 90.0F;
            case ROAR -> 110.0F;
            case SWIM, FLIGHT -> 100.0F;
            default -> 115.0F;
        }, 8.0F, width * part / 4, height * part / 4).flatten().doing(species.animations().has("idle") ? Stance.STANDING : Stance.SWIMMING);
        return switch (moment) {
            case ROAR -> shot.doing(ROARING);
            case LEAP -> shot.doing(LEAPING);
            case FLIGHT -> shot.doing(Stance.FLYING);
            case SWIM -> shot.doing(SWIMMING);
            case NEST -> shot.as(Subject.EGG);
            case HUNT, FIGHT -> shot.doing(new Stance(List.of(species.attacks(false).isNone() ? species.attacks(true).high().animation() : species.attacks(false).high().animation()), 0.4F, species.hasLegs()));
            case PLAY -> shot.doing(PLAYING);
            case BABY -> shot.newborn();
            case SLEEP -> shot.doing(SLEEPING);
            case MEAL -> shot.doing(EATING);
            case HERD -> shot;
        };
    }
}
