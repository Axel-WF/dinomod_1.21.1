package net.axelwf.dinomod.entity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.axelwf.dinomod.entity.hitbox.HitboxRig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Carrying tame dinosaurs in a net under it. {@link Grasp.Sling} has the numbers of a species. Whatever hangs there is a passenger, so it is saved,
 * unloaded and sent along with its carrier, and every tame dinosaur among the passengers is cargo. Nothing else has to be remembered. Meanwhile it
 * sleeps, and nothing can hurt it. However it gets out of there, it ends up where it has room, and floats down if that is high up.
 */
public final class Slinging {
    /** How far from its feet it still reaches somebody, down and up, and to the sides beyond both bodies. In blocks. */
    private static final double REACH_DOWN = 14.0;
    private static final double REACH_UP = 4.0;
    private static final double REACH_ASIDE = 5.0;
    /** How long pulling somebody up takes, in ticks. */
    private static final int HOIST_TICKS = 16;
    /** When the boxes of the one in the net have followed its sleeping pose, in ticks. */
    private static final int SETTLED_TICKS = 3;
    /** Between two of them, in blocks. */
    private static final double GAP = 0.4;
    /** How far above the ground it still sets somebody down, in blocks. */
    private static final double MOST_DROP = 8.0;
    /** Where it looks for room to do that, in blocks around the net. */
    private static final double[] SPOTS = {0.0, 2.0, 4.0, 6.0, 9.0, 12.0};
    private static final int DIRECTIONS = 8;
    /** Water this deep is none of the business of those who cannot swim, in blocks. */
    private static final double DEEP = 1.0;
    /** How far up it looks for room when nothing else is left. */
    private static final int MOST_LIFT = 24;
    /** From more than this many blocks up it floats down, for as long as that takes. Nobody looks for the ground any further than the second one. */
    private static final double LEAST_HEIGHT = 0.5;
    private static final double FLOAT_HEIGHT = 256.0;
    private static final int FLOAT_TICKS = 60;
    private static final int FLOAT_TICKS_PER_BLOCK = 8;
    /** The net swings behind: how much of every change of speed it feels, how fast it comes back, and how soon it calms down. */
    private static final double SWING = 0.8;
    private static final double SWING_BACK = 0.03;
    private static final double SWING_LOSS = 0.1;
    private static final double MOST_SWING = 1.2;

    private final DinosaurEntity dinosaur;
    private final @Nullable Grasp.Sling sling;
    private final int[] bones;
    private final Map<DinosaurEntity, Cargo> cargo = new LinkedHashMap<>();
    /** Share of what fits into the net. */
    private float load;
    private Vec3 lastMoved = Vec3.ZERO;
    private Vec3 swing = Vec3.ZERO;
    private Vec3 swinging = Vec3.ZERO;

    Slinging(DinosaurEntity dinosaur, @Nullable Grasp grasp) {
        this.dinosaur = dinosaur;
        this.sling = grasp == null ? null : grasp.sling();
        this.bones = sling == null ? new int[0] : sling.ropes().stream().mapToInt(rope -> dinosaur.species().skeleton().index(rope.bone())).toArray();
    }

    public @Nullable Grasp.Sling sling() {
        return sling;
    }

    /** Whether this passenger hangs in its net. */
    public boolean holds(Entity passenger) {
        return sling != null && passenger instanceof DinosaurEntity other && other.isTame();
    }

    /** Whoever carries this one in a net, or null. Known on every side. */
    public static @Nullable DinosaurEntity carrier(Entity entity) {
        return entity.getVehicle() instanceof DinosaurEntity dinosaur && dinosaur.slinging().holds(entity) ? dinosaur : null;
    }

    public List<DinosaurEntity> cargo() {
        return List.copyOf(cargo.keySet());
    }

    /** From 0 for nothing to 1 for as much as it can carry. */
    public float load() {
        return load;
    }

    /** What is left of its speed. */
    float pace() {
        return sling == null ? 1.0F : 1.0F - sling.slowdown() * load;
    }

    /** How much more stamina than without a net hurrying costs. */
    float effort() {
        return sling == null ? 1.0F : 1.0F + sling.effort() * load;
    }

    /** How much body an animal has, in blocks. Head, legs and tail do not count, they are about the same share of everybody. */
    public static float bulk(DinosaurEntity dinosaur) {
        float scale = dinosaur.getScale() / 16.0F;
        float bulk = 0.0F;
        for (HitboxRig.Box box : dinosaur.species().hitboxes().boxes()) {
            if (box.region().isTrunk()) {
                bulk += box.standing().width() * box.standing().width() * box.standing().height();
            }
        }
        return bulk * scale * scale * scale;
    }

    /** The young of a giant are not giants yet. */
    private static float size(DinosaurEntity dinosaur) {
        return dinosaur.species().herdPoints() * dinosaur.growth().size();
    }

    // ---- what its rider tells it

    /** Takes whoever is there, or sets them down. Returns whether there was anything to do for the net. */
    boolean toggle(Player rider) {
        if (sling == null) {
            return false;
        }
        if (!cargo.isEmpty()) {
            setDown(rider);
            return true;
        }
        List<DinosaurEntity> near = around(rider);
        if (near.isEmpty()) {
            return false;
        }
        int taken = 0;
        float room = sling.capacity() * dinosaur.strength();
        for (DinosaurEntity other : near) {
            if (taken < sling.most() && size(other) <= sling.size() * dinosaur.strength() && bulk(other) <= room && take(other)) {
                room -= bulk(other);
                taken++;
            }
        }
        if (taken > 0 && dinosaur.isAirborne()) {
            dinosaur.perform(DinosaurAction.NET_GRAB);
        }
        if (taken == 0) {
            tell(rider, "too_heavy", near.getFirst().getName());
        } else if (near.size() > 1) {
            tell(rider, "taken", taken, near.size());
        }
        return true;
    }

    /** Those of its rider and his team under it and beside it, the closest first. */
    private List<DinosaurEntity> around(Player rider) {
        AABB area = dinosaur.getBoundingBox().inflate(dinosaur.bodyRadius() + REACH_ASIDE, 0.0, dinosaur.bodyRadius() + REACH_ASIDE).expandTowards(0.0, -REACH_DOWN, 0.0).expandTowards(0.0, REACH_UP, 0.0);
        List<DinosaurEntity> near = new ArrayList<>();
        for (DinosaurEntity other : ((DinosaurTracker) dinosaur.level()).dinomod$dinosaurs()) {
            if (other != dinosaur && other.isAlive() && other.level() == dinosaur.level() && !other.isPassenger() && !other.perching().isActive() && belongsTo(other, rider)
                && other.getBoundingBox().intersects(area) && aside(other) <= REACH_ASIDE && isInSight(other)) {
                near.add(other);
            }
        }
        near.sort(Comparator.comparingDouble(dinosaur::distanceToSqr));
        return near;
    }

    private static boolean belongsTo(DinosaurEntity other, Player rider) {
        LivingEntity owner = other.getOwner();
        return other.isOwnedBy(rider) || owner != null && owner.isAlliedTo(rider);
    }

    /** Blocks between the two bodies, seen from above. */
    private double aside(DinosaurEntity other) {
        Vec3 middle = new Vec3(dinosaur.getX(), other.getY(), dinosaur.getZ());
        return other.closestPoint(middle).subtract(middle).horizontalDistance() - dinosaur.getBbWidth() / 2.0;
    }

    private boolean isInSight(DinosaurEntity other) {
        return clip(dinosaur.getBoundingBox().getCenter(), other.getBoundingBox().getCenter(), ClipContext.Fluid.NONE).getType() == HitResult.Type.MISS;
    }

    private boolean take(DinosaurEntity other) {
        other.bundle();
        if (!other.startRiding(dinosaur, true)) {
            return false;
        }
        dinosaur.playSound(SoundEvents.LEASH_KNOT_PLACE, 2.0F, 0.6F);
        return true;
    }

    private void setDown(Player rider) {
        String problem = null;
        for (DinosaurEntity other : cargo()) {
            Vec3 spot = findSpot(other, true);
            if (spot != null) {
                cargo.get(other).spot = spot;
                other.stopRiding();
            } else if (problem == null) {
                problem = problem(other);
            }
        }
        if (cargo.isEmpty() && dinosaur.isAirborne()) {
            dinosaur.perform(DinosaurAction.NET_DROP);
        }
        if (problem != null) {
            tell(rider, problem);
        }
    }

    private String problem(DinosaurEntity other) {
        if (other.diving().isAquatic()) {
            return "needs_water";
        }
        BlockHitResult ground = clip(other.position().add(0.0, 1.0, 0.0), other.position().subtract(0.0, MOST_DROP, 0.0), ClipContext.Fluid.ANY);
        return ground.getType() == HitResult.Type.MISS ? "too_high" : isTooDeep(other, ground.getLocation()) ? "water" : "no_room";
    }

    private static void tell(Player rider, String news, Object... details) {
        rider.displayClientMessage(Component.translatable("sling.dinomod." + news, details), true);
    }

    // ---- getting out of it

    /** Somebody is not in the net anymore, for whatever reason. Runs on every side. */
    void freed(DinosaurEntity other) {
        Cargo was = cargo.remove(other);
        changed();
        other.refreshDimensions();
        if (dinosaur.level().isClientSide || other.isRemoved() || !other.isAlive() || dinosaur.getRemovalReason() != null && !dinosaur.getRemovalReason().shouldDestroy()) {
            return;
        }
        Vec3 spot = was == null ? null : was.spot;
        if (spot == null) {
            spot = findSpot(other, false);
        }
        if (spot == null) {
            spot = findRoom(other);
        }
        Vec3 above = new Vec3(spot.x, Math.max(other.getY(), spot.y), spot.z);
        if (dinosaur.level().noBlockCollision(other, other.standingSize().makeBoundingBox(above).deflate(1.0E-3))) {
            // It sinks down from there.
            spot = above;
        }
        other.appearAt(spot);
        other.residing().forgetTank();
        BlockHitResult ground = clip(spot.add(0.0, 0.1, 0.0), spot.subtract(0.0, FLOAT_HEIGHT, 0.0), ClipContext.Fluid.ANY);
        double height = ground.getType() == HitResult.Type.MISS ? FLOAT_HEIGHT : spot.y - ground.getLocation().y;
        if (height > LEAST_HEIGHT) {
            other.floatDown(FLOAT_TICKS + (int) (height * FLOAT_TICKS_PER_BLOCK));
        }
        other.unbundle();
    }

    /**
     * The closest place under the net where this one can stand, or swim if it lives in the water, or null.
     *
     * @param dry whether it has to be one where it can stay
     */
    private @Nullable Vec3 findSpot(DinosaurEntity other, boolean dry) {
        Vec3 net = other.position();
        for (double distance : SPOTS) {
            for (int i = 0; i < (distance == 0.0 ? 1 : DIRECTIONS); i++) {
                Vec3 place = net.add(Vec3.directionFromRotation(0.0F, dinosaur.yBodyRot - 90.0F + i * 360.0F / DIRECTIONS).scale(distance));
                // Nobody lets go of one that lives in the water anywhere but in water.
                if (dry && other.diving().isAquatic()) {
                    Vec3 spot = findWater(other, place);
                    if (spot != null && hasRoom(other, spot)) {
                        return spot;
                    }
                    continue;
                }
                BlockHitResult ground = clip(place.add(0.0, 2.0, 0.0), place.subtract(0.0, MOST_DROP, 0.0), ClipContext.Fluid.NONE);
                if (ground.getType() == HitResult.Type.MISS || ground.isInside()) {
                    // Whoever swims does not need any ground.
                    BlockHitResult water = clip(place.add(0.0, 2.0, 0.0), place.subtract(0.0, MOST_DROP, 0.0), ClipContext.Fluid.ANY);
                    if (ground.isInside() || water.getType() == HitResult.Type.MISS || dry && isTooDeep(other, water.getLocation())) {
                        continue;
                    }
                    ground = water;
                }
                Vec3 spot = ground.getLocation();
                if ((!dry || !isTooDeep(other, spot)) && hasRoom(other, spot)) {
                    return spot;
                }
            }
        }
        return null;
    }

    /** A place in the water below this one that is deep and wide enough for all of it, or null. */
    private @Nullable Vec3 findWater(DinosaurEntity other, Vec3 place) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(place.x, place.y + 2.0, place.z).mutable();
        while (!dinosaur.level().getFluidState(pos).is(FluidTags.WATER)) {
            if (pos.getY() < place.y - MOST_DROP || !dinosaur.level().getBlockState(pos).getCollisionShape(dinosaur.level(), pos).isEmpty()) {
                return null;
            }
            pos.move(Direction.DOWN);
        }
        while (dinosaur.level().getFluidState(pos.above()).is(FluidTags.WATER)) {
            pos.move(Direction.UP);
        }
        EntityDimensions size = other.standingSize();
        Vec3 spot = new Vec3(place.x, pos.getY() + 1 - Mth.ceil(size.height()), place.z);
        double half = size.width() / 2.0;
        // Also in every corner, so that nothing of it is over a wall or beyond it.
        for (Vec3 corner : new Vec3[] {spot, spot.add(half, 0.0, half), spot.add(half, 0.0, -half), spot.add(-half, 0.0, half), spot.add(-half, 0.0, -half)}) {
            if (!isWater(corner, 0.0)) {
                return null;
            }
        }
        return spot;
    }

    private boolean isTooDeep(DinosaurEntity other, Vec3 place) {
        if (other.diving().canDive()) {
            return false;
        }
        return isWater(place, DEEP) || isWater(place, -0.1) && isWater(place, -0.1 - DEEP);
    }

    private boolean isWater(Vec3 place, double above) {
        return dinosaur.level().getFluidState(BlockPos.containing(place.x, place.y + above, place.z)).is(FluidTags.WATER);
    }

    /** For its whole box when it stands, and beside its carrier and the others. */
    private boolean hasRoom(DinosaurEntity other, Vec3 place) {
        AABB box = other.standingSize().makeBoundingBox(place).deflate(1.0E-3);
        return dinosaur.level().noBlockCollision(other, box) && (dinosaur.isAirborne() || !box.intersects(dinosaur.getBoundingBox()))
            && ((DinosaurTracker) dinosaur.level()).dinomod$dinosaurs().stream().noneMatch(near -> near != other && near != dinosaur && !near.isPassenger() && !near.isSmallSwimmer() && near.getBoundingBox().intersects(box));
    }

    /** Somewhere above, for when it cannot be anywhere near the ground. */
    private Vec3 findRoom(DinosaurEntity other) {
        for (Vec3 from : new Vec3[] {other.position(), dinosaur.position()}) {
            for (int lift = 0; lift <= MOST_LIFT; lift++) {
                Vec3 place = from.add(0.0, lift, 0.0);
                if (dinosaur.level().noBlockCollision(other, other.standingSize().makeBoundingBox(place).deflate(1.0E-3))) {
                    return place;
                }
            }
        }
        return dinosaur.position().with(Direction.Axis.Y, dinosaur.level().getHeight(Heightmap.Types.MOTION_BLOCKING, dinosaur.getBlockX(), dinosaur.getBlockZ()));
    }

    // ---- while it hangs there

    /** Somebody is in the net now. Runs on every side, also after loading. */
    void added(DinosaurEntity other) {
        cargo.put(other, new Cargo(other.position()));
        other.refreshDimensions();
        changed();
    }

    private void changed() {
        if (sling != null) {
            load = (float) cargo.keySet().stream().mapToDouble(Slinging::bulk).sum() / (sling.capacity() * dinosaur.strength());
            dinosaur.refreshPace();
        }
    }

    /** Runs on every side, after everything has moved. */
    void tick(Vec3 moved) {
        if (cargo.isEmpty()) {
            return;
        }
        swinging = swinging.subtract(moved.subtract(lastMoved).scale(SWING)).subtract(swing.scale(SWING_BACK)).scale(1.0 - SWING_LOSS).multiply(1.0, 0.0, 1.0);
        swing = swing.add(swinging);
        if (swing.length() > MOST_SWING) {
            swing = swing.normalize().scale(MOST_SWING);
        }
        lastMoved = moved;
        double width = -GAP;
        for (Map.Entry<DinosaurEntity, Cargo> entry : cargo.entrySet()) {
            Cargo held = entry.getValue();
            if (++held.age == SETTLED_TICKS) {
                held.body = body(entry.getKey());
            }
            width += held.width(entry.getKey()) + GAP;
        }
        double left = -width / 2.0;
        for (Map.Entry<DinosaurEntity, Cargo> entry : cargo.entrySet()) {
            Cargo held = entry.getValue();
            held.aside = left + held.width(entry.getKey()) / 2.0;
            left += held.width(entry.getKey()) + GAP;
        }
        if (!dinosaur.level().isClientSide && (!dinosaur.isAlive() || dinosaur.isKnockedOut() || dinosaur.riding().rider() == null && !dinosaur.isAirborne() && dinosaur.onGround())) {
            // Nobody is there to do it.
            cargo().forEach(Entity::stopRiding);
        }
    }

    /** What the lying body of this one takes up around its feet, as if it faced south. */
    private static AABB body(DinosaurEntity other) {
        AABB body = null;
        float turn = other.yBodyRot * Mth.DEG_TO_RAD;
        for (DinosaurPart part : other.parts()) {
            Vec3 middle = part.position().subtract(other.position()).yRot(turn);
            AABB box = AABB.ofSize(middle.add(0.0, part.getBbHeight() / 2.0, 0.0), part.getBbWidth(), part.getBbHeight(), part.getBbWidth());
            body = body == null ? box : body.minmax(box);
        }
        return body == null ? new AABB(Vec3.ZERO, Vec3.ZERO) : body;
    }

    /** The box of one in the net, around its feet and as if it faced south, or null if it has just been taken. For drawing the net. */
    public @Nullable AABB bodyOf(DinosaurEntity other) {
        Cargo held = cargo.get(other);
        return held == null ? null : held.body;
    }

    /** From 0 when it is taken to 1 when it hangs. */
    public float hoisted(DinosaurEntity other, float partialTick) {
        Cargo held = cargo.get(other);
        return held == null ? 0.0F : Mth.clamp((held.age + partialTick) / HOIST_TICKS, 0.0F, 1.0F);
    }

    /** Where a rope is tied. */
    private Vec3 knot(int rope) {
        return dinosaur.point(bones[rope], sling.ropes().get(rope).offset());
    }

    /** Where one in the net has its feet. It is dragged over whatever is below, and not through it. */
    Vec3 hangingPlace(DinosaurEntity other) {
        Cargo held = cargo.get(other);
        if (held == null) {
            return other.position();
        }
        Vec3 knot = Vec3.ZERO;
        double lowest = Double.POSITIVE_INFINITY;
        for (int rope = 0; rope < bones.length; rope++) {
            Vec3 end = knot(rope);
            knot = knot.add(end.scale(1.0 / bones.length));
            lowest = Math.min(lowest, end.y);
        }
        AABB body = held.body != null ? held.body : other.getBoundingBox().move(other.position().reverse());
        double top = lowest - body.maxY;
        Vec3 aside = new Vec3(held.aside - body.getCenter().x, 0.0, -body.getCenter().z).yRot(-dinosaur.yBodyRot * Mth.DEG_TO_RAD);
        Vec3 place = new Vec3(knot.x, top - sling.length() * dinosaur.getScale(), knot.z).add(aside).add(swing);
        double ground = Math.max(groundUnder(place, knot.y), Math.max(groundUnder(place.add(dinosaur.forward().scale(body.maxZ * 0.6)), knot.y), groundUnder(place.add(dinosaur.forward().scale(body.minZ * 0.6)), knot.y)));
        place = new Vec3(place.x, Math.max(place.y, ground), place.z);
        float up = Mth.clamp((float) held.age / HOIST_TICKS, 0.0F, 1.0F);
        return held.from.lerp(place, up * up * (3.0F - 2.0F * up));
    }

    private double groundUnder(Vec3 place, double from) {
        BlockHitResult hit = clip(new Vec3(place.x, from, place.z), place, ClipContext.Fluid.ANY);
        return hit.getType() == HitResult.Type.MISS || hit.isInside() ? place.y : hit.getLocation().y;
    }

    private BlockHitResult clip(Vec3 from, Vec3 to, ClipContext.Fluid fluid) {
        return dinosaur.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, fluid, dinosaur));
    }

    /** One of those in the net. */
    private static final class Cargo {
        /** Where it was when the net took it. */
        private final Vec3 from;
        private int age;
        private @Nullable AABB body;
        /** How far left of the middle it hangs, in blocks. */
        private double aside;
        /** Where it is set down, if somebody has decided that. */
        private @Nullable Vec3 spot;

        private Cargo(Vec3 from) {
            this.from = from;
        }

        private double width(DinosaurEntity other) {
            return body == null ? other.getBbWidth() : body.getXsize();
        }
    }
}
