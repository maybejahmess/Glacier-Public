package net.glacier.init;

import net.glacier.common.triggers.GlacierCodeBoundTrigger;
import net.minecraft.advancements.CriteriaTriggers;

public final class CriteriaTriggerInit {
    public static final GlacierCodeBoundTrigger MIND_SHATTERING_EXPERIENCE = register("mind_shattering_experience");

    private CriteriaTriggerInit() {}

    public static void init() {
        // Forces static trigger registration during mod construction.
    }

    private static GlacierCodeBoundTrigger register(String name) {
        return CriteriaTriggers.register(new GlacierCodeBoundTrigger(name));
    }
}
