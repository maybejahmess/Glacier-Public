package net.portalmod.mixin.glacier;

import net.glacier.item.TriShotPortalGun;
import net.glacier.portal.TriShotPortalRuntime;
import net.glacier.util.PortalGunHammerConfiguration;
import net.minecraft.item.ItemStack;
import net.portalmod.common.sorted.portal.PortalEnd;
import net.portalmod.common.sorted.portal.PortalEntity;
import net.portalmod.common.sorted.portal.PortalManager;
import net.portalmod.common.sorted.portalgun.PortalGun;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.UUID;

/** Ensures PortalMod's normal gun fizzle also removes the Tri-Shot companion portal. */
@Mixin(value = PortalGun.class, remap = false)
public abstract class TriShotPortalGunFizzleMixin {
    @Inject(method = "fizzleGunItem", at = @At("RETURN"), cancellable = true, remap = false)
    private static void glacier$fizzleTertiary(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!(stack.getItem() instanceof TriShotPortalGun)) {
            return;
        }

        Optional<UUID> root = PortalGun.getUUID(stack);
        if (!root.isPresent()) {
            return;
        }

        if (!PortalGunHammerConfiguration.isShotAllowed(stack, PortalGunHammerConfiguration.TERTIARY)) {
            return;
        }

        UUID tertiaryUuid = TriShotPortalRuntime.companionUuid(root.get());
        PortalManager manager = PortalManager.getInstance();
        manager.clearScheduledPlacements(tertiaryUuid);
        PortalEntity tertiary = manager.get(tertiaryUuid, PortalEnd.PRIMARY);
        if (tertiary != null) {
            manager.scheduleRemoval(tertiary);
            stack.getOrCreateTag().putInt("LastPortal", 0);
            cir.setReturnValue(true);
        }
    }
}
