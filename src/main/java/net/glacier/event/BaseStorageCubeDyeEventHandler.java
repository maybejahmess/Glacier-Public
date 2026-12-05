package net.glacier.event;

import net.glacier.init.EntityInit;
import net.glacier.util.DyedFizzlerUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.DyeColor;
import net.minecraft.item.DyeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.RegistryObject;
import net.portalmod.common.sorted.cube.glacier.DyeableCube;
import net.portalmod.common.sorted.cube.glacier.GlassCube;
import net.portalmod.common.sorted.cube.glacier.StainedGlassCube;

public final class BaseStorageCubeDyeEventHandler {
    private BaseStorageCubeDyeEventHandler() {}

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        PlayerEntity player = event.getPlayer();
        if (player == null || player.level.isClientSide) {
            return;
        }

        Hand hand = event.getHand();
        ItemStack stack = player.getItemInHand(hand);
        Entity target = event.getTarget();

        if (stack.getItem() == Items.WET_SPONGE) {
            if (target instanceof DyeableCube) {
                resetDyedCubeWithSponge(event, player, hand, stack, target);
                return;
            }
            if (target instanceof StainedGlassCube) {
                resetDyedGlassCubeWithSponge(event, player, hand, stack, target);
                return;
            }
            return;
        }

        if (!(stack.getItem() instanceof DyeItem)) {
            return;
        }

        DyeColor color = ((DyeItem) stack.getItem()).getDyeColor();

        if (target instanceof DyeableCube) {
            redyeCube(event, player, stack, target, color);
            return;
        }

        if (target instanceof StainedGlassCube || target.getType() == EntityInit.GLASS_CUBE.get()) {
            redyeGlassCube(event, player, stack, target, color);
            return;
        }

        if (!(target instanceof LivingEntity) || !isBasePortalModStorageCube(target)) {
            return;
        }

        RegistryObject<EntityType<DyeableCube>> dyedType = getDyedCubeType(color);
        if (dyedType == null) {
            return;
        }

        ServerWorld world = (ServerWorld) player.level;
        DyeableCube dyedCube = dyedType.get().create(world);
        if (dyedCube == null) {
            return;
        }

        replaceEntity(event, player, stack, target, dyedCube, false);
    }

    private static void redyeCube(PlayerInteractEvent.EntityInteract event, PlayerEntity player, ItemStack stack, Entity target, DyeColor color) {
        RegistryObject<EntityType<DyeableCube>> dyedType = getDyedCubeType(color);
        if (dyedType == null) {
            return;
        }

        ServerWorld world = (ServerWorld) player.level;
        DyeableCube dyedCube = dyedType.get().create(world);
        if (dyedCube == null) {
            return;
        }

        replaceEntity(event, player, stack, target, dyedCube, false);
    }

    private static void redyeGlassCube(PlayerInteractEvent.EntityInteract event, PlayerEntity player, ItemStack stack, Entity target, DyeColor color) {
        RegistryObject<EntityType<StainedGlassCube>> dyedType = getDyedGlassCubeType(color);
        if (dyedType == null) {
            return;
        }

        ServerWorld world = (ServerWorld) player.level;
        StainedGlassCube dyedCube = dyedType.get().create(world);
        if (dyedCube == null) {
            return;
        }

        replaceEntity(event, player, stack, target, dyedCube, false);
    }

    private static void resetDyedCubeWithSponge(PlayerInteractEvent.EntityInteract event, PlayerEntity player, Hand hand, ItemStack stack, Entity target) {
        DyeColor currentColor = DyedFizzlerUtil.getColorForCubeEntityType(target.getType());
        if (currentColor == null) {
            return;
        }

        ServerWorld world = (ServerWorld) player.level;
        Entity replacement = currentColor == DyeColor.WHITE
                ? net.portalmod.core.init.EntityInit.STORAGE_CUBE.get().create(world)
                : EntityInit.WHITE_CUBE.get().create(world);
        if (replacement == null) {
            return;
        }

        replaceEntity(event, player, stack, target, replacement, true);
        replaceOneWetSpongeWithDrySponge(player, hand, stack);
    }

    private static void resetDyedGlassCubeWithSponge(PlayerInteractEvent.EntityInteract event, PlayerEntity player, Hand hand, ItemStack stack, Entity target) {
        DyeColor currentColor = ((StainedGlassCube) target).getLaserDyeColor();

        ServerWorld world = (ServerWorld) player.level;
        Entity replacement = currentColor == DyeColor.WHITE
                ? EntityInit.GLASS_CUBE.get().create(world)
                : EntityInit.WHITE_STAINED_GLASS_CUBE.get().create(world);
        if (replacement == null) {
            return;
        }

        replaceEntity(event, player, stack, target, replacement, true);
        replaceOneWetSpongeWithDrySponge(player, hand, stack);
    }

    private static void replaceEntity(PlayerInteractEvent.EntityInteract event, PlayerEntity player, ItemStack stack, Entity source, Entity replacement, boolean spongeAlreadyHandled) {
        copyEntityPlacementAndName(source, replacement);
        player.level.addFreshEntity(replacement);
        source.remove();

        if (!spongeAlreadyHandled && !player.isCreative()) {
            stack.shrink(1);
        }

        event.setCancellationResult(ActionResultType.SUCCESS);
        event.setCanceled(true);
    }

    private static void copyEntityPlacementAndName(Entity source, Entity target) {
        target.moveTo(source.getX(), source.getY(), source.getZ(), source.yRot, source.xRot);
        target.setDeltaMovement(source.getDeltaMovement());
        target.yRotO = source.yRotO;
        target.xRotO = source.xRotO;

        if (source.hasCustomName()) {
            target.setCustomName(source.getCustomName());
            target.setCustomNameVisible(source.isCustomNameVisible());
        }
    }

    private static void replaceOneWetSpongeWithDrySponge(PlayerEntity player, Hand hand, ItemStack stack) {
        if (player.isCreative()) {
            return;
        }

        ItemStack drySponge = new ItemStack(Items.SPONGE);
        if (stack.getCount() <= 1) {
            player.setItemInHand(hand, drySponge);
            return;
        }

        stack.shrink(1);
        player.drop(drySponge, false);
    }

    private static boolean isBasePortalModStorageCube(Entity entity) {
        ResourceLocation id = EntityType.getKey(entity.getType());
        return id != null && "portalmod".equals(id.getNamespace()) && "storage_cube".equals(id.getPath());
    }

    private static RegistryObject<EntityType<DyeableCube>> getDyedCubeType(DyeColor color) {
        switch (color) {
            case WHITE: return EntityInit.WHITE_CUBE;
            case ORANGE: return EntityInit.ORANGE_CUBE;
            case MAGENTA: return EntityInit.MAGENTA_CUBE;
            case LIGHT_BLUE: return EntityInit.LIGHT_BLUE_CUBE;
            case YELLOW: return EntityInit.YELLOW_CUBE;
            case LIME: return EntityInit.LIME_CUBE;
            case PINK: return EntityInit.PINK_CUBE;
            case GRAY: return EntityInit.GRAY_CUBE;
            case LIGHT_GRAY: return EntityInit.LIGHT_GRAY_CUBE;
            case CYAN: return EntityInit.CYAN_CUBE;
            case PURPLE: return EntityInit.PURPLE_CUBE;
            case BLUE: return EntityInit.BLUE_CUBE;
            case BROWN: return EntityInit.BROWN_CUBE;
            case GREEN: return EntityInit.GREEN_CUBE;
            case RED: return EntityInit.RED_CUBE;
            case BLACK: return EntityInit.BLACK_CUBE;
            default: return null;
        }
    }

    private static RegistryObject<EntityType<StainedGlassCube>> getDyedGlassCubeType(DyeColor color) {
        switch (color) {
            case WHITE: return EntityInit.WHITE_STAINED_GLASS_CUBE;
            case ORANGE: return EntityInit.ORANGE_STAINED_GLASS_CUBE;
            case MAGENTA: return EntityInit.MAGENTA_STAINED_GLASS_CUBE;
            case LIGHT_BLUE: return EntityInit.LIGHT_BLUE_STAINED_GLASS_CUBE;
            case YELLOW: return EntityInit.YELLOW_STAINED_GLASS_CUBE;
            case LIME: return EntityInit.LIME_STAINED_GLASS_CUBE;
            case PINK: return EntityInit.PINK_STAINED_GLASS_CUBE;
            case GRAY: return EntityInit.GRAY_STAINED_GLASS_CUBE;
            case LIGHT_GRAY: return EntityInit.LIGHT_GRAY_STAINED_GLASS_CUBE;
            case CYAN: return EntityInit.CYAN_STAINED_GLASS_CUBE;
            case PURPLE: return EntityInit.PURPLE_STAINED_GLASS_CUBE;
            case BLUE: return EntityInit.BLUE_STAINED_GLASS_CUBE;
            case BROWN: return EntityInit.BROWN_STAINED_GLASS_CUBE;
            case GREEN: return EntityInit.GREEN_STAINED_GLASS_CUBE;
            case RED: return EntityInit.RED_STAINED_GLASS_CUBE;
            case BLACK: return EntityInit.BLACK_STAINED_GLASS_CUBE;
            default: return null;
        }
    }
}
