package com.getitemfromblock.create_tweaked_controllers.client;

import com.getitemfromblock.create_tweaked_controllers.TweakedLecternBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zurrtum.create.client.content.kinetics.base.Radians;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.phys.Vec3;

/** Draws the controller lying on the lectern's slope. */
public class LecternRenderer implements BlockEntityRenderer<TweakedLecternBlockEntity, LecternRenderer.State> {
    private final ItemModelResolver models;

    public LecternRenderer(BlockEntityRendererProvider.Context context) {
        models = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TweakedLecternBlockEntity be, State state, float partialTicks, Vec3 camera,
        ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(be, state, crumbling);
        state.yRot = Radians.horizontalPlus270(be.getBlockState().getValue(LecternBlock.FACING));
        models.updateForTopItem(state.item, be.getController(), ItemDisplayContext.NONE, be.getLevel(), null, 0);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector queue, CameraRenderState camera) {
        pose.pushPose();
        // Same place Create puts its linked controller. The item model centers itself.
        pose.translate(0.5f, 1.45f, 0.5f);
        pose.rotate(Axis.YP.rotation(state.yRot));
        pose.translate(0.28f, 0, 0);
        pose.rotate(Axis.ZP.rotation(Radians.DEG_338));
        state.item.submit(pose, queue, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }

    public static class State extends BlockEntityRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        float yRot;
    }
}
