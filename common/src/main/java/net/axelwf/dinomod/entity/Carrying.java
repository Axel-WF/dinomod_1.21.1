package net.axelwf.dinomod.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.registry.ModGameRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A mother that carries her young, and gives birth next to her. Waits while her stomach is empty, and until there is room.
 * If she dies they are lost.
 */
final class Carrying implements Delivery {
    private static final float TICKS_PER_MINUTE = 1200.0F;
    /** She does not stop for it while she is faster than this, in blocks per tick. */
    private static final double CALM = 0.3;
    /** Room between the two, in blocks, and how much further away it may be. */
    private static final double GAP = 0.3;
    private static final int RINGS = 3;
    /** Where it looks first, in degrees from where she faces: beside her, then behind, and at last in front. */
    private static final float[] ANGLES = {90.0F, -90.0F, 115.0F, -115.0F, 140.0F, -140.0F, 180.0F, 65.0F, -65.0F, 40.0F, -40.0F, 0.0F};
    /** How much higher or lower, in blocks. */
    private static final double[] HEIGHTS = {0.0, 1.0, -1.0, 2.0, -2.0};
    private static final double SLACK = 0.05;
    private static final String CHILDREN_TAG = "Children";
    private static final String MINUTES_TAG = "Minutes";
    private static final String CARE_TAG = "Care";
    private static final Codec<List<Child>> CHILDREN_CODEC = RecordCodecBuilder.<Child>create(child -> child.group(
        DinosaurEgg.CODEC.fieldOf("genes").forGetter(Child::genes),
        Codec.BOOL.fieldOf("mutated").forGetter(Child::mutated)).apply(child, Child::new)).listOf();

    private final DinosaurEntity mother;
    private final Gestation gestation;
    private List<Child> children = List.of();
    /** How long she has carried them, and how much of that she was not hungry. */
    private float minutes;
    private float care;

    Carrying(DinosaurEntity mother, Gestation gestation) {
        this.mother = mother;
        this.gestation = gestation;
    }

    @Override
    public int litter(RandomSource random) {
        return random.nextFloat() < gestation.twins() ? 2 : 1;
    }

    @Override
    public boolean begin(ServerLevel level, List<Child> children) {
        this.children = List.copyOf(children);
        minutes = 0.0F;
        care = 0.0F;
        tellOwner(Component.translatable("breeding.dinomod.carries", mother.getName()));
        return true;
    }

    @Override
    public boolean isUnderway() {
        return !children.isEmpty();
    }

    @Override
    public boolean advance(ServerLevel level, int ticks) {
        if (!isDue()) {
            if (mother.food().isStarving()) {
                return false;
            }
            float passed = Math.min(ticks * speed() / TICKS_PER_MINUTE, gestation.minutes() - minutes);
            minutes += passed;
            care += mother.food().isWeak() ? 0.0F : passed;
        }
        return isDue() && giveBirth(level);
    }

    private boolean isDue() {
        return minutes >= gestation.minutes();
    }

    /** The same rule as for eggs. */
    private float speed() {
        return mother.level().getGameRules().getInt(ModGameRules.HATCHING_SPEED) / 100.0F;
    }

    @Override
    public void skipTo(float share) {
        minutes = share * gestation.minutes();
        care = minutes;
    }

    @Override
    public List<DinosaurEgg> children() {
        return children.stream().map(Child::genes).toList();
    }

    @Override
    public float progress() {
        return minutes / gestation.minutes();
    }

    @Override
    public float minutesLeft() {
        return (gestation.minutes() - minutes) / speed();
    }

    @Override
    public Breeding.Status status() {
        return isDue() ? Breeding.Status.DUE : mother.food().isStarving() ? Breeding.Status.STARVING : Breeding.Status.CARRYING;
    }

    private boolean giveBirth(ServerLevel level) {
        if (mother.moved().horizontalDistance() > CALM || mother.isPassenger()) {
            return false;
        }
        Vec3 place = findPlace(level);
        if (place == null) {
            return false;
        }
        UUID owner = mother.getOwnerUUID();
        for (Child child : children) {
            // Twins stand in the same place for a moment, and then push each other away.
            DinosaurEntity young = child.genes().hatch(level, place, care / gestation.minutes());
            if (young == null) {
                continue;
            }
            young.breeding().setMother(mother);
            if (owner != null) {
                young.taming().finish(owner);
                young.setOrderedToSit(mother.isOrderedToSit());
                if (mother.residing().isWandering()) {
                    young.residing().wander();
                }
            }
        }
        MutableComponent news = Component.translatable("breeding.dinomod.born" + (children.size() > 1 ? ".twins" : ""), mother.getName());
        if (children.stream().anyMatch(Child::mutated)) {
            news.append(" ").append(Component.translatable("breeding.dinomod.mutated").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        tellOwner(news);
        children = List.of();
        return true;
    }

    private void tellOwner(Component news) {
        if (mother.getOwner() instanceof ServerPlayer owner) {
            owner.sendSystemMessage(news);
        }
    }

    /** As close beside her as possible, but not on the other side of a wall. Those that live in the sea are born in the water. */
    private @Nullable Vec3 findPlace(ServerLevel level) {
        float size = mother.getScale();
        EntityDimensions hers = mother.getType().getDimensions().scale(size);
        EntityDimensions its = mother.getType().getDimensions().scale(size * mother.newbornSize());
        boolean swims = mother.diving().canDive() && mother.isInWater();
        Vec3 from = mother.position().add(0.0, hers.height() / 2.0, 0.0);
        for (int ring = 0; ring < RINGS; ring++) {
            // Boxes are square, so this is far enough in every direction.
            double distance = (hers.width() + its.width()) / 2.0 * Math.sqrt(2.0) + GAP + ring;
            for (float angle : ANGLES) {
                Vec3 beside = mother.position().add(Vec3.directionFromRotation(0.0F, mother.yBodyRot + angle).scale(distance));
                for (double height : HEIGHTS) {
                    Vec3 place = beside.add(0.0, height, 0.0);
                    AABB body = its.makeBoundingBox(place);
                    if (fits(level, body, swims) && level.clip(new ClipContext(from, body.getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mother)).getType() == HitResult.Type.MISS) {
                        return place;
                    }
                }
            }
        }
        return null;
    }

    private boolean fits(ServerLevel level, AABB body, boolean swims) {
        if (!level.noBlockCollision(mother, body)) {
            return false;
        }
        Stream<BlockPos> inside = BlockPos.betweenClosedStream(body);
        return swims ? inside.allMatch(pos -> level.getFluidState(pos).is(FluidTags.WATER))
            : inside.allMatch(pos -> level.getFluidState(pos).isEmpty()) && (mother.isAirborne() || !level.noBlockCollision(mother, body.move(0.0, -1.0 - SLACK, 0.0)));
    }

    @Override
    public void save(CompoundTag tag) {
        if (isUnderway()) {
            CHILDREN_CODEC.encodeStart(NbtOps.INSTANCE, children).result().ifPresent(saved -> tag.put(CHILDREN_TAG, saved));
            tag.putFloat(MINUTES_TAG, minutes);
            tag.putFloat(CARE_TAG, care);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        children = tag.contains(CHILDREN_TAG) ? CHILDREN_CODEC.parse(NbtOps.INSTANCE, tag.get(CHILDREN_TAG)).result().orElse(List.of()) : List.of();
        minutes = tag.getFloat(MINUTES_TAG);
        care = tag.getFloat(CARE_TAG);
    }
}
