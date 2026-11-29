package com.landonfire.netro.client;

import com.landonfire.netro.CustomRailsMod;
import com.landonfire.netro.entity.StoragePassengerMinecart;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Objects;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.cart.MinecartModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.MinecartRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.vehicle.minecart.MinecartBehavior;
import net.minecraft.world.entity.vehicle.minecart.NewMinecartBehavior;
import net.minecraft.world.entity.vehicle.minecart.OldMinecartBehavior;
import net.minecraft.world.phys.Vec3;

public class CustomMinecartRenderer extends EntityRenderer<StoragePassengerMinecart, MinecartRenderState> {

    private static final Identifier CUSTOM_MINECART_LOCATION = Identifier.fromNamespaceAndPath(
            CustomRailsMod.MOD_ID,
            "textures/entity/storage_passenger_minecart.png"
    );

    public static final BlockDisplayContext BLOCK_DISPLAY_CONTEXT = BlockDisplayContext.create();
    protected final MinecartModel model;
    private final BlockModelResolver blockModelResolver;

    public CustomMinecartRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.7F;
        this.model = new MinecartModel(context.bakeLayer(ModelLayers.MINECART));
        this.blockModelResolver = context.getBlockModelResolver();
    }

    @Override
    public MinecartRenderState createRenderState() {
        return new MinecartRenderState();
    }

    @Override
    public void submit(MinecartRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        super.submit(state, poseStack, submitNodeCollector, camera);
        poseStack.pushPose();
        long seed = state.offsetSeed;
        float offsetX = (((float)(seed >> 16 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F;
        float offsetY = (((float)(seed >> 20 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F;
        float offsetZ = (((float)(seed >> 24 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F;
        poseStack.translate(offsetX, offsetY, offsetZ);
        if (state.isNewRender) {
            newRender(state, poseStack);
        } else {
            oldRender(state, poseStack);
        }

        float hurt = state.hurtTime;
        if (hurt > 0.0F) {
            poseStack.rotateDegrees(Axis.XP, Mth.sin((double)hurt) * hurt * state.damageTime / 10.0F * (float)state.hurtDir);
        }

        BlockModelRenderState displayBlockModel = state.displayBlockModel;
        if (!displayBlockModel.isEmpty()) {
            poseStack.pushPose();
            poseStack.scale(0.75F, 0.75F, 0.75F);
            poseStack.translate(-0.5F, (float)(state.displayOffset - 8) / 16.0F, 0.5F);
            poseStack.rotateDegrees(Axis.YP, 90.0F);
            displayBlockModel.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            poseStack.popPose();
        }

        poseStack.scale(-1.0F, -1.0F, 1.0F);
        submitNodeCollector.submitModel(this.model, state, poseStack, CUSTOM_MINECART_LOCATION, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
    }

    private static void newRender(MinecartRenderState state, PoseStack poseStack) {
        poseStack.rotateDegrees(Axis.YP, state.yRot);
        poseStack.rotateDegrees(Axis.ZP, -state.xRot);
        poseStack.translate(0.0F, 0.375F, 0.0F);
    }

    private static void oldRender(MinecartRenderState state, PoseStack poseStack) {
        double entityX = state.x;
        double entityY = state.y;
        double entityZ = state.z;
        float xRot = state.xRot;
        float rotation = state.yRot;
        if (state.posOnRail != null && state.frontPos != null && state.backPos != null) {
            Vec3 frontPos = state.frontPos;
            Vec3 backPos = state.backPos;
            poseStack.translate(state.posOnRail.x - entityX, (frontPos.y + backPos.y) / 2.0 - entityY, state.posOnRail.z - entityZ);
            Vec3 direction = backPos.add(-frontPos.x, -frontPos.y, -frontPos.z);
            if (direction.length() != 0.0) {
                direction = direction.normalize();
                rotation = (float)(Math.atan2(direction.z, direction.x) * 180.0 / Math.PI);
                xRot = (float)(Math.atan(direction.y) * 73.0);
            }
        }

        poseStack.translate(0.0F, 0.375F, 0.0F);
        poseStack.rotateDegrees(Axis.YP, 180.0F - rotation);
        poseStack.rotateDegrees(Axis.ZP, -xRot);
    }

    @Override
    public void extractRenderState(StoragePassengerMinecart entity, MinecartRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        MinecartBehavior behavior = entity.getBehavior();
        if (behavior instanceof NewMinecartBehavior newBehavior) {
            if (newBehavior.cartHasPosRotLerp()) {
                state.renderPos = newBehavior.getCartLerpPosition(partialTicks);
                state.xRot = newBehavior.getCartLerpXRot(partialTicks);
                state.yRot = newBehavior.getCartLerpYRot(partialTicks);
            } else {
                state.renderPos = null;
                state.xRot = entity.getXRot();
                state.yRot = entity.getYRot();
            }
            state.isNewRender = true;
        } else if (behavior instanceof OldMinecartBehavior oldBehavior) {
            state.xRot = entity.getXRot(partialTicks);
            state.yRot = entity.getYRot(partialTicks);
            double entityX = state.x;
            double entityY = state.y;
            double entityZ = state.z;
            Vec3 pos = oldBehavior.getPos(entityX, entityY, entityZ);
            if (pos != null) {
                state.posOnRail = pos;
                Vec3 p0 = oldBehavior.getPosOffs(entityX, entityY, entityZ, 0.3);
                Vec3 p1 = oldBehavior.getPosOffs(entityX, entityY, entityZ, -0.3);
                state.frontPos = Objects.requireNonNullElse(p0, pos);
                state.backPos = Objects.requireNonNullElse(p1, pos);
            } else {
                state.posOnRail = null;
                state.frontPos = null;
                state.backPos = null;
            }
            state.isNewRender = false;
        }

        long seed = (long)entity.getId() * 493286711L;
        state.offsetSeed = seed * seed * 4392167121L + seed * 98761L;
        state.hurtTime = (float)entity.getHurtTime() - partialTicks;
        state.hurtDir = entity.getHurtDir();
        state.damageTime = Math.max(entity.getDamage() - partialTicks, 0.0F);
        state.displayOffset = entity.getDisplayOffset();
        this.blockModelResolver.update(state.displayBlockModel, entity.getDisplayBlockState(), BLOCK_DISPLAY_CONTEXT);
    }
}
