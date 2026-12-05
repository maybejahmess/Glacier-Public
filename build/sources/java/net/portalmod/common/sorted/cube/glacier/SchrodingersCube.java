package net.portalmod.common.sorted.cube.glacier;

import net.glacier.GlacierConfig;
import net.glacier.util.CubeDropperStateHelper;
import net.glacier.util.IcePickConfig;
import net.glacier.init.ItemInit;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.portalmod.core.init.FluidInit;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Schrödinger's Cube. */
public class SchrodingersCube extends RedirectionCube {
    public static final String CHANNEL_NBT = "SchrodingerChannel";
    public static final String PENDING_DROPPER_CHANNEL_NBT = "PendingSchrodingerChannel";
    public static final String CUBE_ID_NBT = "SchrodingerCubeId";
    public static final String LINK_ORDER_NBT = "SchrodingerLinkOrder";
    private static final double LINK_SEARCH_RANGE = 512.0D;
    private static final DataParameter<String> SCHRODINGER_CHANNEL_DATA =
            EntityDataManager.defineId(SchrodingersCube.class, DataSerializers.STRING);
    private static final DataParameter<Integer> SCHRODINGER_LINK_ORDER_DATA =
            EntityDataManager.defineId(SchrodingersCube.class, DataSerializers.INT);

    private String schrodingerChannel = "";
    private String pendingDropperSchrodingerChannel = "";
    private int schrodingerLinkOrder = 0;
    private boolean collapsingNetwork = false;
    private boolean gooCollapseTriggered = false;

    public SchrodingersCube(EntityType<? extends LivingEntity> entityType, World level) {
        super(entityType, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SCHRODINGER_CHANNEL_DATA, "");
        this.entityData.define(SCHRODINGER_LINK_ORDER_DATA, 0);
    }

    @Override
    public void tick() {
        super.tick();

        if (!this.level.isClientSide) {
            updateDropperChannelLifecycle();
        }

        if (!this.level.isClientSide
                && !IcePickConfig.isFunctionalityDisabled(this)
                && this.hasSchrodingerChannel()
                && getSchrodingerLinkOrder() <= 0) {
            assignNewSchrodingerLinkOrder();
        }
    }

    /** A cube stocked inside a closed dropper is only a pending replacement, not a live member of the wireless pair/ring. */
    private void updateDropperChannelLifecycle() {
        boolean insideDropper = CubeDropperStateHelper.isInsideDropper(this);
        boolean insideOpenDropper = CubeDropperStateHelper.isInsideOpenDropper(this);

        if (insideDropper && !insideOpenDropper) {
            String active = getSchrodingerChannel();
            if (!active.isEmpty()) {
                setPendingDropperSchrodingerChannel(active);
                setSchrodingerChannel("");
            }
            if (getSchrodingerLinkOrder() > 0) {
                setSchrodingerLinkOrder(0);
            }
            return;
        }

        if (hasPendingDropperSchrodingerChannel() && !hasSchrodingerChannel()) {
            activatePendingDropperSchrodingerChannel();
        }
    }

    /** Only cubes physically outside every Cube Dropper chamber participate in wireless routing and linked collapse. */
    public boolean isActiveSchrodingerNetworkParticipant() {
        return this.isAlive()
                && !this.isFizzling()
                && !IcePickConfig.isFunctionalityDisabled(this)
                && this.hasSchrodingerChannel()
                && !CubeDropperStateHelper.isInsideDropper(this);
    }

    public void setPendingDropperSchrodingerChannel(String channel) {
        this.pendingDropperSchrodingerChannel = sanitizeSchrodingerChannelName(channel);
    }

    public String getPendingDropperSchrodingerChannel() {
        return sanitizeSchrodingerChannelName(this.pendingDropperSchrodingerChannel);
    }

    public boolean hasPendingDropperSchrodingerChannel() {
        return !getPendingDropperSchrodingerChannel().isEmpty();
    }

    public void activatePendingDropperSchrodingerChannel() {
        String pending = getPendingDropperSchrodingerChannel();
        if (pending.isEmpty()) {
            setPendingDropperSchrodingerChannel("");
            return;
        }

        setSchrodingerChannel(pending);
        setPendingDropperSchrodingerChannel("");
        if (hasSchrodingerChannel()) {
            assignNewSchrodingerLinkOrder();
        } else {
            setSchrodingerLinkOrder(0);
        }
    }

    public void setSchrodingerChannel(String channel) {
        String normalized = sanitizeSchrodingerChannelName(channel);
        this.schrodingerChannel = normalized;
        this.entityData.set(SCHRODINGER_CHANNEL_DATA, normalized);
        if (normalized.isEmpty() && getSchrodingerLinkOrder() > 0) {
            setSchrodingerLinkOrder(0);
        }
    }

    public String getSchrodingerChannel() {
        String synced = sanitizeSchrodingerChannelName(this.entityData.get(SCHRODINGER_CHANNEL_DATA));
        if (!synced.isEmpty()) {
            return synced;
        }
        return sanitizeSchrodingerChannelName(this.schrodingerChannel);
    }

    /** Hammer-managed wireless channels are independent from cosmetic names. */
    private static String sanitizeSchrodingerChannelName(String channel) {
        String normalized = channel == null ? "" : channel.trim();
        return normalized.length() > 16 ? normalized.substring(0, 16) : normalized;
    }

    public int getSchrodingerLinkOrder() {
        int synced = this.entityData.get(SCHRODINGER_LINK_ORDER_DATA);
        return synced > 0 ? synced : this.schrodingerLinkOrder;
    }

    private void setSchrodingerLinkOrder(int order) {
        this.schrodingerLinkOrder = Math.max(0, order);
        this.entityData.set(SCHRODINGER_LINK_ORDER_DATA, this.schrodingerLinkOrder);
    }

    public void refreshSchrodingerLinkOrder() {
        if (hasSchrodingerChannel()) {
            assignNewSchrodingerLinkOrder();
        } else {
            setSchrodingerLinkOrder(0);
        }
    }

    private void assignNewSchrodingerLinkOrder() {
        if (this.level == null || !this.hasSchrodingerChannel()) {
            return;
        }

        /* Use the currently loaded channel order, not just game time. */
        int maxOrder = 0;
        AxisAlignedBB search = this.getBoundingBox().inflate(LINK_SEARCH_RANGE);
        List<Entity> nearby = this.level.getEntities(this, search, entity ->
                entity instanceof SchrodingersCube
                        && ((SchrodingersCube) entity).isActiveSchrodingerNetworkParticipant()
                        && this.isSameSchrodingerChannel((SchrodingersCube) entity));

        for (Entity entity : nearby) {
            int otherOrder = ((SchrodingersCube) entity).getSchrodingerLinkOrder();
            if (otherOrder > maxOrder) {
                maxOrder = otherOrder;
            }
        }

        if (maxOrder < 0 || maxOrder >= Integer.MAX_VALUE) {
            maxOrder = 0;
        }

        setSchrodingerLinkOrder(maxOrder + 1);
    }

    public boolean hasSchrodingerChannel() {
        return !getSchrodingerChannel().isEmpty();
    }

    public boolean isSameSchrodingerChannel(SchrodingersCube other) {
        return other != null
                && this.hasSchrodingerChannel()
                && this.getSchrodingerChannel().equals(other.getSchrodingerChannel());
    }

    public boolean hasWirelessOutputs() {
        return getWirelessOutputCubes().size() > 0;
    }

    public List<SchrodingersCube> getWirelessOutputCubes() {
        List<SchrodingersCube> linked = getLoadedLinkedCubesIncludingSelf();
        if (linked.size() <= 1) {
            return new ArrayList<>();
        }

        int ownIndex = -1;
        for (int i = 0; i < linked.size(); i++) {
            if (linked.get(i).getUUID().equals(this.getUUID())) {
                ownIndex = i;
                break;
            }
        }

        if (ownIndex < 0) {
            return new ArrayList<>();
        }

        /* Correct multi-cube Schrödinger routing: This is NOT a broadcast and NOT a chain that consumes the whole network. */
        SchrodingersCube output = linked.get((ownIndex + 1) % linked.size());
        if (output == this) {
            return new ArrayList<>();
        }

        List<SchrodingersCube> outputs = new ArrayList<>();
        outputs.add(output);
        return outputs;
    }

    public List<SchrodingersCube> getLoadedLinkedCubesIncludingSelf() {
        List<SchrodingersCube> result = new ArrayList<>();
        if (this.level == null || !this.isActiveSchrodingerNetworkParticipant()) {
            result.add(this);
            return result;
        }

        int max = GlacierConfig.schrodingerMaxLinkedCubes();
        AxisAlignedBB search = this.getBoundingBox().inflate(LINK_SEARCH_RANGE);
        List<Entity> nearby = this.level.getEntities(this, search, entity ->
                entity instanceof SchrodingersCube
                        && ((SchrodingersCube) entity).isActiveSchrodingerNetworkParticipant()
                        && this.isSameSchrodingerChannel((SchrodingersCube) entity));

        result.add(this);
        for (Entity entity : nearby) {
            result.add((SchrodingersCube) entity);
        }

        result.sort(Comparator
                .comparingInt(SchrodingersCube::getSchrodingerLinkOrder)
                .thenComparing(entity -> entity.getUUID().toString()));

        if (result.size() > max) {
            return new ArrayList<>(result.subList(0, max));
        }

        return result;
    }

    /** PortalMod goo destroys test elements through repeated GOO_DAMAGE rather than calling startFizzling(). */
    @Override
    public boolean hurt(DamageSource source, float damage) {
        if (source == FluidInit.GOO_DAMAGE && IcePickConfig.ignoresGoo(this)) {
            this.fallDistance = 0.0F;
            return false;
        }
        if (source == FluidInit.GOO_DAMAGE
                && !this.level.isClientSide
                && this.getVehicle() == null
                && !this.gooCollapseTriggered
                && !IcePickConfig.isFunctionalityDisabled(this)
                && this.hasSchrodingerChannel()) {
            this.gooCollapseTriggered = true;
            collapseLinkedCubesFromGoo();
        }
        return super.hurt(source, damage);
    }

    private void collapseLinkedCubesFromGoo() {
        this.collapsingNetwork = true;
        try {
            for (SchrodingersCube cube : getLoadedLinkedCubesIncludingSelf()) {
                if (cube != null && cube != this && cube.isAlive() && !cube.isFizzling()) {
                    cube.startFizzlingFromSchrodingerCollapse();
                }
            }
        } finally {
            this.collapsingNetwork = false;
        }
    }

    @Override
    public void startFizzling() {
        if (this.collapsingNetwork) {
            super.startFizzling();
            return;
        }

        /* Snapshot the live channel before starting this cube's fizzle. */
        List<SchrodingersCube> linkedBeforeFizzle = new ArrayList<>();
        boolean collapseChannel = !this.level.isClientSide
                && !IcePickConfig.isFunctionalityDisabled(this)
                && this.hasSchrodingerChannel();
        if (collapseChannel) {
            linkedBeforeFizzle.addAll(getLoadedLinkedCubesIncludingSelf());
        }

        super.startFizzling();

        if (collapseChannel) {
            this.collapsingNetwork = true;
            try {
                for (SchrodingersCube cube : linkedBeforeFizzle) {
                    if (cube != null && cube != this && cube.isAlive() && !cube.isFizzling()) {
                        cube.startFizzlingFromSchrodingerCollapse();
                    }
                }
            } finally {
                this.collapsingNetwork = false;
            }
        }
    }

    private void startFizzlingFromSchrodingerCollapse() {
        this.collapsingNetwork = true;
        super.startFizzling();
        this.collapsingNetwork = false;
    }

    @Override
    public void addAdditionalSaveData(CompoundNBT nbt) {
        super.addAdditionalSaveData(nbt);
        if (hasSchrodingerChannel()) {
            nbt.putString(CHANNEL_NBT, getSchrodingerChannel());
        }
        if (hasPendingDropperSchrodingerChannel()) {
            nbt.putString(PENDING_DROPPER_CHANNEL_NBT, getPendingDropperSchrodingerChannel());
        }
        if (getSchrodingerLinkOrder() > 0) {
            nbt.putInt(LINK_ORDER_NBT, getSchrodingerLinkOrder());
        }
        nbt.putUUID(CUBE_ID_NBT, this.getUUID());
    }

    @Override
    public void readAdditionalSaveData(CompoundNBT nbt) {
        super.readAdditionalSaveData(nbt);
        if (nbt.contains(CHANNEL_NBT)) {
            setSchrodingerChannel(nbt.getString(CHANNEL_NBT));
        } else {
            setSchrodingerChannel("");
        }

        if (nbt.contains(PENDING_DROPPER_CHANNEL_NBT)) {
            setPendingDropperSchrodingerChannel(nbt.getString(PENDING_DROPPER_CHANNEL_NBT));
        } else {
            setPendingDropperSchrodingerChannel("");
        }

        if (nbt.contains(LINK_ORDER_NBT)) {
            setSchrodingerLinkOrder(nbt.getInt(LINK_ORDER_NBT));
        } else {
            setSchrodingerLinkOrder(0);
        }

        if (!hasSchrodingerChannel()) {
            setSchrodingerLinkOrder(0);
        }
    }

    @Override
    public ItemStack getPickedResult(RayTraceResult target) {
        return new ItemStack(ItemInit.SCHRODINGERS_CUBE.get());
    }
}
