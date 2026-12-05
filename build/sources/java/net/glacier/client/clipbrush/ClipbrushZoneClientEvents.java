package net.glacier.client.clipbrush;

import net.glacier.Glacier;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneSelectionClient;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneConfiguration;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneManager;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneTileEntity;
import net.glacier.init.ItemInit;
import net.glacier.network.ClipbrushNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.portalmod.common.items.WrenchItem;
import java.util.Random;
import java.util.Set;
import java.util.HashSet;

/** Client-side live targeting/confirmation for Trigger-style Clipbrush boundaries. */
@Mod.EventBusSubscriber(modid = Glacier.MODID, value = Dist.CLIENT)
public final class ClipbrushZoneClientEvents {
    private static final Random FOG_RANDOM = new Random();
    private static long fogPulseKey = Long.MIN_VALUE;
    private static double fogPulseFrom = 1.0D;
    private static double fogPulseTo = 1.0D;
    private static long fogPulseStartNanos;
    private static long fogPulseDurationNanos = 1L;
    private static World fogTransitionWorld;
    private static ClipbrushZoneManager.FogSettings retainedFog;
    private static final Set<Long> occupiedFogTriggers = new HashSet<>();
    private static ClipbrushZoneManager.FogSettings fogTransitionFog;
    private static double fogTransitionValue;
    private static double fogTransitionFrom;
    private static double fogTransitionTarget;
    private static long fogTransitionStartNanos;
    private static long fogTransitionDurationNanos = 1L;

    private ClipbrushZoneClientEvents() {}

    /** Never keep the previous ClientWorld reachable from static fog-transition state. */
    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld() == fogTransitionWorld) {
            resetFogTransition();
            resetFogPulse();
            retainedFog = null;
            occupiedFogTriggers.clear();
        }
    }

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;

        Minecraft mc = Minecraft.getInstance();
        PlayerEntity player = mc.player;
        World level = mc.level;
        boolean holdingHammer = player != null && (player.getMainHandItem().getItem() == ItemInit.HAMMER.get()
                || player.getOffhandItem().getItem() == ItemInit.HAMMER.get());
        if (player != null && !holdingHammer && ClipbrushZoneManager.isHammerCollisionBypassed(player)) {
            ClipbrushZoneManager.setHammerCollisionBypass(player, false);
            ClipbrushNetwork.CHANNEL.sendToServer(new ClipbrushNetwork.SetHammerCollisionBypassPacket(false));
        }
        if (level != null && mc.levelRenderer != null) {
            for (AxisAlignedBB dirty : ClipbrushZoneManager.drainLightingDirty(level)) {
                int minX = (int)Math.floor(dirty.minX) - 1;
                int minY = Math.max(0, (int)Math.floor(dirty.minY) - 1);
                int minZ = (int)Math.floor(dirty.minZ) - 1;
                int maxX = (int)Math.ceil(dirty.maxX) + 1;
                int maxY = Math.min(255, (int)Math.ceil(dirty.maxY) + 1);
                int maxZ = (int)Math.ceil(dirty.maxZ) + 1;
                mc.levelRenderer.setBlocksDirty(minX, minY, minZ, maxX, maxY, maxZ);
            }
        }
        if (player != null && level != null) ClipbrushZoneManager.applyClientForces(player);
        if (!ClipbrushZoneSelectionClient.isSelecting()) return;
        if (player == null || level == null || mc.gameMode == null) {
            ClipbrushZoneSelectionClient.stopSelecting();
            return;
        }

        boolean tool = ClipbrushZoneSelectionClient.isPassageSelecting()
                ? holdingHammer : (holdingHammer || WrenchItem.holdingWrench(player));
        if (!tool) {
            ClipbrushZoneSelectionClient.abort();
            return;
        }

        updateCandidate(mc, player, level, player.isShiftKeyDown());
    }


    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void mouseScroll(InputEvent.MouseScrollEvent event) {
        if (event == null || event.getScrollDelta() == 0.0D || !ClipbrushZoneSelectionClient.isPassageSelecting()) return;

        Minecraft mc = Minecraft.getInstance();
        PlayerEntity player = mc.player;
        if (player == null || !player.isShiftKeyDown()) return;

        boolean holdingHammer = player.getMainHandItem().getItem() == ItemInit.HAMMER.get()
                || player.getOffhandItem().getItem() == ItemInit.HAMMER.get();
        if (!holdingHammer) return;

        int direction = event.getScrollDelta() < 0.0D ? 1 : -1;
        ClipbrushZoneSelectionClient.PassageSnap before = ClipbrushZoneSelectionClient.passageSnap();
        ClipbrushZoneSelectionClient.PassageSnap after = ClipbrushZoneSelectionClient.changePassageSnap(direction);
        event.setCanceled(true);
        if (after != before) {
            player.displayClientMessage(new StringTextComponent("Entrance/Exit snap: " + after.label()), true);
        }
    }

    /** PortalMod's Wrench confirms Trigger selections from Item#use, which is the right-click-air path. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void rightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event == null) return;

        PlayerEntity player = event.getPlayer();
        if (player != null && player.level != null
                && !(player.level.getBlockEntity(event.getPos()) instanceof ClipbrushZoneTileEntity)) {
            Direction face = event.getFace();
            BlockPos pos = event.getPos();
            Vector3d blockSurface = Vector3d.atCenterOf(pos).add(
                    face.getStepX() * 0.501D, face.getStepY() * 0.501D, face.getStepZ() * 0.501D);
            if (tryToggleHammerCollision(player, event.getHand(), blockSurface)) {
                event.setCancellationResult(ActionResultType.SUCCESS);
                event.setCanceled(true);
                return;
            }
        }

        if (!ClipbrushZoneSelectionClient.isSelecting()) return;
        if (player == null || !player.level.isClientSide || event.getHand() == null) return;
        boolean passageHammer = ClipbrushZoneSelectionClient.isPassageSelecting()
                && player.getItemInHand(event.getHand()).getItem() == ItemInit.HAMMER.get();
        boolean boundaryWrench = !ClipbrushZoneSelectionClient.isPassageSelecting()
                && WrenchItem.usedWrench(player, event.getHand());
        if (!passageHammer && !boundaryWrench) return;

        Minecraft mc = Minecraft.getInstance();
        World level = mc.level;
        if (level == null || mc.gameMode == null || mc.player != player) return;

        boolean validCandidate = updateCandidate(mc, player, level, player.isShiftKeyDown());
        if (validCandidate) {
            WrenchItem.playUseSound(player, level, player.position());
            ClipbrushZoneSelectionClient.confirmSelection();
        }

        // Consume the block click so the clicked block cannot steal the same interaction after the Clipbrush corner has been committed.
        event.setCancellationResult(ActionResultType.SUCCESS);
        event.setCanceled(true);
    }


    /** Right-click-air reaches Item#use instead of RightClickBlock. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void rightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event == null) return;

        PlayerEntity player = event.getPlayer();
        if (tryToggleHammerCollision(player, event.getHand(), null)) {
            event.setCancellationResult(ActionResultType.SUCCESS);
            event.setCanceled(true);
            return;
        }

        if (!ClipbrushZoneSelectionClient.isSelecting()) return;
        if (player == null || !player.level.isClientSide || event.getHand() == null) return;
        boolean passageHammer = ClipbrushZoneSelectionClient.isPassageSelecting()
                && player.getItemInHand(event.getHand()).getItem() == ItemInit.HAMMER.get();
        boolean boundaryWrench = !ClipbrushZoneSelectionClient.isPassageSelecting()
                && WrenchItem.usedWrench(player, event.getHand());
        if (!passageHammer && !boundaryWrench) return;

        Minecraft mc = Minecraft.getInstance();
        World level = mc.level;
        if (level == null || mc.gameMode == null || mc.player != player) return;

        boolean validCandidate = updateCandidate(mc, player, level, player.isShiftKeyDown());
        if (validCandidate) {
            WrenchItem.playUseSound(player, level, player.position());
            ClipbrushZoneSelectionClient.confirmSelection();
        }
        event.setCancellationResult(ActionResultType.SUCCESS);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void smokeFogDensity(EntityViewRenderEvent.FogDensity event) {
        if (event == null || event.getInfo() == null || event.getInfo().getEntity() == null) return;
        World world = event.getInfo().getEntity().level;
        EffectiveFog state = effectiveFog(world, event.getInfo().getPosition());
        if (state == null) { resetFogPulse(); return; }

        ClipbrushZoneManager.FogSettings fog = state.fog;
        double pulse = fogPulse(fog);
        double distance01 = ClipbrushZoneConfiguration.clampPercent(fog.distance) / 100.0D;
        double strength01 = ClipbrushZoneConfiguration.clampPercent(fog.strength) / 100.0D;
        // Distance controls where the fog closes in. Strength controls how aggressively it obscures.
        // The underlying v261-v265 Visibility value is inverted into mapper-facing Strength so old maps keep the same look.
        double strengthScale = 0.18D + strength01 * 0.82D;
        double density = (0.002D + distance01 * 0.34D * strengthScale) * pulse * state.transition;
        event.setDensity(Math.max(0.0005F, (float)density));
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void smokeFogColor(EntityViewRenderEvent.FogColors event) {
        if (event == null || event.getInfo() == null || event.getInfo().getEntity() == null) return;
        World world = event.getInfo().getEntity().level;
        EffectiveFog state = effectiveFog(world, event.getInfo().getPosition());
        if (state == null) { resetFogPulse(); return; }

        ClipbrushZoneManager.FogSettings fog = state.fog;
        fogPulse(fog);
        float targetR = ((fog.color >> 16) & 0xFF) / 255.0F;
        float targetG = ((fog.color >> 8) & 0xFF) / 255.0F;
        float targetB = (fog.color & 0xFF) / 255.0F;
        float mix = (float)Math.max(0.0D, Math.min(1.0D, state.transition));
        if (mix >= 0.9999F) {
            // Full-strength fog keeps exact hex fidelity; only boundary transition is allowed to blend toward vanilla.
            event.setRed(targetR);
            event.setGreen(targetG);
            event.setBlue(targetB);
        } else {
            event.setRed(event.getRed() + (targetR - event.getRed()) * mix);
            event.setGreen(event.getGreen() + (targetG - event.getGreen()) * mix);
            event.setBlue(event.getBlue() + (targetB - event.getBlue()) * mix);
        }
    }

    private static EffectiveFog effectiveFog(World world, Vector3d point) {
        long now = System.nanoTime();
        if (fogTransitionWorld != world) {
            resetFogTransition();
            fogTransitionWorld = world;
            retainedFog = null;
            occupiedFogTriggers.clear();
        }
        // Trigger on entering a Keep/Clear field, not every render event. Camera fog
        // renders twice per frame (density/color), and those callbacks must not
        // repeatedly restart or clear an ongoing transition.
        Set<Long> active = new HashSet<>();
        boolean clearingHere = false;
        for (ClipbrushZoneManager.FogLatchRule rule : ClipbrushZoneManager.fogLatchRulesAt(world, point)) {
            active.add(rule.id);
            if (rule.mode == ClipbrushZoneConfiguration.BOUNDARY_CLEAR) clearingHere = true;
            if (!occupiedFogTriggers.contains(rule.id)) {
                if (rule.mode == ClipbrushZoneConfiguration.BOUNDARY_CLEAR) retainedFog = null;
                else if (rule.fog != null) retainedFog = rule.fog;
            }
        }
        occupiedFogTriggers.clear();
        occupiedFogTriggers.addAll(active);
        ClipbrushZoneManager.FogSettings current = clearingHere ? null
                : ClipbrushZoneManager.fogAt(world, point);
        if (current == null && !clearingHere) current = retainedFog;
        advanceFogTransition(now);

        if (current != null) {
            if (fogTransitionFog == null || fogTransitionFog.key != current.key) {
                fogTransitionFog = current;
                resetFogPulse();
                if (current.transition) {
                    fogTransitionValue = 0.0D;
                    beginFogTransition(1.0D, current.fadeInTime, now);
                } else {
                    setFogTransitionImmediate(1.0D);
                }
            } else {
                // Keep live-edited settings current without restarting an in-progress transition.
                fogTransitionFog = current;
                if (!current.transition) {
                    setFogTransitionImmediate(1.0D);
                } else if (fogTransitionTarget < 0.9999D) {
                    beginFogTransition(1.0D, current.fadeInTime, now);
                }
            }
            advanceFogTransition(now);
            return new EffectiveFog(current, current.transition ? fogTransitionValue : 1.0D);
        }

        if (fogTransitionFog == null) return null;
        if (!fogTransitionFog.transition) {
            resetFogTransition();
            return null;
        }
        if (fogTransitionTarget > 0.0001D) {
            beginFogTransition(0.0D, fogTransitionFog.fadeOutTime, now);
        }
        advanceFogTransition(now);
        if (fogTransitionValue <= 0.0001D && fogTransitionTarget <= 0.0001D) {
            resetFogTransition();
            resetFogPulse();
            return null;
        }
        return new EffectiveFog(fogTransitionFog, fogTransitionValue);
    }

    private static void beginFogTransition(double target, double seconds, long now) {
        advanceFogTransition(now);
        fogTransitionFrom = fogTransitionValue;
        fogTransitionTarget = Math.max(0.0D, Math.min(1.0D, target));
        fogTransitionStartNanos = now;
        fogTransitionDurationNanos = secondsToNanos(seconds);
    }

    private static void advanceFogTransition(long now) {
        if (fogTransitionStartNanos == 0L) return;
        double t = (double)(now - fogTransitionStartNanos) / (double)Math.max(1L, fogTransitionDurationNanos);
        if (t >= 1.0D) {
            fogTransitionValue = fogTransitionTarget;
            fogTransitionFrom = fogTransitionTarget;
            fogTransitionStartNanos = 0L;
            return;
        }
        t = Math.max(0.0D, Math.min(1.0D, t));
        double smooth = t * t * (3.0D - 2.0D * t);
        fogTransitionValue = fogTransitionFrom + (fogTransitionTarget - fogTransitionFrom) * smooth;
    }

    private static void setFogTransitionImmediate(double value) {
        fogTransitionValue = fogTransitionFrom = fogTransitionTarget = Math.max(0.0D, Math.min(1.0D, value));
        fogTransitionStartNanos = 0L;
        fogTransitionDurationNanos = 1L;
    }

    private static void resetFogTransition() {
        fogTransitionFog = null;
        fogTransitionValue = fogTransitionFrom = fogTransitionTarget = 0.0D;
        fogTransitionStartNanos = 0L;
        fogTransitionDurationNanos = 1L;
        fogTransitionWorld = null;
    }

    private static final class EffectiveFog {
        final ClipbrushZoneManager.FogSettings fog;
        final double transition;
        EffectiveFog(ClipbrushZoneManager.FogSettings fog, double transition) {
            this.fog = fog;
            this.transition = transition;
        }
    }

    private static double fogPulse(ClipbrushZoneManager.FogSettings fog) {
        if (fog == null || !fog.fade) { resetFogPulse(); return 1.0D; }
        double min = ClipbrushZoneConfiguration.clampPercent(Math.min(fog.fadeMin, fog.fadeMax)) / 100.0D;
        double max = ClipbrushZoneConfiguration.clampPercent(Math.max(fog.fadeMin, fog.fadeMax)) / 100.0D;
        long now = System.nanoTime();
        if (fogPulseKey != fog.key || fogPulseStartNanos == 0L) {
            fogPulseKey = fog.key;
            fogPulseFrom = max;
            fogPulseTo = randomRange(min, max);
            fogPulseStartNanos = now;
            fogPulseDurationNanos = secondsToNanos(randomRange(
                    Math.min(fog.speedMin, fog.speedMax), Math.max(fog.speedMin, fog.speedMax)));
        }
        double t = (double)(now - fogPulseStartNanos) / (double)Math.max(1L, fogPulseDurationNanos);
        if (t >= 1.0D) {
            fogPulseFrom = fogPulseTo;
            fogPulseTo = randomRange(min, max);
            fogPulseStartNanos = now;
            fogPulseDurationNanos = secondsToNanos(randomRange(
                    Math.min(fog.speedMin, fog.speedMax), Math.max(fog.speedMin, fog.speedMax)));
            t = 0.0D;
        }
        t = Math.max(0.0D, Math.min(1.0D, t));
        double smooth = t * t * (3.0D - 2.0D * t);
        return fogPulseFrom + (fogPulseTo - fogPulseFrom) * smooth;
    }

    private static double randomRange(double min, double max) {
        if (max <= min) return min;
        return min + FOG_RANDOM.nextDouble() * (max - min);
    }

    private static long secondsToNanos(double seconds) {
        return Math.max(100_000_000L, (long)(ClipbrushZoneConfiguration.clampFadeSpeed(seconds) * 1_000_000_000.0D));
    }

    private static void resetFogPulse() {
        fogPulseKey = Long.MIN_VALUE;
        fogPulseStartNanos = 0L;
        fogPulseFrom = fogPulseTo = 1.0D;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void hideUnderwaterAirBar(RenderGameOverlayEvent.Pre event) {
        if (event == null || event.getType() != RenderGameOverlayEvent.ElementType.AIR) return;
        PlayerEntity player = Minecraft.getInstance().player;
        if (ClipbrushZoneManager.isBreathableUnderwater(player)) event.setCanceled(true);
    }

    private static boolean tryToggleHammerCollision(PlayerEntity player, net.minecraft.util.Hand hand, Vector3d explicitEnd) {
        if (player == null || hand == null || !player.level.isClientSide || !player.isShiftKeyDown()
                || ClipbrushZoneSelectionClient.isSelecting()
                || player.getItemInHand(hand).getItem() != ItemInit.HAMMER.get()) return false;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != player || mc.level == null || mc.gameMode == null) return false;
        Vector3d from = player.getEyePosition(0.0F);
        Vector3d to = explicitEnd;
        if (to == null) {
            double reach = Math.max(mc.gameMode.getPickRange(), ClipbrushZoneSelectionClient.MAX_DISTANCE_FROM_BLOCK + 2.0F);
            to = from.add(player.getViewVector(0.0F).scale(reach));
        }
        if (ClipbrushZoneManager.editableBoundaryHit(mc.level, from, to) == null) return false;

        boolean bypass = !ClipbrushZoneManager.isHammerCollisionBypassed(player);
        ClipbrushZoneManager.setHammerCollisionBypass(player, bypass);
        ClipbrushNetwork.CHANNEL.sendToServer(new ClipbrushNetwork.SetHammerCollisionBypassPacket(bypass));
        player.displayClientMessage(new StringTextComponent(
                "Clipbrush collisions: " + (bypass ? "OFF" : "ON")), true);
        WrenchItem.playUseSound(player, mc.level, player.position());
        return true;
    }

    private static boolean updateCandidate(Minecraft mc, PlayerEntity player, World level, boolean quarterMode) {
        ClipbrushZoneTileEntity selected = ClipbrushZoneSelectionClient.selected();
        if (selected == null) {
            ClipbrushZoneSelectionClient.stopSelecting();
            return false;
        }

        // Passage editing targets a virtual boundary rather than a real block.
        float len = ClipbrushZoneSelectionClient.isPassageSelecting()
                ? Math.max(mc.gameMode.getPickRange(), ClipbrushZoneSelectionClient.MAX_DISTANCE_FROM_BLOCK + 2.0F)
                : mc.gameMode.getPickRange();
        Vector3d from = player.getEyePosition(0.0F);
        Vector3d to = from.add(player.getViewVector(0.0F).scale(len));
        BlockRayTraceResult hit = level.clip(new RayTraceContext(
                from, to, RayTraceContext.BlockMode.OUTLINE, RayTraceContext.FluidMode.NONE, player));

        if (ClipbrushZoneSelectionClient.isPassageSelecting()) {
            // Passage editing targets the virtual Clipbrush face itself.
            ClipbrushZoneManager.PassageSelectionHit passageHit = ClipbrushZoneManager.passageSelectionHit(
                    selected, ClipbrushZoneSelectionClient.boundaryIndex(), from, to);
            if (passageHit != null) {
                return ClipbrushZoneSelectionClient.updatePassageCandidate(
                        passageHit.face, passageHit.qx, passageHit.qy, passageHit.qz);
            }
            return false;
        }

        int[] q = QuarterBoundarySelectionUtil.getRelativeQuarterAnchor(
                level, hit, selected.getBlockPos(), quarterMode);
        ClipbrushZoneSelectionClient.updateSelectedQuarter(q[0], q[1], q[2]);
        return true;
    }
}
