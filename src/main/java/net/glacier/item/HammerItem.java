package net.glacier.item;

import net.glacier.init.ItemInit;
import net.glacier.network.IcePickNetwork;
import net.glacier.util.IcePickConfig;
import net.glacier.util.AntlineIndicatorOutputConfiguration;
import net.glacier.util.AutoPortalHammerConfiguration;
import net.glacier.util.FaithPlateHammerConfiguration;
import net.glacier.util.CubeDropperStateHelper;
import net.glacier.util.CubeDropperConfiguration;
import net.glacier.util.FizzlerPortalResetConfiguration;
import net.glacier.util.HeldCubeItemConfiguration;
import net.glacier.util.CubeTimerConfig;
import net.glacier.common.sorted.button.CubeSpecificSuperButtonBlock;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneTileEntity;
import net.glacier.common.sorted.clipbrush.ClipbrushZoneSelectionClient;
import net.glacier.network.ClipbrushNetwork;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.block.BlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUseContext;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.ActionResultType;
import net.portalmod.common.items.WrenchItem;
import net.minecraft.util.Hand;
import net.portalmod.common.sorted.cubedropper.CubeDropperTileEntity;
import net.portalmod.common.sorted.autoportal.AutoPortalTileEntity;
import net.portalmod.common.sorted.faithplate.FaithPlateTileEntity;
import net.portalmod.common.sorted.faithplate.FaithPlateTER;
import net.portalmod.common.sorted.turret.TurretEntity;
import net.portalmod.common.sorted.trigger.TriggerSelectionClient;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class HammerItem extends Item {
    private static final String STORED_CHANNEL_NBT = "GlacierStoredSchrodingerChannel";
    private static final String PLAYER_STORED_CHANNEL_NBT = "GlacierHammerSchrodingerChannel";
    private static final String DROPPER_CLIPBOARD_NBT = "GlacierCubeDropperClipboard";
    private static final String PORTAL_GUN_CHANNEL_NBT = "GlacierStoredPortalGunChannel";
    private static final String DROPPER_CLIPBOARD_CONFIG_NBT = "Configuration";
    private static final String DROPPER_CLIPBOARD_SOURCE_POS_NBT = "SourcePos";
    private static final String DROPPER_CLIPBOARD_SOURCE_DIMENSION_NBT = "SourceDimension";
    /** Server-side session clipboard; item/player NBT remain sync and persistence fallbacks. */
    private static final Map<UUID, String> CHANNEL_CLIPBOARD = new ConcurrentHashMap<>();

    public HammerItem(Properties properties) {
        super(properties);
    }

    @Override
    public ActionResultType useOn(ItemUseContext context) {
        PlayerEntity player = context.getPlayer();

        // PortalMod normally accepts only its Wrench here. During an armed Faith Plate target
        // selection, make the Hammer execute the exact same native confirmation path.
        if (context.getLevel().isClientSide && player != null && FaithPlateTER.selected != null) {
            net.portalmod.core.init.ItemInit.WRENCH.get().use(context.getLevel(), player, context.getHand());
            return ActionResultType.SUCCESS;
        }

        // PortalMod's Faith Plate target picker is client-driven. While the player is in that
        // native session, swallow the matching server-side Hammer click so it cannot open a
        // second configuration GUI on the block being chosen as the target.
        if (!context.getLevel().isClientSide && player instanceof ServerPlayerEntity
                && FaithPlateTileEntity.isPlayerConfiguring(player)) {
            return ActionResultType.SUCCESS;
        }

        if (player != null) {
            Hand cubeHand = HeldCubeItemConfiguration.findHammerCubeHand(player, context.getHand());
            if (cubeHand != null) {
                if (!context.getLevel().isClientSide && player instanceof ServerPlayerEntity) {
                    IcePickNetwork.openHeldCubeItemHammer((ServerPlayerEntity)player, cubeHand);
                }
                return ActionResultType.sidedSuccess(context.getLevel().isClientSide);
            }
        }

        // While a Trigger-style Clipbrush boundary is being selected, any right-click confirms the current corner instead of opening another GUI.
        if (context.getLevel().isClientSide && ClipbrushZoneSelectionClient.isSelecting()) {
            ClipbrushZoneSelectionClient.confirmSelection();
            if (player != null) WrenchItem.playUseSound(player, context.getLevel(), player.position());
            return ActionResultType.SUCCESS;
        }
        if (context.getLevel().isClientSide && TriggerSelectionClient.isSelecting()) {
            TriggerSelectionClient.confirmSelection();
            if (player != null) WrenchItem.playUseSound(player, context.getLevel(), player.position());
            return ActionResultType.SUCCESS;
        }
        if (!context.getLevel().isClientSide && player instanceof ServerPlayerEntity
                && ClipbrushNetwork.isSelecting((ServerPlayerEntity)player)) {
            return ActionResultType.SUCCESS;
        }


        BlockState clickedState = context.getLevel().getBlockState(context.getClickedPos());
        if (clickedState.getBlock() instanceof CubeSpecificSuperButtonBlock) {
            if (!context.getLevel().isClientSide && player instanceof ServerPlayerEntity) {
                IcePickNetwork.openCubeSpecificSuperButtonHammer((ServerPlayerEntity)player,
                        context.getLevel(), context.getClickedPos());
                WrenchItem.playUseSound(context.getLevel(), context.getClickLocation());
            }
            return ActionResultType.sidedSuccess(context.getLevel().isClientSide);
        }

        // Antline Indicators have no TileEntity, so route them before the existing TileEntity-based Hammer targets.
        if (AntlineIndicatorOutputConfiguration.isIndicator(
                context.getLevel().getBlockState(context.getClickedPos()))) {
            if (!context.getLevel().isClientSide && player instanceof ServerPlayerEntity) {
                IcePickNetwork.openIndicatorHammer((ServerPlayerEntity)player,
                        context.getLevel(), context.getClickedPos());
                WrenchItem.playUseSound(context.getLevel(), context.getClickLocation());
            }
            return ActionResultType.sidedSuccess(context.getLevel().isClientSide);
        }

        TileEntity tile = context.getLevel().getBlockEntity(context.getClickedPos());

        AutoPortalTileEntity autoPortal = AutoPortalHammerConfiguration.find(context.getLevel(), context.getClickedPos());
        if (autoPortal != null) {
            if (!context.getLevel().isClientSide && player instanceof ServerPlayerEntity) {
                IcePickNetwork.openHammer((ServerPlayerEntity)player, autoPortal);
                WrenchItem.playUseSound(context.getLevel(), context.getClickLocation());
            }
            return ActionResultType.sidedSuccess(context.getLevel().isClientSide);
        }

        FaithPlateTileEntity faithPlate = FaithPlateHammerConfiguration.find(context.getLevel(), context.getClickedPos());
        if (faithPlate != null) {
            if (!context.getLevel().isClientSide && player instanceof ServerPlayerEntity) {
                IcePickNetwork.openHammer((ServerPlayerEntity)player, faithPlate);
                WrenchItem.playUseSound(context.getLevel(), context.getClickLocation());
            }
            return ActionResultType.sidedSuccess(context.getLevel().isClientSide);
        }

        if (tile instanceof ClipbrushZoneTileEntity) {
            if (!context.getLevel().isClientSide && player instanceof ServerPlayerEntity) {
                ClipbrushZoneTileEntity zone = (ClipbrushZoneTileEntity)tile;
                if (player.isShiftKeyDown()) {
                    ClipbrushNetwork.startSelection((ServerPlayerEntity)player, zone);
                } else {
                    IcePickNetwork.openHammer((ServerPlayerEntity)player, zone);
                }
                WrenchItem.playUseSound(context.getLevel(), context.getClickLocation());
            }
            return ActionResultType.sidedSuccess(context.getLevel().isClientSide);
        }

        if (FizzlerPortalResetConfiguration.isFizzler(context.getLevel(), context.getClickedPos())) {
            if (!context.getLevel().isClientSide && player instanceof ServerPlayerEntity) {
                IcePickNetwork.openHammer((ServerPlayerEntity)player, context.getLevel(), context.getClickedPos());
                WrenchItem.playUseSound(context.getLevel(), context.getClickLocation());
            }
            return ActionResultType.sidedSuccess(context.getLevel().isClientSide);
        }

        CubeDropperTileEntity dropper = CubeDropperStateHelper.findDropper(
                context.getLevel(), context.getClickedPos());
        if (dropper == null) return ActionResultType.PASS;
        if (!context.getLevel().isClientSide && player instanceof ServerPlayerEntity) {
            ItemStack hammer = context.getItemInHand();
            if (player.isShiftKeyDown()) {
                copyDropperConfiguration(hammer, player, context.getHand(), dropper);
                player.displayClientMessage(new StringTextComponent("Hammer copied Cube Dropper configuration")
                        .withStyle(TextFormatting.AQUA), true);
                WrenchItem.playUseSound(context.getLevel(), context.getClickLocation());
            } else {
                CompoundNBT clipboard = getDropperClipboard(hammer);
                if (clipboard != null && !isDropperClipboardSource(clipboard, context.getLevel(), dropper)) {
                    CompoundNBT configuration = clipboard.getCompound(DROPPER_CLIPBOARD_CONFIG_NBT);
                    if (CubeDropperConfiguration.pasteConfiguration(dropper, configuration)) {
                        clearDropperClipboard(hammer, player, context.getHand());
                        player.displayClientMessage(new StringTextComponent("Hammer pasted Cube Dropper configuration")
                                .withStyle(TextFormatting.GREEN), true);
                        WrenchItem.playUseSound(context.getLevel(), context.getClickLocation());
                    }
                } else {
                    IcePickNetwork.openHammer((ServerPlayerEntity)player, dropper);
                }
            }
        }
        return ActionResultType.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public ActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (world.isClientSide && FaithPlateTER.selected != null) {
            return net.portalmod.core.init.ItemInit.WRENCH.get().use(world, player, hand);
        }
        if (!world.isClientSide && player instanceof ServerPlayerEntity
                && FaithPlateTileEntity.isPlayerConfiguring(player)) {
            return ActionResult.success(stack);
        }
        if (world.isClientSide && ClipbrushZoneSelectionClient.isSelecting()) {
            ClipbrushZoneSelectionClient.confirmSelection();
            WrenchItem.playUseSound(player, world, player.position());
            return ActionResult.success(stack);
        }
        if (world.isClientSide && TriggerSelectionClient.isSelecting()) {
            TriggerSelectionClient.confirmSelection();
            WrenchItem.playUseSound(player, world, player.position());
            return ActionResult.success(stack);
        }
        if (!world.isClientSide && player instanceof ServerPlayerEntity
                && ClipbrushNetwork.isSelecting((ServerPlayerEntity)player)) {
            return ActionResult.success(stack);
        }

        // Portable functional-Cube editing works in either hand arrangement.
        Hand cubeHand = HeldCubeItemConfiguration.findHammerCubeHand(player, hand);
        if (cubeHand != null) {
            if (!world.isClientSide && player instanceof ServerPlayerEntity) {
                IcePickNetwork.openHeldCubeItemHammer((ServerPlayerEntity)player, cubeHand);
            }
            return ActionResult.sidedSuccess(stack, world.isClientSide);
        }
        return super.use(world, player, hand);
    }

    /** Shared Hammer entity interaction used by both the Item callback and the Forge EntityInteract interceptor. */
    public ActionResultType handleLivingEntityInteraction(ItemStack stack, PlayerEntity player,
                                                           LivingEntity target, Hand hand) {
        boolean functionalCube = CubeTimerConfig.isTimed(target) || IcePickConfig.isChannelCapable(target);
        boolean turretOptions = target instanceof TurretEntity;
        // Hammer is narrower than the Ice Pick.
        if (!functionalCube && !turretOptions) return ActionResultType.PASS;

        if (player.isShiftKeyDown() && IcePickConfig.isChannelCapable(target)) {
            if (!player.level.isClientSide) {
                this.copyOrApplyChannel(stack, player, target, hand);
            }
            return ActionResultType.sidedSuccess(player.level.isClientSide);
        }

        if (!player.level.isClientSide && player instanceof ServerPlayerEntity) {
            IcePickNetwork.openHammer((ServerPlayerEntity)player, target);
        }
        return ActionResultType.sidedSuccess(player.level.isClientSide);
    }

    @Override
    public ActionResultType interactLivingEntity(ItemStack stack, PlayerEntity player, LivingEntity target, Hand hand) {
        return handleLivingEntityInteraction(stack, player, target, hand);
    }

    private static void copyDropperConfiguration(ItemStack stack, PlayerEntity player, Hand hand,
                                                 CubeDropperTileEntity dropper) {
        CompoundNBT clipboard = new CompoundNBT();
        clipboard.put(DROPPER_CLIPBOARD_CONFIG_NBT, CubeDropperConfiguration.copyConfiguration(dropper));
        clipboard.putLong(DROPPER_CLIPBOARD_SOURCE_POS_NBT, dropper.getBlockPos().asLong());
        if (dropper.getLevel() != null) {
            clipboard.putString(DROPPER_CLIPBOARD_SOURCE_DIMENSION_NBT,
                    dropper.getLevel().dimension().location().toString());
        }
        stack.getOrCreateTag().put(DROPPER_CLIPBOARD_NBT, clipboard);
        player.setItemInHand(hand, stack);
    }

    @Nullable
    private static CompoundNBT getDropperClipboard(ItemStack stack) {
        if (stack == null || !stack.hasTag()) return null;
        CompoundNBT tag = stack.getTag();
        if (tag == null || !tag.contains(DROPPER_CLIPBOARD_NBT, 10)) return null;
        CompoundNBT clipboard = tag.getCompound(DROPPER_CLIPBOARD_NBT);
        return clipboard.contains(DROPPER_CLIPBOARD_CONFIG_NBT, 10) ? clipboard : null;
    }

    private static boolean isDropperClipboardSource(CompoundNBT clipboard, World world,
                                                    CubeDropperTileEntity dropper) {
        if (clipboard == null || world == null || dropper == null
                || !clipboard.contains(DROPPER_CLIPBOARD_SOURCE_POS_NBT, 4)) return false;
        if (clipboard.getLong(DROPPER_CLIPBOARD_SOURCE_POS_NBT) != dropper.getBlockPos().asLong()) return false;
        String sourceDimension = clipboard.getString(DROPPER_CLIPBOARD_SOURCE_DIMENSION_NBT);
        return sourceDimension.isEmpty() || sourceDimension.equals(world.dimension().location().toString());
    }

    private static void clearDropperClipboard(ItemStack stack, PlayerEntity player, Hand hand) {
        if (stack.hasTag()) stack.getTag().remove(DROPPER_CLIPBOARD_NBT);
        player.setItemInHand(hand, stack);
    }

    private void copyOrApplyChannel(ItemStack stack, PlayerEntity player, LivingEntity target, Hand hand) {
        CompoundNBT itemTag = stack.getOrCreateTag();
        CompoundNBT playerTag = player.getPersistentData();
        UUID playerId = player.getUUID();

        String stored = IcePickConfig.sanitizeChannel(CHANNEL_CLIPBOARD.get(playerId));
        if (stored.isEmpty()) {
            stored = IcePickConfig.sanitizeChannel(playerTag.getString(PLAYER_STORED_CHANNEL_NBT));
        }
        if (stored.isEmpty()) {
            stored = IcePickConfig.sanitizeChannel(itemTag.getString(STORED_CHANNEL_NBT));
        }

        String targetChannel = IcePickConfig.getChannel(target);

        /* A Cube that already has a channel is always the copy/source step. */
        if (!targetChannel.isEmpty()) {
            storeClipboard(stack, player, hand, targetChannel);
            player.displayClientMessage(new StringTextComponent("Hammer copied channel: " + targetChannel)
                    .withStyle(TextFormatting.AQUA), true);
            return;
        }

        if (!stored.isEmpty()) {
            IcePickConfig.setChannel(target, stored);
            clearClipboard(stack, player, hand);
            player.displayClientMessage(new StringTextComponent("Hammer applied channel: " + stored)
                    .withStyle(TextFormatting.GREEN), true);
            return;
        }

        // Starting from an unlinked Cube still creates a reusable channel, but this path is used only when no copied channel exists anywhere.
        String uuid = target.getUUID().toString().replace("-", "");
        String generated = IcePickConfig.sanitizeChannel("link-" + uuid.substring(0, Math.min(8, uuid.length())));
        IcePickConfig.setChannel(target, generated);
        storeClipboard(stack, player, hand, generated);
        player.displayClientMessage(new StringTextComponent("Hammer created and copied channel: " + generated)
                .withStyle(TextFormatting.AQUA), true);
    }

    private static void storeClipboard(ItemStack stack, PlayerEntity player, Hand hand, String channel) {
        String sanitized = IcePickConfig.sanitizeChannel(channel);
        CHANNEL_CLIPBOARD.put(player.getUUID(), sanitized);
        stack.getOrCreateTag().putString(STORED_CHANNEL_NBT, sanitized);
        player.getPersistentData().putString(PLAYER_STORED_CHANNEL_NBT, sanitized);
        player.setItemInHand(hand, stack);
    }

    /** Logout cleanup for the in-memory part of the channel clipboard only. */
    public static void clearPlayerSession(UUID playerId) {
        if (playerId != null) CHANNEL_CLIPBOARD.remove(playerId);
    }

    private static void clearClipboard(ItemStack stack, PlayerEntity player, Hand hand) {
        CHANNEL_CLIPBOARD.remove(player.getUUID());
        stack.getOrCreateTag().remove(STORED_CHANNEL_NBT);
        player.getPersistentData().remove(PLAYER_STORED_CHANNEL_NBT);
        player.setItemInHand(hand, stack);
    }

    public static String getStoredChannel(ItemStack stack) {
        return stack.hasTag() ? IcePickConfig.sanitizeChannel(stack.getTag().getString(STORED_CHANNEL_NBT)) : "";
    }

    /** Store a Portal Gun/AutoPortal channel separately from the Schrodinger-cube clipboard. */
    public static void storePortalGunChannel(ItemStack hammer, PlayerEntity player, String channel) {
        if (hammer == null || player == null || hammer.getItem() != ItemInit.HAMMER.get()) return;
        String sanitized = channel == null ? "" : channel.trim();
        if (sanitized.length() > 64) sanitized = sanitized.substring(0, 64);
        if (sanitized.isEmpty()) hammer.getOrCreateTag().remove(PORTAL_GUN_CHANNEL_NBT);
        else hammer.getOrCreateTag().putString(PORTAL_GUN_CHANNEL_NBT, sanitized);
    }

    public static String getStoredPortalGunChannel(ItemStack hammer) {
        if (hammer == null || hammer.getItem() != ItemInit.HAMMER.get() || !hammer.hasTag()) return "";
        String value = hammer.getTag().getString(PORTAL_GUN_CHANNEL_NBT);
        value = value == null ? "" : value.trim();
        return value.length() > 64 ? value.substring(0, 64) : value;
    }

    public static String getHeldPortalGunChannel(PlayerEntity player) {
        if (player == null) return "";
        String main = getStoredPortalGunChannel(player.getMainHandItem());
        if (!main.isEmpty()) return main;
        return getStoredPortalGunChannel(player.getOffhandItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable World world, List<ITextComponent> tooltip,
                                ITooltipFlag flag) {
        if (!Screen.hasControlDown()) {
            tooltip.add(new TranslationTextComponent("tooltip.glacier.hold_control", "CTRL"));
            return;
        }
        tooltip.add(new TranslationTextComponent("tooltip.glacier.hammer_1"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.hammer_2"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.hammer_3"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.hammer_4"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.hammer_5"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.hammer_6"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.hammer_7"));
        tooltip.add(new TranslationTextComponent("tooltip.glacier.hammer_8"));
        if (getDropperClipboard(stack) != null) {
            tooltip.add(new StringTextComponent("Stored Cube Dropper configuration").withStyle(TextFormatting.AQUA));
        }
        String stored = getStoredChannel(stack);
        if (!stored.isEmpty()) {
            tooltip.add(new StringTextComponent("Stored channel: " + stored).withStyle(TextFormatting.AQUA));
        }
        String portalChannel = getStoredPortalGunChannel(stack);
        if (!portalChannel.isEmpty()) {
            tooltip.add(new StringTextComponent("Stored Portal Gun channel: " + portalChannel)
                    .withStyle(TextFormatting.AQUA));
        }
    }
}
