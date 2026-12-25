package net.axelwf.dinomod.entity;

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
 * Carrying its owner: the saddle, getting off, and what a rider can make it do. Some have room for more behind him. The front seat is only for
 * its owner, and nobody else steers. Guests get on while he sits there, and may stay when he gets off.
 */
public final class Riding {
    static final int NOBODY = -1;
    private static final String SADDLE_TAG = "SaddleItem";
    /** Looking further down than this means biting the ground, in degrees. */
    private static final float LOOKING_DOWN = 25.0F;
    /** Looking further away than this from where it faces means whipping its tail, in degrees. */
    private static final float LOOKING_BACK = 110.0F;
    /** Looking this much further to the side than its head turns means snapping there, in degrees. */
    private static final float LOOKING_ASIDE = 5.0F;
    /** Where to get off, in degrees from the way it faces. The left side comes first, like with a horse. */
    private static final float[] DISMOUNT_ANGLES = {-90.0F, 90.0F, -135.0F, 135.0F, -45.0F, 45.0F, 180.0F};
    private static final int DISMOUNT_HEIGHT = 6;
    /** In the air nothing keeps its head from reaching further down. */
    private static final double AIR_DEPTH = 2.0;

    private final DinosaurEntity dinosaur;
    private final Mount mount;
    private final RiderControl control;
    private final SimpleContainer saddle = new SimpleContainer(1);
    private final Quaternionf upright;
    private final Quaternionf lean = new Quaternionf();
    private final Quaternionf leanO = new Quaternionf();

    /** @param rest the saddle's bone in the resting model */
    Riding(DinosaurEntity dinosaur, Mount mount, Matrix4f rest) {
        this.dinosaur = dinosaur;
        this.mount = mount;
        this.control = new RiderControl(dinosaur, mount);
        this.upright = rest.getNormalizedRotation(new Quaternionf()).conjugate();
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
            if (passenger instanceof Player player && passenger.getId() == dinosaur.driver()) {
                return player;
            }
        }
        return null;
    }

    /** Which seat this passenger has. Guests fill up from the front. */
    int seat(Entity passenger) {
        if (!takesGuests() || passenger.getId() == dinosaur.driver()) {
            return 0;
        }
        int seat = 1;
        for (Entity other : dinosaur.getPassengers()) {
            if (other == passenger) {
                break;
            }
            if (isGuest(other)) {
                seat++;
            }
        }
        return Math.min(seat, mount.seats().size() - 1);
    }

    private boolean isGuest(Entity passenger) {
        return passenger.getId() != dinosaur.driver() && !dinosaur.grasping().holds(passenger);
    }

    /** Whether there is a free seat for this one. The first one waits for its owner. */
    boolean hasSeatFor(Entity passenger) {
        if (!takesGuests()) {
            return dinosaur.getPassengers().isEmpty();
        }
        return isOwner(passenger) ? driver() == null : passenger instanceof Player && dinosaur.getPassengers().stream().filter(this::isGuest).count() < mount.seats().size() - 1;
    }

    private boolean isOwner(Entity passenger) {
        return passenger instanceof Player player && dinosaur.isOwnedBy(player);
    }

    /** Whether somebody who does not own it may get on: only behind its owner. */
    boolean invites(Player guest) {
        return takesGuests() && driver() != null && !dinosaur.isOwnedBy(guest) && canCarry() && hasSeatFor(guest);
    }

    /** Somebody sat down. Runs on the server. */
    void seated(Entity passenger) {
        if (takesGuests() && isOwner(passenger)) {
            dinosaur.setDriver(passenger.getId());
        }
    }

    /** Somebody got off. Runs on the server. */
    void left(Entity passenger) {
        if (passenger.getId() == dinosaur.driver()) {
            dinosaur.setDriver(NOBODY);
        }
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
        if (rider != null && dinosaur.attacks().around() != null && !isSprinting() && !dinosaur.isFree() && biteAside(rider)) {
            return;
        }
        if (rider != null && dinosaur.attacks().whip() != null && (isSprinting() || isLookingBack(rider))) {
            dinosaur.perform(isSprinting() ? DinosaurAction.TAIL_WHIP_RUN : DinosaurAction.TAIL_WHIP);
        } else if (rider != null) {
            dinosaur.perform(dinosaur.isAirborne() ? DinosaurAction.BITE_FLY
                : dinosaur.diving().isAquatic() ? isSprinting() || dinosaur.isStranded() ? DinosaurAction.BITE_SWIM : DinosaurAction.BITE
                : dinosaur.diving().isSwimming() ? DinosaurAction.BITE_SWIM
                : isSprinting() || dinosaur.charging().isActive() ? dinosaur.attacks().running() : standingBite(rider));
        }
    }

    public void roar() {
        if (rider() != null && !dinosaur.charging().isActive()) {
            dinosaur.perform(dinosaur.isAirborne() ? DinosaurAction.CALL : DinosaurAction.ROAR);
        }
    }

    /** Takes the tilt of the saddle from its bone, once per tick. */
    void lean(Matrix4f saddle) {
        leanO.set(lean);
        saddle.getNormalizedRotation(lean).mul(upright);
    }

    /** How far the saddle is tilted from where it rests, seen from the dinosaur, whose model faces -z. */
    public Quaternionf lean(float partialTick) {
        return new Quaternionf(leanO).slerp(lean, partialTick);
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

    /** The same for what one of its moves to the side would hit. */
    public List<LivingEntity> sweepTargets(DinosaurAction move) {
        Attacks.Around around = dinosaur.attacks().around();
        return around == null ? List.of() : targetsIn(Vec3.directionFromRotation(0.0F, dinosaur.yBodyRot + around.angle(move)), around.area(move), dinosaur.getScale());
    }

    /** Everything right in front of it. */
    List<LivingEntity> targetsAhead(Mount.BiteArea ahead) {
        return targetsIn(dinosaur.forward(), ahead, dinosaur.getScale());
    }

    /** Snaps or hits with its tail to where its rider looks, if its jaws do not get there. Returns whether they do not. */
    private boolean biteAside(Player rider) {
        float turned = Mth.wrapDegrees(rider.getYRot() - dinosaur.yBodyRot);
        if (Math.abs(turned) <= dinosaur.getMaxHeadYRot() + LOOKING_ASIDE) {
            return false;
        }
        boolean back = Math.abs(turned) > LOOKING_BACK;
        dinosaur.perform(turned < 0.0F ? back ? DinosaurAction.TAIL_WHIP_LEFT : DinosaurAction.SNAP_LEFT : back ? DinosaurAction.TAIL_WHIP_RIGHT : DinosaurAction.SNAP_RIGHT);
        return true;
    }

    private boolean isLookingBack(Player rider) {
        return Mth.degreesDifferenceAbs(rider.getYRot(), dinosaur.yBodyRot) > LOOKING_BACK;
    }

    /** @param ahead the way the area leads from its centre */
    private List<LivingEntity> targetsIn(Vec3 ahead, Mount.BiteArea bite, float scale) {
        double length = (bite.far() - bite.near()) * scale;
        double bottom = dinosaur.getY() - bite.depth() * scale * (dinosaur.isAirborne() ? AIR_DEPTH : 1.0);
        double top = dinosaur.getY() + bite.height() * scale;
        Vec3 middle = dinosaur.position().add(ahead.scale(bite.near() * scale + length / 2.0)).with(Direction.Axis.Y, (bottom + top) / 2.0);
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
            Vec3 place = dinosaur.position().add(Vec3.directionFromRotation(0.0F, dinosaur.yBodyRot + angle).scale(mount.dismountDistance() * dinosaur.getScale()));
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
        }
        return dinosaur.position().add(0.0, dinosaur.getFluidHeight(FluidTags.WATER), 0.0);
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
