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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Carrying its owner: the saddle, getting off, and what a rider can make it do. */
public final class Riding {
    private static final String SADDLE_TAG = "SaddleItem";
    /** How far below its feet a bite still hits, for slopes, in blocks. */
    private static final double BITE_DEPTH = 2.0;
    /** Looking further down than this means biting the ground, in degrees. */
    private static final float LOOKING_DOWN = 25.0F;
    /** How far from its centre a rider gets off, in blocks. That is next to its legs. */
    private static final double DISMOUNT_DISTANCE = 3.5;
    /** Where to get off, in degrees from the way it faces. The left side comes first, like with a horse. */
    private static final float[] DISMOUNT_ANGLES = {-90.0F, 90.0F, -135.0F, 135.0F, -45.0F, 45.0F, 180.0F};
    private static final int DISMOUNT_HEIGHT = 6;

    private final DinosaurEntity dinosaur;
    private final Mount mount;
    private final RiderControl control;
    private final SimpleContainer saddle = new SimpleContainer(1);

    Riding(DinosaurEntity dinosaur, Mount mount) {
        this.dinosaur = dinosaur;
        this.mount = mount;
        this.control = new RiderControl(dinosaur, mount);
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

    public boolean accepts(ItemStack stack) {
        return stack.getItem() instanceof DinosaurSaddleItem item && item.fits(dinosaur);
    }

    void putOn(ItemStack stack) {
        saddle.setItem(0, stack);
        dinosaur.playSound(SoundEvents.HORSE_SADDLE, 1.0F, 0.7F);
    }

    public @Nullable Player rider() {
        return dinosaur.getControllingPassenger() instanceof Player player ? player : null;
    }

    /** Whether its rider makes it run, through trees if need be. */
    public boolean isCharging() {
        Player rider = rider();
        return rider != null && rider.isSprinting();
    }

    /** Attacks where the rider looks. */
    public void bite() {
        Player rider = rider();
        if (rider != null) {
            dinosaur.perform(rider.isSprinting() ? DinosaurAction.BITE_RUN : standingBite(rider));
        }
    }

    public void roar() {
        if (rider() != null) {
            dinosaur.perform(DinosaurAction.ROAR);
        }
    }

    private DinosaurAction standingBite(Player rider) {
        boolean low = biteTargets().stream()
            .min(Comparator.comparingDouble(dinosaur::distanceToSqr))
            .map(target -> target.getBoundingBox().maxY - dinosaur.getY() < mount.lowBiteHeight() * dinosaur.getScale())
            .orElse(rider.getXRot() > LOOKING_DOWN);
        return low ? DinosaurAction.BITE_LOW : DinosaurAction.BITE;
    }

    /** Everything a bite would hit right now, as far to the side as the head can turn. Nothing without a rider. */
    List<LivingEntity> biteTargets() {
        Player rider = rider();
        if (rider == null) {
            return List.of();
        }
        float scale = dinosaur.getScale();
        Mount.BiteArea bite = mount.bite();
        Vec3 ahead = Vec3.directionFromRotation(0.0F, headYaw(rider));
        double length = (bite.far() - bite.near()) * scale;
        double bottom = dinosaur.getY() - BITE_DEPTH * scale;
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

    /** On the ground next to its legs, because its back is too high to jump from. */
    Vec3 dismountLocation(LivingEntity rider) {
        for (float angle : DISMOUNT_ANGLES) {
            Vec3 place = dinosaur.position().add(Vec3.directionFromRotation(0.0F, dinosaur.yBodyRot + angle).scale(DISMOUNT_DISTANCE * dinosaur.getScale()));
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
