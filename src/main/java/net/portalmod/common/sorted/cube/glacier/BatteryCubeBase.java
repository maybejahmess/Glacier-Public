
package net.portalmod.common.sorted.cube.glacier;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.block.BlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cubedropper.CubeDropperTileEntity;
import net.glacier.common.sorted.battery.BatteryChargerBlock;
import net.glacier.util.IcePickConfig;

import java.util.function.Supplier;

/** Timed cube that fizzles itself when its charge runs out. */
public abstract class BatteryCubeBase extends Cube {
    private static final DataParameter<Integer> REMAINING_TICKS =
            EntityDataManager.defineId(BatteryCubeBase.class, DataSerializers.INT);
    private static final DataParameter<Integer> TOTAL_TICKS =
            EntityDataManager.defineId(BatteryCubeBase.class, DataSerializers.INT);
    private static final DataParameter<Integer> CHARGE_STAGE =
            EntityDataManager.defineId(BatteryCubeBase.class, DataSerializers.INT);

    private static final String NBT_REMAINING_TICKS = "GlacierBatteryCubeRemainingTicks";
    private static final String NBT_TOTAL_TICKS = "GlacierBatteryCubeTotalTicks";
    private static final int TIMER_SYNC_INTERVAL_TICKS = 5;

    private int totalChargeTicks;
    private final Supplier<? extends Item> pickupItem;
    private int serverRemainingTicks;

    protected BatteryCubeBase(EntityType<? extends LivingEntity> entityType, World level, int totalChargeTicks,
                              Supplier<? extends Item> pickupItem) {
        super(entityType, level);
        this.totalChargeTicks = Math.max(0, totalChargeTicks);
        this.pickupItem = pickupItem;
        this.serverRemainingTicks = this.totalChargeTicks;
        this.syncRemainingTicks(true);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(REMAINING_TICKS, 0);
        this.entityData.define(TOTAL_TICKS, 0);
        this.entityData.define(CHARGE_STAGE, 3);
    }

    @Override
    public void tick() {
        super.tick();

        if (IcePickConfig.isFunctionalityDisabled(this) || this.level.isClientSide || this.isFizzling()
                || this.totalChargeTicks <= 0) {
            return;
        }

        if (this.isStoredInsideCubeDropper() || this.tryRechargeFromPoweredBatteryCharger()) {
            return;
        }

        if (this.serverRemainingTicks > 0) {
            this.serverRemainingTicks--;
            this.syncRemainingTicks(false);
            if (this.serverRemainingTicks <= 0) {
                /* Do not call the fizzler-touch helper here. */
                this.startFizzling();
                this.syncRemainingTicks(true);
            }
        }
    }

    private boolean isStoredInsideCubeDropper() {
        if (this.level == null || this.level.isClientSide) {
            return false;
        }

        BlockPos center = this.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -2, -2), center.offset(2, 2, 2))) {
            TileEntity tileEntity = this.level.getBlockEntity(pos);
            if (tileEntity instanceof CubeDropperTileEntity && this.isStoredInDropper((CubeDropperTileEntity) tileEntity)) {
                return true;
            }
        }
        return false;
    }

    private boolean isStoredInDropper(CubeDropperTileEntity dropper) {
        if (dropper.openTicks != 0 || dropper.entityUUIDs.isEmpty()) {
            return false;
        }

        return this.getUUID().equals(dropper.entityUUIDs.get(dropper.entityUUIDs.size() - 1));
    }


    private boolean tryRechargeFromPoweredBatteryCharger() {
        if (this.level == null || this.level.isClientSide || this.isFizzling()) {
            return false;
        }

        AxisAlignedBB cubeBox = this.getBoundingBox().inflate(0.02D);
        BlockPos center = this.blockPosition();

        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
            BlockState state = this.level.getBlockState(pos);
            if (state.getBlock() instanceof BatteryChargerBlock
                    && state.hasProperty(BatteryChargerBlock.POWERED)
                    && state.getValue(BatteryChargerBlock.POWERED)
                    && BatteryChargerBlock.getChargeBox(pos, state).intersects(cubeBox)) {
                this.rechargeBatteryTicks(8);
                return true;
            }
        }

        return false;
    }


    @Override
    public void addAdditionalSaveData(CompoundNBT nbt) {
        super.addAdditionalSaveData(nbt);
        nbt.putInt(NBT_REMAINING_TICKS, this.level != null && this.level.isClientSide ? this.getRemainingTicks() : this.serverRemainingTicks);
        nbt.putInt(NBT_TOTAL_TICKS, this.totalChargeTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundNBT nbt) {
        super.readAdditionalSaveData(nbt);
        if (nbt.contains(NBT_TOTAL_TICKS)) {
            this.totalChargeTicks = Math.max(0, nbt.getInt(NBT_TOTAL_TICKS));
        }
        if (nbt.contains(NBT_REMAINING_TICKS)) {
            this.serverRemainingTicks = clampRemainingTicks(nbt.getInt(NBT_REMAINING_TICKS));
        } else {
            this.serverRemainingTicks = this.totalChargeTicks;
        }
        this.syncRemainingTicks(true);
    }

    public boolean rechargeBatteryTicks(int ticks) {
        if (this.level == null || this.level.isClientSide || ticks <= 0 || this.isFizzling()
                || this.totalChargeTicks <= 0) {
            return false;
        }

        int before = this.serverRemainingTicks;
        this.setRemainingTicks(before + ticks);
        return this.serverRemainingTicks > before;
    }

    public int getRemainingTicks() {
        if (this.level != null && !this.level.isClientSide) {
            return Math.max(0, this.serverRemainingTicks);
        }
        return Math.max(0, this.entityData.get(REMAINING_TICKS));
    }

    protected void setRemainingTicks(int ticks) {
        this.serverRemainingTicks = clampRemainingTicks(ticks);
        this.syncRemainingTicks(true);
    }

    private int clampRemainingTicks(int ticks) {
        if (this.totalChargeTicks <= 0) return 0;
        return Math.max(0, Math.min(this.totalChargeTicks, ticks));
    }

    private void syncRemainingTicks(boolean force) {
        if (this.entityData == null) {
            return;
        }

        // The configured total used to exist only on the logical server.
        this.entityData.set(TOTAL_TICKS, Math.max(0, this.totalChargeTicks));

        int clamped = clampRemainingTicks(this.serverRemainingTicks);
        this.serverRemainingTicks = clamped;

        /* The billboard used to derive its texture entirely from the throttled remaining-tick value. */
        int chargeStage = getChargeStage(clamped);
        int previousStage = this.entityData.get(CHARGE_STAGE);
        boolean stageChanged = previousStage != chargeStage;
        this.entityData.set(CHARGE_STAGE, chargeStage);

        if (!force
                && !stageChanged
                && clamped > 0
                && this.tickCount % TIMER_SYNC_INTERVAL_TICKS != 0) {
            return;
        }

        this.entityData.set(REMAINING_TICKS, clamped);
    }

    private int getChargeStage(int remainingTicks) {
        if (remainingTicks < 0) {
            return -1;
        }

        int totalTicks = this.getTotalChargeTicks();
        if (totalTicks <= 0) return 3;
        float ratio = (float) remainingTicks / (float) totalTicks;
        if (ratio > 0.75F) {
            return 3;
        }
        if (ratio > 0.50F) {
            return 2;
        }
        if (ratio > 0.25F) {
            return 1;
        }
        return 0;
    }

    public int getTotalChargeTicks() {
        if (this.level != null && this.level.isClientSide) {
            return Math.max(0, this.entityData.get(TOTAL_TICKS));
        }
        return Math.max(0, this.totalChargeTicks);
    }

    public float getChargeRatio() {
        int totalTicks = this.getTotalChargeTicks();
        return totalTicks <= 0 ? 1.0F : (float)this.getRemainingTicks() / (float)totalTicks;
    }

    public int getConfiguredTimerSeconds() {
        int totalTicks = this.getTotalChargeTicks();
        return totalTicks <= 0 ? 0 : Math.max(1, (totalTicks + 19) / 20);
    }

    public boolean isTimerPermanent() {
        return this.getTotalChargeTicks() <= 0;
    }

    public void configureTimer(int seconds, boolean permanent) {
        this.totalChargeTicks = permanent ? 0 : Math.max(1, Math.min(999, seconds)) * 20;
        this.serverRemainingTicks = this.totalChargeTicks;
        this.syncRemainingTicks(true);
        this.hasImpulse = true;
    }

    public int getBillboardChargeStage() {
        if (this.level != null && this.level.isClientSide) {
            return Math.max(0, Math.min(3, this.entityData.get(CHARGE_STAGE)));
        }
        return getChargeStage(this.serverRemainingTicks);
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        ItemStack stack = new ItemStack(net.glacier.init.ItemInit.BATTERY_CUBE.get());
        net.glacier.util.CubeTimerConfig.writeTimerToItem(stack, this);
        return stack;
    }

    public ResourceLocation getBatteryCubeId() {
        return this.getType().getRegistryName();
    }
}
