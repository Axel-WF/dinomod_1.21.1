package net.axelwf.dinomod.entity;

import dev.architectury.event.events.common.PlayerEvent;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.axelwf.dinomod.entity.ai.RiderControl;
import net.axelwf.dinomod.item.DinosaurSaddleItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * Carrying its owner: the saddle, getting off, and what a rider can make it do. Some have room for more. The front seat is only for its owner,
 * and nobody else steers. Guests get on while he is up there, and may stay when he gets off. Everybody can change to a free seat.
 */
public final class Riding {
    static final int NOBODY = -1;
    private static final String SADDLE_TAG = "SaddleItem";
    private static final String SEATING_TAG = "Seats";
    /** Looking further down than this means biting the ground, in degrees. */
    private static final float LOOKING_DOWN = 25.0F;
    /** Looking further away than this from where it faces means whipping its tail, in degrees. */
    private static final float LOOKING_BACK = 110.0F;
    /** Where to get off, in degrees from the way it faces. The left side comes first, like with a horse. */
    private static final float[] DISMOUNT_ANGLES = {-90.0F, 90.0F, -135.0F, 135.0F, -45.0F, 45.0F, 180.0F};
    private static final int DISMOUNT_HEIGHT = 6;
    /** In the air nothing keeps its head from reaching further down. */
    private static final double AIR_DEPTH = 2.0;

    private final DinosaurEntity dinosaur;
    private final Mount mount;
    private final RiderControl control;
    /** The id of whoever sits on each seat, if there is more than one. */
    private int[] seating = {};
    private final SimpleContainer saddle = new SimpleContainer(1);
    /** For each seat, seen from the dinosaur: how its bone lies in the resting model, and how far it is tilted from there now and in the last tick. */
    private final List<Quaternionf> upright;
    private final List<Quaternionf> lean;
    private final List<Quaternionf> leanO;

    /** @param rest the bone of each seat in the resting model */
    Riding(DinosaurEntity dinosaur, Mount mount, List<Matrix4f> rest) {
        this.dinosaur = dinosaur;
        this.mount = mount;
        this.control = new RiderControl(dinosaur, mount);
        this.upright = rest.stream().map(bone -> bone.getNormalizedRotation(new Quaternionf()).conjugate()).toList();
        this.lean = rest.stream().map(bone -> new Quaternionf()).toList();
        this.leanO = rest.stream().map(bone -> new Quaternionf()).toList();
        saddle.addListener(container -> dinosaur.setSaddled(!container.isEmpty()));
    }

    public Mount mount() {
        return mount;
    }

    RiderControl control() {
        return control;
    }

    /** One slot. Only filled on the server, clients just know whether there is a saddle. */
    public SimpleContainer saddle() {
        return saddle;
    }

    /** Whether anybody rides its species. */
    public boolean isRideable() {
        return !mount.seats().isEmpty();
    }

    /** Whether somebody besides its owner fits onto it. */
    private boolean takesGuests() {
        return mount.seats().size() > 1;
    }

    /** Whoever sits in front, or null. */
    @Nullable Player driver() {
        if (!takesGuests()) {
            for (Entity passenger : dinosaur.getPassengers()) {
                // Whoever is between its jaws does not steer it.
                if (passenger instanceof Player player && !dinosaur.grasping().holds(passenger)) {
                    return player;
                }
            }
            return null;
        }
        for (Entity passenger : dinosaur.getPassengers()) {
            if (passenger instanceof Player player && isIn(0, passenger)) {
                return player;
            }
        }
        return null;
    }

    private boolean isIn(int seat, Entity passenger) {
        return seat < seating.length && seating[seat] == passenger.getId();
    }

    /** Which seat this passenger has. */
    int seat(Entity passenger) {
        for (int seat = 0; seat < seating.length; seat++) {
            if (isIn(seat, passenger)) {
                return seat;
            }
        }
        // Its client has not heard about him yet.
        return takesGuests() ? mount.seats().size() - 1 : 0;
    }

    private boolean isFree(int seat) {
        return seat >= seating.length || dinosaur.getPassengers().stream().noneMatch(passenger -> isIn(seat, passenger));
    }

    /** The first free seat for this one, or -1. The front one is only for its owner. */
    private int freeSeat(Entity passenger) {
        for (int seat = isOwner(passenger) ? 0 : 1; seat < mount.seats().size(); seat++) {
            if (isFree(seat)) {
                return seat;
            }
        }
        return -1;
    }

    /** Whether there is a free seat for this one. The first one waits for its owner. */
    boolean hasSeatFor(Entity passenger) {
        return !dinosaur.isBundled() && (takesGuests() ? passenger instanceof Player && freeSeat(passenger) >= 0 : dinosaur.getPassengers().stream().allMatch(dinosaur.slinging()::holds));
    }

    private boolean isOwner(Entity passenger) {
        return passenger instanceof Player player && dinosaur.isOwnedBy(player);
    }

    private boolean isOwnerAboard() {
        return dinosaur.getPassengers().stream().anyMatch(this::isOwner);
    }

    /** Whether somebody who does not own it may get on: only while its owner is up there as well. */
    boolean invites(Player guest) {
        return takesGuests() && isOwnerAboard() && !dinosaur.isOwnedBy(guest) && canCarry() && hasSeatFor(guest);
    }

    /** Whether this player would find something to do up there, and gets on with a click. */
    public boolean welcomes(Player player) {
        return isRideable() && dinosaur.isSaddled() && canCarry() && !dinosaur.isKnockedOut() && !dinosaur.isBundled() && (dinosaur.isOwnedBy(player) || invites(player));
    }

    /** Whether it waits, because its owner is on it but does not steer, or because somebody sleeps up there. */
    boolean isWaiting() {
        return takesGuests() && driver() == null && isOwnerAboard() || dinosaur.stations().isAnyoneAsleep();
    }

    /** Somebody sat down. Runs on the server. */
    void seated(Entity passenger) {
        if (takesGuests() && freeSeat(passenger) >= 0) {
            put(passenger, freeSeat(passenger));
        }
    }

    /** Somebody got off. Runs on the server. */
    void left(Entity passenger) {
        if (takesGuests()) {
            put(passenger, -1);
        }
    }

    private void put(Entity passenger, int seat) {
        int[] changed = Arrays.copyOf(seating, mount.seats().size());
        for (int i = 0; i < changed.length; i++) {
            // Somebody may have disappeared without getting off.
            changed[i] = i == seat ? passenger.getId() : i < seating.length && seating[i] != passenger.getId() && !isFree(i) ? seating[i] : NOBODY;
        }
        CompoundTag tag = new CompoundTag();
        tag.putIntArray(SEATING_TAG, changed);
        dinosaur.setSeating(tag);
    }

    /** Called on every side. */
    void seatingChanged(CompoundTag tag) {
        Player before = driver();
        seating = tag.getIntArray(SEATING_TAG);
        if (driver() != before) {
            control.reset();
        }
    }

    /** Whether somebody who already sits on it may change to this seat. */
    boolean canMove(Player player, int seat) {
        return takesGuests() && seat < mount.seats().size() && isFree(seat) && (seat > 0 || isOwner(player));
    }

    /** Changes to another seat. Runs on the server. */
    void move(Player player, int seat) {
        if (canMove(player, seat)) {
            Player before = driver();
            put(player, seat);
            if (driver() != before) {
                dinosaur.driverChanged();
            }
        }
    }

    /** When somebody leaves the game he does not fall from up there. With its only rider it leaves as well, like a horse. */
    public static void register() {
        PlayerEvent.PLAYER_QUIT.register(player -> {
            if (player.getVehicle() instanceof DinosaurEntity dinosaur && !dinosaur.hasExactlyOnePlayerPassenger()) {
                player.stopRiding();
            }
        });
    }

    /** Whether it is old enough for a rider, or for a saddle. */
    public boolean canCarry() {
        return dinosaur.growth().hasReached(GrowthStage.ADOLESCENT);
    }

    /** Whether this is a saddle for its species. */
    boolean fits(ItemStack stack) {
        return stack.getItem() instanceof DinosaurSaddleItem item && item.fits(dinosaur);
    }

    public boolean accepts(ItemStack stack) {
        return fits(stack) && canCarry();
    }

    void putOn(ItemStack stack) {
        saddle.setItem(0, stack);
        dinosaur.playSound(SoundEvents.HORSE_SADDLE, 1.0F, 0.7F);
    }

    public @Nullable Player rider() {
        return dinosaur.getControllingPassenger() instanceof Player player ? player : null;
    }

    /** Whether its rider makes it sprint, through trees if need be. Not while it is out of breath. */
    public boolean isSprinting() {
        Player rider = rider();
        return rider != null && rider.isSprinting() && !dinosaur.stamina().isExhausted();
    }

    /** Attacks where the rider looks. */
    public void bite() {
        Player rider = rider();
        if (rider == null || shakesTree(rider) || dinosaur.mining().swing(rider) || dinosaur.striking().swing(rider)) {
            return;
        }
        if (dinosaur.attacks().whip() != null && (isSprinting() || isLookingBack(rider))) {
            dinosaur.perform(isSprinting() ? DinosaurAction.TAIL_WHIP_RUN : DinosaurAction.TAIL_WHIP);
        } else {
            dinosaur.perform(dinosaur.isAirborne() ? DinosaurAction.BITE_FLY
                : dinosaur.diving().isAquatic() ? isSprinting() || dinosaur.isStranded() ? DinosaurAction.BITE_SWIM : DinosaurAction.BITE
                : dinosaur.diving().isSwimming() ? DinosaurAction.BITE_SWIM
                : isSprinting() || dinosaur.charging().isActive() ? dinosaur.attacks().running() : standingBite(rider));
        }
    }

    /** Rams the tree the rider looks at, unless there is somebody to fight. */
    private boolean shakesTree(Player rider) {
        return dinosaur.shaking().isAble() && !isSprinting() && !dinosaur.charging().isActive() && biteTargets().isEmpty() && dinosaur.shaking().start(Vec3.directionFromRotation(0.0F, headYaw(rider)));
    }

    public void roar() {
        if (rider() != null && !dinosaur.charging().isActive()) {
            dinosaur.perform(dinosaur.isAirborne() ? DinosaurAction.CALL : DinosaurAction.ROAR);
        }
    }

    /** Takes the tilt of a seat from its bone, once per tick. */
    void lean(int seat, Matrix4f bone) {
        leanO.get(seat).set(lean.get(seat));
        bone.getNormalizedRotation(lean.get(seat)).mul(upright.get(seat));
        if (dinosaur.rolling().upright(1.0F) > 0.0F) {
            lean.get(seat).slerp(new Quaternionf(), dinosaur.rolling().upright(1.0F));
        }
    }

    /** How far the seat of this rider is tilted from where it rests, seen from the dinosaur, whose model faces -z. */
    public Quaternionf lean(Entity rider, float partialTick) {
        int seat = seat(rider);
        return new Quaternionf(leanO.get(seat)).slerp(lean.get(seat), partialTick);
    }

    /** Does what only its species can. */
    public void pounce() {
        if (rider() != null) {
            dinosaur.pounce();
        }
    }

    private DinosaurAction standingBite(Player rider) {
        boolean low = biteTargets().stream()
            .min(Comparator.comparingDouble(dinosaur::distanceToSqr))
            .map(target -> target.getBoundingBox().maxY - dinosaur.getY() < mount.lowBiteHeight() * dinosaur.getScale())
            .orElse(rider.getXRot() > LOOKING_DOWN);
        return low ? dinosaur.attacks().low() : dinosaur.attacks().high();
    }

    /** Everything a bite would hit right now, as far to the side as the head can turn. Nothing without a rider. */
    List<LivingEntity> biteTargets() {
        Player rider = rider();
        if (rider == null) {
            return List.of();
        }
        float scale = dinosaur.getScale();
        Mount.BiteArea bite = mount.bite();
        if (dinosaur.isDiving()) {
            return divingBiteTargets(rider, bite, scale);
        }
        return targetsIn(Vec3.directionFromRotation(0.0F, headYaw(rider)), bite, scale);
    }

    /** Everything its tail would hit right now, with or without a rider. */
    List<LivingEntity> whipTargets(Mount.BiteArea behind) {
        return targetsIn(dinosaur.forward().reverse(), behind, dinosaur.getScale());
    }

    /** Everything right in front of it. */
    List<LivingEntity> targetsAhead(Mount.BiteArea ahead) {
        return targetsIn(dinosaur.forward(), ahead, dinosaur.getScale());
    }

    boolean isLookingBack(Player rider) {
        return Mth.degreesDifferenceAbs(rider.getYRot(), dinosaur.yBodyRot) > LOOKING_BACK;
    }

    /** @param ahead the way the area leads from its centre */
    List<LivingEntity> targetsIn(Vec3 ahead, Mount.BiteArea bite, float scale) {
        return targetsIn(ahead, bite, scale, Vec3.ZERO);
    }

    /** @param drift how far the area is from there, in blocks */
    List<LivingEntity> targetsIn(Vec3 ahead, Mount.BiteArea bite, float scale, Vec3 drift) {
        double length = (bite.far() - bite.near()) * scale;
        double bottom = dinosaur.getY() - bite.depth() * scale * (dinosaur.isAirborne() ? AIR_DEPTH : 1.0);
        double top = dinosaur.getY() + bite.height() * scale;
        Vec3 middle = dinosaur.position().add(ahead.scale(bite.near() * scale + length / 2.0)).with(Direction.Axis.Y, (bottom + top) / 2.0).add(drift);
        // The game can only search along the axes, so this finds too much and the turned box sorts it out.
        double search = length + bite.width() * scale;
        return dinosaur.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(middle, search, top - bottom, search), target -> {
            if (!dinosaur.canBite(target)) {
                return false;
            }
            Vec3 offset = DinosaurEntity.closestPoint(target, middle).subtract(middle);
            return Math.abs(offset.y) <= (top - bottom) / 2.0
                && Math.abs(offset.x * ahead.x + offset.z * ahead.z) <= length / 2.0
                && Math.abs(offset.x * ahead.z - offset.z * ahead.x) <= bite.width() * scale / 2.0;
        });
    }

    /** Under water it bites up and down as well: along where the rider looks, as far to each side as the area is wide. */
    private List<LivingEntity> divingBiteTargets(Player rider, Mount.BiteArea bite, float scale) {
        Vec3 ahead = Vec3.directionFromRotation(rider.getXRot(), headYaw(rider));
        double length = (bite.far() - bite.near()) * scale;
        Vec3 middle = dinosaur.diving().center().add(ahead.scale(bite.near() * scale + length / 2.0));
        double search = length + bite.width() * scale;
        return dinosaur.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(middle, search, search, search), target -> {
            if (!dinosaur.canBite(target)) {
                return false;
            }
            Vec3 offset = DinosaurEntity.closestPoint(target, middle).subtract(middle);
            double along = offset.dot(ahead);
            return Math.abs(along) <= length / 2.0 && offset.subtract(ahead.scale(along)).length() <= bite.width() * scale / 2.0;
        });
    }

    /** On the ground next to its legs, because its back is too high to jump from. In the air and in deep water there is nothing but the way down. */
    Vec3 dismountLocation(LivingEntity rider) {
        if (dinosaur.isAirborne() || dinosaur.diving().isSwimming()) {
            return rider.position();
        }
        for (float angle : DISMOUNT_ANGLES) {
            Vec3 ground = groundAt(rider, dinosaur.position().add(Vec3.directionFromRotation(0.0F, dinosaur.yBodyRot + angle).scale(mount.dismountDistance() * dinosaur.getScale())));
            if (ground != null) {
                return ground;
            }
        }
        // Between its legs, which something tall enough leaves room for.
        Vec3 below = groundAt(rider, dinosaur.position());
        return below != null ? below : dinosaur.position().add(0.0, dinosaur.getFluidHeight(FluidTags.WATER), 0.0);
    }

    /** Where a rider can stand in this column, or null. */
    private @Nullable Vec3 groundAt(LivingEntity rider, Vec3 place) {
        // Level with its feet first, then further and further up and down.
        for (int i = 0; i <= 2 * DISMOUNT_HEIGHT; i++) {
            int offset = i % 2 == 0 ? -i / 2 : (i + 1) / 2;
            BlockPos pos = BlockPos.containing(place.x, dinosaur.getY() + offset, place.z);
            double floor = dinosaur.level().getBlockFloorHeight(pos);
            if (!DismountHelper.isBlockFloorValid(floor)) {
                continue;
            }
            Vec3 ground = new Vec3(place.x, pos.getY() + floor, place.z);
            for (Pose pose : rider.getDismountPoses()) {
                if (DismountHelper.canDismountTo(dinosaur.level(), ground, rider, pose)) {
                    rider.setPose(pose);
                    return ground;
                }
            }
        }
        return null;
    }

    /** The way it can turn its head to look with its rider, in degrees. */
    float headYaw(Player rider) {
        return dinosaur.yBodyRot + Mth.clamp(Mth.wrapDegrees(rider.getYRot() - dinosaur.yBodyRot), -dinosaur.getMaxHeadYRot(), dinosaur.getMaxHeadYRot());
    }

    void save(CompoundTag tag) {
        if (!saddle.isEmpty()) {
            tag.put(SADDLE_TAG, saddle.getItem(0).save(dinosaur.registryAccess()));
        }
    }

    void load(CompoundTag tag) {
        saddle.setItem(0, ItemStack.parseOptional(dinosaur.registryAccess(), tag.getCompound(SADDLE_TAG)));
    }
}
