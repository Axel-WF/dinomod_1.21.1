package net.axelwf.dinomod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Makes a rider's body follow the saddle, while the head goes on pointing where the rider looks. Both happen while the same rider is drawn. */
public final class RiderLean {
    private static final Quaternionf HEAD_CORRECTION = new Quaternionf();

    private RiderLean() {
    }

    /** Tilts everything drawn after this around the place where the rider sits. */
    public static void apply(LivingEntity rider, PoseStack stack, float riderYaw, float partialTick, float scale) {
        if (!(rider.getVehicle() instanceof DinosaurEntity dinosaur) || dinosaur.grasping().holds(rider)) {
            return;
        }
        float facing = Mth.PI - Mth.rotLerp(partialTick, dinosaur.yBodyRotO, dinosaur.yBodyRot) * Mth.DEG_TO_RAD;
        Quaternionf tilt = new Quaternionf().rotateY(facing).mul(dinosaur.riding().lean(rider, partialTick)).rotateY(-facing);
        float seat = (float) rider.getVehicleAttachmentPoint(dinosaur).y / scale;
        stack.rotateAround(tilt, 0.0F, seat, 0.0F);
        // Player models are drawn upside down and facing the other way.
        Quaternionf model = new Quaternionf().rotateY(Mth.PI - riderYaw * Mth.DEG_TO_RAD).rotateZ(Mth.PI);
        model.conjugate(HEAD_CORRECTION).mul(tilt.conjugate()).mul(model);
    }

    /** What vanilla has to be told so that somebody in the bed of a saddle lies with his head to the back. */
    public static float sleepingYaw(LivingEntity rider, float bodyYaw, float partialTick) {
        return rider.getVehicle() instanceof DinosaurEntity dinosaur && dinosaur.stations().isInBed(rider)
            ? -Mth.rotLerp(partialTick, dinosaur.yBodyRotO, dinosaur.yBodyRot) - 90.0F : bodyYaw;
    }

    /** Undoes the tilt for the head. Only right after {@link #apply} for the same rider. */
    public static void straighten(LivingEntity rider, ModelPart head) {
        if (rider.getVehicle() instanceof DinosaurEntity dinosaur && !dinosaur.grasping().holds(rider)) {
            Vector3f angles = Pose.angles(new Quaternionf(HEAD_CORRECTION).mul(new Quaternionf().rotationZYX(head.zRot, head.yRot, head.xRot)));
            head.setRotation(angles.x, angles.y, angles.z);
        }
    }
}
