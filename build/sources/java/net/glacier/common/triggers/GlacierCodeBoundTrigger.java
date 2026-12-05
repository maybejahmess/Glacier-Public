package net.glacier.common.triggers;

import com.google.gson.JsonObject;
import net.glacier.Glacier;
import net.minecraft.advancements.criterion.AbstractCriterionTrigger;
import net.minecraft.advancements.criterion.CriterionInstance;
import net.minecraft.advancements.criterion.EntityPredicate;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.loot.ConditionArrayParser;
import net.minecraft.util.ResourceLocation;

/** Simple advancement trigger fired directly from Glacier gameplay code. */
public class GlacierCodeBoundTrigger extends AbstractCriterionTrigger<GlacierCodeBoundTrigger.Instance> {
    private final ResourceLocation id;

    public GlacierCodeBoundTrigger(String name) {
        this.id = new ResourceLocation(Glacier.MODID, name);
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    protected GlacierCodeBoundTrigger.Instance createInstance(JsonObject json, EntityPredicate.AndPredicate entity, ConditionArrayParser condition) {
        return new GlacierCodeBoundTrigger.Instance(this.id, entity);
    }

    public void trigger(ServerPlayerEntity player) {
        this.trigger(player, instance -> true);
    }

    public static class Instance extends CriterionInstance {
        public Instance(ResourceLocation id, EntityPredicate.AndPredicate player) {
            super(id, player);
        }
    }
}
