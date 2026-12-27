package net.axelwf.dinomod.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.UnaryOperator;
import net.axelwf.dinomod.animation.AnimationSet;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.animation.Skeleton;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public class DinosaurModel<T extends DinosaurEntity> extends HierarchicalModel<T> {
    private final ModelPart root;
    private final Skeleton skeleton;
    private final AnimationSet animations;
    private final Pose pose;
    /** In the skeleton's order. */
    private final List<ModelPart> bones;
    private float partialTick;
    /** What changes the texture for the whole model, or null. */
    private @Nullable UnaryOperator<VertexConsumer> skin;

    public DinosaurModel(ModelPart root, Skeleton skeleton, AnimationSet animations) {
        this.root = root;
        this.skeleton = skeleton;
        this.animations = animations;
        this.pose = new Pose(skeleton);
        this.bones = skeleton.bones().stream().map(bone -> findBone(root, bone.name())
            .orElseThrow(() -> new IllegalStateException("Dinosaur model has no bone named " + bone.name()))).toList();
    }

    /** Unlike vanilla's search, this also finds a bone named "root" instead of the whole model. */
    public static Optional<ModelPart> findBone(ModelPart model, String name) {
        return model.getAllParts().filter(part -> part.hasChild(name)).findFirst().map(part -> part.getChild(name));
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** Pairs each bone of another model with the bone of the same name in this one. */
    public Map<ModelPart, ModelPart> matchBones(ModelPart other) {
        Map<ModelPart, ModelPart> matches = new HashMap<>();
        for (int i = 0; i < bones.size(); i++) {
            ModelPart bone = bones.get(i);
            findBone(other, skeleton.bones().get(i).name()).ifPresent(match -> matches.put(match, bone));
        }
        return matches;
    }

    /** Moves to the joint of a bone in the current pose. */
    public void translateTo(String bone, PoseStack stack) {
        translateTo(skeleton.index(bone), stack);
    }

    private void translateTo(int bone, PoseStack stack) {
        int parent = skeleton.bones().get(bone).parent();
        if (parent >= 0) {
            translateTo(parent, stack);
        }
        bones.get(bone).translateAndRotate(stack);
    }

    /** Draws only some bones, in the current pose. */
    public void renderBones(Set<String> names, PoseStack stack, VertexConsumer buffer, int light, int overlay, int color) {
        for (int i = 0; i < bones.size(); i++) {
            bones.get(i).skipDraw = !names.contains(skeleton.bones().get(i).name());
        }
        super.renderToBuffer(stack, buffer, light, overlay, color);
        bones.forEach(bone -> bone.skipDraw = false);
    }

    /** The next whole model gets this skin. */
    public void dress(UnaryOperator<VertexConsumer> skin) {
        this.skin = skin;
    }

    @Override
    public void renderToBuffer(PoseStack stack, VertexConsumer buffer, int light, int overlay, int color) {
        super.renderToBuffer(stack, skin == null ? buffer : skin.apply(buffer), light, overlay, color);
    }

    @Override
    public void prepareMobModel(T entity, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        entity.poseForRender(pose, animations, partialTick, Mth.wrapDegrees(netHeadYaw) * Mth.DEG_TO_RAD, headPitch * Mth.DEG_TO_RAD);
        for (int i = 0; i < bones.size(); i++) {
            pose(bones.get(i), pose, i);
        }
    }

    /** Moves one part to where its bone is in this pose. */
    public static void pose(ModelPart part, Pose pose, int bone) {
        part.resetPose();
        part.xRot += pose.xRot(bone);
        part.yRot += pose.yRot(bone);
        part.zRot += pose.zRot(bone);
        part.x += pose.x(bone);
        part.y -= pose.y(bone);
        part.z += pose.z(bone);
        part.xScale = part.yScale = part.zScale = pose.size(bone);
    }
}
