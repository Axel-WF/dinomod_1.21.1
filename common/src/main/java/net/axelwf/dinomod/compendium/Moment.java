package net.axelwf.dinomod.compendium;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.entity.GrowthStage;
import net.axelwf.dinomod.registry.ModTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.StringRepresentable;

/**
 * Something worth watching. The page of a species has room for a picture of six of them, and its data says which: {@link #of}. Being there when
 * it happens is noted as a hint, see {@link Observer}. Skulls are only given for pictures, see {@link Photographer}.
 */
public enum Moment implements StringRepresentable {
    ROAR(species -> has(species, "roar", "warn"), doing(DinosaurAction.ROAR, DinosaurAction.CALL, DinosaurAction.WARN, DinosaurAction.GROWL)),
    /** Out of the water. Only for those that do that without a rider, because nobody can take a picture of what he sits on. */
    LEAP(species -> has(species, "breach") && leapsByItself(species), dinosaur -> dinosaur.action() == DinosaurAction.BREACH || dinosaur.action() == DinosaurAction.AMBUSH || dinosaur.diving().isLeaping()),
    FLIGHT(species -> species.flight() != null || has(species, "fly"), DinosaurEntity::isAirborne),
    /** For those that live on land as well. */
    SWIM(species -> species.dive() != null && !species.dive().aquatic(), DinosaurEntity::isDiving),
    NEST(species -> species.eggs() != null && (species.eggs().isBuried() || hasWildNests(species)), Moment::isAtNest),
    /** The whole chase, not only the bite at its end, which is over before anybody presses a button. */
    HUNT(species -> isArmed(species) && !species.diet().grazes(), Moment::isFighting),
    /** The same for those that eat plants. They only defend themselves. */
    FIGHT(species -> isArmed(species) && species.diet().grazes(), Moment::isFighting),
    PLAY(species -> has(species, "somersault", "dance", "spar", "leap"), doing(DinosaurAction.SOMERSAULT, DinosaurAction.DANCE, DinosaurAction.SPAR, DinosaurAction.LEAP)),
    HERD(DinosaurSpecies::social, dinosaur -> dinosaur.pack().mates(Moment.TOGETHER).size() >= 2),
    BABY(species -> true, dinosaur -> !dinosaur.growth().hasReached(GrowthStage.ADOLESCENT)),
    /** By itself or knocked out. The tiny ones cannot be knocked out. */
    SLEEP(species -> !species.isTiny(), dinosaur -> dinosaur.action() == DinosaurAction.ROOST || dinosaur.isLyingDown()),
    MEAL(species -> has(species, "eat", "graze"), doing(DinosaurAction.EAT, DinosaurAction.GRAZE, DinosaurAction.GRAZE_LOW, DinosaurAction.BROWSE, DinosaurAction.PICK_UP, DinosaurAction.PECK_UP, DinosaurAction.SWALLOW, DinosaurAction.TAKE_FOOD));

    public static final Codec<Moment> CODEC = StringRepresentable.fromEnum(Moment::values);
    /** On a page. */
    public static final int MOST = 6;
    /** What every page has if it can. The rest of its places is for what only some species do, in the order above. */
    private static final Set<Moment> EVERYDAY = EnumSet.of(BABY, SLEEP, MEAL);
    private static final double TOGETHER = 16.0;
    private static final double AT_NEST = 12.0;
    private static final Map<String, List<Moment>> BY_SPECIES = new ConcurrentHashMap<>();

    private final Predicate<DinosaurSpecies> suits;
    private final Predicate<DinosaurEntity> happens;

    Moment(Predicate<DinosaurSpecies> suits, Predicate<DinosaurEntity> happens) {
        this.suits = suits;
        this.happens = happens;
    }

    /** Those on the page of a species, up to {@link #MOST}. */
    public static List<Moment> of(DinosaurSpecies species) {
        return BY_SPECIES.computeIfAbsent(species.name(), name -> choose(species));
    }

    private static List<Moment> choose(DinosaurSpecies species) {
        List<Moment> chosen = new ArrayList<>();
        int special = MOST - (int) EVERYDAY.stream().filter(moment -> moment.suits.test(species)).count();
        for (Moment moment : values()) {
            if (moment.suits.test(species) && (EVERYDAY.contains(moment) || special-- > 0)) {
                chosen.add(moment);
            }
        }
        return List.copyOf(chosen);
    }

    /** Whether it does this right now. Only for the server, and for one that is alive. */
    public boolean isHappening(DinosaurEntity dinosaur) {
        return happens.test(dinosaur);
    }

    private static boolean has(DinosaurSpecies species, String... animations) {
        for (String animation : animations) {
            if (species.animations().has(animation)) {
                return true;
            }
        }
        return false;
    }

    private static Predicate<DinosaurEntity> doing(DinosaurAction first, DinosaurAction... others) {
        Set<DinosaurAction> actions = EnumSet.of(first, others);
        return dinosaur -> actions.contains(dinosaur.action());
    }

    private static boolean isArmed(DinosaurSpecies species) {
        return !species.attacks(false).isNone() || !species.attacks(true).isNone();
    }

    /** Some hit back while they run away, and have no target then. */
    private static boolean isFighting(DinosaurEntity dinosaur) {
        return dinosaur.getTarget() != null && !dinosaur.isLyingDown() || dinosaur.action().isAttack();
    }

    private static boolean leapsByItself(DinosaurSpecies species) {
        return BuiltInRegistries.ENTITY_TYPE.get(DinoMod.id(species.name())).is(ModTags.LEAPS_BY_ITSELF);
    }

    private static boolean hasWildNests(DinosaurSpecies species) {
        return Moment.class.getResource("/data/" + DinoMod.MOD_ID + "/worldgen/structure/nest_" + species.name() + ".json") != null;
    }

    private static boolean isAtNest(DinosaurEntity dinosaur) {
        return dinosaur.action() == DinosaurAction.LAY || dinosaur.nesting().hasHome() && dinosaur.nesting().distance() < AT_NEST + dinosaur.bodyRadius();
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
