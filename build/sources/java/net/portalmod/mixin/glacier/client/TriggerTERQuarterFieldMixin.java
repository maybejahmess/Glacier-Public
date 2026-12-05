package net.portalmod.mixin.glacier.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.client.render.clipbrush.ClipbrushFieldBakedModel;
import net.glacier.common.sorted.trigger.PortalTriggerModeAccess;
import net.glacier.common.sorted.trigger.TriggerQuarterFieldAccess;
import net.glacier.common.sorted.trigger.TriggerQuarterSelectionClient;
import net.glacier.init.ItemInit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.portalmod.common.items.WrenchItem;
import net.portalmod.common.sorted.trigger.TriggerBlock;
import net.portalmod.common.sorted.trigger.TriggerSelectionClient;
import net.portalmod.common.sorted.trigger.TriggerState;
import net.portalmod.common.sorted.trigger.TriggerTER;
import net.portalmod.common.sorted.trigger.TriggerTileEntity;
import net.portalmod.common.sorted.trigger.TriggerType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fractional Trigger fields use grid-anchored cropped tiles instead of scaled textures. */
@Mixin(value = TriggerTER.class, remap = false)
public abstract class TriggerTERQuarterFieldMixin {
    @Unique
    private ClipbrushFieldBakedModel glacier$quarterModel;

    @Inject(method = {
            "render(Lnet/portalmod/common/sorted/trigger/TriggerTileEntity;FLcom/mojang/blaze3d/matrix/MatrixStack;Lnet/minecraft/client/renderer/IRenderTypeBuffer;II)V",
            "func_225616_a_(Lnet/portalmod/common/sorted/trigger/TriggerTileEntity;FLcom/mojang/blaze3d/matrix/MatrixStack;Lnet/minecraft/client/renderer/IRenderTypeBuffer;II)V"
    }, at = @At("HEAD"), cancellable = true, require = 1, remap = false)
    private void glacier$renderQuarter(TriggerTileEntity be, float partialTicks, MatrixStack stack,
                                       IRenderTypeBuffer buffer, int light, int overlay, CallbackInfo ci) {
        boolean portalMode = be instanceof PortalTriggerModeAccess
                && ((PortalTriggerModeAccess)be).glacier$isPortalDetection();
        TriggerQuarterFieldAccess access = be instanceof TriggerQuarterFieldAccess
                ? (TriggerQuarterFieldAccess)be : null;
        boolean multi = access != null && access.glacier$getBoundaryCount() > 1;

        boolean selecting = TriggerSelectionClient.isSelecting(be);
        boolean fractional = selecting ? TriggerQuarterSelectionClient.fractional()
                : access != null && access.glacier$hasFractionalField();
        if (!fractional && !portalMode && !multi) return;

        PlayerEntity player = Minecraft.getInstance().player;
        if (player == null || (!WrenchItem.holdingWrench(player)
                && player.getMainHandItem().getItem() != ItemInit.HAMMER.get()
                && player.getOffhandItem().getItem() != ItemInit.HAMMER.get())) {
            ci.cancel();
            return;
        }

        if (this.glacier$quarterModel == null) this.glacier$quarterModel = new ClipbrushFieldBakedModel();
        int fieldLight = LightTexture.pack(15, 0);
        int editing = selecting ? TriggerQuarterSelectionClient.boundaryIndex() : -1;
        AxisAlignedBB preview = selecting ? TriggerQuarterSelectionClient.box() : null;

        boolean rendered = false;
        if (access != null) {
            for (int boundary = 0; boundary < access.glacier$getBoundaryCount(); boundary++) {
                AxisAlignedBB box = boundary == editing && preview != null
                        ? preview : access.glacier$getField(boundary);
                if (box == null) continue;
                int mode = access.glacier$getBoundaryMode(boundary);
                TriggerType type = mode == 1 ? TriggerType.MOB : TriggerType.PLAYER;
                this.glacier$renderField(type, mode == 2, box, stack, buffer, fieldLight, overlay);
                rendered = true;
            }
        } else {
            AxisAlignedBB box = preview != null ? preview : be.getField();
            if (box != null) {
                this.glacier$renderField(be.getTriggerType(), portalMode, box, stack, buffer, fieldLight, overlay);
                rendered = true;
            }
        }
        if (!rendered && preview != null) {
            this.glacier$renderField(be.getTriggerType(), portalMode, preview, stack, buffer, fieldLight, overlay);
        }
        ci.cancel();
    }

    @Unique
    private static ResourceLocation glacier$texture(TriggerType type, boolean portalMode, boolean inside) {
        String family = portalMode ? "portals" : (type == TriggerType.MOB ? "mobs" : "players");
        String path = "block/trigger_field_" + family + "_" + (inside ? "inside" : "outside");
        return new ResourceLocation("portalmod", path);
    }

    @Unique
    private void glacier$renderField(TriggerType type, boolean portalMode, AxisAlignedBB aabb, MatrixStack stack,
                                     IRenderTypeBuffer buffer, int light, int overlay) {
        ResourceLocation outside = glacier$texture(type, portalMode, false);
        ResourceLocation inside = glacier$texture(type, portalMode, true);
        this.glacier$quarterModel.bakeQuadsOnce(outside, inside);

        float x0 = (float) aabb.minX;
        float y0 = (float) aabb.minY;
        float z0 = (float) aabb.minZ;
        float x1 = (float) aabb.maxX;
        float y1 = (float) aabb.maxY;
        float z1 = (float) aabb.maxZ;

        for (int iy = glacier$floorCell(y0); iy < glacier$ceilCell(y1); iy++) {
            float ly0 = Math.max(y0, iy) - iy;
            float ly1 = Math.min(y1, iy + 1.0F) - iy;
            for (int iz = glacier$floorCell(z0); iz < glacier$ceilCell(z1); iz++) {
                float lz0 = Math.max(z0, iz) - iz;
                float lz1 = Math.min(z1, iz + 1.0F) - iz;
                glacier$q(buffer, stack, light, overlay, x0, iy, iz,
                        0, 1, ly0, ly1, lz0, lz1, Direction.WEST, outside);
                glacier$q(buffer, stack, light, overlay, x0 - 1.0F, iy, iz,
                        0, 1, ly0, ly1, lz0, lz1, Direction.EAST, inside);
                glacier$q(buffer, stack, light, overlay, x1 - 1.0F, iy, iz,
                        0, 1, ly0, ly1, lz0, lz1, Direction.EAST, outside);
                glacier$q(buffer, stack, light, overlay, x1, iy, iz,
                        0, 1, ly0, ly1, lz0, lz1, Direction.WEST, inside);
            }
        }

        for (int iz = glacier$floorCell(z0); iz < glacier$ceilCell(z1); iz++) {
            float lz0 = Math.max(z0, iz) - iz;
            float lz1 = Math.min(z1, iz + 1.0F) - iz;
            for (int ix = glacier$floorCell(x0); ix < glacier$ceilCell(x1); ix++) {
                float lx0 = Math.max(x0, ix) - ix;
                float lx1 = Math.min(x1, ix + 1.0F) - ix;
                glacier$q(buffer, stack, light, overlay, ix, y0, iz,
                        lx0, lx1, 0, 1, lz0, lz1, Direction.DOWN, outside);
                glacier$q(buffer, stack, light, overlay, ix, y0 - 1.0F, iz,
                        lx0, lx1, 0, 1, lz0, lz1, Direction.UP, inside);
                glacier$q(buffer, stack, light, overlay, ix, y1 - 1.0F, iz,
                        lx0, lx1, 0, 1, lz0, lz1, Direction.UP, outside);
                glacier$q(buffer, stack, light, overlay, ix, y1, iz,
                        lx0, lx1, 0, 1, lz0, lz1, Direction.DOWN, inside);
            }
        }

        for (int iy = glacier$floorCell(y0); iy < glacier$ceilCell(y1); iy++) {
            float ly0 = Math.max(y0, iy) - iy;
            float ly1 = Math.min(y1, iy + 1.0F) - iy;
            for (int ix = glacier$floorCell(x0); ix < glacier$ceilCell(x1); ix++) {
                float lx0 = Math.max(x0, ix) - ix;
                float lx1 = Math.min(x1, ix + 1.0F) - ix;
                glacier$q(buffer, stack, light, overlay, ix, iy, z0,
                        lx0, lx1, ly0, ly1, 0, 1, Direction.NORTH, outside);
                glacier$q(buffer, stack, light, overlay, ix, iy, z0 - 1.0F,
                        lx0, lx1, ly0, ly1, 0, 1, Direction.SOUTH, inside);
                glacier$q(buffer, stack, light, overlay, ix, iy, z1 - 1.0F,
                        lx0, lx1, ly0, ly1, 0, 1, Direction.SOUTH, outside);
                glacier$q(buffer, stack, light, overlay, ix, iy, z1,
                        lx0, lx1, ly0, ly1, 0, 1, Direction.NORTH, inside);
            }
        }
    }

    @Unique
    private static int glacier$floorCell(float value) {
        return (int) Math.floor(value + 1.0E-5F);
    }

    @Unique
    private static int glacier$ceilCell(float value) {
        return (int) Math.ceil(value - 1.0E-5F);
    }

    @Unique
    private void glacier$q(IRenderTypeBuffer buffer, MatrixStack stack, int light, int overlay,
                           float x, float y, float z,
                           float minX, float maxX, float minY, float maxY, float minZ, float maxZ,
                           Direction face, ResourceLocation texture) {
        stack.pushPose();
        stack.translate(x, y, z);
        net.minecraft.client.renderer.model.BakedQuad quad = this.glacier$quarterModel.getQuad(
                face, texture, minX, maxX, minY, maxY, minZ, maxZ);
        if (quad != null) {
            buffer.getBuffer(RenderType.translucentMovingBlock()).putBulkData(
                    stack.last(), quad, 1, 1, 1, light, overlay);
        }
        stack.popPose();
    }
}
