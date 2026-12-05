package net.portalmod.mixin.glacier.client;

import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps vanilla FIREWORK particles usable as Portal 2-style laser wall sparks without reintroducing a custom particle type/texture registry path. */
@Mixin(Particle.class)
public abstract class FireworkParticleLaserTuningMixin {
    @Shadow protected int age;
    @Shadow protected int lifetime;
    @Shadow protected double xd;
    @Shadow protected double yd;
    @Shadow protected double zd;
    @Shadow protected boolean onGround;
    @Shadow protected float alpha;

    @Shadow public abstract void remove();

    private boolean glacier$laserSparkBounced;

    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private void glacier$tuneFireworkSparkPhysics(CallbackInfo ci) {
        if (!this.glacier$isFireworkParticle()) {
            return;
        }

        // 3 seconds maximum at 20 TPS, with the fade starting during the final second.
        if (this.lifetime > 60) {
            this.lifetime = 60;
        }

        this.yd -= 0.020D;
        this.xd *= 0.970D;
        this.zd *= 0.970D;

        if (this.onGround) {
            if (!this.glacier$laserSparkBounced && Math.abs(this.yd) > 0.010D) {
                this.yd = 0.055D;
                this.xd *= 0.52D;
                this.zd *= 0.52D;
                this.glacier$laserSparkBounced = true;
            } else {
                this.xd *= 0.70D;
                this.zd *= 0.70D;
            }
        }

        if (this.age >= 42) {
            this.alpha *= 0.74F;
            if (this.alpha < 0.045F || this.age >= 60) {
                this.remove();
            }
        }
    }

    private boolean glacier$isFireworkParticle() {
        String name = this.getClass().getName();
        return name.indexOf("FireworkParticle") >= 0;
    }
}
