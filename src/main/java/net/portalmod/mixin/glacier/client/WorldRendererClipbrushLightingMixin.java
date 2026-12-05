package net.portalmod.mixin.glacier.client;

import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.minecraft.block.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Client-render-only Clipbrush lighting. */
@Mixin(WorldRenderer.class)
public abstract class WorldRendererClipbrushLightingMixin {
    @Inject(method = "getLightColor(Lnet/minecraft/world/IBlockDisplayReader;Lnet/minecraft/util/math/BlockPos;)I",
            at = @At("RETURN"), cancellable = true, require = 0)
    private static void glacier$clipbrushLight(IBlockDisplayReader view, BlockPos pos,
                                                CallbackInfoReturnable<Integer> cir) {
        glacier$apply(view, pos, cir);
    }

    @Inject(method = "getLightColor(Lnet/minecraft/world/IBlockDisplayReader;Lnet/minecraft/block/BlockState;Lnet/minecraft/util/math/BlockPos;)I",
            at = @At("RETURN"), cancellable = true, require = 0)
    private static void glacier$clipbrushStateLight(IBlockDisplayReader view, BlockState state, BlockPos pos,
                                                     CallbackInfoReturnable<Integer> cir) {
        glacier$apply(view, pos, cir);
    }

    private static void glacier$apply(IBlockDisplayReader view, BlockPos pos,
                                      CallbackInfoReturnable<Integer> cir) {
        if (pos == null) return;
        // Chunk compilation normally supplies a render-cache IBlockDisplayReader, not the live World instance.
        World world = view instanceof World ? (World)view : Minecraft.getInstance().level;
        if (world == null) return;
        int override = ClipbrushZoneManager.visualLightOverride(world, pos);
        if (override == ClipbrushZoneManager.NO_VISUAL_LIGHT_OVERRIDE) return;
        if (override == ClipbrushZoneManager.DARK_VISUAL_LIGHT) {
            cir.setReturnValue(LightTexture.pack(0, 0));
            return;
        }
        int packed = cir.getReturnValue();
        int block = (packed >> 4) & 15;
        int sky = (packed >> 20) & 15;
        cir.setReturnValue(LightTexture.pack(Math.max(block, override), sky));
    }
}
