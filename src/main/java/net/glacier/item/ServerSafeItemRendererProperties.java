package net.glacier.item;

import net.minecraft.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.lang.reflect.Method;
import java.util.concurrent.Callable;
import java.util.function.Supplier;

/** Attaches client-only ItemStackTileEntityRenderer suppliers without loading client renderer classes on a dedicated server. */
public final class ServerSafeItemRendererProperties {
    private ServerSafeItemRendererProperties() {
    }

    public static Item.Properties withClientItemRenderer(Item.Properties properties, String rendererClassName) {
        if (FMLEnvironment.dist != Dist.CLIENT) {
            return properties;
        }

        try {
            Method setISTER = Item.Properties.class.getMethod("setISTER", Supplier.class);
            Supplier<Callable<Object>> rendererSupplier = () -> () -> Class.forName(rendererClassName).getConstructor().newInstance();
            setISTER.invoke(properties, rendererSupplier);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Failed to attach client item renderer: " + rendererClassName, exception);
        }

        return properties;
    }
}
