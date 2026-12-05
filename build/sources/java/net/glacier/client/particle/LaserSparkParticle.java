package net.glacier.client.particle;

import net.minecraft.client.particle.IAnimatedSprite;
import net.minecraft.client.particle.IParticleFactory;
import net.minecraft.client.particle.IParticleRenderType;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SpriteTexturedParticle;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particles.BasicParticleType;

import javax.annotation.Nullable;

/** Custom behavior using the vanilla firework spark sprite setup. */
public class LaserSparkParticle extends SpriteTexturedParticle {
    private static final int FADE_START_AGE = 20;
    private static final int MAX_AGE = 40;
    private static final float SIZE_SCALE = 0.50F;
    private static final int MAX_BOUNCES = 2;

    private int bounceCount = 0;
    private boolean wasOnGround = false;

    protected LaserSparkParticle(ClientWorld world, double x, double y, double z,
                                 double xSpeed, double ySpeed, double zSpeed,
                                 IAnimatedSprite spriteSet) {
        super(world, x, y, z, xSpeed, ySpeed, zSpeed);

        this.xd = xSpeed;
        this.yd = ySpeed;
        this.zd = zSpeed;

        this.lifetime = MAX_AGE;
        this.quadSize *= SIZE_SCALE;
        this.alpha = 1.0F;

        this.rCol = 1.0F;
        this.gCol = 0.92F;
        this.bCol = 0.92F;

        this.hasPhysics = true;
        this.gravity = 0.60F;

        this.pickSprite(spriteSet);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;

        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }

        this.move(this.xd, this.yd, this.zd);

        if (this.onGround && !this.wasOnGround) {
            if (this.bounceCount < MAX_BOUNCES) {
                double bounceStrength = this.bounceCount == 0 ? 0.78D : 0.46D;
                double minimumKick = this.bounceCount == 0 ? 0.070D : 0.035D;
                this.yd = Math.max(minimumKick, -this.yd * bounceStrength);
                this.xd *= this.bounceCount == 0 ? 0.72D : 0.48D;
                this.zd *= this.bounceCount == 0 ? 0.72D : 0.48D;
                this.bounceCount++;
            } else {
                // After two bounces, stop instead of jittering/bouncing forever.
                this.xd = 0.0D;
                this.yd = 0.0D;
                this.zd = 0.0D;
            }
        }

        if (!(this.onGround && this.bounceCount >= MAX_BOUNCES)) {
            this.yd -= 0.04D * (double) this.gravity;
        }

        // Manual air damping; this mapping set does not expose the vanilla particle drag field.
        this.xd *= 0.92D;
        this.yd *= 0.92D;
        this.zd *= 0.92D;
        this.wasOnGround = this.onGround;

        if (this.age > FADE_START_AGE) {
            float progress = (float) (this.age - FADE_START_AGE) / (float) (this.lifetime - FADE_START_AGE);
            this.alpha = Math.max(0.0F, 1.0F - progress);
        } else {
            this.alpha = 1.0F;
        }
    }

    @Override
    public IParticleRenderType getRenderType() {
        return IParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Factory implements IParticleFactory<BasicParticleType> {
        private final IAnimatedSprite spriteSet;

        public Factory(IAnimatedSprite spriteSet) {
            this.spriteSet = spriteSet;
        }

        @Nullable
        @Override
        public Particle createParticle(BasicParticleType type, ClientWorld world,
                                       double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            LaserSparkParticle particle = new LaserSparkParticle(world, x, y, z, xSpeed, ySpeed, zSpeed, this.spriteSet);
            particle.pickSprite(this.spriteSet);
            return particle;
        }
    }
}
