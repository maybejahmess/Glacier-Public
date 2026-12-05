package net.portalmod.mixin.glacier.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.glacier.Glacier;
import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.model.RenderMaterial;
import net.minecraft.client.renderer.texture.AtlasTexture;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.util.ResourceLocation;
import net.portalmod.common.sorted.faithplate.FaithPlateTER;
import net.portalmod.common.sorted.faithplate.FaithPlateTileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FaithPlateTER.class, remap = false)
public abstract class FaithPlateDisabledRenderMixin {
    @Unique private static RenderMaterial glacier$disabledMaterial;
    @Unique private static RenderMaterial glacier$disabledEmission;
    @Unique private static final ThreadLocal<Boolean> glacier$renderDisabled = ThreadLocal.withInitial(() -> false);

    @Inject(method = "<init>", at = @At("RETURN"))
    private void glacier$initDisabledMaterials(TileEntityRendererDispatcher dispatcher, CallbackInfo ci) {
        glacier$disabledMaterial = new RenderMaterial(AtlasTexture.LOCATION_BLOCKS,
                new ResourceLocation(Glacier.MODID, "entity/faithplate/faithplate_disabled"));
        glacier$disabledEmission = new RenderMaterial(AtlasTexture.LOCATION_BLOCKS,
                new ResourceLocation(Glacier.MODID, "entity/faithplate/faithplate_disabled_emission"));
    }

    @Inject(method = "renderPlate", at = @At("HEAD"))
    private void glacier$captureDisabled(FaithPlateTileEntity be, MatrixStack matrices,
                                         IRenderTypeBuffer buffers, int overlay, CallbackInfo ci) {
        glacier$renderDisabled.set(TestElementDisableConfiguration.isVisuallyDisabled(be.getBlockState()));
    }

    @Inject(method = "renderPlate", at = @At("RETURN"))
    private void glacier$clearDisabled(FaithPlateTileEntity be, MatrixStack matrices,
                                       IRenderTypeBuffer buffers, int overlay, CallbackInfo ci) {
        glacier$renderDisabled.remove();
    }

    @Redirect(method = "renderPlate", at = @At(value = "FIELD", target = "Lnet/portalmod/common/sorted/faithplate/FaithPlateTER;MATERIAL_BLUE:Lnet/minecraft/client/renderer/model/RenderMaterial;"))
    private RenderMaterial glacier$blue() {
        return glacier$renderDisabled.get() ? glacier$disabledMaterial : FaithPlateTER.MATERIAL_BLUE;
    }

    @Redirect(method = "renderPlate", at = @At(value = "FIELD", target = "Lnet/portalmod/common/sorted/faithplate/FaithPlateTER;MATERIAL_ORANGE:Lnet/minecraft/client/renderer/model/RenderMaterial;"))
    private RenderMaterial glacier$orange() {
        return glacier$renderDisabled.get() ? glacier$disabledMaterial : FaithPlateTER.MATERIAL_ORANGE;
    }

    @Redirect(method = "renderPlate", at = @At(value = "FIELD", target = "Lnet/portalmod/common/sorted/faithplate/FaithPlateTER;MATERIAL_BLUE_E:Lnet/minecraft/client/renderer/model/RenderMaterial;"))
    private RenderMaterial glacier$blueEmission() {
        return glacier$renderDisabled.get() ? glacier$disabledEmission : FaithPlateTER.MATERIAL_BLUE_E;
    }

    @Redirect(method = "renderPlate", at = @At(value = "FIELD", target = "Lnet/portalmod/common/sorted/faithplate/FaithPlateTER;MATERIAL_ORANGE_E:Lnet/minecraft/client/renderer/model/RenderMaterial;"))
    private RenderMaterial glacier$orangeEmission() {
        return glacier$renderDisabled.get() ? glacier$disabledEmission : FaithPlateTER.MATERIAL_ORANGE_E;
    }
}
