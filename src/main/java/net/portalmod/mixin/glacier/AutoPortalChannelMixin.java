package net.portalmod.mixin.glacier;

import net.glacier.portal.AutoPortalChannelAccess;
import net.glacier.util.AutoPortalHammerConfiguration;
import net.minecraft.nbt.CompoundNBT;
import net.portalmod.common.sorted.autoportal.AutoPortalTileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Persists the human-readable Hammer channel used to derive an Auto Portal's logical gun UUID. */
@Mixin(value = AutoPortalTileEntity.class, remap = false)
public abstract class AutoPortalChannelMixin implements AutoPortalChannelAccess {
    @Unique private static final String GLACIER_CHANNEL_NBT = "GlacierAutoPortalChannel";
    @Unique private String glacier$autoPortalChannel = "";

    @Override
    public String glacier$getAutoPortalChannel() {
        return AutoPortalHammerConfiguration.sanitizeChannel(this.glacier$autoPortalChannel);
    }

    @Override
    public void glacier$setAutoPortalChannel(String channel) {
        this.glacier$autoPortalChannel = AutoPortalHammerConfiguration.sanitizeChannel(channel);
    }

    @Inject(method = {
            "save(Lnet/minecraft/nbt/CompoundNBT;)Lnet/minecraft/nbt/CompoundNBT;",
            "func_189515_b(Lnet/minecraft/nbt/CompoundNBT;)Lnet/minecraft/nbt/CompoundNBT;"
    }, at = @At("RETURN"), require = 1, remap = false)
    private void glacier$saveChannel(CompoundNBT nbt, CallbackInfoReturnable<CompoundNBT> cir) {
        CompoundNBT out = cir.getReturnValue();
        if (out == null) out = nbt;
        String channel = glacier$getAutoPortalChannel();
        if (channel.isEmpty()) out.remove(GLACIER_CHANNEL_NBT);
        else out.putString(GLACIER_CHANNEL_NBT, channel);
    }

    @Inject(method = "load(Lnet/minecraft/nbt/CompoundNBT;)V", at = @At("TAIL"), require = 1, remap = false)
    private void glacier$loadChannel(CompoundNBT nbt, CallbackInfo ci) {
        this.glacier$autoPortalChannel = AutoPortalHammerConfiguration.sanitizeChannel(nbt.getString(GLACIER_CHANNEL_NBT));
    }
}
