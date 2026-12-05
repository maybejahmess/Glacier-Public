package net.glacier.client.sync;

import net.glacier.util.AntlineIndicatorOutputConfiguration;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundNBT;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Client-only application of the Antline Indicator output-filter mirror. */
@OnlyIn(Dist.CLIENT)
public final class AntlineIndicatorOutputClient {
    private AntlineIndicatorOutputClient() {}

    public static void apply(CompoundNBT data) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            AntlineIndicatorOutputConfiguration.applyClientSync(minecraft.level, data);
        }
    }
}
