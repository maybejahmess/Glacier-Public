package net.portalmod.common.sorted.lettering;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import net.minecraft.resources.IResourceManager;
import net.minecraftforge.client.model.IModelLoader;

public class LetteringHostModelLoader implements IModelLoader<LetteringHostGeometry> {
    @Override
    public void onResourceManagerReload(IResourceManager resourceManager) {
    }

    @Override
    public LetteringHostGeometry read(JsonDeserializationContext deserializationContext, JsonObject modelContents) {
        return new LetteringHostGeometry();
    }
}
