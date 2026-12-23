package net.axelwf.dinomod.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.Set;
import net.axelwf.dinomod.animation.AnimationSet;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.animation.Skeleton;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

public class DinosaurModel<T extends DinosaurEntity> extends HierarchicalModel<T> {
    private final ModelPart root;
    private final Skeleton skeleton;
    private final AnimationSet animations;
    private final Pose pose;
    /** In the skeleton's order. */
    private final List<ModelPart> bones;
    private float partialTick;

    public DinosaurModel(ModelPart root, Skeleton skeleton, AnimationSet animations) {
        this.root = root;
        this.skeleton = skeleton;
        this.animations = animations;
        this.pose = new Pose(skeleton);
        this.bones = skeleton.bones().stream().map(bone -> bone(bone.name())).toList();
    }

    private ModelPart bone(String name) {
        return getAnyDescendantWithName(name).orElseThrow(() -> new IllegalStateException("Dinosaur model has no bone named " + name));
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** Draws only some bones, in the current pose. */
    public void renderBones(Set<String> names, PoseStack stack, VertexConsumer buffer, int light, int overlay, int color) {
        for (int i = 0; i < bones.size(); i++) {
            bones.get(i).skipDraw = !names.contains(skeleton.bones().get(i).name());
        }
        renderToBuffer(stack, buffer, light, overlay, color);
        bones.forEach(bone -> bone.skipDraw = false);
    }

    @Override
    public void prepareMobModel(T entity, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        entity.poseForRender(pose, animations, partialTick, Mth.wrapDegrees(netHeadYaw) * Mth.DEG_TO_RAD, headPitch * Mth.DEG_TO_RAD);
        for (int i = 0; i < bones.size(); i++) {
            ModelPart part = bones.get(i);
            part.resetPose();
            part.xRot += pose.xRot(i);
            part.yRot += pose.yRot(i);
            part.zRot += pose.zRot(i);
            part.x += pose.x(i);
            part.y -= pose.y(i);
            part.z += pose.z(i);
        }
    }
}
