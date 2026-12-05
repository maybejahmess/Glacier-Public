package net.portalmod.mixin.glacier;

import net.glacier.util.CubeDropperConfiguration;
import net.glacier.util.CubeDropperStateHelper;
import net.glacier.util.AperturePropsPowerCompatibility;
import net.glacier.util.CubeLockdown;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.portalmod.common.entities.TestElementEntity;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.antline.indicator.IndicatorInfo;
import net.portalmod.common.sorted.cubedropper.CubeDropperBlock;
import net.portalmod.common.sorted.cubedropper.CubeDropperTileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Extends PortalMod's two-UUID bookkeeping to any positive NBT-configured batch size. */
@Mixin(value = CubeDropperTileEntity.class, remap = false)
public abstract class CubeDropperMultiOutputMixin {
    @Unique private static final String glacier$uuidListNbt = "GlacierDropperEntityUUIDs";
    @Unique private static final String glacier$selectionCursorNbt = "GlacierDropperSelectionCursor";
    @Unique private static final String glacier$pendingBatchNbt = "GlacierDropperPendingBatchSpawns";
    @Unique private static final String glacier$stepReleasedNbt = "GlacierDropperStepReleased";
    @Unique private static final String glacier$blockedResumeNbt = "GlacierDropperBlockedBatchResume";
    @Unique private static final String glacier$waitAllReplacementOpenNbt = "GlacierDropperWaitAllReplacementOpen";
    @Unique private static final String glacier$waitAllIndicatorBatchActiveNbt = "GlacierDropperWaitAllIndicatorBatchActive";
    @Unique private static final String glacier$buttonFullBatchActiveNbt = "GlacierDropperButtonFullBatchActive";
    @Unique private static final String glacier$lastRedstonePowerNbt = "GlacierDropperLastRedstonePower";
    @Unique private static final String glacier$selectionSlotEntityNbt = "GlacierDropperSelectionSlot";
    @Unique private static final int glacier$initialSpawnDelay = 6;
    @Unique private static final int glacier$spawnInterval = 6;
    @Unique private static final int glacier$exitGraceTicks = 10;

    @Shadow public List<UUID> entityUUIDs;
    @Shadow public int openTicks;
    @Shadow public boolean wasActive;
    @Shadow public CompoundNBT entityNBT;
    @Shadow public abstract void addEntity();
    @Shadow public abstract void openDropper(CubeDropperBlock dropperBlock);
    @Shadow public abstract void closeDropper(CubeDropperBlock dropperBlock);

    @Unique
    private static IndicatorInfo glacier$readAllIndicators(CubeDropperTileEntity dropper,
                                                            BlockState state, World world) {
        List<BlockPos> positions = dropper.getIndicatorPositions(state, world, dropper.getBlockPos());
        return AperturePropsPowerCompatibility.fold(dropper.checkIndicators(state, world,
                dropper.getBlockPos()), world, positions, state, dropper.getBlockPos());
    }

    @Unique private int glacier$pendingBatchSpawns;
    @Unique private long glacier$nextBatchSpawnGameTime;
    @Unique private long glacier$lastBatchSpawnGameTime;
    @Unique private boolean glacier$replacementOpen;
    /** Ordered Cube Selection cursor used for the next native addEntity() call. */
    @Unique private int glacier$selectionCursor;
    @Unique private CompoundNBT glacier$selectionRootTemplate;
    @Unique private CompoundNBT glacier$activeSpawnTemplate;
    @Unique private int glacier$selectionSpawnUuidCount;
    /** Selection position assigned to the addEntity call currently in progress. */
    @Unique private int glacier$activeSpawnSelectionSlot = -1;
    /** Number of initial WAIT-UNTIL-ALL-BROKEN outputs already issued in the current batch. */
    @Unique private int glacier$stepBatchReleased;
    /** Automatic/no-indicator batches pause closed while the outlet is occupied, then resume when clear. */
    @Unique private boolean glacier$blockedBatchResume;
    /** True only while an indicator-triggered WAIT-UNTIL-ALL-BROKEN activation is replacing an already-deployed slot. */
    @Unique private boolean glacier$waitAllReplacementOpen;
    /** True while a WAIT-UNTIL-ALL-BROKEN antline pulse is actively deploying its complete reset batch. */
    @Unique private boolean glacier$waitAllIndicatorBatchActive;
    /** One antline/button edge restarts every ordinal, even in replace-each-broken mode. */
    @Unique private boolean glacier$buttonFullBatchActive;
    @Unique private boolean glacier$lastDirectRedstonePower;
    @Unique private boolean glacier$forceResetPulse;

    /** Old WAIT batch cubes currently playing their fizzle animation. */
    @Unique private final List<UUID> glacier$waitResetFizzlingUuids = new ArrayList<>();

    @Unique
    private boolean glacier$canReleaseIndicatorStep(CubeDropperTileEntity self) {
        int desired = CubeDropperConfiguration.getOutputCount(self);
        int released = CubeDropperConfiguration.countReleasedEntities(self);
        if (CubeDropperConfiguration.respawnsIndividually(self)
                && CubeDropperConfiguration.getOutputCount(self) <= 1) {
            /* Single-output controls keep PortalMod's native one-cube behavior. */
            if (released >= desired && !this.glacier$selectedOutputsAreIdentical()) return false;
            return desired > 0;
        }

        // WAIT-UNTIL-ALL-BROKEN uses an antline edge as a full-batch RESET pulse.
        return desired > 0;
    }


    /** Detect a vanilla button/lever touching any part of the 2x2 dropper footprint. */
    @Unique
    private boolean glacier$hasDirectRedstonePower(CubeDropperTileEntity self) {
        World world = self == null ? null : self.getLevel();
        if (world == null) return false;
        BlockPos main = self.getBlockPos();
        for (int y = -1; y <= 1; y++) {
            for (int x = 0; x <= 1; x++) {
                for (int z = 0; z <= 1; z++) {
                    BlockPos target = main.offset(x, y, z);
                    if (world.getBlockState(target).getBlock() instanceof CubeDropperBlock
                            && world.hasNeighborSignal(target)) return true;
                }
            }
        }
        return world.hasNeighborSignal(main);
    }

    /** True only when every selected drop position represents the same configured cube. */
    @Unique
    private boolean glacier$selectedOutputsAreIdentical() {
        List<String> selected = CubeDropperConfiguration.readSelectionList(this.entityNBT);
        if (selected.size() <= 1) return true;

        String firstId = selected.get(0);
        CompoundNBT firstHammer = this.glacier$normalizedSlotOption(
                CubeDropperConfiguration.findCubeOption(this.entityNBT, 0, firstId),
                CubeDropperConfiguration.OPTION_ENTITY_ID_NBT);
        CompoundNBT firstIcePick = this.glacier$normalizedSlotOption(
                CubeDropperConfiguration.findIcePickOption(this.entityNBT, 0, firstId),
                CubeDropperConfiguration.ICE_PICK_ENTITY_ID_NBT);

        for (int slot = 1; slot < selected.size(); slot++) {
            String id = selected.get(slot);
            if (!firstId.equals(id)) return false;
            CompoundNBT hammer = this.glacier$normalizedSlotOption(
                    CubeDropperConfiguration.findCubeOption(this.entityNBT, slot, id),
                    CubeDropperConfiguration.OPTION_ENTITY_ID_NBT);
            CompoundNBT icePick = this.glacier$normalizedSlotOption(
                    CubeDropperConfiguration.findIcePickOption(this.entityNBT, slot, id),
                    CubeDropperConfiguration.ICE_PICK_ENTITY_ID_NBT);
            if (!firstHammer.equals(hammer) || !firstIcePick.equals(icePick)) return false;
        }
        return true;
    }

    @Unique
    private CompoundNBT glacier$normalizedSlotOption(CompoundNBT option, String entityIdKey) {
        CompoundNBT normalized = option == null ? new CompoundNBT() : option.copy();
        normalized.remove(entityIdKey);
        normalized.remove(CubeDropperConfiguration.SELECTION_SLOT_NBT);
        return normalized;
    }

    /**
     * An indicator-controlled WAIT batch is level-driven for the entire time the doors are open.
     * Do not key this off the transient glacier$waitAllIndicatorBatchActive flag: if that flag is
     * cleared by a close/reopen or other bookkeeping path, a multi-output batch can stop after
     * output #1 even though the toggle indicator is still ON.
     */
    @Unique
    private boolean glacier$isLiveWaitIndicatorBatch(CubeDropperTileEntity self, IndicatorInfo indicatorInfo) {
        if (self == null || this.openTicks <= 0) return false;
        // A button is an edge, not a continuously powered antline. Once a full batch
        // begins, its remaining output ordinals belong to this transaction even after
        // the indicator goes LOW (or checkIndicators stops reporting the button).
        if (this.glacier$buttonFullBatchActive && this.glacier$pendingBatchSpawns > 0) return true;
        return indicatorInfo != null && indicatorInfo.hasIndicators
                && indicatorInfo.allIndicatorsActivated
                && !CubeDropperConfiguration.respawnsIndividually(self);
    }

    /**
     * Spawn one exact output ordinal from the configured batch script.  Quantities are output
     * ordinals, not unique entity types: two Storage Cubes are two outputs even though both map
     * to the same Cube Selection slot/entity id.
     */
    @Unique
    private boolean glacier$spawnWaitOutput(CubeDropperTileEntity self, int outputOrdinal) {
        if (!(self.getLevel() instanceof ServerWorld) || this.entityNBT == null) return false;
        List<String> selected = CubeDropperConfiguration.readSelectionList(this.entityNBT);
        if (!selected.isEmpty()) {
            this.glacier$selectionCursor = CubeDropperConfiguration.selectionSlotForOutputIndex(
                    this.entityNBT, Math.max(0, outputOrdinal));
        }
        int before = this.entityUUIDs == null ? 0 : this.entityUUIDs.size();
        this.addEntity();
        int after = this.entityUUIDs == null ? 0 : this.entityUUIDs.size();
        return after > before;
    }

    /** In mixed Replace-each-broken mode, determine which Cube Selection position is under its expected live quota. */
    @Unique
    private int glacier$findMissingSelectionSlot(CubeDropperTileEntity self) {
        List<String> selected = CubeDropperConfiguration.readSelectionList(this.entityNBT);
        int selectionSize = Math.max(1, selected.size());
        int desired = CubeDropperConfiguration.getOutputCount(self);
        int[] expected = new int[selectionSize];
        int[] releasedBySlot = new int[selectionSize];
        List<Integer> configuredCounts = CubeDropperConfiguration.readSelectionCounts(this.entityNBT, selectionSize);
        for (int slot = 0; slot < selectionSize; slot++) {
            expected[slot] = slot < configuredCounts.size() ? Math.max(1, configuredCounts.get(slot)) : 1;
        }

        if (self.getLevel() instanceof ServerWorld && this.entityUUIDs != null) {
            ServerWorld server = (ServerWorld)self.getLevel();
            int trackedCount = this.entityUUIDs.size();
            for (int i = 0; i < trackedCount; i++) {
                UUID uuid = this.entityUUIDs.get(i);
                Entity entity = uuid == null ? null : server.getEntity(uuid);
                if (entity == null || !entity.isAlive() || CubeDropperStateHelper.isInsideDropper(entity)) continue;
                int slot;
                CompoundNBT persistent = entity.getPersistentData();
                if (persistent.contains(glacier$selectionSlotEntityNbt, 3)) {
                    slot = Math.floorMod(persistent.getInt(glacier$selectionSlotEntityNbt), selectionSize);
                } else if (selectionSize == 1) {
                    slot = 0;
                } else {
                    // Best-effort migration for outputs spawned before added explicit slot markers.
                    slot = Math.floorMod(this.glacier$selectionCursor - (trackedCount - i), selectionSize);
                }
                releasedBySlot[slot]++;
            }
        }

        // Follow configured drop order when more than one variant is missing at once.
        for (int output = 0; output < desired; output++) {
            int slot = CubeDropperConfiguration.selectionSlotForOutputIndex(this.entityNBT, output);
            if (releasedBySlot[slot] < expected[slot]) return slot;
        }
        return -1;
    }

    /** Remove hidden stocked entities without fizzling released cubes outside the dropper. */
    @Unique
    private boolean glacier$removeStockedReserve(CubeDropperTileEntity self) {
        if (!(self.getLevel() instanceof ServerWorld) || this.entityUUIDs == null) return false;
        ServerWorld server = (ServerWorld)self.getLevel();
        List<UUID> remove = new ArrayList<>();
        for (UUID uuid : new ArrayList<>(this.entityUUIDs)) {
            Entity entity = uuid == null ? null : server.getEntity(uuid);
            if (entity == null) {
                remove.add(uuid);
                continue;
            }
            if (!CubeDropperStateHelper.isInsideDropper(entity)) continue;
            entity.remove();
            remove.add(uuid);
        }
        if (remove.isEmpty()) return false;
        this.entityUUIDs.removeAll(remove);
        self.setChanged();
        return true;
    }

    /** Returns the Cube Selection position represented by the cube currently stocked in the chamber. */
    @Unique
    private int glacier$getStockedSelectionSlot(CubeDropperTileEntity self) {
        List<String> selected = CubeDropperConfiguration.readSelectionList(this.entityNBT);
        int selectionSize = Math.max(1, selected.size());
        if (self.getLevel() instanceof ServerWorld && this.entityUUIDs != null) {
            ServerWorld server = (ServerWorld)self.getLevel();
            for (int i = this.entityUUIDs.size() - 1; i >= 0; i--) {
                UUID uuid = this.entityUUIDs.get(i);
                Entity entity = uuid == null ? null : server.getEntity(uuid);
                if (entity == null || !entity.isAlive() || !CubeDropperStateHelper.isInsideDropper(entity)) continue;
                CompoundNBT persistent = entity.getPersistentData();
                if (persistent.contains(glacier$selectionSlotEntityNbt, 3)) {
                    return Math.floorMod(persistent.getInt(glacier$selectionSlotEntityNbt), selectionSize);
                }
                break;
            }
        }
        // And-older stocked cubes have no marker.
        return Math.floorMod(this.glacier$selectionCursor - 1, selectionSize);
    }

    /** Generalises PortalMod's native fizzleFirstCube() rule to mixed Cube Selection batches. */
    @Unique
    private boolean glacier$fizzleReleasedSelectionSlot(CubeDropperTileEntity self, int targetSlot) {
        if (!(self.getLevel() instanceof ServerWorld) || this.entityUUIDs == null || targetSlot < 0) return false;
        ServerWorld server = (ServerWorld)self.getLevel();
        List<String> selected = CubeDropperConfiguration.readSelectionList(this.entityNBT);
        int selectionSize = Math.max(1, selected.size());
        List<UUID> stale = new ArrayList<>();
        int trackedCount = this.entityUUIDs.size();

        for (int i = 0; i < trackedCount; i++) {
            UUID uuid = this.entityUUIDs.get(i);
            Entity entity = uuid == null ? null : server.getEntity(uuid);
            if (entity == null) {
                stale.add(uuid);
                continue;
            }
            if (!entity.isAlive() || CubeDropperStateHelper.isInsideDropper(entity)) continue;

            CompoundNBT persistent = entity.getPersistentData();
            int slot;
            if (persistent.contains(glacier$selectionSlotEntityNbt, 3)) {
                slot = Math.floorMod(persistent.getInt(glacier$selectionSlotEntityNbt), selectionSize);
            } else if (selected.isEmpty()) {
                slot = 0;
            } else {
                // Best-effort migration.
                slot = Math.floorMod(this.glacier$selectionCursor - (trackedCount - i), selectionSize);
            }
            if (slot != targetSlot) continue;

            if (entity instanceof TestElementEntity) ((TestElementEntity)entity).startFizzling();
            else entity.remove();
            this.entityUUIDs.remove(uuid);
            this.entityUUIDs.removeAll(stale);
            self.setChanged();
            return true;
        }

        if (!stale.isEmpty()) {
            this.entityUUIDs.removeAll(stale);
            self.setChanged();
        }
        return false;
    }

    /** WAIT + antline is a full batch reset. */
    @Unique
    private void glacier$clearWaitAllIndicatorBatch(CubeDropperTileEntity self) {
        if (!(self.getLevel() instanceof ServerWorld) || this.entityUUIDs == null) return;
        ServerWorld server = (ServerWorld)self.getLevel();
        for (UUID uuid : new ArrayList<>(this.entityUUIDs)) {
            Entity entity = uuid == null ? null : server.getEntity(uuid);
            if (entity == null) continue;
            if (CubeDropperStateHelper.isInsideDropper(entity)) {
                // Hidden/queued chamber entities must disappear immediately before selection #1 is rebuilt.
                entity.remove();
            } else if (entity instanceof TestElementEntity) {
                /* WAIT reset is concurrent: the old batch remains visible for PortalMod's normal fizzle animation while the fresh ordered batch starts immediately. */
                if (entity instanceof Cube) CubeLockdown.setCollisionDisabled(entity, true);
                ((TestElementEntity)entity).startFizzling();
            } else if (entity.isAlive()) {
                entity.remove();
            }
        }
        this.entityUUIDs.clear();
        self.setChanged();
    }

    /** WAIT reset pulses must not let the batch they are actively fizzling block their own restart. */
    @Unique
    private boolean glacier$isWaitResetBlockedByOtherCube(CubeDropperTileEntity self, List<UUID> oldBatchUuids) {
        World level = self == null ? null : self.getLevel();
        if (!(level instanceof ServerWorld)) return false;
        BlockPos main = self.getBlockPos();
        AxisAlignedBB outputSlab = new AxisAlignedBB(
                main.getX(), main.getY() - 2.0D, main.getZ(),
                main.getX() + 2.0D, main.getY() - 1.0D, main.getZ() + 2.0D
        );
        return !level.getEntitiesOfClass(Cube.class, outputSlab, cube ->
                cube != null
                        && cube.isAlive()
                        && !CubeDropperStateHelper.isInsideDropper(cube)
                        && (oldBatchUuids == null || !oldBatchUuids.contains(cube.getUUID()))
        ).isEmpty();
    }

    @Inject(method = "openDropper", at = @At("HEAD"), cancellable = true, require = 1)
    private void glacier$openConfiguredBatch(CubeDropperBlock dropperBlock, CallbackInfo ci) {
        CubeDropperTileEntity self = (CubeDropperTileEntity)(Object)this;
        World level = self.getLevel();
        if (!(level instanceof ServerWorld)) return;

        BlockState state = self.getBlockState();
        IndicatorInfo indicatorInfo = glacier$readAllIndicators(self, state, level);
        boolean directPowered = this.glacier$hasDirectRedstonePower(self);
        boolean directPulse = (directPowered && !this.glacier$lastDirectRedstonePower)
                || this.glacier$forceResetPulse;
        boolean indicatorStepped = indicatorInfo.hasIndicators || directPulse;

        // Never let a button falling LOW cause the native open path to discard a
        // latched ordered batch while outputs remain to be issued.
        if (this.glacier$buttonFullBatchActive && this.glacier$pendingBatchSpawns > 0) {
            ci.cancel();
            return;
        }

        /*
         * Indicator-controlled Replace-each-broken remains edge driven.
         * WAIT-UNTIL-ALL-BROKEN is level driven after a completed batch: if the indicator is
         * still ON, the next full batch starts as soon as every released cube from the prior
         * batch is actually gone.  Native PortalMod deliberately calls openDropper again when
         * only the stocked reserve remains; the old Glacier wasActive gate incorrectly cancelled
         * that restart forever.
         */
        if (indicatorStepped) {
            boolean active = directPulse || indicatorInfo.allIndicatorsActivated;
            if (directPulse) this.glacier$lastDirectRedstonePower = directPowered;
            int desired = CubeDropperConfiguration.getOutputCount(self);
            boolean individual = CubeDropperConfiguration.respawnsIndividually(self);
            boolean waitAllCompletedRestart = !individual
                    && this.wasActive
                    && this.glacier$stepBatchReleased >= desired
                    && CubeDropperConfiguration.countReleasedEntities(self) == 0
                    && CubeDropperConfiguration.countStockedEntities(self) > 0;

            if (!active || (this.wasActive && !waitAllCompletedRestart && !directPulse)) {
                ci.cancel();
                return;
            }
            if (!this.glacier$canReleaseIndicatorStep(self)) {
                ci.cancel();
                return;
            }

            if (!individual || desired > 1) {
                // A button/indicator pulse is a COMPLETE ordered reset for every
                // configured output ordinal, including duplicates within one slot.
                // Ordinary automatic replace-each-broken without a button stays unchanged.
                // Both modes must complete after a momentary button releases. If this
                // were only `individual`, Wait Until All Broken would stall after #1
                // as soon as the button went low, recreating the reported bug.
                this.glacier$buttonFullBatchActive = true;
                /* WAIT + antline is a COMPLETE batch reset pulse. */
                List<UUID> oldBatchUuids = this.entityUUIDs == null
                        ? new ArrayList<>() : new ArrayList<>(this.entityUUIDs);
                this.glacier$waitResetFizzlingUuids.clear();
                this.glacier$waitResetFizzlingUuids.addAll(oldBatchUuids);
                this.glacier$clearWaitAllIndicatorBatch(self);
                this.glacier$pendingBatchSpawns = 0;
                this.glacier$nextBatchSpawnGameTime = 0L;
                this.glacier$lastBatchSpawnGameTime = 0L;
                this.glacier$replacementOpen = false;
                this.glacier$blockedBatchResume = false;
                this.glacier$waitAllReplacementOpen = false;
                this.glacier$waitAllIndicatorBatchActive = false;
                this.glacier$stepBatchReleased = 0;
                this.glacier$selectionCursor = 0;

                // The old batch has already been reset. An external cube blocking
                // the outlet must pause this pulse, not discard every outstanding
                // configured output. Keep the doors and scheduled ordinals live.
                if (this.glacier$isWaitResetBlockedByOtherCube(self, oldBatchUuids)) {
                    dropperBlock.setOpen(true, state, level, self.getBlockPos());
                    this.openTicks = 1;
                    this.glacier$stepBatchReleased = 0;
                    this.glacier$pendingBatchSpawns = desired;
                    this.glacier$waitAllIndicatorBatchActive = true;
                    this.glacier$nextBatchSpawnGameTime = level.getGameTime() + 2L;
                    this.glacier$lastBatchSpawnGameTime = level.getGameTime();
                    self.setChanged();
                    ci.cancel();
                    return;
                }

                // Build a fresh #1 reserve for this reset pulse.
                if (this.entityNBT == null || desired <= 0) {
                    this.glacier$buttonFullBatchActive = false;
                    this.glacier$waitResetFizzlingUuids.clear();
                    ci.cancel();
                    return;
                }
                boolean firstSpawned = this.glacier$spawnWaitOutput(self, 0);
                int stocked = CubeDropperConfiguration.countStockedEntities(self);
                if (!firstSpawned || stocked <= 0) {
                    // Initial entity creation can fail briefly while the chute or
                    // chunk is settling. Retry ordinal #1 on subsequent ticks.
                    dropperBlock.setOpen(true, state, level, self.getBlockPos());
                    this.openTicks = 1;
                    this.glacier$stepBatchReleased = 0;
                    this.glacier$pendingBatchSpawns = desired;
                    this.glacier$waitAllIndicatorBatchActive = true;
                    this.glacier$nextBatchSpawnGameTime = level.getGameTime() + 2L;
                    this.glacier$lastBatchSpawnGameTime = level.getGameTime();
                    self.setChanged();
                    ci.cancel();
                    return;
                }

                dropperBlock.setOpen(true, state, level, self.getBlockPos());
                this.openTicks = 1;
                CubeDropperStateHelper.releaseTrackedStockedEntities(self);
                this.glacier$stepBatchReleased = 1;
                this.glacier$pendingBatchSpawns = Math.max(0, desired - 1);
                this.glacier$waitAllIndicatorBatchActive = true;
                long now = level.getGameTime();
                this.glacier$nextBatchSpawnGameTime = now + glacier$initialSpawnDelay;
                this.glacier$lastBatchSpawnGameTime = now;
                CubeDropperConfiguration.activatePendingChannels(self);
                CubeDropperConfiguration.ejectOpenChamberEntities(self);
                self.setChanged();
                ci.cancel();
                return;
            }

            this.glacier$buttonFullBatchActive = false;
            if (CubeDropperConfiguration.isOutputSpaceBlockedByCube(self)) {
                ci.cancel();
                return;
            }

            int stocked = CubeDropperConfiguration.countStockedEntities(self);
            if (stocked <= 0) {
                // Nothing stocked means this edge has nothing to release.
                ci.cancel();
                return;
            }

            int releasedBeforeOpen = CubeDropperConfiguration.countReleasedEntities(self);
            if (releasedBeforeOpen >= desired) {
                // Replace-each-broken keeps PortalMod's one-slot replacement behavior.
                int stockedSelectionSlot = this.glacier$getStockedSelectionSlot(self);
                this.glacier$fizzleReleasedSelectionSlot(self, stockedSelectionSlot);
            }

            dropperBlock.setOpen(true, state, level, self.getBlockPos());
            this.openTicks = 1;
            CubeDropperStateHelper.releaseTrackedStockedEntities(self);
            this.glacier$pendingBatchSpawns = 0;
            this.glacier$blockedBatchResume = false;
            this.glacier$replacementOpen = false;
            this.glacier$waitAllIndicatorBatchActive = false;
            long now = level.getGameTime();
            this.glacier$nextBatchSpawnGameTime = 0L;
            this.glacier$lastBatchSpawnGameTime = now;
            CubeDropperConfiguration.activatePendingChannels(self);
            CubeDropperConfiguration.ejectOpenChamberEntities(self);
            self.setChanged();
            ci.cancel();
            return;
        }

        /* No-indicator automatic deployment. */
        boolean resumingBlockedBatch = this.glacier$blockedBatchResume;
        boolean individual = CubeDropperConfiguration.respawnsIndividually(self);
        int desired = CubeDropperConfiguration.getOutputCount(self);
        int released = CubeDropperConfiguration.countReleasedEntities(self);
        int stocked = CubeDropperConfiguration.countStockedEntities(self);
        int selectionSize = CubeDropperConfiguration.readSelectionList(this.entityNBT).size();

        if (!individual) {
            this.glacier$stepBatchReleased = Math.max(0, Math.min(this.glacier$stepBatchReleased, desired));

            // A completed WAIT batch may start a brand-new automatic deployment only after every released cube from the prior batch is actually gone.
            if (!resumingBlockedBatch && this.glacier$stepBatchReleased >= desired) {
                if (released > 0) {
                    ci.cancel();
                    return;
                }
                this.glacier$stepBatchReleased = 0;
                this.glacier$selectionCursor = 0;
                if (stocked > 0 && this.glacier$getStockedSelectionSlot(self) != 0) {
                    this.glacier$removeStockedReserve(self);
                    stocked = 0;
                }
                if (stocked == 0 && this.entityNBT != null) {
                    this.addEntity();
                    stocked = CubeDropperConfiguration.countStockedEntities(self);
                }
            }

            // During the initial script the reserve itself is main: output ordinal N always uses selection N mod selectionSize.
            if (this.glacier$stepBatchReleased < desired && selectionSize > 0) {
                int expectedSlot = CubeDropperConfiguration.selectionSlotForOutputIndex(
                        this.entityNBT, this.glacier$stepBatchReleased);
                if (stocked > 0 && this.glacier$getStockedSelectionSlot(self) != expectedSlot) {
                    this.glacier$removeStockedReserve(self);
                    stocked = 0;
                }
                if (stocked == 0) {
                    this.glacier$selectionCursor = expectedSlot;
                    this.addEntity();
                    stocked = CubeDropperConfiguration.countStockedEntities(self);
                }
            }
        } else if (!resumingBlockedBatch && !this.glacier$replacementOpen && !this.wasActive) {
            CubeDropperConfiguration.fizzleReleasedEntities(self);
            released = CubeDropperConfiguration.countReleasedEntities(self);
            stocked = CubeDropperConfiguration.countStockedEntities(self);
        }

        if (CubeDropperConfiguration.isOutputSpaceBlockedByCube(self)) {
            this.glacier$blockedBatchResume = true;
            self.setChanged();
            ci.cancel();
            return;
        }

        if (stocked <= 0) {
            ci.cancel();
            return;
        }

        if (individual && selectionSize > 0 && !resumingBlockedBatch) {
            // Individual-respawn automatic behavior keeps its existing live-count semantics.
            this.glacier$selectionCursor = stocked > 0
                    ? CubeDropperConfiguration.selectionSlotForOutputIndex(this.entityNBT, 1) : 0;
        }

        dropperBlock.setOpen(true, state, level, self.getBlockPos());
        this.openTicks = 1;
        CubeDropperStateHelper.releaseTrackedStockedEntities(self);
        if (!individual) {
            // The stocked reserve becomes the next issued output the instant this automatic opening starts.
            if (this.glacier$stepBatchReleased < desired) this.glacier$stepBatchReleased++;
            this.glacier$pendingBatchSpawns = Math.max(0, desired - this.glacier$stepBatchReleased);
        } else {
            int missing = Math.max(0, desired - released);
            this.glacier$pendingBatchSpawns = Math.max(0, missing - Math.min(1, stocked));
        }
        long now = level.getGameTime();
        this.glacier$nextBatchSpawnGameTime = now + glacier$initialSpawnDelay;
        this.glacier$lastBatchSpawnGameTime = now;
        this.glacier$replacementOpen = false;
        this.glacier$blockedBatchResume = false;

        CubeDropperConfiguration.activatePendingChannels(self);
        CubeDropperConfiguration.ejectOpenChamberEntities(self);
        self.setChanged();
        ci.cancel();
    }

    /** Native PortalMod closes after a fixed 20 open ticks. */
    @Inject(
            method = {"tick()V", "func_73660_a()V"},
            at = @At("HEAD"),
            require = 1,
            remap = false
    )
    private void glacier$extendOpenWindowForPendingBatch(CallbackInfo ci) {
        if (this.openTicks > 0 && this.glacier$pendingBatchSpawns > 0 && this.openTicks >= 19) {
            this.openTicks = 18;
        }
    }

    @Inject(
            method = {"tick()V", "func_73660_a()V"},
            at = @At("TAIL"),
            require = 1,
            remap = false
    )
    private void glacier$releaseConfiguredBatchOverTime(CallbackInfo ci) {
        CubeDropperTileEntity self = (CubeDropperTileEntity)(Object)this;
        if (!(self.getLevel() instanceof ServerWorld)) return;

        BlockState state = self.getBlockState();
        if (!(state.getBlock() instanceof CubeDropperBlock)) return;
        CubeDropperBlock dropperBlock = (CubeDropperBlock)state.getBlock();
        IndicatorInfo indicatorInfo = glacier$readAllIndicators(self, state, self.getLevel());
        boolean indicatorStepped = indicatorInfo.hasIndicators;

        boolean redstonePower = this.glacier$hasDirectRedstonePower(self);
        boolean risingRedstoneEdge = redstonePower && !this.glacier$lastDirectRedstonePower;
        this.glacier$lastDirectRedstonePower = redstonePower;
        if (risingRedstoneEdge && CubeDropperConfiguration.getOutputCount(self) > 1
                && !(this.glacier$buttonFullBatchActive && this.glacier$pendingBatchSpawns > 0)) {
            // The native tile doesn't necessarily invoke openDropper() for a vanilla
            // button attached to a non-main multiblock face. Drive the exact same
            // full-batch path once, without requiring a sustained signal.
            this.glacier$forceResetPulse = true;
            try { this.openDropper(dropperBlock); }
            finally { this.glacier$forceResetPulse = false; }
            return;
        }

        /* Closed reserve policy: normal/wait-all droppers keep PortalMod's usual one stocked reserve. */
        if (this.openTicks == 0 && this.entityNBT != null) {
            boolean individual = CubeDropperConfiguration.respawnsIndividually(self);
            boolean identicalOutputs = this.glacier$selectedOutputsAreIdentical();
            int desired = CubeDropperConfiguration.getOutputCount(self);
            int released = CubeDropperConfiguration.countReleasedEntities(self);
            int stocked = CubeDropperConfiguration.countStockedEntities(self);
            boolean fullMixedIndividual = individual && !identicalOutputs && released >= desired;

            if (!individual) {
                int selectionSize = CubeDropperConfiguration.readSelectionList(this.entityNBT).size();
                // Never infer initial WAIT progress from how many cubes are still alive.
                int initialProgress = Math.max(0, Math.min(this.glacier$stepBatchReleased, desired));
                this.glacier$stepBatchReleased = initialProgress;
                if (initialProgress < desired && selectionSize > 0) {
                    // WAIT initial deployment has an main next slot.
                    int expectedReserveSlot = CubeDropperConfiguration.selectionSlotForOutputIndex(
                            this.entityNBT, initialProgress);
                    if (stocked > 0 && this.glacier$getStockedSelectionSlot(self) != expectedReserveSlot) {
                        this.glacier$removeStockedReserve(self);
                        stocked = 0;
                    }
                    if (stocked == 0) this.glacier$selectionCursor = expectedReserveSlot;
                }
            }

            if (fullMixedIndividual) {
                // Also cleans up a style reserve when an existing world is upgraded to this rule.
                if (stocked > 0) this.glacier$removeStockedReserve(self);
            } else if (individual && !identicalOutputs) {
                int missingSlot = this.glacier$findMissingSelectionSlot(self);
                if (missingSlot >= 0) {
                    // If native closeDropper stocked the normal next-in-cycle cube while several variants were missing at once.
                    if (stocked > 0 && this.glacier$getStockedSelectionSlot(self) != missingSlot) {
                        this.glacier$removeStockedReserve(self);
                        stocked = 0;
                    }
                    if (stocked == 0) {
                        this.glacier$selectionCursor = missingSlot;
                        int before = this.entityUUIDs == null ? 0 : this.entityUUIDs.size();
                        this.addEntity();
                        int after = this.entityUUIDs == null ? 0 : this.entityUUIDs.size();
                        if (after > before) self.setChanged();
                    }
                }
            } else if (stocked == 0) {
                int before = this.entityUUIDs == null ? 0 : this.entityUUIDs.size();
                this.addEntity();
                int after = this.entityUUIDs == null ? 0 : this.entityUUIDs.size();
                if (after > before) self.setChanged();
            }
        }

        /*
         * Runtime invariant for indicator-controlled WAIT mode: while the toggle/indicator remains
         * ON and the doors are open, pending outputs are derived from the configured output count
         * and the number actually issued.  This prevents duplicate quantities (A,A or A x2) from
         * collapsing to the one native stocked cube when transient bookkeeping was lost.
         */
        if (this.glacier$isLiveWaitIndicatorBatch(self, indicatorInfo)) {
            int desired = CubeDropperConfiguration.getOutputCount(self);
            this.glacier$stepBatchReleased = Math.max(0, Math.min(this.glacier$stepBatchReleased, desired));
            this.glacier$pendingBatchSpawns = Math.max(0, desired - this.glacier$stepBatchReleased);
            if (this.glacier$pendingBatchSpawns > 0 && this.glacier$nextBatchSpawnGameTime <= 0L) {
                long now = self.getLevel().getGameTime();
                this.glacier$nextBatchSpawnGameTime = now + glacier$initialSpawnDelay;
            }
            this.glacier$waitAllIndicatorBatchActive = true;
        }

        /* Automatic/no-indicator batches also close when physically blocked. */
        if (this.openTicks == 0 && this.glacier$buttonFullBatchActive
                && this.glacier$pendingBatchSpawns > 0) {
            // Save/reload or a forced door-close must not discard a button's pending
            // quantities. Resume after the outlet becomes physically clear.
            if (!CubeDropperConfiguration.isAutomaticOutputSpaceBlockedByCube(
                    self, this.glacier$waitResetFizzlingUuids, true)) {
                dropperBlock.setOpen(true, state, self.getLevel(), self.getBlockPos());
                this.openTicks = 1;
                self.setChanged();
            }
            return;
        }
        if (this.openTicks == 0 && this.glacier$blockedBatchResume && !indicatorStepped
                && !CubeDropperConfiguration.isAutomaticOutputSpaceBlockedByCube(self, null, true)) {
            this.glacier$replacementOpen = true;
            this.openDropper(dropperBlock);
            return;
        }

        if (this.openTicks > 0) {
            if (this.openTicks > 21) this.openTicks = 21;
            CubeDropperConfiguration.ejectOpenChamberEntities(self);

            boolean waitIndicatorBatch = this.glacier$isLiveWaitIndicatorBatch(self, indicatorInfo);
            List<UUID> waitResetIgnore = waitIndicatorBatch ? this.glacier$waitResetFizzlingUuids : null;
            boolean outputBlocked = (indicatorStepped && !waitIndicatorBatch)
                    ? CubeDropperConfiguration.isOutputSpaceBlockedByCube(self)
                    : CubeDropperConfiguration.isAutomaticOutputSpaceBlockedByCube(
                            self, waitResetIgnore, this.glacier$pendingBatchSpawns > 0);
            boolean cubeStillClearingDropper = CubeDropperConfiguration.isCubeStillClearingDropper(self, waitResetIgnore);
            if (outputBlocked) {
                // Physical jams PAUSE a latched button sequence; they may not erase
                // ordinals #2..N merely because a momentary button is no longer ON.
                // Never force a cube into the obstructed chute.
                if (this.glacier$buttonFullBatchActive && this.glacier$pendingBatchSpawns > 0) {
                    this.glacier$nextBatchSpawnGameTime = self.getLevel().getGameTime() + 2L;
                    self.setChanged();
                    return;
                }
                this.glacier$blockedBatchResume = !indicatorStepped && this.glacier$pendingBatchSpawns > 0;
                // WAIT batches started by an antline pulse never queue/resume after a blockage.
                if (waitIndicatorBatch) {
                    this.glacier$pendingBatchSpawns = 0;
                    this.glacier$buttonFullBatchActive = false;
                    this.glacier$waitAllIndicatorBatchActive = false;
                    this.glacier$waitResetFizzlingUuids.clear();
                }
                this.closeDropper(dropperBlock);
                self.setChanged();
                return;
            }

            long now = self.getLevel().getGameTime();
            if ((!indicatorStepped || waitIndicatorBatch) && this.glacier$pendingBatchSpawns > 0
                    && now >= this.glacier$nextBatchSpawnGameTime) {
                if (outputBlocked || cubeStillClearingDropper) {
                    // Wait for the previous cube's complete hitbox to clear the chamber.
                    this.glacier$nextBatchSpawnGameTime = now + 2L;
                } else {
                    boolean individual = CubeDropperConfiguration.respawnsIndividually(self)
                            && !this.glacier$buttonFullBatchActive;
                    if (individual) {
                        /* Replace-each-broken can owe several variants at once. */
                        int missingSlot = this.glacier$findMissingSelectionSlot(self);
                        if (missingSlot < 0) {
                            this.glacier$pendingBatchSpawns = 0;
                            self.setChanged();
                            return;
                        }
                        this.glacier$selectionCursor = missingSlot;
                    }

                    int before = this.entityUUIDs == null ? 0 : this.entityUUIDs.size();
                    boolean spawnedWaitOutput = !individual
                            && this.glacier$spawnWaitOutput(self, this.glacier$stepBatchReleased);
                    if (individual) this.addEntity();
                    int after = this.entityUUIDs == null ? 0 : this.entityUUIDs.size();
                    if (spawnedWaitOutput || after > before) {
                        if (!individual) {
                            int desired = CubeDropperConfiguration.getOutputCount(self);
                            if (this.glacier$stepBatchReleased < desired) this.glacier$stepBatchReleased++;
                            this.glacier$pendingBatchSpawns = Math.max(0, desired - this.glacier$stepBatchReleased);
                        } else {
                            int desired = CubeDropperConfiguration.getOutputCount(self);
                            int releasedNow = CubeDropperConfiguration.countReleasedEntities(self);
                            int stockedNow = CubeDropperConfiguration.countStockedEntities(self);
                            this.glacier$pendingBatchSpawns = Math.max(0, desired - releasedNow - stockedNow);
                        }
                        this.glacier$lastBatchSpawnGameTime = now;
                        this.glacier$nextBatchSpawnGameTime = now + glacier$spawnInterval;
                        CubeDropperConfiguration.activatePendingChannels(self);
                        CubeDropperConfiguration.ejectOpenChamberEntities(self);
                    } else {
                        this.glacier$nextBatchSpawnGameTime = now + 2L;
                    }
                }
                self.setChanged();
            }
            return;
        }

        // Closed indicator-controlled droppers do not auto-release individual replacements.
        // WAIT batches are handled above while open and by openDropper() when the previous full batch is gone.
        if (indicatorStepped || !CubeDropperConfiguration.respawnsIndividually(self) || self.entityNBT == null) return;

        int desired = CubeDropperConfiguration.getOutputCount(self);
        int released = CubeDropperConfiguration.countReleasedEntities(self);
        int stocked = CubeDropperConfiguration.countStockedEntities(self);
        if (released < desired && stocked > 0) {
            this.glacier$replacementOpen = true;
            this.openDropper(dropperBlock);
        }
    }

    /** Temporarily swaps PortalMod's single entityNBT template to the next ordered Cube Selection entry. */
    @Inject(method = "addEntity", at = @At("HEAD"), require = 1)
    private void glacier$selectOrderedCubeTemplate(CallbackInfo ci) {
        this.glacier$selectionRootTemplate = null;
        this.glacier$activeSpawnTemplate = null;
        this.glacier$activeSpawnSelectionSlot = -1;
        this.glacier$selectionSpawnUuidCount = this.entityUUIDs == null ? 0 : this.entityUUIDs.size();
        if (this.entityNBT == null) return;

        List<String> selected = CubeDropperConfiguration.readSelectionList(this.entityNBT);
        CubeDropperTileEntity self = (CubeDropperTileEntity)(Object)this;
        int desired = CubeDropperConfiguration.getOutputCount(self);
        boolean waitInitialDeployment = (!CubeDropperConfiguration.respawnsIndividually(self)
                || this.glacier$buttonFullBatchActive)
                && this.glacier$stepBatchReleased < desired
                && !selected.isEmpty();

        if (waitInitialDeployment) {
            // WAIT's initial deployment is an immutable output script.
            this.glacier$selectionCursor = CubeDropperConfiguration.selectionSlotForOutputIndex(
                    this.entityNBT, this.glacier$stepBatchReleased);
        } else if (this.openTicks == 0 && (this.entityUUIDs == null || this.entityUUIDs.isEmpty())) {
            this.glacier$selectionCursor = 0;
            this.glacier$blockedBatchResume = false;
        }
        this.glacier$activeSpawnSelectionSlot = selected.isEmpty()
                ? 0 : Math.floorMod(this.glacier$selectionCursor, selected.size());
        if (selected.isEmpty()) return;

        this.glacier$selectionRootTemplate = this.entityNBT;
        this.glacier$activeSpawnTemplate = CubeDropperConfiguration.buildSelectionSpawnTemplate(
                this.entityNBT, this.glacier$selectionCursor);
        if (this.glacier$activeSpawnTemplate != null) this.entityNBT = this.glacier$activeSpawnTemplate;
    }

    /** Restore the persistent root template after PortalMod spawns the selected cube. */
    @Inject(method = "addEntity", at = @At("RETURN"), require = 1)
    private void glacier$restoreSpawnedTemplateBehavior(CallbackInfo ci) {
        CubeDropperTileEntity self = (CubeDropperTileEntity)(Object)this;
        CompoundNBT behaviorTemplate = this.glacier$activeSpawnTemplate != null
                ? this.glacier$activeSpawnTemplate : this.entityNBT;
        CubeDropperConfiguration.reassertSpawnedTemplateBehavior(self, behaviorTemplate);

        boolean spawned = this.entityUUIDs != null
                && this.entityUUIDs.size() > this.glacier$selectionSpawnUuidCount;
        if (spawned && this.glacier$activeSpawnSelectionSlot >= 0
                && self.getLevel() instanceof ServerWorld && !this.entityUUIDs.isEmpty()) {
            UUID uuid = this.entityUUIDs.get(this.entityUUIDs.size() - 1);
            Entity spawnedEntity = ((ServerWorld)self.getLevel()).getEntity(uuid);
            if (spawnedEntity != null) {
                spawnedEntity.getPersistentData().putInt(
                        glacier$selectionSlotEntityNbt, this.glacier$activeSpawnSelectionSlot);
                // Closed addEntity() calls create the one hidden reserve.
                if (this.openTicks == 0) CubeDropperStateHelper.markStocked(spawnedEntity, self);
                else CubeDropperStateHelper.markReleased(spawnedEntity);
            }
        }
        if (this.glacier$selectionRootTemplate != null) {
            this.entityNBT = this.glacier$selectionRootTemplate;
            int selectionSize = CubeDropperConfiguration.readSelectionList(this.entityNBT).size();
            if (spawned && selectionSize > 0) {
                this.glacier$selectionCursor = (this.glacier$selectionCursor + 1) % selectionSize;
            }
        }
        this.glacier$selectionRootTemplate = null;
        this.glacier$activeSpawnTemplate = null;
        this.glacier$activeSpawnSelectionSlot = -1;
    }

    /** Before native closeDropper() stocks its next cube, retarget mixed per-slot respawn to a real missing variant. */
    @Unique
    private void glacier$prepareMixedIndividualReserve(CubeDropperTileEntity self) {
        if (this.glacier$buttonFullBatchActive
                || !CubeDropperConfiguration.respawnsIndividually(self)
                || this.glacier$selectedOutputsAreIdentical()) return;
        int released = CubeDropperConfiguration.countReleasedEntities(self);
        int desired = CubeDropperConfiguration.getOutputCount(self);
        if (released >= desired) return; // Full mixed batches close empty; RETURN removes native reserve.
        int missingSlot = this.glacier$findMissingSelectionSlot(self);
        if (missingSlot >= 0) this.glacier$selectionCursor = missingSlot;
    }

    /** Keep automatic batches open normally, but never close until the released cube's complete bounding box has cleared the chamber. */
    @Inject(method = "closeDropper", at = @At("HEAD"), cancellable = true, require = 1)
    private void glacier$holdDoorForWholeBatch(CubeDropperBlock dropperBlock, CallbackInfo ci) {
        CubeDropperTileEntity self = (CubeDropperTileEntity)(Object)this;
        if (!(self.getLevel() instanceof ServerWorld) || this.openTicks <= 0) return;

        CubeDropperConfiguration.ejectOpenChamberEntities(self);
        IndicatorInfo indicatorInfo = glacier$readAllIndicators(self, self.getBlockState(), self.getLevel());
        boolean indicatorStepped = indicatorInfo.hasIndicators;
        boolean waitIndicatorBatch = this.glacier$isLiveWaitIndicatorBatch(self, indicatorInfo);
        if (this.glacier$buttonFullBatchActive && this.glacier$pendingBatchSpawns > 0) {
            // Native closeDropper would clear the latch in its RETURN hook. Keep
            // the doors open (including during a jam) until every ordinal is issued.
            ci.cancel();
            return;
        }
        if (waitIndicatorBatch) {
            int desired = CubeDropperConfiguration.getOutputCount(self);
            this.glacier$stepBatchReleased = Math.max(0, Math.min(this.glacier$stepBatchReleased, desired));
            this.glacier$pendingBatchSpawns = Math.max(0, desired - this.glacier$stepBatchReleased);
        }
        boolean waitingForSpawn = this.glacier$pendingBatchSpawns > 0;
        List<UUID> waitResetIgnore = waitIndicatorBatch ? this.glacier$waitResetFizzlingUuids : null;
        boolean cubeStillClearingDropper = CubeDropperConfiguration.isCubeStillClearingDropper(self, waitResetIgnore);
        boolean trackedCubeStillExiting = CubeDropperConfiguration.isTrackedCubeStillExitingDropper(self, waitResetIgnore);
        boolean inExitGrace = self.getLevel().getGameTime()
                < this.glacier$lastBatchSpawnGameTime + glacier$exitGraceTicks;
        boolean outputSpaceBlocked = (indicatorStepped && !waitIndicatorBatch)
                ? CubeDropperConfiguration.isOutputSpaceBlockedByCube(self)
                : CubeDropperConfiguration.isAutomaticOutputSpaceBlockedByCube(
                        self, waitResetIgnore, waitingForSpawn);

        // A genuine cube obstruction immediately below the doors is a hard physical pause and takes priority over the normal chamber-clear hold.
        if (outputSpaceBlocked) {
            this.glacier$blockedBatchResume = !indicatorStepped && waitingForSpawn;
            if (waitIndicatorBatch) {
                // Hard jam: abort this pulse rather than spawning into the obstruction.
                this.glacier$pendingBatchSpawns = 0;
                this.glacier$buttonFullBatchActive = false;
                this.glacier$waitAllIndicatorBatchActive = false;
                this.glacier$waitResetFizzlingUuids.clear();
            }
            if (indicatorStepped && !CubeDropperConfiguration.respawnsIndividually(self)) {
                int desired = CubeDropperConfiguration.getOutputCount(self);
                int selectionSize = CubeDropperConfiguration.readSelectionList(this.entityNBT).size();
                if (!this.glacier$waitAllReplacementOpen && selectionSize > 0) {
                    // During strict initial deployment, force the reserve to the exact next drop position.
                    this.glacier$selectionCursor = this.glacier$stepBatchReleased >= desired
                            ? 0 : CubeDropperConfiguration.selectionSlotForOutputIndex(
                                    this.entityNBT, this.glacier$stepBatchReleased);
                }
            }
            this.glacier$prepareMixedIndividualReserve(self);
            return;
        }

        // Normal transit still gets the safety rule: do not close while ANY part of a cube's actual hitbox is inside/intersecting the chamber.
        if (cubeStillClearingDropper || trackedCubeStillExiting) {
            ci.cancel();
            return;
        }

        if (waitIndicatorBatch && waitingForSpawn) {
            // A WAIT reset pulse deploys the entire configured batch under one opening.
            ci.cancel();
            return;
        }

        if (indicatorStepped) {
            // Replace-each-broken still uses one antline edge per cube.
            if (inExitGrace) {
                ci.cancel();
                return;
            }
            if (!CubeDropperConfiguration.respawnsIndividually(self)) {
                int desired = CubeDropperConfiguration.getOutputCount(self);
                int selectionSize = CubeDropperConfiguration.readSelectionList(this.entityNBT).size();
                if (!this.glacier$waitAllReplacementOpen && selectionSize > 0) {
                    // Strict initial sequence: after output N, preload N+1.
                    this.glacier$selectionCursor = this.glacier$stepBatchReleased >= desired
                            ? 0 : CubeDropperConfiguration.selectionSlotForOutputIndex(
                                    this.entityNBT, this.glacier$stepBatchReleased);
                }
            }
            this.glacier$prepareMixedIndividualReserve(self);
            return;
        }

        if (waitingForSpawn || inExitGrace) {
            ci.cancel();
            return;
        }

        if (CubeDropperConfiguration.respawnsIndividually(self)) {
            this.glacier$prepareMixedIndividualReserve(self);
        } else {
            // A completed automatic WAIT-UNTIL-ALL-BROKEN batch pre-stocks selection #1 for its next full cycle.
            this.glacier$selectionCursor = 0;
        }
    }

    @Inject(method = "closeDropper", at = @At("RETURN"), require = 1)
    private void glacier$finishConfiguredBatch(CubeDropperBlock dropperBlock, CallbackInfo ci) {
        CubeDropperTileEntity self = (CubeDropperTileEntity)(Object)this;

        /* Native closeDropper() always calls addEntity(). */
        if (self.getLevel() instanceof ServerWorld && this.entityNBT != null
                && CubeDropperConfiguration.respawnsIndividually(self)
                && !this.glacier$selectedOutputsAreIdentical()
                && CubeDropperConfiguration.countReleasedEntities(self) >= CubeDropperConfiguration.getOutputCount(self)) {
            this.glacier$removeStockedReserve(self);
        }

        this.glacier$pendingBatchSpawns = 0;
        this.glacier$nextBatchSpawnGameTime = 0L;
        this.glacier$lastBatchSpawnGameTime = 0L;
        this.glacier$replacementOpen = false;
        this.glacier$waitAllReplacementOpen = false;
        this.glacier$waitAllIndicatorBatchActive = false;
        this.glacier$buttonFullBatchActive = false;
        this.glacier$waitResetFizzlingUuids.clear();
        // Glacier$blockedBatchResume survives a physical-pause close.
    }

    /** A deliberate remove-all operation (changing the configured Cube Selection, clearing a dropper. */
    @Inject(method = "removeAllEntities", at = @At("HEAD"), require = 1)
    private void glacier$resetOrderedDeploymentOnRemoveAll(CallbackInfo ci) {
        this.glacier$pendingBatchSpawns = 0;
        this.glacier$nextBatchSpawnGameTime = 0L;
        this.glacier$lastBatchSpawnGameTime = 0L;
        this.glacier$replacementOpen = false;
        this.glacier$selectionCursor = 0;
        this.glacier$stepBatchReleased = 0;
        this.glacier$blockedBatchResume = false;
        this.glacier$waitAllReplacementOpen = false;
        this.glacier$waitAllIndicatorBatchActive = false;
        this.glacier$buttonFullBatchActive = false;
        this.glacier$waitResetFizzlingUuids.clear();
    }

    @Inject(method = "resetDropper", at = @At("HEAD"), cancellable = true, require = 1)
    private void glacier$resetWholeReleasedBatch(CallbackInfo ci) {
        CubeDropperTileEntity self = (CubeDropperTileEntity)(Object)this;
        if (self.getLevel() instanceof ServerWorld) {
            IndicatorInfo resetIndicators = glacier$readAllIndicators(self, self.getBlockState(), self.getLevel());
            if (CubeDropperConfiguration.getOutputCount(self) > 1
                    && (this.glacier$hasDirectRedstonePower(self)
                    || this.glacier$forceResetPulse
                    || (resetIndicators.hasIndicators && resetIndicators.allIndicatorsActivated))
                    && self.getBlockState().getBlock() instanceof CubeDropperBlock) {
                // A direct button may call native resetDropper() rather than
                // openDropper(). Do not cancel it after fizzling one cube: route
                // the whole pulse through the ordered N-output scheduler.
                this.glacier$forceResetPulse = true;
                try { this.openDropper((CubeDropperBlock)self.getBlockState().getBlock()); }
                finally { this.glacier$forceResetPulse = false; }
                ci.cancel();
                return;
            }
            this.glacier$pendingBatchSpawns = 0;
            this.glacier$nextBatchSpawnGameTime = 0L;
            this.glacier$lastBatchSpawnGameTime = 0L;
            this.glacier$replacementOpen = false;
            this.glacier$stepBatchReleased = 0;
            this.glacier$blockedBatchResume = false;
            this.glacier$waitAllReplacementOpen = false;
            this.glacier$waitAllIndicatorBatchActive = false;
            this.glacier$buttonFullBatchActive = false;
            this.glacier$waitResetFizzlingUuids.clear();
            CubeDropperConfiguration.fizzleReleasedEntities(self);
            ci.cancel();
        }
    }

    @Inject(
            method = {
                    "save(Lnet/minecraft/nbt/CompoundNBT;)Lnet/minecraft/nbt/CompoundNBT;",
                    "func_189515_b(Lnet/minecraft/nbt/CompoundNBT;)Lnet/minecraft/nbt/CompoundNBT;"
            },
            at = @At("RETURN"),
            require = 1,
            remap = false
    )
    private void glacier$saveAllTrackedCubeUuids(CompoundNBT nbt,
                                                  CallbackInfoReturnable<CompoundNBT> cir) {
        ListNBT list = new ListNBT();
        if (this.entityUUIDs != null) {
            for (UUID uuid : this.entityUUIDs) {
                if (uuid == null) continue;
                CompoundNBT entry = new CompoundNBT();
                entry.putUUID("Id", uuid);
                list.add(entry);
            }
        }
        CompoundNBT out = cir.getReturnValue();
        out.put(glacier$uuidListNbt, list);
        out.putInt(glacier$selectionCursorNbt, this.glacier$selectionCursor);
        out.putInt(glacier$pendingBatchNbt, this.glacier$pendingBatchSpawns);
        out.putInt(glacier$stepReleasedNbt, this.glacier$stepBatchReleased);
        // Removed queued antline inputs entirely.
        out.remove("GlacierDropperPendingStep");
        out.putBoolean(glacier$blockedResumeNbt, this.glacier$blockedBatchResume);
        out.putBoolean(glacier$waitAllReplacementOpenNbt, this.glacier$waitAllReplacementOpen);
        out.putBoolean(glacier$waitAllIndicatorBatchActiveNbt, this.glacier$waitAllIndicatorBatchActive);
        out.putBoolean(glacier$buttonFullBatchActiveNbt, this.glacier$buttonFullBatchActive);
        out.putBoolean(glacier$lastRedstonePowerNbt, this.glacier$lastDirectRedstonePower);
    }

    @Inject(
            method = {
                    "load(Lnet/minecraft/block/BlockState;Lnet/minecraft/nbt/CompoundNBT;)V",
                    "func_230337_a_(Lnet/minecraft/block/BlockState;Lnet/minecraft/nbt/CompoundNBT;)V"
            },
            at = @At("RETURN"),
            require = 1,
            remap = false
    )
    private void glacier$loadAllTrackedCubeUuids(BlockState state, CompoundNBT nbt, CallbackInfo ci) {
        if (!nbt.contains(glacier$uuidListNbt, 9)) return;
        ListNBT list = nbt.getList(glacier$uuidListNbt, 10);
        List<UUID> restored = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundNBT entry = list.getCompound(i);
            if (entry.hasUUID("Id")) restored.add(entry.getUUID("Id"));
        }
        this.entityUUIDs.clear();
        this.entityUUIDs.addAll(restored);

        int selectionSize = CubeDropperConfiguration.readSelectionList(this.entityNBT).size();
        if (nbt.contains(glacier$selectionCursorNbt)) {
            this.glacier$selectionCursor = selectionSize <= 0 ? 0
                    : Math.floorMod(nbt.getInt(glacier$selectionCursorNbt), selectionSize);
        } else if (selectionSize > 0) {
            this.glacier$selectionCursor = this.openTicks > 0
                    ? CubeDropperConfiguration.selectionSlotForOutputIndex(this.entityNBT, this.entityUUIDs.size())
                    : (this.entityUUIDs.isEmpty() ? 0
                    : CubeDropperConfiguration.selectionSlotForOutputIndex(this.entityNBT, 1));
        } else {
            this.glacier$selectionCursor = 0;
        }
        this.glacier$stepBatchReleased = Math.max(0, nbt.getInt(glacier$stepReleasedNbt));
        this.glacier$blockedBatchResume = nbt.getBoolean(glacier$blockedResumeNbt);
        this.glacier$waitAllReplacementOpen = nbt.getBoolean(glacier$waitAllReplacementOpenNbt);
        this.glacier$waitAllIndicatorBatchActive = nbt.getBoolean(glacier$waitAllIndicatorBatchActiveNbt);
        this.glacier$buttonFullBatchActive = nbt.getBoolean(glacier$buttonFullBatchActiveNbt);
        this.glacier$lastDirectRedstonePower = nbt.getBoolean(glacier$lastRedstonePowerNbt);

        CubeDropperTileEntity self = (CubeDropperTileEntity)(Object)this;
        if (this.openTicks > 0) {
            int desired = CubeDropperConfiguration.getOutputCount(self);
            if (!CubeDropperConfiguration.respawnsIndividually(self)
                    || this.glacier$buttonFullBatchActive) {
                // Full-button and WAIT pending output count is always reconstructed from the main issued script, never from how many cubes survived a save/reload.
                if (this.glacier$stepBatchReleased <= 0 && nbt.contains(glacier$pendingBatchNbt)) {
                    int oldPending = Math.max(0, Math.min(desired, nbt.getInt(glacier$pendingBatchNbt)));
                    if (oldPending < desired) this.glacier$stepBatchReleased = desired - oldPending;
                }
                this.glacier$stepBatchReleased = Math.max(0, Math.min(this.glacier$stepBatchReleased, desired));
                this.glacier$pendingBatchSpawns = Math.max(0, desired - this.glacier$stepBatchReleased);
            } else if (nbt.contains(glacier$pendingBatchNbt)) {
                this.glacier$pendingBatchSpawns = Math.max(0, nbt.getInt(glacier$pendingBatchNbt));
            } else {
                int released = CubeDropperConfiguration.countReleasedEntities(self);
                int stocked = CubeDropperConfiguration.countStockedEntities(self);
                int missing = Math.max(0, desired - released);
                this.glacier$pendingBatchSpawns = Math.max(0, missing - Math.min(1, stocked));
            }
            long now = self.getLevel() == null ? 0L : self.getLevel().getGameTime();
            this.glacier$nextBatchSpawnGameTime = now + glacier$initialSpawnDelay;
            this.glacier$lastBatchSpawnGameTime = now;
        } else {
            this.glacier$pendingBatchSpawns = 0;
            this.glacier$nextBatchSpawnGameTime = 0L;
            this.glacier$lastBatchSpawnGameTime = 0L;
            this.glacier$waitAllIndicatorBatchActive = false;
        }
        this.glacier$replacementOpen = false;
    }
}
