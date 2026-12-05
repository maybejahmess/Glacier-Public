package net.glacier.util;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.portalmod.common.sorted.cube.Cube;

public final class GlacierDamageSources {
    public static final DamageSource FIZZLED = new FizzledDamageSource("glacier.fizzle")
            .bypassArmor()
            .bypassMagic();

    public static final DamageSource LASER = new LaserDamageSource("glacier.laser")
            .bypassArmor();

    /** Creates an entity-attributed source for a lethal 3.0x Cube head crush. */
    public static DamageSource heavyCubeCrush(Cube cube) {
        return new HeavyCubeCrushDamageSource(cube).bypassArmor();
    }

    private GlacierDamageSources() {}

    private static class LaserDamageSource extends DamageSource {
        private LaserDamageSource(String damageTypeIn) {
            super(damageTypeIn);
        }

        @Override
        public ITextComponent getLocalizedDeathMessage(LivingEntity entityLivingBaseIn) {
            return new TranslationTextComponent("death.attack.glacier.laser", entityLivingBaseIn.getDisplayName());
        }
    }

    private static class FizzledDamageSource extends DamageSource {
        private FizzledDamageSource(String damageTypeIn) {
            super(damageTypeIn);
        }

        @Override
        public ITextComponent getLocalizedDeathMessage(LivingEntity entityLivingBaseIn) {
            String key = entityLivingBaseIn.getRandom().nextBoolean()
                    ? "death.attack.glacier.fizzle"
                    : "death.attack.glacier.fizzle.grill";
            return new TranslationTextComponent(key, entityLivingBaseIn.getDisplayName());
        }
    }

    private static final class HeavyCubeCrushDamageSource extends EntityDamageSource {
        private HeavyCubeCrushDamageSource(Cube cube) {
            super("glacier.heavy_cube_crush", cube);
        }

        @Override
        public ITextComponent getLocalizedDeathMessage(LivingEntity victim) {
            String key = victim.getRandom().nextBoolean()
                    ? "death.attack.glacier.heavy_cube_squish"
                    : "death.attack.glacier.heavy_cube_pancake";
            return new TranslationTextComponent(key, victim.getDisplayName());
        }
    }
}
