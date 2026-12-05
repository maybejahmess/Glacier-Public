package net.portalmod.mixin.glacier;

import net.glacier.common.CubeImpactDamageState;
import net.glacier.common.CubeImpactDamageTracker;
import net.glacier.common.CubePhysicalProperties;
import net.glacier.init.GameRuleInit;
import net.glacier.util.GlacierDamageSources;
import net.minecraft.entity.Entity;
import net.minecraft.entity.Pose;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.CombatTracker;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.glacier.CopyCubeBase;
import net.portalmod.common.sorted.cube.glacier.GlassCube;
import net.portalmod.common.sorted.cube.glacier.ReflectiveGlassCube;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gates PortalMod's built-in cube crush damage behind Glacier's doCubeDamage gamerule. */
@Mixin(Cube.class)
public abstract class CubeDamageGameRuleMixin implements CubeImpactDamageState {
    private static final float GLACIER_NORMAL_CUBE_HEAD_DAMAGE = 2.0F;
    private static final double GLACIER_NORMAL_CUBE_HEAD_FALL_SPEED = -0.50D;

    @Shadow public double oldDeltaY;

    @Unique private double glacier$fallSpeedBeforeCubeTick;
    @Unique private AxisAlignedBB glacier$boxBeforeCubeTick;
    @Unique private long glacier$lastFallbackCubeHeadDamageTick = Long.MIN_VALUE;
    @Unique private long glacier$lastHeavyCubeCrushTick = Long.MIN_VALUE;
    @Unique private CubeImpactDamageTracker glacier$impactDamageTracker;

    @Inject(method = "tick", at = @At("HEAD"), require = 0)
    private void glacier$captureFallSpeedBeforeCubeTick(CallbackInfo ci) {
        Cube cube = (Cube)(Object)this;
        this.glacier$fallSpeedBeforeCubeTick = this.oldDeltaY;
        this.glacier$boxBeforeCubeTick = cube.getBoundingBox();
        glacier$getImpactDamageTracker().tick(cube);
    }

    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private void glacier$applyThreeXCubeCrawlCrush(CallbackInfo ci) {
        Cube cube = (Cube)(Object)this;
        if (cube.level == null
                || cube.level.isClientSide
                || cube.isFizzling()
                || !cube.level.getGameRules().getBoolean(GameRuleInit.DO_CUBE_DAMAGE)
                || !CubePhysicalProperties.isMaximumWeight(cube)
                || this.glacier$fallSpeedBeforeCubeTick >= -0.08D) {
            return;
        }

        long gameTime = cube.level.getGameTime();
        if (this.glacier$lastHeavyCubeCrushTick == gameTime) {
            return;
        }

        // The swept helper normally requires a meaningful impact speed.
        double sweptSpeed = Math.min(this.glacier$fallSpeedBeforeCubeTick, -0.181D);
        PlayerEntity victim = GlassCube.findPlayerHeadImpactVictim(
                cube,
                this.glacier$boxBeforeCubeTick,
                cube.getBoundingBox(),
                sweptSpeed
        );
        if (victim == null) {
            return;
        }

        boolean crawling = glacier$isCrawlingOrSquashed(victim);
        if (!crawling) {
            return;
        }

        victim.hurt(GlacierDamageSources.heavyCubeCrush(cube), Float.MAX_VALUE);
        this.glacier$lastHeavyCubeCrushTick = gameTime;
        this.glacier$lastFallbackCubeHeadDamageTick = gameTime;
    }


    @Unique
    private static boolean glacier$isCrawlingOrSquashed(PlayerEntity player) {
        if (player == null || player.getPose() == Pose.SWIMMING) {
            return player != null;
        }

        AxisAlignedBB box = player.getBoundingBox();
        double gravityExtent;
        switch (net.glacier.compat.GravityModCompat.getDirection(player).getAxis()) {
            case X:
                gravityExtent = box.getXsize();
                break;
            case Z:
                gravityExtent = box.getZsize();
                break;
            case Y:
            default:
                gravityExtent = box.getYsize();
                break;
        }
        return gravityExtent <= 0.75D;
    }

    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private void glacier$applySweptCubeHeadDamageFallback(CallbackInfo ci) {
        Cube cube = (Cube)(Object)this;
        if (cube.level == null || cube.level.isClientSide || cube.isFizzling()) {
            return;
        }
        if (glacier$isGlassHeadShatterCube(cube)
                || CubePhysicalProperties.isMaximumWeight(cube)) {
            return;
        }
        if (!cube.level.getGameRules().getBoolean(GameRuleInit.DO_CUBE_DAMAGE)) {
            return;
        }
        if (this.glacier$fallSpeedBeforeCubeTick >= GLACIER_NORMAL_CUBE_HEAD_FALL_SPEED) {
            return;
        }

        long gameTime = cube.level.getGameTime();
        if (this.glacier$lastFallbackCubeHeadDamageTick == gameTime) {
            return;
        }

        PlayerEntity victim = GlassCube.findPlayerHeadImpactVictim(cube, this.glacier$boxBeforeCubeTick, cube.getBoundingBox(), this.glacier$fallSpeedBeforeCubeTick);
        if (victim == null) {
            return;
        }

        if (victim.hurt(Cube.cube(cube), GLACIER_NORMAL_CUBE_HEAD_DAMAGE)) {
            this.glacier$lastFallbackCubeHeadDamageTick = gameTime;
        }
    }

    @Redirect(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/CombatTracker;recordDamage(Lnet/minecraft/util/DamageSource;FF)V"),
            require = 0
    )
    private void glacier$recordCubeDamageOnlyWhenAllowed(CombatTracker combatTracker, DamageSource source, float healthBeforeDamage, float originalDamage) {
        /* LivingEntity#hurt records accepted damage in its CombatTracker. */
    }

    @Redirect(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;hurt(Lnet/minecraft/util/DamageSource;F)Z"),
            require = 0
    )
    private boolean glacier$hurtWithCubeDamageOnlyWhenAllowed(Entity target, DamageSource source, float originalDamage) {
        if (!glacier$shouldApplyPortalModCubeDamage(source)
                || CubePhysicalProperties.isMaximumWeight((Cube)(Object)this)) {
            // The dedicated heavy-cube path at tick TAIL owns the lethal hit so a low-health player cannot die first with PortalMod's generic cube death message.
            return false;
        }
        boolean hurt = target.hurt(source, GLACIER_NORMAL_CUBE_HEAD_DAMAGE);
        if (hurt && source != null && source.getEntity() instanceof Cube) {
            Entity cubeEntity = source.getEntity();
            if (cubeEntity.level != null) {
                this.glacier$lastFallbackCubeHeadDamageTick = cubeEntity.level.getGameTime();
            }
        }
        return hurt;
    }

    @Override
    public boolean glacier$tryBeginCubeImpact(Entity victim) {
        return glacier$getImpactDamageTracker().tryBeginImpact((Cube)(Object)this, victim);
    }

    @Unique
    private CubeImpactDamageTracker glacier$getImpactDamageTracker() {
        if (this.glacier$impactDamageTracker == null) {
            this.glacier$impactDamageTracker = new CubeImpactDamageTracker();
        }
        return this.glacier$impactDamageTracker;
    }

    private boolean glacier$shouldApplyPortalModCubeDamage(DamageSource source) {
        Cube cubeEntity = (Cube)(Object)this;
        if (cubeEntity.level == null) {
            return true;
        }

        // Real/stained Glass Cube and copied Glass Cube use Glacier's dedicated shatter-on-head logic.
        if (glacier$isGlassHeadShatterCube(cubeEntity)) {
            return false;
        }

        return cubeEntity.level.getGameRules().getBoolean(GameRuleInit.DO_CUBE_DAMAGE);
    }

    private static boolean glacier$isGlassHeadShatterCube(Entity cubeEntity) {
        if (cubeEntity instanceof GlassCube || cubeEntity instanceof ReflectiveGlassCube) {
            return true;
        }
        if (cubeEntity instanceof CopyCubeBase) {
            CopyCubeBase copyCube = (CopyCubeBase) cubeEntity;
            return copyCube.isCopiedGlassCubeProfile() || copyCube.isCopiedReflectiveGlassCubeProfile();
        }
        return false;
    }
}
