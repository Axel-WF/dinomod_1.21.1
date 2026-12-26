package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.axelwf.dinomod.entity.Diet;
import net.axelwf.dinomod.entity.GrowthStage;
import net.axelwf.dinomod.roster.Member;
import net.axelwf.dinomod.zoo.PaddockStationBlock;
import net.axelwf.dinomod.zoo.PaddockStationBlockEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Writes on the sign who lives in the pen, one after the other. */
public final class PaddockStationRenderer implements BlockEntityRenderer<PaddockStationBlockEntity> {
    /** How long it shows each of them, in ticks. */
    private static final int PAGE_TICKS = 100;
    private static final float PIXEL = 1.0F / 16.0F;
    /** How far the board leans back, and where its middle and its front are, in pixels from the middle of the block. */
    private static final float LEAN = -22.5F;
    private static final float MIDDLE = 2.5F * PIXEL;
    private static final float FRONT = 1.05F * PIXEL;
    /** Blocks for each pixel of a letter, and how many of those fit next to each other. */
    private static final float SCALE = 0.0095F;
    private static final int WIDTH = 92;
    private static final int LINE = 11;
    private static final int TITLE = 0xFFE9A8;
    private static final int TEXT = 0xF2EEDC;

    private final Font font;

    public PaddockStationRenderer(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
    }

    @Override
    public void render(PaddockStationBlockEntity station, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (station.getLevel() == null) {
            return;
        }
        List<Component> lines = lines(station);
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-station.getBlockState().getValue(PaddockStationBlock.FACING).toYRot()));
        pose.mulPose(Axis.XP.rotationDegrees(LEAN));
        pose.translate(0.0F, MIDDLE, FRONT);
        pose.scale(SCALE, -SCALE, SCALE);
        for (int i = 0; i < lines.size(); i++) {
            Component line = lines.get(i);
            int width = font.width(line);
            float small = Math.min((float) WIDTH / width, 1.0F);
            pose.pushPose();
            pose.translate(0.0F, (i - lines.size() / 2.0F + 0.5F) * LINE, 0.0F);
            pose.scale(small, small, 1.0F);
            font.drawInBatch(line, -width / 2.0F, -font.lineHeight / 2.0F, i == 0 ? TITLE : TEXT, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, light);
            pose.popPose();
        }
        pose.popPose();
    }

    private static List<Component> lines(PaddockStationBlockEntity station) {
        List<Member> members = station.members();
        if (members.isEmpty()) {
            return List.of(Component.translatable("zoo.dinomod.sign.title"), Component.translatable("zoo.dinomod.sign.empty"));
        }
        int page = (int) (station.getLevel().getGameTime() / PAGE_TICKS % members.size());
        Member member = members.get(page);
        Component species = member.species().getDescription();
        List<Component> lines = new ArrayList<>();
        lines.add(member.name());
        if (!member.name().getString().equals(species.getString())) {
            lines.add(species);
        }
        lines.add(Component.translatable("zoo.dinomod.sign." + (member.female() ? "female" : "male"),
            Component.translatable("growth.dinomod.stage." + GrowthStage.of(Mth.clamp(member.grown(), 0.0F, 1.0F)).getSerializedName())));
        BuiltInRegistries.ITEM.getOrCreateTag(Diet.favorites(BuiltInRegistries.ENTITY_TYPE.getKey(member.species()).getPath())).stream().findFirst()
            .ifPresent(food -> lines.add(Component.translatable("zoo.dinomod.sign.food", food.value().getDescription())));
        if (members.size() > 1) {
            lines.add(Component.translatable("zoo.dinomod.sign.page", page + 1, members.size()));
        }
        return lines;
    }
}
