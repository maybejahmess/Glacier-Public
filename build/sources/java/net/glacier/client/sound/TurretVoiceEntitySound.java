package net.glacier.client.sound;

import net.minecraft.client.audio.TickableSound;
import net.minecraft.entity.Entity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Client-side, entity-following one-shot turret voice sound. */
@OnlyIn(Dist.CLIENT)
public class TurretVoiceEntitySound extends TickableSound {
    private final Entity entity;
    private final int maxAgeTicks;
    private int age;

    public TurretVoiceEntitySound(Entity entity, SoundEvent sound, int durationTicks) {
        super(sound, SoundCategory.HOSTILE);
        this.entity = entity;
        this.maxAgeTicks = Math.max(1, durationTicks + 5);
        this.looping = false;
        this.delay = 0;
        this.volume = 0.35F;
        this.pitch = 1.0F;
        this.updatePosition();
    }

    @Override
    public void tick() {
        if (this.entity == null || !this.entity.isAlive() || this.entity.removed || this.age++ > this.maxAgeTicks) {
            this.stop();
            return;
        }
        this.updatePosition();
    }

    public void stopNow() {
        this.stop();
    }

    private void updatePosition() {
        if (this.entity == null) return;
        this.x = this.entity.getX();
        this.y = this.entity.getY() + this.entity.getBbHeight() * 0.5D;
        this.z = this.entity.getZ();
    }
}
