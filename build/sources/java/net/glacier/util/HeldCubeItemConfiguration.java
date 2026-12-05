package net.glacier.util;

import net.glacier.common.CubePhysicalProperties;
import net.glacier.init.ItemInit;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.Hand;
import net.minecraft.util.text.StringTextComponent;
import net.portalmod.common.sorted.cube.Cube;
import net.portalmod.common.sorted.cube.glacier.BatteryCubeBase;
import net.portalmod.common.sorted.cube.glacier.CopyCubeBase;
import net.portalmod.common.sorted.cube.glacier.SchrodingersCube;

/** Portable Hammer/Ice Pick configuration for Cube spawn items held by the player. */
public final class HeldCubeItemConfiguration {
    public static final String TARGET_HELD_CUBE_NBT = "GlacierHammerHeldCubeItem";
    public static final String TARGET_HELD_CUBE_ICE_PICK_NBT = "GlacierIcePickHeldCubeItem";
    public static final String TARGET_CUBE_OFFHAND_NBT = "GlacierHeldCubeItemOffhand";
    public static final String TARGET_HAMMER_CUBE_OFFHAND_NBT = "GlacierHammerHeldCubeItemOffhand";
    private static final String ENTITY_TAG = "EntityTag";

    private HeldCubeItemConfiguration() {
    }

    /** Hammer portable editing remains limited to channel/timer Cubes. */
    public static boolean isConfigurableItem(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof SpawnEggItem)) return false;
        net.minecraft.util.ResourceLocation id = stack.getItem().getRegistryName();
        if (id == null || !"glacier".equals(id.getNamespace())) return false;
        String path = id.getPath();
        return "schrodingers_cube".equals(path)
                || path.startsWith("copy_cube")
                || path.startsWith("battery_cube")
                || "permanent_copy_cube".equals(path);
    }

    /** Client-safe precheck used before the server can instantiate the EntityType. */
    public static boolean isIcePickConfigurableItem(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof SpawnEggItem)) return false;
        net.minecraft.util.ResourceLocation id = stack.getItem().getRegistryName();
        return id != null && id.getPath().contains("cube");
    }

    public static boolean isConfigurable(ItemStack stack, ServerPlayerEntity player) {
        return isConfigurableItem(stack) && createConfigurationEntity(stack, player) != null;
    }

    public static CompoundNBT snapshot(ServerPlayerEntity player) {
        return snapshot(player, Hand.MAIN_HAND);
    }

    /** Hammer snapshot for a configurable Cube item in either hand. */
    public static CompoundNBT snapshot(ServerPlayerEntity player, Hand cubeHand) {
        if (player == null || cubeHand == null) return null;
        Hand toolHand = cubeHand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND;
        if (player.getItemInHand(toolHand).getItem() != ItemInit.HAMMER.get()) return null;
        ItemStack stack = player.getItemInHand(cubeHand);
        Entity entity = createConfigurationEntity(stack, player);
        if (entity == null) return null;

        CompoundNBT entityTag = stack.getTagElement(ENTITY_TAG);
        if (entity instanceof SchrodingersCube && entityTag != null) {
            IcePickConfig.setChannel(entity, entityTag.getString(SchrodingersCube.CHANNEL_NBT));
        }

        if (entity instanceof CopyCubeBase || entity instanceof BatteryCubeBase) {
            boolean battery = entity instanceof BatteryCubeBase;
            CubeTimerConfig.TimerItemInfo info = CubeTimerConfig.readItemInfo(stack, battery);
            if (info != null) {
                CubeTimerConfig.configure(entity, info.seconds <= 0 ? 1 : info.seconds, info.permanent);
            }
        }

        CompoundNBT data = IcePickConfig.snapshot(entity);
        data.putInt("EntityId", -1);
        data.putBoolean(TARGET_HELD_CUBE_NBT, true);
        data.putBoolean(TARGET_HAMMER_CUBE_OFFHAND_NBT, cubeHand == Hand.OFF_HAND);
        return data;
    }

    /** Returns the Cube-item hand when the hand currently being processed belongs to a Hammer/Cube pair. */
    public static Hand findHammerCubeHand(net.minecraft.entity.player.PlayerEntity player, Hand interactionHand) {
        if (player == null || interactionHand == null) return null;
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        if (off.getItem() == ItemInit.HAMMER.get() && isConfigurableItem(main)) return Hand.MAIN_HAND;
        if (main.getItem() == ItemInit.HAMMER.get() && isConfigurableItem(off)) return Hand.OFF_HAND;
        return null;
    }

    /** Opens an Ice Pick snapshot for a Cube item in either hand. */
    public static CompoundNBT snapshotIcePick(ServerPlayerEntity player, Hand cubeHand) {
        if (player == null || cubeHand == null) return null;
        Hand toolHand = cubeHand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND;
        if (player.getItemInHand(toolHand).getItem() != ItemInit.ICE_PICK.get()) return null;

        ItemStack stack = player.getItemInHand(cubeHand);
        Entity entity = createIcePickConfigurationEntity(stack, player);
        if (!(entity instanceof Cube) || !IcePickConfig.isSupported(entity)) return null;

        applyStoredIcePickState(stack, (Cube)entity);
        if (stack.hasCustomHoverName()) {
            entity.setCustomName(stack.getHoverName());
            entity.setCustomNameVisible(true);
        }

        CompoundNBT data = IcePickConfig.snapshot(entity);
        data.putInt("EntityId", -1);
        data.putBoolean(TARGET_HELD_CUBE_ICE_PICK_NBT, true);
        data.putBoolean(TARGET_CUBE_OFFHAND_NBT, cubeHand == Hand.OFF_HAND);
        return data;
    }

    public static boolean apply(ServerPlayerEntity player, CompoundNBT data) {
        if (player == null || data == null || !data.getBoolean(TARGET_HELD_CUBE_NBT)) return false;
        Hand cubeHand = data.getBoolean(TARGET_HAMMER_CUBE_OFFHAND_NBT) ? Hand.OFF_HAND : Hand.MAIN_HAND;
        Hand toolHand = cubeHand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND;
        if (player.getItemInHand(toolHand).getItem() != ItemInit.HAMMER.get()) return false;

        ItemStack stack = player.getItemInHand(cubeHand);
        Entity entity = createConfigurationEntity(stack, player);
        if (entity == null) return false;

        CompoundNBT entityTag = stack.getOrCreateTagElement(ENTITY_TAG);
        if (entity instanceof SchrodingersCube) {
            String channel = IcePickConfig.sanitizeChannel(data.getString("Channel"));
            if (channel.isEmpty()) entityTag.remove(SchrodingersCube.CHANNEL_NBT);
            else entityTag.putString(SchrodingersCube.CHANNEL_NBT, channel);
        }

        if (entity instanceof CopyCubeBase || entity instanceof BatteryCubeBase) {
            int seconds = Math.max(1, Math.min(CubeTimerConfig.MAX_SECONDS,
                    data.getInt("TimeSeconds")));
            boolean permanent = data.getBoolean("Permanent");
            int ticks = permanent ? 0 : seconds * 20;
            if (entity instanceof CopyCubeBase) {
                entityTag.putInt("GlacierCopyCubeCopyDuration", ticks);
                entityTag.putInt("GlacierCopyCubeRemainingTicks", ticks);
            } else {
                entityTag.putInt("GlacierBatteryCubeTotalTicks", ticks);
                entityTag.putInt("GlacierBatteryCubeRemainingTicks", ticks);
            }
        }


        player.setItemInHand(cubeHand, stack);
        player.inventory.setChanged();
        return true;
    }

    /** Saves an Ice Pick GUI directly into the Cube item's EntityTag. */
    public static boolean applyIcePick(ServerPlayerEntity player, CompoundNBT data) {
        if (player == null || data == null || !data.getBoolean(TARGET_HELD_CUBE_ICE_PICK_NBT)) return false;
        Hand cubeHand = data.getBoolean(TARGET_CUBE_OFFHAND_NBT) ? Hand.OFF_HAND : Hand.MAIN_HAND;
        Hand toolHand = cubeHand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND;
        if (player.getItemInHand(toolHand).getItem() != ItemInit.ICE_PICK.get()) return false;

        ItemStack stack = player.getItemInHand(cubeHand);
        Entity entity = createIcePickConfigurationEntity(stack, player);
        if (!(entity instanceof Cube) || !IcePickConfig.isSupported(entity)) return false;

        applyStoredIcePickState(stack, (Cube)entity);
        IcePickConfig.applyIcePick(entity, data);

        CompoundNBT entityTag = stack.getOrCreateTagElement(ENTITY_TAG);
        writeBoolean(entityTag, CubeLockdown.DISABLED_NBT, CubeLockdown.isDisabledElement(entity));
        writeBoolean(entityTag, CubeLockdown.UNGRABBABLE_NBT, CubeLockdown.isUngrabbableElement(entity));
        writeBoolean(entityTag, CubeLockdown.COLLISION_DISABLED_NBT, CubeLockdown.hasNoEntityCollision(entity));
        IcePickConfig.saveState(entity, entityTag);
        CubePhysicalProperties.saveWeight((Cube)entity, entityTag);
        CohesionGelConfig.save((Cube)entity, entityTag);
        RedirectionCubeConfig.writeSnapshotToEntityNbt(entityTag, data);

        String name = data.getString("Name").trim();
        if (name.isEmpty()) {
            stack.resetHoverName();
        } else {
            if (name.length() > 64) name = name.substring(0, 64);
            stack.setHoverName(new StringTextComponent(name));
        }

        player.setItemInHand(cubeHand, stack);
        player.inventory.setChanged();
        return true;
    }

    private static void applyStoredIcePickState(ItemStack stack, Cube cube) {
        CompoundNBT entityTag = stack.getTagElement(ENTITY_TAG);
        if (entityTag == null) {
            IcePickConfig.ensureNativeProfileDefaults(cube);
            return;
        }
        CubeLockdown.setDisabledCube(cube, entityTag.getBoolean(CubeLockdown.DISABLED_NBT));
        CubeLockdown.setUngrabbableCube(cube, entityTag.getBoolean(CubeLockdown.UNGRABBABLE_NBT));
        CubeLockdown.setCollisionDisabled(cube, entityTag.getBoolean(CubeLockdown.COLLISION_DISABLED_NBT));
        IcePickConfig.loadState(cube, entityTag);
        CubePhysicalProperties.loadWeight(cube, entityTag);
        CohesionGelConfig.load(cube, entityTag);
        RedirectionCubeConfig.loadFromEntityNbt(cube, entityTag);
    }

    private static void writeBoolean(CompoundNBT nbt, String key, boolean value) {
        if (value) nbt.putBoolean(key, true);
        else nbt.remove(key);
    }

    private static Entity createConfigurationEntity(ItemStack stack, ServerPlayerEntity player) {
        Entity entity = createEntity(stack, player);
        if (!(entity instanceof SchrodingersCube)
                && !(entity instanceof CopyCubeBase)
                && !(entity instanceof BatteryCubeBase)) {
            return null;
        }
        return entity;
    }

    private static Entity createIcePickConfigurationEntity(ItemStack stack, ServerPlayerEntity player) {
        Entity entity = createEntity(stack, player);
        return entity instanceof Cube && IcePickConfig.isSupported(entity) ? entity : null;
    }

    private static Entity createEntity(ItemStack stack, ServerPlayerEntity player) {
        if (stack == null || stack.isEmpty() || player == null
                || !(stack.getItem() instanceof SpawnEggItem)) return null;
        EntityType<?> type = ((SpawnEggItem)stack.getItem()).getType(stack.getTag());
        if (type == null) return null;
        return type.create(player.level);
    }
}
