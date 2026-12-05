package net.portalmod.mixin.glacier;

import net.glacier.portal.TriShotPortalRuntime;
import net.minecraft.command.CommandSource;
import net.minecraft.util.text.TranslationTextComponent;
import net.portalmod.common.commands.PortalCommand;
import net.portalmod.common.sorted.portal.PortalEnd;
import net.portalmod.common.sorted.portal.PortalEntity;
import net.portalmod.common.sorted.portal.PortalManager;
import net.portalmod.common.sorted.portal.PortalPair;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

/** Makes `/portal close <root>` mean all three ends for a registered Tri-Shot root. */
@Mixin(value = PortalCommand.class, remap = false)
public abstract class TriShotPortalCommandCloseMixin {
    @Inject(
            method = "closePortal(Lnet/minecraft/command/CommandSource;Ljava/util/UUID;Lnet/portalmod/common/sorted/portal/PortalEnd;)I",
            at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void glacier$closeWholeTriShot(CommandSource source, UUID root, PortalEnd end,
                                                   CallbackInfoReturnable<Integer> cir) {
        if (end != PortalEnd.NONE || !TriShotPortalRuntime.isRegisteredRoot(root)) return;

        PortalManager manager = PortalManager.getInstance();
        PortalPair pair = manager.getPair(root);
        PortalEntity tertiary = manager.get(TriShotPortalRuntime.companionUuid(root), PortalEnd.PRIMARY);

        boolean found = false;
        if (pair != null) {
            if (pair.has(PortalEnd.PRIMARY)) {
                pair.get(PortalEnd.PRIMARY).remove();
                found = true;
            }
            if (pair.has(PortalEnd.SECONDARY)) {
                pair.get(PortalEnd.SECONDARY).remove();
                found = true;
            }
        }
        if (tertiary != null && tertiary.isAlive()) {
            tertiary.remove();
            found = true;
        }

        if (!found) {
            // Preserve PortalMod's native "No such portals" failure path.
            return;
        }

        source.sendSuccess(new TranslationTextComponent("commands.portalmod.portal.close.double.success"), true);
        cir.setReturnValue(1);
    }
}
