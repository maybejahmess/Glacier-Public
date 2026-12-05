package net.glacier.common.sorted.gel;

import net.minecraft.block.AbstractBlock;
import net.portalmod.common.sorted.gel.AbstractGelBlock;

/** Reflection Gel uses PortalMod's normal gel placement/pickup mechanics but has no movement effect. */
public class ReflectionGelBlock extends AbstractGelBlock {
    public ReflectionGelBlock(AbstractBlock.Properties properties) {
        super(properties);
    }
}
