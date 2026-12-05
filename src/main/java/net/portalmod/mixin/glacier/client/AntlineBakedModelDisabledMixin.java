package net.portalmod.mixin.glacier.client;

import net.glacier.Glacier;
import net.glacier.util.TestElementDisableConfiguration;
import net.minecraft.block.BlockState;
import net.minecraft.client.renderer.model.BakedQuad;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.data.IModelData;
import net.portalmod.common.sorted.antline.AntlineBakedModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

/** Reuses PortalMod's antline geometry but swaps its dot/corner sprites while disabled. */
@Mixin(value = AntlineBakedModel.class, remap = false)
public abstract class AntlineBakedModelDisabledMixin {
    private static final ThreadLocal<Boolean> GLACIER_DISABLED = ThreadLocal.withInitial(() -> false);

    @Inject(method = "getQuads", at = @At("HEAD"))
    private void glacier$captureDisabled(@Nullable BlockState state, @Nullable Direction sideDir,
                                         @Nonnull Random rand, @Nonnull IModelData extraData,
                                         CallbackInfoReturnable<List<BakedQuad>> cir) {
        GLACIER_DISABLED.set(state != null && TestElementDisableConfiguration.isVisuallyDisabled(state));
    }

    @Inject(method = "getQuads", at = @At("RETURN"))
    private void glacier$clearDisabled(@Nullable BlockState state, @Nullable Direction sideDir,
                                       @Nonnull Random rand, @Nonnull IModelData extraData,
                                       CallbackInfoReturnable<List<BakedQuad>> cir) {
        GLACIER_DISABLED.remove();
    }

    @ModifyVariable(method = "addQuad", at = @At("HEAD"), argsOnly = true)
    private ResourceLocation glacier$disabledTexture(ResourceLocation original) {
        if (!GLACIER_DISABLED.get() || original == null) return original;
        String path = original.getPath();
        String type = path.endsWith("corner") ? "disabled_corner" : "disabled_dot";
        return new ResourceLocation(Glacier.MODID, "antline/" + type);
    }

    @Inject(method = "getAllTextures", at = @At("RETURN"), cancellable = true)
    private static void glacier$addDisabledSprites(CallbackInfoReturnable<List<ResourceLocation>> cir) {
        List<ResourceLocation> result = cir.getReturnValue();
        result.add(new ResourceLocation(Glacier.MODID, "antline/disabled_dot"));
        result.add(new ResourceLocation(Glacier.MODID, "antline/disabled_corner"));
    }
}
