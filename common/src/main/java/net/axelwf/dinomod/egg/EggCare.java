package net.axelwf.dinomod.egg;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * How an egg is doing. Stays with it when somebody picks it up, and only changes while it lies somewhere.
 *
 * @param warmth in °C
 * @param moisture in percent
 * @param health up to {@link #MAX_HEALTH}. It dies without any
 * @param age in minutes
 * @param good minutes of that in which warmth and moisture were right
 * @param heat its warmth added up over all those minutes, for the average
 */
public record EggCare(float warmth, float moisture, float health, float age, float good, float heat) {
    public static final float MAX_HEALTH = 100.0F;
    public static final Codec<EggCare> CODEC = RecordCodecBuilder.create(care -> care.group(
        Codec.FLOAT.fieldOf("warmth").forGetter(EggCare::warmth),
        Codec.floatRange(0.0F, 100.0F).fieldOf("moisture").forGetter(EggCare::moisture),
        Codec.floatRange(0.0F, MAX_HEALTH).fieldOf("health").forGetter(EggCare::health),
        Codec.FLOAT.fieldOf("age").forGetter(EggCare::age),
        Codec.FLOAT.fieldOf("good").forGetter(EggCare::good),
        Codec.FLOAT.fieldOf("heat").forGetter(EggCare::heat)
    ).apply(care, EggCare::new));
    public static final StreamCodec<ByteBuf, EggCare> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.FLOAT, EggCare::warmth, ByteBufCodecs.FLOAT, EggCare::moisture, ByteBufCodecs.FLOAT, EggCare::health,
        ByteBufCodecs.FLOAT, EggCare::age, ByteBufCodecs.FLOAT, EggCare::good, ByteBufCodecs.FLOAT, EggCare::heat, EggCare::new);

    /** How fast it follows the air around it, in degrees per minute. */
    private static final float FOLLOWING = 2.0F;
    /** Moisture per minute: what it loses by itself, for every degree from a fire, and what rain gives. */
    private static final float DRYING = 0.5F;
    private static final float DRYING_PER_DEGREE = 0.1F;
    private static final float RAIN = 5.0F;
    /** The same for eggs of fish: how fast algae grow on one that takes as long as the slowest, how fast it dries out on land, and how fast that is over in the water. */
    private static final float ALGAE = 1.8F;
    private static final float DRYING_OUT = 6.0F;
    private static final float SOAKING = 15.0F;
    /** What a brush takes off, all that may be on it. */
    private static final float BRUSH = 30.0F;
    /** Less than the range of any species, so that there is time to water one without making it too wet. */
    private static final float WATER_BOTTLE = 25.0F;
    /** Moisture outside of what it likes that hurts as much as one degree. */
    private static final float MOISTURE_PER_HARM = 5.0F;
    private static final float HEALING = 2.0F;
    /** Closer than this to the range is right, because warmth settles exactly on its edge in some setups. */
    private static final float TOLERANCE = 0.05F;
    /** How likely the coldest eggs are males. The warmest are females as rarely. */
    private static final float FEWEST_MALES = 0.1F;

    /** Fresh from its mother: warm, and as moist as it may be, or without any algae. */
    public static EggCare fresh(EggTraits traits) {
        return new EggCare((EggTraits.COLDEST + EggTraits.HOTTEST) / 2.0F, traits.isAquatic() ? traits.driest() : traits.wettest(), MAX_HEALTH, 0.0F, 0.0F, 0.0F);
    }

    /**
     * Some time later.
     *
     * @param speed how fast it gets older, compared to normal
     */
    EggCare after(float minutes, Surroundings around, EggTraits traits, float speed) {
        float newWarmth = Mth.approach(warmth, around.warmth(), FOLLOWING * minutes);
        float newMoisture = Mth.clamp(moisture + change(around, traits) * minutes, 0.0F, 100.0F);
        float harm = Math.abs(chill(newWarmth)) + Math.abs(thirst(newMoisture, traits)) / MOISTURE_PER_HARM;
        float aged = minutes * speed;
        return new EggCare(newWarmth, newMoisture, Mth.clamp(health + (harm == 0.0F ? HEALING : -harm) * minutes, 0.0F, MAX_HEALTH),
            age + aged, harm == 0.0F ? good + aged : good, heat + newWarmth * aged);
    }

    /** Percent per minute. */
    private float change(Surroundings around, EggTraits traits) {
        if (!traits.isAquatic()) {
            return around.wet() ? RAIN : -drying(around, traits);
        }
        return !around.wet() ? -DRYING_OUT : moisture < traits.driest() ? SOAKING : ALGAE * traits.thirst();
    }

    /** Percent per minute without rain. */
    private static float drying(Surroundings around, EggTraits traits) {
        return (DRYING + DRYING_PER_DEGREE * around.fire()) * traits.thirst();
    }

    EggCare watered() {
        return new EggCare(warmth, Math.min(moisture + WATER_BOTTLE, 100.0F), health, age, good, heat);
    }

    /** Without algae. */
    EggCare brushed(EggTraits traits) {
        return new EggCare(warmth, Math.min(moisture, Math.max(moisture - BRUSH, traits.driest())), health, age, good, heat);
    }

    /** From 0 to 100 percent of what may be on it, and more if nobody cares. */
    float algae(EggTraits traits) {
        return Math.max(moisture - traits.driest(), 0.0F) / (traits.wettest() - traits.driest()) * 100.0F;
    }

    /** In how many minutes there are too many algae on it. */
    float minutesToBrush(EggTraits traits) {
        return Math.max(traits.wettest() - moisture, 0.0F) / (ALGAE * traits.thirst());
    }

    /** In how many minutes a whole bottle does not make it too wet anymore. 0 if that is now. */
    float minutesToWater(Surroundings around, EggTraits traits) {
        return Math.max(moisture + WATER_BOTTLE - traits.wettest(), 0.0F) / drying(around, traits);
    }

    /** Degrees that it is too cold, or negative ones that it is too hot. */
    public float chill() {
        return chill(warmth);
    }

    static float chill(float warmth) {
        return outside(warmth, EggTraits.COLDEST, EggTraits.HOTTEST);
    }

    /** Percent that it is too dry, or negative ones that it is too wet. */
    public float thirst(EggTraits traits) {
        return thirst(moisture, traits);
    }

    private static float thirst(float moisture, EggTraits traits) {
        return outside(moisture, traits.driest(), traits.wettest());
    }

    /** How far under the range it is. Negative when it is over it, and 0 when it is right. */
    private static float outside(float value, float low, float high) {
        return value < low - TOLERANCE ? low - value : value > high + TOLERANCE ? high - value : 0.0F;
    }

    /** Whether warmth hurts it more than moisture. */
    boolean suffersFromWarmth(EggTraits traits) {
        return Math.abs(chill()) >= Math.abs(thirst(traits)) / MOISTURE_PER_HARM;
    }

    public boolean isDead() {
        return health <= 0.0F;
    }

    public boolean isDone(EggTraits traits) {
        return age >= traits.hatchMinutes();
    }

    /** Share of the time in which it had everything it needs. */
    public float quality() {
        return age == 0.0F ? 0.0F : good / age;
    }

    /**
     * From 0 to 1. The cooler it was on average, the more likely, or the warmer if its species says so.
     *
     * @param share of females when the warmth favors nobody
     * @param warm whether warm eggs become females
     */
    public float femaleChance(float share, boolean warm) {
        float male = (warm ? 1.0F - maleChance() : maleChance()) * (1.0F - share);
        float female = (warm ? maleChance() : 1.0F - maleChance()) * share;
        return female / (male + female);
    }

    /** From 0 to 1, for a species with as many females as males whose warm eggs become males. The warmer it was on average, the more likely. */
    public float maleChance() {
        float average = age == 0.0F ? warmth : heat / age;
        return Mth.clamp(Mth.map(average, EggTraits.COLDEST, EggTraits.HOTTEST, FEWEST_MALES, 1.0F - FEWEST_MALES), FEWEST_MALES, 1.0F - FEWEST_MALES);
    }

    /**
     * What it is like where the egg lies.
     *
     * @param warmth where the egg ends up if it stays there, in °C
     * @param fire how much of that comes from fires
     * @param wet whether it rains on it, or for the egg of a fish whether it lies in water
     */
    record Surroundings(float warmth, float fire, boolean wet) {
    }
}
